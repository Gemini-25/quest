package io.github.gemini25.questlog.core.rules

import io.github.gemini25.questlog.core.content.AchievementCatalog
import io.github.gemini25.questlog.core.content.AchievementDef
import io.github.gemini25.questlog.core.content.AvatarStage
import io.github.gemini25.questlog.core.content.LevelTitles
import io.github.gemini25.questlog.core.content.LevelUpLines
import io.github.gemini25.questlog.core.model.GameData
import io.github.gemini25.questlog.core.model.XpEvent
import io.github.gemini25.questlog.core.model.XpEventKind
import java.time.LocalDate

/** 카드 위로 떠오르는 XP 줄 하나(삽입된 행 하나). */
data class XpLine(val kind: XpEventKind, val xp: Int)

/** 완료 행의 능력치가 오른 경우. */
data class StatLevelUp(val statId: Long, val fromLevel: Int, val toLevel: Int)

/** 레벨업 창의 내용. */
data class LevelUpEvent(
    /** celebratedLevel(연출을 본 최고 레벨). 창의 "Lv.{이전}". */
    val fromLevel: Int,
    /** 현재 레벨. 창의 "Lv.{현재}". */
    val toLevel: Int,
    /** stageFor(fromLevel) ≠ stageFor(toLevel) 이면 새 단계. */
    val stageChange: AvatarStage?,
    /** forLevel(fromLevel) ≠ forLevel(toLevel) 이면 새 레벨 칭호. */
    val titleChange: String?,
    /** 레벨업 창에 그대로 보여 줄 줄들. */
    val messageLines: List<String>,
)

/** R14. 완료 한 번이 만든 사건들. */
data class CompletionOutcome(
    /** 삽입된 행마다 한 줄, 삽입 순서(완료 → 퀘스트 귀속 보너스 → 첫 퀘스트 → 오늘의 목표). */
    val xpLines: List<XpLine>,
    /** xpLines의 xp 합(스낵바의 {sum}). */
    val totalGained: Int,
    val levelBefore: Int,
    val levelAfter: Int,
    /** levelAfter > levelBefore 이고 levelAfter > celebratedLevel 일 때만. levelUpEvent(celebratedLevel, levelAfter). */
    val levelUp: LevelUpEvent?,
    /** 완료 행의 statId가 있고 그 능력치의 레벨이 올랐을 때. */
    val statLevelUp: StatLevelUp?,
    /** BONUS_DAY_FIRST가 삽입됨(오늘의 첫 완료). */
    val streakExtended: Boolean,
    val streakAfter: StreakInfo,
    /** streakExtended && isRecord(streakAfter, today, recordCelebratedOn). */
    val recordBroken: Boolean,
    /** BONUS_DAY_GOAL이 삽입됨. */
    val dayGoalReached: Boolean,
    /** BONUS_WEEKLY_GOAL이 삽입됨. */
    val weeklyGoalReached: Boolean,
    /** BONUS_MAIN_CLEAR가 삽입됨. */
    val mainCleared: Boolean,
    val newAchievements: List<AchievementDef>,
    /**
     * 삽입된 BONUS_MAIN_CLEAR 행의 questId(없으면 null). 50-core-api 12.1에 없는 필드다:
     * 스펙의 필드(xpLines는 kind·xp, mainCleared는 Boolean)만으로는 PendingCelebrations.plus가
     * 어느 퀘스트의 완수 창을 띄울지 알 수 없다. null이 조용히 넘어가 완수 창을 잃지 않도록 기본값을 두지 않는다.
     */
    val mainClearQuestId: Long?,
) {
    init {
        require(mainClearQuestId == null || mainCleared) { "mainClearQuestId requires mainCleared: $mainClearQuestId" }
    }
}

/** 연속 완료 대기(30-screens 4.2) 동안 쌓인 연출 후보. 대기 중 완료가 또 생기면 plus로 합친다. */
data class PendingCelebrations(
    /** 대기 중 BONUS_MAIN_CLEAR가 삽입된 퀘스트(삽입 순, 중복 없음). */
    val mainClearQuestIds: List<Long> = emptyList(),
    /** 대기 중 outcome.levelUp != null 이 한 번이라도 있었다. */
    val levelUp: Boolean = false,
    val recordBroken: Boolean = false,
    /** 이미 AchievementUnlock으로 저장된 것(카탈로그 순서, 중복 없음). */
    val achievements: List<AchievementDef> = emptyList(),
) {
    /** 이 완료의 사건을 더한 대기열. */
    fun plus(outcome: CompletionOutcome): PendingCelebrations {
        val ids = (achievements + outcome.newAchievements).map { it.id }.toSet()
        return PendingCelebrations(
            mainClearQuestIds = (mainClearQuestIds + listOfNotNull(outcome.mainClearQuestId)).distinct(),
            levelUp = levelUp || outcome.levelUp != null,
            recordBroken = recordBroken || outcome.recordBroken,
            achievements = AchievementCatalog.all.filter { it.id in ids },
        )
    }
}

