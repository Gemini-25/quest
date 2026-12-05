package io.github.gemini25.questlog.core.rules

import io.github.gemini25.questlog.core.model.GameData
import io.github.gemini25.questlog.core.model.Quest
import io.github.gemini25.questlog.core.model.QuestType
import io.github.gemini25.questlog.core.model.Stat
import io.github.gemini25.questlog.core.model.XpEvent
import java.time.LocalDate

/** R6.5. 카드 꼬리표(한 장에 하나). */
sealed interface CardTag {
    /** "완수!". */
    data object Cleared : CardTag

    /** "이번 주 달성". */
    data object WeeklyReached : CardTag

    /** "여기서 시작". */
    data object StartHere : CardTag

    /** 마감 표시. status는 None이 아니다. */
    data class Due(val status: DueStatus) : CardTag
}

/** 게시판 카드 한 장. */
data class BoardCard(
    val quest: Quest,
    val state: CardState,
    /** 연결된 활성 능력치(없거나 보관됐으면 null). */
    val stat: Stat?,
    val tag: CardTag?,
    /** WEEKLY만. */
    val weekly: WeeklyProgress?,
    /** MAIN만. */
    val main: MainProgress?,
    /** QuestRules.isDueToday(오늘 차례 카드). 묵은 카드는 항상 false. */
    val isDueToday: Boolean,
)

/** 게시판 구역. 선언 순서가 화면 순서다. */
enum class BoardSectionKind { DAILY, WEEKLY, ONCE, MAIN }

/** 구역 하나와 그 안의 카드(정렬 끝). */
data class BoardSection(val kind: BoardSectionKind, val cards: List<BoardCard>)

/** 오늘 게시판 전체(R6.5). */
data class TodayBoard(
    /** DAILY → WEEKLY → ONCE → MAIN 순. 카드가 없는 구역은 들어 있지 않다. */
    val sections: List<BoardSection>,
    /** 묵은 퀘스트(TODO 또는 DONE_TODAY). */
    val staleCards: List<BoardCard>,
    /** 일일 카드 중 DONE_TODAY 수. */
    val dailyDone: Int,
    val dailyTotal: Int,
    /** daysLeftInWeek(today). */
    val weekDaysLeft: Int,
    /** C(today). */
    val completionsToday: Int,
    /** min(C(today), 3). */
    val dayGoalCount: Int,
    /** date == today 인 모든 행의 xp 합. */
    val todayXp: Int,
    /** 오늘 차례 카드 수(isDueToday == true). 알림의 R. */
    val remaining: Int,
    /** 네 구역의 TODO 카드 수(묵은 퀘스트 제외). 알림의 A. remaining ≤ todoTotal. */
    val todoTotal: Int,
    /** 네 구역의 카드 ≥ 1 && remaining == 0 && completionsToday ≥ 1 (전부 완료 배너). */
    val allDone: Boolean,
    /** 네 구역의 카드 ≥ 1 && remaining == 0 && completionsToday == 0 (오늘 차례 없음 배너). */
    val nothingDueNoneDone: Boolean,
    /** 네 구역의 카드 == 0 && staleCards ≥ 1. */
    val onlyStale: Boolean,
    /** 네 구역과 묵은 퀘스트를 합쳐 카드가 0장. */
    val isEmpty: Boolean,
    /** "여기서 시작" 카드(조건이 안 맞으면 null). */
    val startHereQuestId: Long?,
    /** "쉬운 순서"로 첫 번째인 TODO 카드. TODO가 없으면 null. */
    val easiestTodoQuestId: Long?,
    /** 원장이 비어 있다(첫 완료 전 안내 한 줄). */
    val ledgerIsEmpty: Boolean,
    /** 원장이 비어 있고 퀘스트(보관 포함)도 하나도 없다. */
    val neverPlayed: Boolean,
)

