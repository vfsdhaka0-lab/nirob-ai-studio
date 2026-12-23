package com.nirob.aistudio.features.models

import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.util.Locale

private val ModelBackground = Color(0xFF0B1020)
private val ModelCard = Color(0xFF151D30)
private val ModelAccent = Color(0xFFFFB45C)
private val ModelMuted = Color(0xFF9AA8BD)

@Composable
fun ModelBenchmarkScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var fileName by remember { mutableStateOf<String?>(null) }
    var fileSize by remember { mutableStateOf<Long?>(null) }
    var header by remember { mutableStateOf<GgufHeader?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            error = null
            header = null
            fileName = null
            fileSize = null
            try {
                val info = context.contentResolver.query(
                    uri,
                    arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                        val name = if (nameIndex >= 0) cursor.getString(nameIndex) else "Selected model"
                        val size = if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) cursor.getLong(sizeIndex) else null
                        name to size
                    } else null
                }
                fileName = info?.first ?: "Selected model"
                fileSize = info?.second
                header = ModelFileInspector.inspect(context.contentResolver, uri)
            } catch (exception: Exception) {
                error = exception.message ?: "Could not inspect this file."
            }
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = ModelBackground) {
        Column(
            modifier = Modifier.fillMaxSize().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("NIROB AI STUDIO", color = Color.White, style = MaterialTheme.typography.headlineMedium)
            Text("BUILD 0.2  •  LOCAL MODEL SETUP", color = ModelAccent, style = MaterialTheme.typography.labelMedium)
            Text("Local model check", color = Color.White, style = MaterialTheme.typography.titleLarge)
            Text(
                "Choose a GGUF model stored on your phone. The app reads only its small header first; it does not upload the file.",
                color = ModelMuted,
                style = MaterialTheme.typography.bodyMedium
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = ModelCard)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("MODEL FILE", color = ModelAccent, style = MaterialTheme.typography.labelLarge)
                    Text(fileName ?: "No model selected", color = Color.White, style = MaterialTheme.typography.bodyLarge)
                    fileSize?.let {
                        Text("File size: ${formatFileSize(it)}", color = ModelMuted, style = MaterialTheme.typography.bodySmall)
                    }
                    header?.let {
                        Text("GGUF version: ${it.version}", color = Color.White)
                        Text("Tensor count: ${it.tensorCount}", color = Color.White)
                        Text("Metadata entries: ${it.metadataCount}", color = Color.White)
                        Text("Header validation passed", color = Color(0xFF7DD6A2), style = MaterialTheme.typography.labelLarge)
                    }
                    error?.let {
                        Text(it, color = Color(0xFFFF8B8B), style = MaterialTheme.typography.bodyMedium)
                    }
                    Button(
                        onClick = { picker.launch(arrayOf("*/*")) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = ModelAccent, contentColor = Color(0xFF24170A))
                    ) {
                        Text("Choose GGUF model")
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = ModelCard)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("INFERENCE ENGINE", color = ModelAccent, style = MaterialTheme.typography.labelLarge)
                    Text(
                        "Not connected yet. This step verifies model-file access and GGUF headers only. It does not run the model or measure tokens per second.",
                        color = ModelMuted,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))
            OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                Text("Back to device information")
            }
        }
    }
}

private fun formatFileSize(bytes: Long): String {
    val mb = bytes / (1024.0 * 1024.0)
    return String.format(Locale.US, "%.1f MB", mb)
}
