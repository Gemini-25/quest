package io.github.gemini25.questlog.core

import kotlin.test.Test
import kotlin.test.assertEquals

class PlaceholderTest {
    @Test
    fun xp() = assertEquals(200, Placeholder.xpForLevel(2))
}
