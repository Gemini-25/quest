package io.github.gemini25.questlog.core.rules

import java.time.LocalDate

/** R5. 한 주 = 월요일~일요일. */
object Weeks {
    /** d가 속한 주의 월요일. 예: weekStart(2026-12-05 토) = 2026-11-30. */
    fun weekStart(date: LocalDate): LocalDate = date.minusDays(date.dayOfWeek.value - 1L)

    /** weekStart(d) + 6일(일요일). */
    fun weekEnd(date: LocalDate): LocalDate = weekStart(date).plusDays(6)

    /** 그 주에 남은 날 수(그날 포함) = 8 − dayOfWeek.value. 월 7 … 금 3 … 일 1. */
    fun daysLeftInWeek(date: LocalDate): Int = 8 - date.dayOfWeek.value

    /** 두 날짜가 같은 주(같은 월요일)에 속하는가. */
    fun isSameWeek(a: LocalDate, b: LocalDate): Boolean = weekStart(a) == weekStart(b)
}
