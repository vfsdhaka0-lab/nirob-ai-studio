package com.nirob.aistudio.engine.text

object NativeInference {
    init {
        System.loadLibrary("nirob_inference")
    }

    external fun nativeVersion(): String
    external fun nativeLoad(modelPath: String): String
    external fun nativeGenerate(prompt: String, maxTokens: Int): String
    external fun nativeStop()
    external fun nativeUnload()
}
