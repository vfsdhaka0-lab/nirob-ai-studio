package com.nirob.aistudio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import com.nirob.aistudio.core.device.DeviceProfileReader
import com.nirob.aistudio.features.device.DeviceInfoScreen

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val profile = DeviceProfileReader.read(this)

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFFFFB45C),
                    secondary = Color(0xFFE5A85A),
                    background = Color(0xFF0B1020),
                    surface = Color(0xFF151D30),
                    onPrimary = Color(0xFF24170A),
                    onBackground = Color.White,
                    onSurface = Color.White
                )
            ) {
                DeviceInfoScreen(profile = profile)
            }
        }
    }
}
