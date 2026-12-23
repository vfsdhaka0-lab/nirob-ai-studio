package com.nirob.aistudio.engine.text

import android.content.Context
import android.net.Uri
import android.os.ParcelFileDescriptor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LocalModelSession(context: Context) {
    private val appContext = context.applicationContext
    private var modelDescriptor: ParcelFileDescriptor? = null

    suspend fun load(uri: Uri): String = withContext(Dispatchers.IO) {
        closeDescriptor()
        val descriptor = appContext.contentResolver.openFileDescriptor(uri, "r")
            ?: return@withContext "Android could not open this model file."
        modelDescriptor = descriptor
        try {
            NativeInference.nativeLoad(descriptor.fd).also { result ->
                if (result != "MODEL_LOADED") closeDescriptor()
            }
        } catch (error: Exception) {
            closeDescriptor()
            "Model load failed: ${error.message ?: "unknown error"}"
        }
    }

    suspend fun generate(prompt: String, maxTokens: Int = 192): String =
        withContext(Dispatchers.Default) {
            if (modelDescriptor == null) return@withContext "Load a model before sending a prompt."
            NativeInference.nativeGenerate(prompt, maxTokens)
        }

    fun close() {
        NativeInference.nativeUnload()
        closeDescriptor()
    }

    private fun closeDescriptor() {
        try { modelDescriptor?.close() } catch (_: Exception) { }
        modelDescriptor = null
    }
}
