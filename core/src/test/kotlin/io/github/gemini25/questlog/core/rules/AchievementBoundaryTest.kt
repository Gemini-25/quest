package io.github.gemini25.questlog.core.rules

import io.github.gemini25.questlog.core.content.AchievementCatalog
import io.github.gemini25.questlog.core.content.AchievementDef
import io.github.gemini25.questlog.core.testing.ThresholdLedgers
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** R18 9번: 업적 44개 각각 "조건 충족은 달성", "조건 직전은 미달성". */
@RunWith(Parameterized::class)
class AchievementBoundaryTest(private val id: String) {
    private val def: AchievementDef = checkNotNull(AchievementCatalog.byId(id))

    @Test
    fun R12_1_justReached_isAchieved() {
        val ledger = ThresholdLedgers.build(def.metric, def.target, reached = true)
        assertEquals(def.target, Achievements.metrics(ledger).getValue(def.metric), "metric ${def.metric}")
        val progress = Achievements.evaluate(ledger).single { it.def.id == id }
        assertEquals(def.target, progress.current)
        assertEquals(def.target, progress.target)
        assertTrue(progress.achieved)
        assertTrue(id in Achievements.achievedIds(ledger))
        assertTrue(Achievements.newlyUnlocked(ledger, emptySet()).any { it.id == id })
        assertTrue(Achievements.newlyUnlocked(ledger, setOf(id)).none { it.id == id })
    }

    @Test
    fun R12_1_oneShort_isNotAchieved() {
        val ledger = ThresholdLedgers.build(def.metric, def.target, reached = false)
        assertEquals(def.target - 1, Achievements.metrics(ledger).getValue(def.metric), "metric ${def.metric}")
        val progress = Achievements.evaluate(ledger).single { it.def.id == id }
        assertEquals(def.target - 1, progress.current)
        assertFalse(progress.achieved)
        assertFalse(id in Achievements.achievedIds(ledger))
        assertTrue(Achievements.newlyUnlocked(ledger, emptySet()).none { it.id == id })
    }

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun ids(): List<Array<Any>> = AchievementCatalog.all.map { arrayOf<Any>(it.id) }
    }
}
