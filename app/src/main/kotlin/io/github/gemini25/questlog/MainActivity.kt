package io.github.gemini25.questlog

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import io.github.gemini25.questlog.core.rules.Leveling
import io.github.gemini25.questlog.designsystem.component.PixelPanel
import io.github.gemini25.questlog.designsystem.component.PixelText
import io.github.gemini25.questlog.designsystem.theme.PixelTheme
import kotlinx.serialization.Serializable

@Serializable data object Home : NavKey

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val backStack = rememberNavBackStack(Home)
            NavDisplay(
                backStack = backStack,
                onBack = { backStack.removeLastOrNull() },
                entryProvider = entryProvider {
                    entry<Home> {
                        PixelTheme {
                            PixelPanel(Modifier.safeDrawingPadding()) {
                                PixelText("퀘스트 로그 Lv.2까지 ${Leveling.xpToNext(1)} XP")
                            }
                        }
                    }
                },
            )
        }
    }
}
