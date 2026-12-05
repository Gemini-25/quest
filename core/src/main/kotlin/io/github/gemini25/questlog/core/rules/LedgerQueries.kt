package io.github.gemini25.questlog.core.rules

import io.github.gemini25.questlog.core.model.XpEvent
import java.time.LocalDate

/** R1.2. 원장에서 바로 나오는 값들. 모든 함수는 today와 무관하게 받은 리스트 전체를 본다(미래 행 포함, R5.1). */
object LedgerQueries {
    /** 총 XP = 모든 행의 xp 합. */
    fun totalXp(ledger: List<XpEvent>): Int = ledger.sumOf { it.xp }

    /** 능력치 XP = statId별 xp 합(statId가 null인 행은 제외). 보관된 능력치의 id도 그대로 나온다. */
    fun xpByStat(ledger: List<XpEvent>): Map<Long, Int> {
        val result = mutableMapOf<Long, Int>()
        for (event in ledger) {
            val statId = event.statId ?: continue
            result[statId] = (result[statId] ?: 0) + event.xp
        }
        return result
    }

    /** 완료 행만. */
    fun completions(ledger: List<XpEvent>): List<XpEvent> = ledger.filter { it.kind.isCompletion }

    /** C(d) = 날짜 d의 완료 행 수(보너스 행 제외). */
    fun completionCount(ledger: List<XpEvent>, date: LocalDate): Int =
        ledger.count { it.kind.isCompletion && it.date == date }

    /** 날짜 → C(d). C(d) ≥ 1인 날짜만 들어 있다. */
    fun completionCountByDate(ledger: List<XpEvent>): Map<LocalDate, Int> =
        ledger.filter { it.kind.isCompletion }.groupingBy { it.date }.eachCount()

    /** 활동일(C(d) ≥ 1)의 오름차순 목록. */
    fun activeDates(ledger: List<XpEvent>): List<LocalDate> =
        ledger.asSequence().filter { it.kind.isCompletion }.map { it.date }.distinct().sorted().toList()

    /** 날짜 d의 모든 행(완료 + 보너스)의 xp 합. */
    fun xpOn(ledger: List<XpEvent>, date: LocalDate): Int = ledger.filter { it.date == date }.sumOf { it.xp }

    /** questId가 같은 행이 하나라도 있는가(R10의 삭제/보관 판정). */
    fun hasQuestRows(ledger: List<XpEvent>, questId: Long): Boolean = ledger.any { it.questId == questId }

    /** statId가 같은 행이 하나라도 있는가. */
    fun hasStatRows(ledger: List<XpEvent>, statId: Long): Boolean = ledger.any { it.statId == statId }
}
