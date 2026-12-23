package com.nirob.aistudio.features.models

import android.content.ContentResolver
import android.net.Uri
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder

data class GgufHeader(
    val version: Long,
    val tensorCount: Long,
    val metadataCount: Long
)

object ModelFileInspector {

    @Throws(IOException::class)
    fun inspect(contentResolver: ContentResolver, uri: Uri): GgufHeader {
        val input = contentResolver.openInputStream(uri)
            ?: throw IOException("Android could not open this file.")

        val bytes = input.use { stream ->
            val header = ByteArray(24)
            var offset = 0
            while (offset < header.size) {
                val count = stream.read(header, offset, header.size - offset)
                if (count < 0) throw IOException("The file is too small to contain a GGUF header.")
                offset += count
            }
            header
        }

        if (bytes[0] != 'G'.code.toByte() ||
            bytes[1] != 'G'.code.toByte() ||
            bytes[2] != 'U'.code.toByte() ||
            bytes[3] != 'F'.code.toByte()
        ) {
            throw IOException("This file does not have the GGUF signature.")
        }

        val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        buffer.position(4)
        val version = buffer.int.toLong() and 0xFFFF_FFFFL
        val tensorCount = buffer.long
        val metadataCount = buffer.long

        if (version !in 2L..3L) {
            throw IOException("Unsupported GGUF version: $version")
        }
        if (tensorCount < 0L || metadataCount < 0L) {
            throw IOException("The GGUF header contains invalid counts.")
        }

        return GgufHeader(
            version = version,
            tensorCount = tensorCount,
            metadataCount = metadataCount
        )
    }
}