/** 띄우기 직전 재판정의 결과. 이 순서로 띄운다: 메인 완수 창(들) → 레벨업 창 → 최고 기록 배너 → 업적 배너. */
data class CelebrationQueue(
    /** BONUS_MAIN_CLEAR 행이 아직 있는 것만. 창 내용은 :app이 QuestDetails.build로 채운다. */
    val mainClearQuestIds: List<Long>,
    /** pending.levelUp && 현재 레벨 > celebratedLevel 일 때 levelUpEvent(celebratedLevel, 현재 레벨). */
    val levelUp: LevelUpEvent?,
    /** pending.recordBroken && isRecord(현재 스트릭, today, recordCelebratedOn) 일 때 현재 StreakInfo. */
    val record: StreakInfo?,
    /** pending.achievements 그대로(해금은 취소해도 유지, R12.1). */
    val achievements: List<AchievementDef>,
) {
    val isEmpty: Boolean
        get() = mainClearQuestIds.isEmpty() && levelUp == null && record == null && achievements.isEmpty()
}

/** R14. 연출 판정. 취소에는 연출이 없다(대기 중 취소의 영향은 revalidate가 거른다). */
object Celebrations {
    /**
     * R14. 완료 한 번이 만든 사건들. ledgerBefore = 완료 전 원장, inserted = 같은 트랜잭션에서 방금 삽입한 행(저장소가 매긴 실제 id 포함).
     * "직후"는 ledgerBefore + inserted로 계산한다.
     * - newAchievements = Achievements.newlyUnlocked(직후 원장, unlockedIds).
     * 예: 총 XP 140(Lv.4), celebratedLevel 4, 보통 완료(+20) → levelUp(4 → 5, stageChange 2단계, titleChange "견습").
     *     취소 후 같은 완료(celebratedLevel 5) → levelUp == null.
     */
    fun outcome(
        ledgerBefore: List<XpEvent>,
        inserted: List<XpEvent>,
        today: LocalDate,
        celebratedLevel: Int,
        recordCelebratedOn: LocalDate?,
        unlockedIds: Set<String>,
    ): CompletionOutcome {
        val rows = inserted.sortedBy { it.id }
        val after = ledgerBefore + rows
        val levelBefore = Leveling.levelFor(LedgerQueries.totalXp(ledgerBefore))
        val levelAfter = Leveling.levelFor(LedgerQueries.totalXp(after))
        val streakAfter = Streaks.compute(after, today)
        val streakExtended = rows.any { it.kind == XpEventKind.BONUS_DAY_FIRST }
        val mainClear = rows.firstOrNull { it.kind == XpEventKind.BONUS_MAIN_CLEAR }
        return CompletionOutcome(
            xpLines = rows.map { XpLine(it.kind, it.xp) },
            totalGained = rows.sumOf { it.xp },
            levelBefore = levelBefore,
            levelAfter = levelAfter,
            levelUp = if (levelAfter > levelBefore && levelAfter > celebratedLevel) {
                levelUpEvent(celebratedLevel, levelAfter)
            } else {
                null
            },
            statLevelUp = statLevelUp(ledgerBefore, after, rows),
            streakExtended = streakExtended,
            streakAfter = streakAfter,
            recordBroken = streakExtended && isRecord(streakAfter, today, recordCelebratedOn),
            dayGoalReached = rows.any { it.kind == XpEventKind.BONUS_DAY_GOAL },
            weeklyGoalReached = rows.any { it.kind == XpEventKind.BONUS_WEEKLY_GOAL },
            mainCleared = mainClear != null,
            newAchievements = Achievements.newlyUnlocked(after, unlockedIds),
            mainClearQuestId = mainClear?.questId,
        )
    }

