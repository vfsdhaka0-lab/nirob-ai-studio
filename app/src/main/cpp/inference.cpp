#include <jni.h>
#include <android/log.h>
#include <string>
#include <algorithm>
#include <vector>
#include <mutex>
#include <atomic>
#include <chrono>
#include <cstdio>
#include "llama.h"

#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, "NirobAI", __VA_ARGS__)

static llama_model *g_model = nullptr;
static llama_context *g_context = nullptr;
static const llama_vocab *g_vocab = nullptr;
static std::mutex g_mutex;
static std::atomic<bool> g_stop_requested(false);

static void release_model() {
    g_stop_requested.store(true);
    if (g_context) { llama_free(g_context); g_context = nullptr; }
    if (g_model) { llama_model_free(g_model); g_model = nullptr; }
    g_vocab = nullptr;
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_nirob_aistudio_engine_text_NativeInference_nativeVersion(JNIEnv *env, jobject) {
    return env->NewStringUTF(llama_version());
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_nirob_aistudio_engine_text_NativeInference_nativeLoad(JNIEnv *env, jobject, jstring modelPathString) {
    std::lock_guard<std::mutex> lock(g_mutex);
    release_model();

    const char *modelPath = env->GetStringUTFChars(modelPathString, nullptr);
    if (modelPath == nullptr) {
        return env->NewStringUTF("Could not read the prepared model path.");
    }

    llama_backend_init();
    llama_model_params modelParams = llama_model_default_params();
    g_model = llama_model_load_from_file(modelPath, modelParams);
    env->ReleaseStringUTFChars(modelPathString, modelPath);

    if (!g_model) {
        LOGE("llama_model_load_from_file returned null for the app-private model file");
        return env->NewStringUTF("llama.cpp could not load the model from app storage. Check free RAM and model compatibility.");
    }

    llama_context_params contextParams = llama_context_default_params();
    contextParams.n_ctx = 2048;
    contextParams.n_batch = 256;
    contextParams.n_threads = 4;
    contextParams.n_threads_batch = 4;
    g_context = llama_init_from_model(g_model, contextParams);
    if (!g_context) {
        LOGE("Model weights opened, but context creation failed");
        release_model();
        return env->NewStringUTF("Model file opened, but AI memory setup failed. Close other apps and try again.");
    }
    g_vocab = llama_model_get_vocab(g_model);
    g_stop_requested.store(false);
    return env->NewStringUTF("MODEL_LOADED");
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_nirob_aistudio_engine_text_NativeInference_nativeGenerate(
    JNIEnv *env, jobject, jstring promptString, jint maxTokens) {
    std::lock_guard<std::mutex> lock(g_mutex);
    if (!g_model || !g_context || !g_vocab) {
        return env->NewStringUTF("ERROR: Load a model first.");
    }

    g_stop_requested.store(false);
    const char *rawPrompt = env->GetStringUTFChars(promptString, nullptr);
    if (rawPrompt == nullptr) return env->NewStringUTF("ERROR: Could not read prompt.");
    std::string prompt(rawPrompt);
    env->ReleaseStringUTFChars(promptString, rawPrompt);

    std::vector<llama_token> tokens(prompt.size() + 32);
    int32_t tokenCount = llama_tokenize(g_vocab, prompt.c_str(),
        static_cast<int32_t>(prompt.size()), tokens.data(),
        static_cast<int32_t>(tokens.size()), true, true);
    if (tokenCount < 0) {
        tokens.resize(static_cast<size_t>(-tokenCount));
        tokenCount = llama_tokenize(g_vocab, prompt.c_str(),
            static_cast<int32_t>(prompt.size()), tokens.data(),
            static_cast<int32_t>(tokens.size()), true, true);
    }
    if (tokenCount <= 0) return env->NewStringUTF("ERROR: Prompt tokenization failed.");
    tokens.resize(static_cast<size_t>(tokenCount));
    if (tokens.size() >= llama_n_ctx(g_context) - 8) {
        return env->NewStringUTF("ERROR: Conversation is too long. Clear the chat and try again.");
    }

    llama_memory_clear(llama_get_memory(g_context), true);
    llama_sampler *sampler = llama_sampler_chain_init(llama_sampler_chain_default_params());
    llama_sampler_chain_add(sampler, llama_sampler_init_penalties(llama_vocab_n_tokens(g_vocab), 64, 1.12f, 0.0f, 0.0f));
    llama_sampler_chain_add(sampler, llama_sampler_init_top_k(30));
    llama_sampler_chain_add(sampler, llama_sampler_init_top_p(0.85f, 1));
    llama_sampler_chain_add(sampler, llama_sampler_init_temp(0.55f));
    llama_sampler_chain_add(sampler, llama_sampler_init_dist(LLAMA_DEFAULT_SEED));

    llama_batch batch = llama_batch_get_one(tokens.data(), static_cast<int32_t>(tokens.size()));
    if (llama_decode(g_context, batch) != 0) {
        llama_sampler_free(sampler);
        return env->NewStringUTF("ERROR: Prompt evaluation failed.");
    }

    std::string output;
    std::vector<char> piece(4096);
    const auto started = std::chrono::steady_clock::now();
    int generated = 0;
    const int limit = std::max(1, std::min(static_cast<int>(maxTokens), 1024));
    for (int i = 0; i < limit && !g_stop_requested.load(); ++i) {
        llama_token token = llama_sampler_sample(sampler, g_context, -1);
        llama_sampler_accept(sampler, token);
        if (llama_vocab_is_eog(g_vocab, token)) break;
        int length = llama_token_to_piece(g_vocab, token, piece.data(),
                                          static_cast<int32_t>(piece.size()), 0, true);
        if (length > 0) output.append(piece.data(), static_cast<size_t>(length));
        generated++;
        llama_token next = token;
        batch = llama_batch_get_one(&next, 1);
        if (llama_decode(g_context, batch) != 0) break;
    }
    const auto ended = std::chrono::steady_clock::now();
    const double seconds = std::chrono::duration<double>(ended - started).count();
    const double speed = seconds > 0.0 ? generated / seconds : 0.0;
    llama_sampler_free(sampler);
    char footer[128];
    std::snprintf(footer, sizeof(footer), "\n\n[Generated %d tokens • %.2f tokens/sec%s]",
        generated, speed, g_stop_requested.load() ? " • stopped" : "");
    output += footer;
    return env->NewStringUTF(output.c_str());
}

extern "C" JNIEXPORT void JNICALL
Java_com_nirob_aistudio_engine_text_NativeInference_nativeStop(JNIEnv *, jobject) {
    g_stop_requested.store(true);
}

extern "C" JNIEXPORT void JNICALL
Java_com_nirob_aistudio_engine_text_NativeInference_nativeUnload(JNIEnv *, jobject) {
    std::lock_guard<std::mutex> lock(g_mutex);
    release_model();
}
