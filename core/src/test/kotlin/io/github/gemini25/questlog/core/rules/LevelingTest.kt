package io.github.gemini25.questlog.core.rules

import io.github.gemini25.questlog.core.model.Difficulty
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class LevelingTest {
    @Test
    fun R3_needAndCumulative_matchTable() {
        val table = listOf(
            Triple(1, 20, 0), Triple(2, 30, 20), Triple(3, 42, 50), Triple(4, 54, 92), Triple(5, 68, 146),
            Triple(6, 82, 214), Triple(7, 98, 296), Triple(8, 114, 394), Triple(9, 132, 508), Triple(10, 150, 640),
            Triple(11, 170, 790), Triple(12, 190, 960), Triple(13, 212, 1150), Triple(14, 234, 1362),
            Triple(15, 258, 1596), Triple(16, 282, 1854), Triple(17, 308, 2136), Triple(18, 334, 2444),
            Triple(19, 362, 2778), Triple(20, 390, 3140), Triple(25, 548, 5396), Triple(30, 730, 8490),
            Triple(35, 938, 12546), Triple(40, 1170, 17690), Triple(45, 1428, 24046), Triple(49, 1652, 30088),
            Triple(50, 1710, 31740), Triple(51, 1770, 33450), Triple(60, 2350, 51640), Triple(100, 5910, 209740),
        )
        for ((level, need, cum) in table) {
            assertEquals(need, Leveling.xpToNext(level), "need($level)")
            assertEquals(cum, Leveling.cumulativeXp(level), "cum($level)")
        }
    }

    @Test
    fun R3_levelFor_boundaryExamples() {
        val examples = mapOf(
            0 to 1, 19 to 1, 20 to 2, 145 to 4, 146 to 5, 639 to 9, 640 to 10, 31739 to 49, 31740 to 50,
        )
        for ((xp, level) in examples) assertEquals(level, Leveling.levelFor(xp), "level($xp)")
    }

    @Test
    fun R3_progressAt100_isLevel4With46ToNext() {
        val progress = Leveling.progress(100)
        assertEquals(LevelProgress(level = 4, xpIntoLevel = 8, xpForNext = 54, totalXp = 100), progress)
        assertEquals(46, progress.xpToNext)
    }

    @Test
    fun R3_firstTapAfterOnboarding_reachesLevel2() {
        val easyFirst = Difficulty.EASY.baseXp + GameRules.BONUS_DAY_FIRST_XP
        val normalFirst = Difficulty.NORMAL.baseXp + GameRules.BONUS_DAY_FIRST_XP
        assertEquals(2, Leveling.levelFor(easyFirst))
        assertEquals(2, Leveling.levelFor(normalFirst))
    }

    @Test
    fun R3_intendedPace_firstWeekLevelsAndMilestoneDays() {
        val paces = mapOf(
            75 to listOf(3, 5, 6, 7, 7, 8, 9),
            105 to listOf(4, 5, 7, 8, 9, 9, 10),
            140 to listOf(4, 6, 8, 9, 10, 11, 12),
        )
        for ((perDay, levels) in paces) {
            assertEquals(levels, (1..7).map { Leveling.levelFor(perDay * it) }, "pace $perDay")
        }
        val milestones = mapOf(
            75 to listOf(2, 9, 42, 114, 424),
            105 to listOf(2, 7, 30, 81, 303),
            140 to listOf(2, 5, 23, 61, 227),
        )
        for ((perDay, days) in milestones) {
            val reached = listOf(5, 10, 20, 30, 50).map { target ->
                generateSequence(1) { it + 1 }.first { Leveling.levelFor(perDay * it) >= target }
            }
            assertEquals(days, reached, "pace $perDay")
        }
    }

    @Test
    fun R18_1_levelFor_exhaustive0To210000_staysWithinCumulativeBounds() {
        val cum = IntArray(102) { if (it == 0) 0 else Leveling.cumulativeXp(it) }
        for (xp in 0..210_000) {
            val progress = Leveling.progress(xp)
            val level = progress.level
            assertTrue(cum[level] <= xp && xp < cum[level + 1], "xp $xp → level $level")
            assertEquals(xp - cum[level], progress.xpIntoLevel)
            assertEquals(cum[level + 1] - cum[level], progress.xpForNext)
        }
    }

    @Test
    fun R3_levelHasNoUpperBound() {
        assertEquals(100, Leveling.levelFor(209_740))
        assertTrue(Leveling.levelFor(Int.MAX_VALUE) > 100)
    }

    @Test
    fun R3_invalidArguments_areRejected() {
        assertFailsWith<IllegalArgumentException> { Leveling.levelFor(-1) }
        assertFailsWith<IllegalArgumentException> { Leveling.xpToNext(0) }
        assertFailsWith<IllegalArgumentException> { Leveling.cumulativeXp(0) }
        assertFailsWith<IllegalArgumentException> { StatLeveling.levelFor(-1) }
        assertFailsWith<IllegalArgumentException> { StatLeveling.rank(0) }
    }

    @Test
    fun R4_firstNormalCompletion_raisesStatToLevel2_andBoundaryExamples() {
        assertEquals(2, StatLeveling.levelFor(Difficulty.NORMAL.baseXp))
        assertEquals(1, StatLeveling.levelFor(Difficulty.EASY.baseXp))
        val examples = mapOf(0 to 1, 19 to 1, 20 to 2, 199 to 4, 200 to 5, 899 to 9, 900 to 10)
        for ((xp, level) in examples) assertEquals(level, StatLeveling.levelFor(xp), "statLevel($xp)")
    }

    @Test
    fun R4_statCumulativeTable() {
        val table = mapOf(
            1 to 0, 2 to 20, 3 to 60, 4 to 120, 5 to 200, 6 to 300, 10 to 900, 15 to 2100, 20 to 3800, 30 to 8700,
        )
        for ((level, cum) in table) assertEquals(cum, StatLeveling.cumulativeXp(level), "statCum($level)")
        assertEquals(20, StatLeveling.xpToNext(1))
        assertEquals(100, StatLeveling.xpToNext(5))
    }

    @Test
    fun R18_1_statLevelFor_exhaustive0To10000() {
        for (xp in 0..10_000) {
            val progress = StatLeveling.progress(xp)
            val level = progress.level
            assertTrue(StatLeveling.cumulativeXp(level) <= xp && xp < StatLeveling.cumulativeXp(level + 1), "xp $xp")
            assertEquals(xp - StatLeveling.cumulativeXp(level), progress.xpIntoLevel)
            assertEquals(20 * level, progress.xpForNext)
        }
    }

    @Test
    fun R4_rankNames() {
        val expected = mapOf(
            1 to StatRank.NOVICE, 4 to StatRank.NOVICE, 5 to StatRank.SKILLED, 9 to StatRank.SKILLED,
            10 to StatRank.EXPERT, 19 to StatRank.EXPERT, 20 to StatRank.MASTER, 29 to StatRank.MASTER,
            30 to StatRank.GRANDMASTER, 99 to StatRank.GRANDMASTER,
        )
        for ((level, rank) in expected) assertEquals(rank, StatLeveling.rank(level), "rank($level)")
        assertEquals(listOf("입문", "숙련", "전문", "달인", "명인"), StatRank.entries.map { it.label })
    }
}
