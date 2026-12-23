package com.nirob.aistudio.features.models

import android.net.Uri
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.nirob.aistudio.engine.text.LocalModelSession
import kotlinx.coroutines.launch
import java.util.Locale

private val ModelBackground = Color(0xFF0B1020)
private val ModelCard = Color(0xFF151D30)
private val ModelAccent = Color(0xFFFFB45C)
private val ModelMuted = Color(0xFF9AA8BD)

@Composable
fun ModelBenchmarkScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val session = remember { LocalModelSession(context) }
    var fileName by remember { mutableStateOf<String?>(null) }
    var fileSize by remember { mutableStateOf<Long?>(null) }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var header by remember { mutableStateOf<GgufHeader?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var engineStatus by remember { mutableStateOf("Inference engine is not loaded.") }
    var isLoading by remember { mutableStateOf(false) }
    var isReady by remember { mutableStateOf(false) }
    var prompt by remember { mutableStateOf("") }
    var response by remember { mutableStateOf("") }
    var isGenerating by remember { mutableStateOf(false) }

    DisposableEffect(session) {
        onDispose { session.close() }
    }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            selectedUri = uri
            isReady = false
            response = ""
            error = null
            header = null
            fileName = null
            fileSize = null
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) { }
            try {
                val info = context.contentResolver.query(
                    uri,
                    arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                    null, null, null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val ni = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val si = cursor.getColumnIndex(OpenableColumns.SIZE)
                        (if (ni >= 0) cursor.getString(ni) else "Selected model") to
                            (if (si >= 0 && !cursor.isNull(si)) cursor.getLong(si) else null)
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
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("NIROB AI STUDIO", color = Color.White, style = MaterialTheme.typography.headlineMedium)
            Text("BUILD 0.3  •  LOCAL AI INFERENCE", color = ModelAccent, style = MaterialTheme.typography.labelMedium)
            Text("On-device AI studio", color = Color.White, style = MaterialTheme.typography.titleLarge)
            Text(
                "Load a GGUF model and chat locally. The model stays on your phone; no external AI API is used.",
                color = ModelMuted,
                style = MaterialTheme.typography.bodyMedium
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = ModelCard)
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("MODEL FILE", color = ModelAccent, style = MaterialTheme.typography.labelLarge)
                    Text(fileName ?: "No model selected", color = Color.White, style = MaterialTheme.typography.bodyLarge)
                    fileSize?.let { Text("File size: ${formatFileSize(it)}", color = ModelMuted) }
                    header?.let {
                        Text("GGUF v${it.version} • ${it.tensorCount} tensors • ${it.metadataCount} metadata", color = Color(0xFF7DD6A2))
                    }
                    error?.let { Text(it, color = Color(0xFFFF8B8B)) }
                    Button(
                        onClick = { picker.launch(arrayOf("*/*")) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = ModelAccent, contentColor = Color(0xFF24170A))
                    ) { Text("Choose GGUF model") }

                    Button(
                        onClick = {
                            val uri = selectedUri
                            if (uri != null) scope.launch {
                                isLoading = true
                                engineStatus = "Loading model. This may take a while..."
                                val result = session.load(uri)
                                isReady = result == "MODEL_LOADED"
                                engineStatus = if (isReady) "Model loaded. Offline chat is ready." else result
                                isLoading = false
                            }
                        },
                        enabled = selectedUri != null && header != null && !isLoading,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF31415F))
                    ) { Text(if (isLoading) "Loading model..." else "Load model into AI engine") }
                    Text(engineStatus, color = if (isReady) Color(0xFF7DD6A2) else ModelMuted)
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = ModelCard)
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("LOCAL AI CHAT", color = ModelAccent, style = MaterialTheme.typography.labelLarge)
                    OutlinedTextField(
                        value = prompt,
                        onValueChange = { prompt = it },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = isReady && !isGenerating,
                        label = { Text("Ask in Bangla or English") },
                        minLines = 3
                    )
                    Button(
                        onClick = {
                            val question = prompt.trim()
                            if (question.isNotEmpty()) scope.launch {
                                isGenerating = true
                                response = "Generating locally..."
                                response = session.generate(question)
                                isGenerating = false
                            }
                        },
                        enabled = isReady && prompt.isNotBlank() && !isGenerating,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = ModelAccent, contentColor = Color(0xFF24170A))
                    ) { Text(if (isGenerating) "Generating..." else "Generate response") }
                    if (response.isNotBlank()) {
                        Text("MODEL RESPONSE", color = ModelAccent, style = MaterialTheme.typography.labelLarge)
                        Text(response, color = Color.White, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                Text("Back to device information")
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "First-run note: native model loading and generation are experimental on this device. Keep other apps closed. A failed load does not damage the model file.",
                color = ModelMuted,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

private fun formatFileSize(bytes: Long): String {
    val mb = bytes / (1024.0 * 1024.0)
    return String.format(Locale.US, "%.1f MB", mb)
}
