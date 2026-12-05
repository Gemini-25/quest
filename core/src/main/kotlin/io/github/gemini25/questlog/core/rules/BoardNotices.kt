package io.github.gemini25.questlog.core.rules

import io.github.gemini25.questlog.core.model.GameData
import io.github.gemini25.questlog.core.model.Stat
import java.time.LocalDate

/** R15. 게시판 상단 소식 카드. */
sealed interface BoardNotice {
    /** 복귀 카드. 닫으면 설정 comebackSeenFor = lastActive. */
    data class Comeback(
        val lastActive: LocalDate,
        /** lastActive에서 끝난 연속 구간의 길이({len}). */
        val lastRunLength: Int,
        val best: Int,
        val totalActiveDays: Int,
    ) : BoardNotice

    /** 주간 결산. 닫으면 설정 recapSeenFor = thisWeekStart. */
    data class WeeklyRecap(
        /** Weeks.weekStart(today). */
        val thisWeekStart: LocalDate,
        /** 지난주 활동일 수({a}). */
        val activeDays: Int,
        /** 지난주 완료 행 수({c}). */
        val completions: Int,
        /** 지난주 모든 행의 xp 합. */
        val xp: Int,
        /** 지난주 XP가 가장 많은 능력치(보관된 것 포함. 같으면 sortOrder, id가 앞선 것). 능력치 XP가 없으면 null. */
        val topStat: Stat?,
        val topStatXp: Int,
    ) : BoardNotice
}

/** R15. 게시판 소식 선택. */
object BoardNotices {
    /**
     * R15. 한 장만(복귀가 먼저).
     * - Comeback: 스트릭 상태가 OUT 이고 streak.lastActiveDate가 있고 그것이 comebackSeenFor와 다르다.
     * - WeeklyRecap: 지난주(weekStart(today) − 7일 … − 1일)에 완료 행이 1개 이상 있고 recapSeenFor ≠ weekStart(today).
     * 예: 활동일 {11/20..11/30}, today 12/5, comebackSeenFor null → Comeback(lastActive 11/30, lastRunLength 11, …).
     */
    fun pick(data: GameData, today: LocalDate, comebackSeenFor: LocalDate?, recapSeenFor: LocalDate?): BoardNotice? =
        comeback(data, today, comebackSeenFor) ?: weeklyRecap(data, today, recapSeenFor)

    private fun comeback(data: GameData, today: LocalDate, comebackSeenFor: LocalDate?): BoardNotice.Comeback? {
        val streak = Streaks.compute(data.ledger, today)
        val lastActive = streak.lastActiveDate ?: return null
        if (streak.state != StreakState.OUT || lastActive == comebackSeenFor) return null
        return BoardNotice.Comeback(
            lastActive = lastActive,
            lastRunLength = Streaks.runLengthEndingAt(data.ledger, lastActive),
            best = streak.best,
            totalActiveDays = streak.totalActiveDays,
        )
    }

    private fun weeklyRecap(data: GameData, today: LocalDate, recapSeenFor: LocalDate?): BoardNotice.WeeklyRecap? {
        val thisWeekStart = Weeks.weekStart(today)
        if (recapSeenFor == thisWeekStart) return null
        val lastWeekStart = thisWeekStart.minusWeeks(1)
        val rows = data.ledger.filter { it.date >= lastWeekStart && it.date < thisWeekStart }
        val completions = LedgerQueries.completions(rows)
        if (completions.isEmpty()) return null
        val statXp = LedgerQueries.xpByStat(rows)
        // 원장의 statId 중 능력치 목록에 없는 것(데이터 불일치)은 고를 수 없으므로 건너뛴다.
        val topStat = data.stats.filter { it.id in statXp }
            .minWithOrNull(
                compareByDescending<Stat> { statXp.getValue(it.id) }.thenBy { it.sortOrder }.thenBy { it.id },
            )
        return BoardNotice.WeeklyRecap(
            thisWeekStart = thisWeekStart,
            activeDays = LedgerQueries.activeDates(rows).size,
            completions = completions.size,
            xp = rows.sumOf { it.xp },
            topStat = topStat,
            topStatXp = topStat?.let { statXp.getValue(it.id) } ?: 0,
        )
    }
}