/** R6.5. 오늘 게시판. */
object Board {
    /**
     * R6.5. 오늘 게시판 전체.
     * - 카드: 보관되지 않은 퀘스트 중 QuestRules.cardState가 null이 아닌 것. isStale인 퀘스트는 staleCards로, 나머지는 종류별 구역으로.
     * - 정렬: DAILY·WEEKLY·MAIN은 (sortOrder, id). ONCE와 staleCards는 (dueDate 오름차순·null은 맨 뒤, sortOrder, id).
     * - 쉬운 순서: 네 구역의 TODO 카드를 (difficulty.baseXp 오름차순, 구역 순서, 구역 안 순서)로 정렬(오늘 차례 여부와 무관).
     * - startHereQuestId: C(today) == 0 이고 네 구역의 TODO 카드가 2장 이상이면 쉬운 순서의 첫 카드, 아니면 null.
     * - remaining·todoTotal·allDone·nothingDueNoneDone·startHere·easiest는 staleCards를 보지 않는다.
     * - tag(처음 해당하는 것): MAIN이고 cleared → Cleared / WEEKLY이고 goalReached → WeeklyReached /
     *   startHereQuestId와 같음 → StartHere / 끝나지 않은 ONCE·MAIN이고 dueStatus != None → Due(dueStatus) / 그 밖 → null.
     */
    fun build(data: GameData, today: LocalDate): TodayBoard {
        val ledger = data.ledger
        val sectionCards = linkedMapOf<BoardSectionKind, MutableList<BoardCard>>()
        val staleCards = mutableListOf<BoardCard>()

        for (quest in data.quests) {
            if (quest.archived) continue
            val state = QuestRules.cardState(quest, data, today) ?: continue
            val card = BoardCard(
                quest = quest,
                state = state,
                stat = activeStat(quest, data.stats),
                tag = null,
                weekly = if (quest.type == QuestType.WEEKLY) QuestRules.weeklyProgress(quest, ledger, today) else null,
                main = if (quest.type == QuestType.MAIN) {
                    QuestRules.mainProgress(quest.id, data.steps, ledger, today)
                } else {
                    null
                },
                isDueToday = QuestRules.isDueToday(quest, data, today),
            )
            if (QuestRules.isStale(quest, ledger, today)) {
                staleCards += card
            } else {
                sectionCards.getOrPut(sectionOf(quest.type)) { mutableListOf() } += card
            }
        }

        val orderedSections = BoardSectionKind.entries.mapNotNull { kind ->
            val cards = sectionCards[kind] ?: return@mapNotNull null
            kind to cards.sortedWith(if (kind == BoardSectionKind.ONCE) byDueDate else bySortOrder)
        }
        val sortedStale = staleCards.sortedWith(byDueDate)

        val completionsToday = LedgerQueries.completionCount(ledger, today)
        val todoInOrder = orderedSections.flatMap { (kind, cards) ->
            cards.withIndex()
                .filter { it.value.state == CardState.TODO }
                .map { Triple(kind.ordinal, it.index, it.value) }
        }
        val easyOrder = todoInOrder.sortedWith(
            compareBy({ it.third.quest.difficulty.baseXp }, { it.first }, { it.second }),
        ).map { it.third }
        val startHereQuestId = if (completionsToday == 0 && easyOrder.size >= 2) easyOrder.first().quest.id else null

        val sections = orderedSections.map { (kind, cards) ->
            BoardSection(kind, cards.map { it.withTag(startHereQuestId, ledger, today) })
        }
        val stale = sortedStale.map { it.withTag(startHereQuestId, ledger, today) }

        val fourCards = sections.flatMap { it.cards }
        val dailyCards = sections.firstOrNull { it.kind == BoardSectionKind.DAILY }?.cards.orEmpty()
        val remaining = fourCards.count { it.isDueToday }
        return TodayBoard(
            sections = sections,
            staleCards = stale,
            dailyDone = dailyCards.count { it.state == CardState.DONE_TODAY },
            dailyTotal = dailyCards.size,
            weekDaysLeft = Weeks.daysLeftInWeek(today),
            completionsToday = completionsToday,
            dayGoalCount = minOf(completionsToday, GameRules.DAY_GOAL_COUNT),
            todayXp = LedgerQueries.xpOn(ledger, today),
            remaining = remaining,
            todoTotal = todoInOrder.size,
            allDone = fourCards.isNotEmpty() && remaining == 0 && completionsToday >= 1,
            nothingDueNoneDone = fourCards.isNotEmpty() && remaining == 0 && completionsToday == 0,
            onlyStale = fourCards.isEmpty() && stale.isNotEmpty(),
            isEmpty = fourCards.isEmpty() && stale.isEmpty(),
            startHereQuestId = startHereQuestId,
            easiestTodoQuestId = easyOrder.firstOrNull()?.quest?.id,
            ledgerIsEmpty = ledger.isEmpty(),
            neverPlayed = ledger.isEmpty() && data.quests.isEmpty(),
        )
    }

    private val bySortOrder: Comparator<BoardCard> = compareBy({ it.quest.sortOrder }, { it.quest.id })

    private val byDueDate: Comparator<BoardCard> = compareBy<BoardCard, LocalDate?>(nullsLast()) { it.quest.dueDate }
        .thenBy { it.quest.sortOrder }
        .thenBy { it.quest.id }

    private fun sectionOf(type: QuestType): BoardSectionKind = when (type) {
        QuestType.DAILY -> BoardSectionKind.DAILY
        QuestType.WEEKLY -> BoardSectionKind.WEEKLY
        QuestType.ONCE -> BoardSectionKind.ONCE
        QuestType.MAIN -> BoardSectionKind.MAIN
    }

    private fun BoardCard.withTag(
        startHereQuestId: Long?,
        ledger: List<XpEvent>,
        today: LocalDate,
    ): BoardCard {
        val due = QuestRules.dueStatus(quest.dueDate, today)
        val tag = when {
            main?.cleared == true -> CardTag.Cleared
            weekly?.goalReached == true -> CardTag.WeeklyReached
            quest.id == startHereQuestId -> CardTag.StartHere
            (quest.type == QuestType.ONCE || quest.type == QuestType.MAIN) &&
                !QuestRules.isFinished(quest, ledger) && due != DueStatus.None -> CardTag.Due(due)
            else -> null
        }
        return copy(tag = tag)
    }
}

/** 연결된 활성 능력치. 없거나 보관됐으면 null. */
internal fun activeStat(quest: Quest, stats: List<Stat>): Stat? {
    val statId = quest.statId ?: return null
    return stats.firstOrNull { it.id == statId && !it.archived }
}
