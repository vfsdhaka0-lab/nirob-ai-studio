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
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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

private data class ChatMessage(val role: String, val content: String)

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
    var isGenerating by remember { mutableStateOf(false) }
    var maxTokens by remember { mutableStateOf(384f) }
    val messages = remember { mutableStateListOf<ChatMessage>() }

    DisposableEffect(session) {
        onDispose { session.close() }
    }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            selectedUri = uri
            isReady = false
            messages.clear()
            error = null
            header = null
            fileName = null
            fileSize = null
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) { }
            try {
                val info = context.contentResolver.query(
                    uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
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
            Text("BUILD 0.5  •  OFFLINE AI ASSISTANT", color = ModelAccent, style = MaterialTheme.typography.labelMedium)
            Text("Your private on-device assistant", color = Color.White, style = MaterialTheme.typography.titleLarge)
            Text(
                "Chat in Bangla or English. Conversation context stays on this phone; no external AI API is used.",
                color = ModelMuted, style = MaterialTheme.typography.bodyMedium
            )

            Card(
                modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp),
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
                        onClick = { picker.launch(arrayOf("*/*")) }, modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = ModelAccent, contentColor = Color(0xFF24170A))
                    ) { Text("Choose GGUF model") }
                    Button(
                        onClick = {
                            val uri = selectedUri
                            if (uri != null) scope.launch {
                                isLoading = true
                                engineStatus = "Loading model. This may take a while..."
                                try {
                                    val result = session.load(uri)
                                    isReady = result == "MODEL_LOADED"
                                    engineStatus = if (isReady) "Model loaded. Offline chat is ready." else result
                                } catch (exception: Exception) {
                                    isReady = false
                                    engineStatus = "Model loading failed: ${exception.message ?: "unknown error"}"
                                } finally { isLoading = false }
                            }
                        },
                        enabled = selectedUri != null && header != null && !isLoading && !isGenerating,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF31415F))
                    ) { Text(if (isLoading) "Loading model..." else "Load model into AI engine") }
                    Text(engineStatus, color = if (isReady) Color(0xFF7DD6A2) else ModelMuted)
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = ModelCard)
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("RESPONSE LENGTH", color = ModelAccent, style = MaterialTheme.typography.labelLarge)
                    Text("${maxTokens.toInt()} maximum tokens", color = Color.White)
                    Slider(
                        value = maxTokens, onValueChange = { maxTokens = it },
                        valueRange = 64f..512f, steps = 6, enabled = isReady && !isGenerating
                    )
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("64", color = ModelMuted)
                        Text("512", color = ModelMuted)
                    }
                    Text("LONG-TERM CHAT CONTEXT", color = ModelAccent, style = MaterialTheme.typography.labelLarge)
                    if (messages.isEmpty()) {
                        Text("No messages yet. Start a conversation below.", color = ModelMuted)
                    } else {
                        messages.forEach { message ->
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(if (message.role == "user") "YOU" else "NIROB AI",
                                    color = if (message.role == "user") ModelMuted else ModelAccent,
                                    style = MaterialTheme.typography.labelSmall)
                                Text(message.content, color = Color.White, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                    OutlinedTextField(
                        value = prompt, onValueChange = { prompt = it },
                        modifier = Modifier.fillMaxWidth(), enabled = isReady && !isGenerating,
                        label = { Text("Ask in Bangla or English") }, minLines = 2
                    )
                    Button(
                        onClick = {
                            val question = prompt.trim()
                            if (question.isNotEmpty() && !isGenerating) {
                                val history = messages.takeLast(8).toList()
                                messages.add(ChatMessage("user", question))
                                prompt = ""
                                val formatted = buildString {
                                    append("<|im_start|>system\n")
                                    append("You are NIROB AI, a careful and helpful Bangla-English assistant. ")
                                    append("Always answer in the same language and script as the user's latest message. ")
                                    append("For Bangla, write fluent, natural, grammatically correct standard বাংলা; ")
                                    append("never mix random English words into Bangla sentences. ")
                                    append("Understand the exact request before answering. Be direct and factual. ")
                                    append("When the user asks for a specific number of points, provide exactly that many ")
                                    append("complete, distinct numbered points. Give each point a short heading and ")
                                    append("one or two clear explanatory sentences. Do not invent facts. ")
                                    append("Do not repeat the question, add a confusing introduction, or stop mid-sentence. ")
                                    append("Finish the requested structure before adding anything else. ")
                                    append("If uncertain about a fact, clearly say you are unsure.")
                                    append("<|im_end|>\n")
                                    history.forEach { item ->
                                        append("<|im_start|>${item.role}\n")
                                        append(item.content)
                                        append("<|im_end|>\n")
                                    }
                                    append("<|im_start|>user\n")
                                    append(question)
                                    append("<|im_end|>\n<|im_start|>assistant\n")
                                }
                                isGenerating = true
                                scope.launch {
                                    try {
                                        val raw = session.generate(formatted, maxTokens.toInt())
                                        val clean = raw.replace(Regex("\\n\\n\\[Generated .*?\\]$"), "").trim()
                                        messages.add(ChatMessage("assistant", clean.ifBlank { "No response was generated." }))
                                    } catch (exception: Exception) {
                                        messages.add(ChatMessage("assistant", "Generation failed: ${exception.message ?: "unknown error"}"))
                                    } finally { isGenerating = false }
                                }
                            }
                        },
                        enabled = isReady && prompt.isNotBlank() && !isGenerating,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = ModelAccent, contentColor = Color(0xFF24170A))
                    ) { Text("Send message") }
                    if (isGenerating) {
                        OutlinedButton(
                            onClick = { session.stopGeneration() }, modifier = Modifier.fillMaxWidth()
                        ) { Text("Stop generation") }
                        Text("Generating on your phone...", color = ModelMuted)
                    }
                    OutlinedButton(
                        onClick = { if (!isGenerating) messages.clear() },
                        enabled = messages.isNotEmpty() && !isGenerating,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Clear chat") }
                }
            }
            OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                Text("Back to device information")
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "Generation runs locally. Longer responses use more time and memory. If the phone becomes hot or unresponsive, stop generation and close other apps.",
                color = ModelMuted, style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

private fun formatFileSize(bytes: Long): String {
    val mb = bytes / (1024.0 * 1024.0)
    return String.format(Locale.US, "%.1f MB", mb)
}
