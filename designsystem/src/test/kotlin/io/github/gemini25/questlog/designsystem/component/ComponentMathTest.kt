package io.github.gemini25.questlog.designsystem.component

import io.github.gemini25.questlog.designsystem.celebration.xpBurstEndTick
import io.github.gemini25.questlog.designsystem.celebration.xpLineAppearTick
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ComponentMathTest {

    @Test
    fun xpFillPx_floorsToDotGridWithOneDotMinimum() {
        // 안쪽 316px, 도트 4px(xhdpi 2dp).
        assertEquals(0, xpFillPx(0f, 316, 4))
        assertEquals(4, xpFillPx(0.001f, 316, 4))
        assertEquals(156, xpFillPx(0.5f, 316, 4))
        assertEquals(316, xpFillPx(1f, 316, 4))
        assertEquals(316, xpFillPx(1.5f, 316, 4))
    }

    @Test
    fun clampCodePoints_countsCodePointsNotChars() {
        assertEquals("솜씨와재력용", clampCodePoints("솜씨와재력용기", 6))
        assertEquals("abc", clampCodePoints("abc", 6))
        val surrogate = "😀"
        assertEquals("a$surrogate", clampCodePoints("a${surrogate}b", 2))
    }

    @Test
    fun tagMovesAboveTitleWhenTitleWouldGetLessThanHalf() {
        // 제목 열 224dp(xhdpi 448px), 간격 4dp(8px).
        assertTrue(tagFitsBesideTitle(columnWidth = 448, tagWidth = 168, gap = 8))
        assertTrue(tagFitsBesideTitle(columnWidth = 448, tagWidth = 216, gap = 8))
        assertFalse(tagFitsBesideTitle(columnWidth = 448, tagWidth = 217, gap = 8))
        assertFalse(tagFitsBesideTitle(columnWidth = 448, tagWidth = 288, gap = 8))
    }

    @Test
    fun xpLines_followTimeline() {
        // 첫 줄 2틱, 둘째 줄부터 2틱 간격(8.3절), 한 줄 수명 9틱.
        assertEquals(2, xpLineAppearTick(0))
        assertEquals(4, xpLineAppearTick(1))
        assertEquals(6, xpLineAppearTick(2))
        assertEquals(11, xpBurstEndTick(1))
        assertEquals(15, xpBurstEndTick(3))
    }
}
