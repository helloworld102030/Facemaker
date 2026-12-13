package com.kai.facemaker

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("facemaker", Context.MODE_PRIVATE)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Color(0xFF89EFCA), onPrimary = Color(0xFF002F24),
                secondaryContainer = Color(0xFF174B40), onSecondaryContainer = Color(0xFFAEFCE1),
                surface = Color(0xFF101417), background = Color(0xFF101417)
            )) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val state = remember { EditorState(prefs) }
                    EditorScreen(state)
                }
            }
        }
    }
}
