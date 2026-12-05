package io.github.gemini25.questlog.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun PlaceholderPanel(text: String, modifier: Modifier = Modifier) {
    Box(modifier.background(Color(0xFF1B1B3A)).padding(16.dp)) {
        Text(text, color = Color(0xFFFFD866))
    }
}
