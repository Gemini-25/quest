package io.github.gemini25.questlog.core.rules

import io.github.gemini25.questlog.core.model.XpEvent
import java.time.LocalDate

/** BURNING = 오늘 활동함 / EMBER = 어제까지 이어졌고 오늘은 아직 / OUT = 꺼짐. */
enum class StreakState { BURNING, EMBER, OUT }

/** 연속 활동 구간 하나(양 끝 포함). */
data class ActiveRun(val start: LocalDate, val end: LocalDate) {
    val length: Int get() = (end.toEpochDay() - start.toEpochDay()).toInt() + 1
}

/** R7의 파생 값 묶음. */
data class StreakInfo(
    /** BURNING: today에서 끝나는 연속 일수 / EMBER: today−1에서 끝나는 연속 일수 / OUT: 0. */
    val current: Int,
    val state: StreakState,
    /** 원장 전체에서 가장 긴 구간(today와 무관, 미래 행 포함). */
    val best: Int,
    /** 활동일 총수(today와 무관). */
    val totalActiveDays: Int,
    /** 현재 구간을 뺀 나머지 구간 중 가장 긴 것(없으면 0). */
    val priorBest: Int,
    /** campfireStage(current). */
    val campfireStage: Int,
    /** today 이하의 마지막 활동일(없으면 null). */
    val lastActiveDate: LocalDate?,
)

/** R7. 스트릭 — "모닥불". 완료 행의 날짜만 본다. */
object Streaks {
    /**
     * R7. 완료 행의 날짜만 본다(종류·난이도·개수·퀘스트 목록과 무관).
     * - current/state: active(today)면 today에서 거꾸로 센 연속 일수(BURNING),
     *   아니고 active(today−1)이면 today−1에서 거꾸로 센 수(EMBER), 둘 다 아니면 0(OUT).
     *   today보다 뒤의 날짜는 current에 세지 않는다.
     * - priorBest: runs(ledger) 중 "기준일"을 포함하는 구간을 뺀 나머지의 최대 길이.
     *   기준일 = BURNING이면 today, EMBER이면 today−1, OUT이면 없음(이때 priorBest = best).
     */
    fun compute(ledger: List<XpEvent>, today: LocalDate): StreakInfo {
        val active = LedgerQueries.activeDates(ledger)
        val activeSet = active.toHashSet()
        val runs = runsOf(active)
        val yesterday = today.minusDays(1)
        val (state, anchor) = when {
            today in activeSet -> StreakState.BURNING to today
            yesterday in activeSet -> StreakState.EMBER to yesterday
            else -> StreakState.OUT to null
        }
        val current = if (anchor == null) 0 else lengthEndingAt(activeSet, anchor)
        val best = runs.maxOfOrNull { it.length } ?: 0
        val priorBest = if (anchor == null) {
            best
        } else {
            runs.filterNot { anchor in it.start..it.end }.maxOfOrNull { it.length } ?: 0
        }
        return StreakInfo(
            current = current,
            state = state,
            best = best,
            totalActiveDays = active.size,
            priorBest = priorBest,
            campfireStage = campfireStage(current),
            lastActiveDate = active.lastOrNull { it <= today },
        )
    }

    /** 0 → 0 · 1~2 → 1 · 3~6 → 2 · 7~29 → 3 · 30~99 → 4 · 100 이상 → 5. */
    fun campfireStage(current: Int): Int {
        require(current >= 0) { "current must be >= 0: $current" }
        return when {
            current == 0 -> 0
            current <= 2 -> 1
            current <= 6 -> 2
            current <= 29 -> 3
            current <= 99 -> 4
            else -> 5
        }
    }

    /** 원장 전체의 연속 활동 구간들(시작일 오름차순). */
    fun runs(ledger: List<XpEvent>): List<ActiveRun> = runsOf(LedgerQueries.activeDates(ledger))

    /** date에서 끝나는 연속 활동일 수(date가 활동일이 아니면 0). */
    fun runLengthEndingAt(ledger: List<XpEvent>, date: LocalDate): Int =
        lengthEndingAt(LedgerQueries.activeDates(ledger).toHashSet(), date)

    private fun runsOf(sortedDates: List<LocalDate>): List<ActiveRun> {
        val runs = mutableListOf<ActiveRun>()
        var start: LocalDate? = null
        var end: LocalDate? = null
        for (date in sortedDates) {
            if (end != null && date == end.plusDays(1)) {
                end = date
            } else {
                if (start != null && end != null) runs += ActiveRun(start, end)
                start = date
                end = date
            }
        }
        if (start != null && end != null) runs += ActiveRun(start, end)
        return runs
    }

    private fun lengthEndingAt(activeSet: Set<LocalDate>, date: LocalDate): Int {
        var length = 0
        var day = date
        while (day in activeSet) {
            length++
            day = day.minusDays(1)
        }
        return length
    }
}
