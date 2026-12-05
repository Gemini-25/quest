package io.github.gemini25.questlog.core.rules

/** 어떤 XP가 레벨 곡선 위의 어디인지. xpIntoLevel / xpForNext 가 진행도(0 이상 1 미만). */
data class LevelProgress(
    /** 1 이상. */
    val level: Int,
    /** x − cum(level). */
    val xpIntoLevel: Int,
    /** need(level). */
    val xpForNext: Int,
    val totalXp: Int,
) {
    /** "다음 레벨까지 {x} XP". */
    val xpToNext: Int get() = xpForNext - xpIntoLevel
}

/** R3. 플레이어 레벨. */
object Leveling {
    /** need(L) = 20 + 10·(L−1) + (L−1)²/2 (정수 나눗셈). L ≥ 1. 예: 1→20, 2→30, 3→42, 10→150, 49→1652. */
    fun xpToNext(level: Int): Int {
        require(level >= 1) { "level must be >= 1: $level" }
        return Math.toIntExact(needLong(level))
    }

    /** cum(L) = need(1) + … + need(L−1). cum(1) = 0. 예: 2→20, 5→146, 10→640, 20→3140, 50→31740, 100→209740. */
    fun cumulativeXp(level: Int): Int {
        require(level >= 1) { "level must be >= 1: $level" }
        var cum = 0L
        for (l in 1 until level) cum += needLong(l)
        return Math.toIntExact(cum)
    }

    /** cum(L) ≤ totalXp 인 가장 큰 L. 정수 루프로 구한다. 상한 없음. 예: 0→1, 19→1, 20→2, 145→4, 146→5, 31739→49, 31740→50. */
    fun levelFor(totalXp: Int): Int = progress(totalXp).level

    /** 예: progress(100) = LevelProgress(level = 4, xpIntoLevel = 8, xpForNext = 54, totalXp = 100), xpToNext = 46. */
    fun progress(totalXp: Int): LevelProgress {
        require(totalXp >= 0) { "totalXp must be >= 0: $totalXp" }
        var level = 1
        var cum = 0L
        // Long: totalXp가 Int 상한 근처여도 cum + need가 넘치지 않게 한다.
        while (cum + needLong(level) <= totalXp) {
            cum += needLong(level)
            level++
        }
        return LevelProgress(
            level = level,
            xpIntoLevel = (totalXp - cum).toInt(),
            xpForNext = needLong(level).toInt(),
            totalXp = totalXp,
        )
    }

    private fun needLong(level: Int): Long {
        val k = (level - 1).toLong()
        return 20L + 10L * k + k * k / 2L
    }
}

/** R4. 숙련도 이름(표시용). */
enum class StatRank(val minLevel: Int, val label: String) {
    NOVICE(1, "입문"),
    SKILLED(5, "숙련"),
    EXPERT(10, "전문"),
    MASTER(20, "달인"),
    GRANDMASTER(30, "명인"),
}

/** R4. 능력치 레벨. */
object StatLeveling {
    /** statNeed(S) = 20·S. */
    fun xpToNext(level: Int): Int {
        require(level >= 1) { "level must be >= 1: $level" }
        return Math.toIntExact(needLong(level))
    }

    /** statCum(S) = 10·S·(S−1). 예: 2→20, 5→200, 10→900, 20→3800, 30→8700. */
    fun cumulativeXp(level: Int): Int {
        require(level >= 1) { "level must be >= 1: $level" }
        return Math.toIntExact(cumLong(level))
    }

    /** statCum(S) ≤ xp 인 가장 큰 S. 예: 0→1, 19→1, 20→2, 199→4, 200→5, 899→9, 900→10. */
    fun levelFor(xp: Int): Int = progress(xp).level

    /** 능력치 XP가 능력치 곡선 위의 어디인지(xpForNext = statNeed(level)). */
    fun progress(xp: Int): LevelProgress {
        require(xp >= 0) { "xp must be >= 0: $xp" }
        var level = 1
        while (cumLong(level + 1) <= xp) level++
        val cum = cumLong(level)
        return LevelProgress(
            level = level,
            xpIntoLevel = (xp - cum).toInt(),
            xpForNext = needLong(level).toInt(),
            totalXp = xp,
        )
    }

    /** 1~4 NOVICE · 5~9 SKILLED · 10~19 EXPERT · 20~29 MASTER · 30 이상 GRANDMASTER. */
    fun rank(level: Int): StatRank {
        require(level >= 1) { "level must be >= 1: $level" }
        return StatRank.entries.last { it.minLevel <= level }
    }

    private fun needLong(level: Int): Long = 20L * level

    private fun cumLong(level: Int): Long = 10L * level * (level - 1)
}
