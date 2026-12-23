package com.nirob.aistudio.engine.text

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class LocalModelSession(context: Context) {
    private val appContext = context.applicationContext
    private var modelFile: File? = null

    suspend fun load(uri: Uri): String = withContext(Dispatchers.IO) {
        closeNativeModel()
        val destination = File(appContext.cacheDir, "nirob-selected-model.gguf")
        val temporary = File(appContext.cacheDir, "nirob-selected-model.tmp")

        try {
            val input = appContext.contentResolver.openInputStream(uri)
                ?: return@withContext "Android could not open this model file."

            input.use { source ->
                temporary.outputStream().buffered().use { output ->
                    source.copyTo(output, 1024 * 1024)
                }
            }

            if (!temporary.exists() || temporary.length() < 1024L * 1024L) {
                temporary.delete()
                return@withContext "The selected model copy is incomplete. Select the GGUF file again."
            }

            if (destination.exists() && !destination.delete()) {
                temporary.delete()
                return@withContext "Could not replace the cached model file. Restart the app and try again."
            }
            if (!temporary.renameTo(destination)) {
                temporary.delete()
                return@withContext "Could not prepare the model in app storage."
            }

            val result = NativeInference.nativeLoad(destination.absolutePath)
            if (result == "MODEL_LOADED") {
                modelFile = destination
                result
            } else {
                destination.delete()
                result
            }
        } catch (error: Exception) {
            temporary.delete()
            destination.delete()
            "Model load failed: ${error.message ?: "unknown file or storage error"}"
        }
    }

    suspend fun generate(formattedConversation: String, maxTokens: Int = 192): String =
        withContext(Dispatchers.Default) {
            if (modelFile?.exists() != true) {
                return@withContext "Load a model before sending a prompt."
            }
            NativeInference.nativeGenerate(formattedConversation, maxTokens.coerceIn(32, 1024))
        }

    fun stopGeneration() {
        NativeInference.nativeStop()
    }

    fun close() {
        closeNativeModel()
    }

    private fun closeNativeModel() {
        NativeInference.nativeUnload()
        modelFile = null
    }
}
