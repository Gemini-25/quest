package io.github.gemini25.questlog.core.rules

import io.github.gemini25.questlog.core.model.GameData
import io.github.gemini25.questlog.core.model.MainQuestStep
import io.github.gemini25.questlog.core.model.Quest
import io.github.gemini25.questlog.core.model.QuestType
import io.github.gemini25.questlog.core.model.Stat
import io.github.gemini25.questlog.core.model.XpEventKind
import java.time.LocalDate

/** LOCKED = 오늘이 아닌 날에 완료(취소 불가). */
enum class StepState { TODO, DONE_TODAY, LOCKED }

/** 상세의 여정 길에 놓이는 단계 하나. doneDate = STEP_DONE 행의 날짜. */
data class StepStatus(val step: MainQuestStep, val state: StepState, val doneDate: LocalDate?)

/** 퀘스트 상세(`quest_detail`)가 보여 주는 값. */
data class QuestDetail(
    val quest: Quest,
    val stat: Stat?,
    /** QuestRules.cardState(보관됐거나 게시판에 없으면 null). */
    val state: CardState?,
    /** QuestRules.isReadOnly. */
    val readOnly: Boolean,
    val finishedDate: LocalDate?,
    /** 끝난 퀘스트는 None. */
    val dueStatus: DueStatus,
    /** 이 퀘스트의 완료 행 수. */
    val totalCompletions: Int,
    /** questId가 이 퀘스트인 모든 행(보너스 포함)의 xp 합. */
    val totalXp: Int,
    /** today−6 … today 의 완료 여부 7개. */
    val last7Days: List<Boolean>,
    val weekly: WeeklyProgress?,
    /** 이 퀘스트의 BONUS_WEEKLY_GOAL 행 수. */
    val weeklyGoalWeeks: Int,
    val main: MainProgress?,
    /** MAIN만, 단계 순서대로. */
    val steps: List<StepStatus>,
    /** 이 퀘스트의 STEP_DONE 행 xp 합. */
    val stepXpTotal: Int,
    /** 기록된 BONUS_MAIN_CLEAR의 xp(없으면 null). */
    val clearBonusXp: Int?,
    /** 지금 완료하면 받는 기본 XP = difficulty.baseXp. */
    val nextCompleteXp: Int,
    /** 미완료 단계가 정확히 1개일 때 baseXp × 단계 수, 아니면 null. */
    val clearBonusPreview: Int?,
)

/** 퀘스트 상세 화면의 값 묶음. */
object QuestDetails {
    /** 퀘스트가 없으면 null. */
    fun build(data: GameData, questId: Long, today: LocalDate): QuestDetail? {
        val quest = data.quests.firstOrNull { it.id == questId } ?: return null
        val ledger = data.ledger
        val rows = ledger.filter { it.questId == questId }
        val completions = rows.filter { it.kind.isCompletion }
        val finishedDate = QuestRules.finishedDate(quest, ledger)
        val isMain = quest.type == QuestType.MAIN
        val orderedSteps = if (isMain) QuestRules.stepsOf(questId, data.steps) else emptyList()
        val stepRows = rows.filter { it.kind == XpEventKind.STEP_DONE }
        val stepStatuses = orderedSteps.map { step ->
            val doneDate = stepRows.filter { it.stepId == step.id }.minByOrNull { it.id }?.date
            val state = when (doneDate) {
                null -> StepState.TODO
                today -> StepState.DONE_TODAY
                else -> StepState.LOCKED
            }
            StepStatus(step, state, doneDate)
        }
        val pendingSteps = stepStatuses.count { it.doneDate == null }
        return QuestDetail(
            quest = quest,
            stat = activeStat(quest, data.stats),
            state = QuestRules.cardState(quest, data, today),
            readOnly = QuestRules.isReadOnly(quest, ledger, today),
            finishedDate = finishedDate,
            dueStatus = if (finishedDate != null) DueStatus.None else QuestRules.dueStatus(quest.dueDate, today),
            totalCompletions = completions.size,
            totalXp = rows.sumOf { it.xp },
            last7Days = (6L downTo 0L).map { back ->
                val day = today.minusDays(back)
                completions.any { it.date == day }
            },
            weekly = if (quest.type == QuestType.WEEKLY) QuestRules.weeklyProgress(quest, ledger, today) else null,
            weeklyGoalWeeks = rows.count { it.kind == XpEventKind.BONUS_WEEKLY_GOAL },
            main = if (isMain) QuestRules.mainProgress(questId, data.steps, ledger, today) else null,
            steps = stepStatuses,
            stepXpTotal = stepRows.sumOf { it.xp },
            clearBonusXp = rows.filter { it.kind == XpEventKind.BONUS_MAIN_CLEAR }.minByOrNull { it.id }?.xp,
            nextCompleteXp = quest.difficulty.baseXp,
            clearBonusPreview = if (isMain && pendingSteps == 1) {
                Bonuses.mainClearXp(quest.difficulty, orderedSteps.size)
            } else {
                null
            },
        )
    }
}
