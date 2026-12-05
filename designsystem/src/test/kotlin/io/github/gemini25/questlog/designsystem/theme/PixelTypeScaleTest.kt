package io.github.gemini25.questlog.designsystem.theme

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PixelTypeScaleTest {
    // 40-design-system.md 2.3절의 표: density × fontScale → [label, body, title, headline, display].
    private val table = listOf(
        Triple(1.0f, 1.0f, intArrayOf(1, 2, 3, 4, 5)),
        Triple(1.5f, 1.0f, intArrayOf(2, 3, 4, 5, 6)),
        Triple(2.0f, 1.0f, intArrayOf(2, 3, 4, 6, 8)),
        Triple(2.0f, 1.3f, intArrayOf(3, 4, 5, 8, 10)),
        Triple(2.0f, 1.5f, intArrayOf(3, 4, 6, 9, 12)),
        Triple(2.0f, 2.0f, intArrayOf(4, 6, 7, 9, 12)),
        Triple(2.625f, 1.0f, intArrayOf(3, 4, 5, 8, 10)),
        Triple(3.0f, 1.0f, intArrayOf(3, 4, 6, 9, 12)),
        Triple(3.5f, 1.0f, intArrayOf(4, 5, 7, 10, 14)),
    )

    @Test
    fun multipliersMatchSpecTable() {
        for ((density, fontScale, expected) in table) {
            assertArrayEquals(
                "density $density × fontScale $fontScale",
                expected,
                PixelTypeScale.multipliers(density, fontScale),
            )
        }
    }

    @Test
    fun orderIsStrictlyIncreasingEvenWhenTiny() {
        val k = PixelTypeScale.multipliers(0.75f, 0.85f)
        for (i in 1 until k.size) assertTrue(k.joinToString(), k[i] > k[i - 1])
        assertTrue(k[0] >= 1)
    }

    @Test
    fun largeTokensStopAtOnePointFive() {
        val at15 = PixelTypeScale.multipliers(2.0f, 1.5f)
        val at18 = PixelTypeScale.multipliers(2.0f, 1.8f)
        // 1.5와 2.0 사이에서는 label·body만 커진다.
        assertTrue(at18[0] >= at15[0] && at18[1] > at15[1])
        assertArrayEquals(intArrayOf(at15[3], at15[4]), intArrayOf(at18[3], at18[4]))
    }
}
