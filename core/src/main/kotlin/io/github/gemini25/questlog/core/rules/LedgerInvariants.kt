package io.github.gemini25.questlog.core.rules

import io.github.gemini25.questlog.core.model.GameData
import io.github.gemini25.questlog.core.model.QuestType
import io.github.gemini25.questlog.core.model.XpEvent
import io.github.gemini25.questlog.core.model.XpEventKind

/** R1.1의 유일성 키와 R9.3의 불변식. 테스트(속성 테스트)와 디버그 검사에 쓴다. */
object LedgerInvariants {
    /** violations가 검사하는 불변식(I4·I5는 조작의 성질이라 속성 테스트가 검사한다). */
    enum class Invariant { I1_DAY_BONUS, I2_UNIQUENESS, I3_QUEST_BONUS_HAS_COMPLETION, I6_MAIN_CLEAR }

    /** 위반 하나. detail은 사람이 읽는 설명이다. */
    data class Violation(val invariant: Invariant, val detail: String)

    /**
     * 행의 유일성 키(R1.1). 같은 키의 행은 원장에 최대 1개여야 한다.
     * DAILY_DONE·WEEKLY_DONE → "kind|questId|date" / ONCE_DONE → "kind|questId" / STEP_DONE → "kind|stepId" /
     * BONUS_DAY_* → "kind|date" / BONUS_WEEKLY_GOAL → "kind|questId|weekStart(date)" /
     * BONUS_MAIN_CLEAR → "kind|questId".
     */
    fun uniquenessKey(event: XpEvent): String = when (event.kind) {
        XpEventKind.DAILY_DONE, XpEventKind.WEEKLY_DONE -> "${event.kind}|${event.questId}|${event.date}"
        XpEventKind.ONCE_DONE -> "${event.kind}|${event.questId}"
        XpEventKind.STEP_DONE -> "${event.kind}|${event.stepId}"
        XpEventKind.BONUS_DAY_FIRST, XpEventKind.BONUS_DAY_GOAL -> "${event.kind}|${event.date}"
        XpEventKind.BONUS_WEEKLY_GOAL -> "${event.kind}|${event.questId}|${Weeks.weekStart(event.date)}"
        XpEventKind.BONUS_MAIN_CLEAR -> "${event.kind}|${event.questId}"
    }

    /** I1·I2·I3(원장만으로 검사)과 I6(단계 목록 필요)의 위반 목록. 정상 흐름에서는 항상 빈 리스트. */
    fun violations(data: GameData): List<Violation> {
        val ledger = data.ledger
        val result = mutableListOf<Violation>()

        val countByDate = LedgerQueries.completionCountByDate(ledger)
        for (date in ledger.map { it.date }.distinct().sorted()) {
            val count = countByDate[date] ?: 0
            val hasFirst = ledger.any { it.kind == XpEventKind.BONUS_DAY_FIRST && it.date == date }
            val hasGoal = ledger.any { it.kind == XpEventKind.BONUS_DAY_GOAL && it.date == date }
            if (hasFirst != (count >= 1)) {
                result += Violation(Invariant.I1_DAY_BONUS, "$date: C=$count, BONUS_DAY_FIRST=$hasFirst")
            }
            if (hasGoal != (count >= GameRules.DAY_GOAL_COUNT)) {
                result += Violation(Invariant.I1_DAY_BONUS, "$date: C=$count, BONUS_DAY_GOAL=$hasGoal")
            }
        }

        ledger.groupBy { uniquenessKey(it) }
            .filterValues { it.size > 1 }
            .toSortedMap()
            .forEach { (key, rows) ->
                result += Violation(Invariant.I2_UNIQUENESS, "$key: ids ${rows.map { it.id }.sorted()}")
            }

        for (bonus in ledger.sortedBy { it.id }) {
            val completionKind = when (bonus.kind) {
                XpEventKind.BONUS_WEEKLY_GOAL -> XpEventKind.WEEKLY_DONE
                XpEventKind.BONUS_MAIN_CLEAR -> XpEventKind.STEP_DONE
                else -> continue
            }
            val hasCompletion = ledger.any {
                it.kind == completionKind && it.questId == bonus.questId && it.date == bonus.date
            }
            if (!hasCompletion) {
                result += Violation(
                    Invariant.I3_QUEST_BONUS_HAS_COMPLETION,
                    "${bonus.kind} id ${bonus.id}: no $completionKind for quest ${bonus.questId} on ${bonus.date}",
                )
            }
        }

        val mainQuestIds = (
            data.quests.filter { it.type == QuestType.MAIN }.map { it.id } +
                ledger.filter { it.kind == XpEventKind.BONUS_MAIN_CLEAR }.mapNotNull { it.questId }
            ).distinct().sorted()
        for (questId in mainQuestIds) {
            val steps = QuestRules.stepsOf(questId, data.steps)
            val done = QuestRules.doneStepIds(questId, ledger)
            val allStepsDone = steps.isNotEmpty() && steps.all { it.id in done }
            val cleared = ledger.any { it.kind == XpEventKind.BONUS_MAIN_CLEAR && it.questId == questId }
            if (cleared != allStepsDone) {
                result += Violation(
                    Invariant.I6_MAIN_CLEAR,
                    "quest $questId: BONUS_MAIN_CLEAR=$cleared, all ${steps.size} steps done=$allStepsDone",
                )
            }
        }
        return result
    }
}
