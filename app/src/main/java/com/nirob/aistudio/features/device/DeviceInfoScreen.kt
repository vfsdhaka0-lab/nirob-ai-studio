package com.nirob.aistudio.features.device

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.nirob.aistudio.core.device.DeviceProfile
import java.util.Locale

private val StudioBackground = Color(0xFF0B1020)
private val StudioCard = Color(0xFF151D30)
private val StudioAccent = Color(0xFFFFB45C)
private val StudioMuted = Color(0xFF9AA8BD)

@Composable
fun DeviceInfoScreen(profile: DeviceProfile, onOpenModelCheck: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = StudioBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "NIROB AI STUDIO",
                color = Color.White,
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                text = "DEVICE FOUNDATION  •  BUILD 0.4",
                color = StudioAccent,
                style = MaterialTheme.typography.labelMedium
            )
            Text(
                text = "Device compatibility",
                color = Color.White,
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = "This screen reads device information locally. No account or AI API is required.",
                color = StudioMuted,
                style = MaterialTheme.typography.bodyMedium
            )

            InfoCard("DEVICE", "${profile.manufacturer} ${profile.model}")
            InfoCard("PROCESSOR / SOC", profile.soc)
            InfoCard(
                "ANDROID VERSION",
                "${profile.androidVersion} (API ${profile.sdkVersion})"
            )
            InfoCard(
                "CPU ARCHITECTURE",
                "${profile.cpuArchitecture}\n${profile.supportedAbis.joinToString()}"
            )
            InfoCard("TOTAL RAM", formatBytes(profile.totalRamBytes))
            InfoCard("AVAILABLE RAM", formatBytes(profile.availableRamBytes))
            InfoCard("APP MEMORY CLASS", "${profile.appMemoryClassMb} MB")
            InfoCard(
                "LOW-RAM DEVICE",
                if (profile.lowRamDevice) "Yes" else "No"
            )
            InfoCard("FREE STORAGE", formatBytes(profile.availableStorageBytes))
            InfoCard("TOTAL DATA PARTITION", formatBytes(profile.totalStorageBytes))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = StudioCard)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "LOCAL AI ENGINE STATUS",
                        color = StudioAccent,
                        style = MaterialTheme.typography.labelLarge
                    )
                    StatusRow("Local text AI", "Compatibility test pending")
                    StatusRow("Image generation", "Not installed")
                    StatusRow("Video generation", "Hardware test pending")
                    StatusRow("Voice", "Android TTS can be tested")
                    StatusRow("External AI APIs", "Not configured")
                }
            }

            Button(
                onClick = onOpenModelCheck,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = StudioAccent, contentColor = Color(0xFF24170A))
            ) {
                Text("OPEN LOCAL MODEL CHECK")
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "NEXT MILESTONE  •  EXPAND LOCAL AI STUDIO",
                color = StudioAccent,
                style = MaterialTheme.typography.labelMedium
            )
            Text(
                text = "Local text inference is running. Next: improve the assistant, then evaluate on-device voice and image workflows.",
                color = StudioMuted,
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun InfoCard(title: String, value: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = StudioCard)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = title,
                color = StudioAccent,
                style = MaterialTheme.typography.labelMedium
            )
            Text(
                text = value,
                color = Color.White,
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}

@Composable
private fun StatusRow(label: String, status: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = Color.White, style = MaterialTheme.typography.bodyMedium)
        Text(status, color = StudioMuted, style = MaterialTheme.typography.bodySmall)
    }
}

private fun formatBytes(bytes: Long): String {
    val gb = bytes / (1024.0 * 1024.0 * 1024.0)
    return String.format(Locale.US, "%.2f GB", gb)
}
