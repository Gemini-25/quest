package io.github.gemini25.questlog.designsystem

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xhdpi")
class PlaceholderScreenshotTest {
    @Test
    fun panel() {
        captureRoboImage("build/outputs/roborazzi/placeholder.png") {
            PlaceholderPanel("퀘스트 로그 Lv.1 ★")
        }
    }
}