    /**
     * R14. 레벨업 창의 내용. fromLevel = celebratedLevel, toLevel = 현재 레벨(toLevel > fromLevel).
     * messageLines: 단계가 바뀌면 ["모습이 달라졌다: 「{단계 이름}」", 그 단계의 unlockLine],
     *   아니면 [LevelUpLines.lineFor(fromLevel, toLevel)]. 레벨 칭호가 바뀌면 끝에 "새 칭호: 「{칭호}」"를 덧붙인다.
     * 예: (5, 6) → stageChange null, titleChange null, messageLines ["발걸음이 한결 가벼워졌다."](6 mod 6 = 0).
     *     (5, 8) → messageLines ["단숨에 3계단을 올랐다."]. (4, 5) → stageChange 2단계, titleChange "견습",
     *     messageLines ["모습이 달라졌다: 「견습 모험가」", "배낭을 메고 지팡이를 쥐었다.", "새 칭호: 「견습」"].
     */
    fun levelUpEvent(fromLevel: Int, toLevel: Int): LevelUpEvent {
        require(fromLevel >= 1) { "fromLevel must be >= 1: $fromLevel" }
        require(toLevel > fromLevel) { "toLevel must be > fromLevel: $fromLevel → $toLevel" }
        val toStage = Avatars.stageFor(toLevel)
        val stageChange = if (Avatars.stageFor(fromLevel) != toStage) toStage else null
        val toTitle = LevelTitles.forLevel(toLevel)
        val titleChange = if (LevelTitles.forLevel(fromLevel) != toTitle) toTitle else null
        val lines = mutableListOf<String>()
        if (stageChange != null) {
            lines += "모습이 달라졌다: 「${stageChange.name}」"
            lines += listOfNotNull(stageChange.unlockLine)
        } else {
            lines += LevelUpLines.lineFor(fromLevel, toLevel)
        }
        if (titleChange != null) lines += "새 칭호: 「$titleChange」"
        return LevelUpEvent(
            fromLevel = fromLevel,
            toLevel = toLevel,
            stageChange = stageChange,
            titleChange = titleChange,
            messageLines = lines,
        )
    }

    /** R14 최고 기록 판정: state == BURNING && current == priorBest + 1 && priorBest ≥ 3 && recordCelebratedOn != today. */
    fun isRecord(streak: StreakInfo, today: LocalDate, recordCelebratedOn: LocalDate?): Boolean =
        streak.state == StreakState.BURNING &&
            streak.current == streak.priorBest + 1 &&
            streak.priorBest >= GameRules.RECORD_MIN_PRIOR_BEST &&
            recordCelebratedOn != today

    /**
     * R14 띄우기 직전 재판정. 대기(800ms)가 끝난 순간의 원장으로 다시 판정한다(그 사이 취소가 있었을 수 있다).
     * - mainClearQuestIds: 그 퀘스트의 BONUS_MAIN_CLEAR 행이 data.ledger에 아직 있는 것만
     * - levelUp: pending.levelUp이고 levelFor(totalXp(data.ledger)) > celebratedLevel 이면
     *   levelUpEvent(celebratedLevel, 현재 레벨), 아니면 null
     * - record: pending.recordBroken이고 isRecord(Streaks.compute(data.ledger, today), today, recordCelebratedOn)이면
     *   그 StreakInfo, 아니면 null
     * - achievements: 그대로
     * 예: 총 XP 140(Lv.4), celebratedLevel 4, 보통 완료로 Lv.5(pending.levelUp) → 600ms 뒤 취소(Lv.4) → revalidate: levelUp null.
     */
    fun revalidate(
        pending: PendingCelebrations,
        data: GameData,
        today: LocalDate,
        celebratedLevel: Int,
        recordCelebratedOn: LocalDate?,
    ): CelebrationQueue {
        val ledger = data.ledger
        val clearedIds = ledger.filter { it.kind == XpEventKind.BONUS_MAIN_CLEAR }.mapNotNull { it.questId }.toSet()
        val level = Leveling.levelFor(LedgerQueries.totalXp(ledger))
        val streak = Streaks.compute(ledger, today)
        return CelebrationQueue(
            mainClearQuestIds = pending.mainClearQuestIds.filter { it in clearedIds },
            levelUp = if (pending.levelUp && level > celebratedLevel) levelUpEvent(celebratedLevel, level) else null,
            record = if (pending.recordBroken && isRecord(streak, today, recordCelebratedOn)) streak else null,
            achievements = pending.achievements,
        )
    }

    /** 완료 행의 능력치 레벨이 직전보다 올랐으면 그 변화. */
    private fun statLevelUp(before: List<XpEvent>, after: List<XpEvent>, inserted: List<XpEvent>): StatLevelUp? {
        val statId = inserted.firstOrNull { it.kind.isCompletion }?.statId ?: return null
        val fromLevel = StatLeveling.levelFor(LedgerQueries.xpByStat(before)[statId] ?: 0)
        val toLevel = StatLeveling.levelFor(LedgerQueries.xpByStat(after)[statId] ?: 0)
        return if (toLevel > fromLevel) StatLevelUp(statId, fromLevel, toLevel) else null
    }
}
