package io.github.gemini25.questlog

import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
class PlaceholderDbTest {
    @Test
    fun roomRoundTrip() = runTest {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), PlaceholderDb::class.java)
            .allowMainThreadQueries().build()
        db.dao().insert(PlaceholderEntity(title = "물 마시기"))
        assertEquals("물 마시기", db.dao().observe().first().single().title)
        db.close()
    }
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xhdpi")
class MainActivityScreenshotTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun launches() {
        rule.onNodeWithText("Lv.2까지 20 XP", substring = true).assertExists()
        rule.onNodeWithText("Lv.2까지 20 XP", substring = true).captureRoboImage("build/outputs/roborazzi/main.png")
    }
}
