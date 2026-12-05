package io.github.gemini25.questlog.core.review

import io.github.gemini25.questlog.core.content.AchievementMetric
import io.github.gemini25.questlog.core.model.Difficulty.EASY
import io.github.gemini25.questlog.core.model.Difficulty.HARD
import io.github.gemini25.questlog.core.model.Difficulty.NORMAL
import io.github.gemini25.questlog.core.model.QuestType
import io.github.gemini25.questlog.core.model.Stat
import io.github.gemini25.questlog.core.model.XpEvent
import io.github.gemini25.questlog.core.model.XpEventKind.BONUS_DAY_FIRST
import io.github.gemini25.questlog.core.model.XpEventKind.BONUS_DAY_GOAL
import io.github.gemini25.questlog.core.model.XpEventKind.BONUS_MAIN_CLEAR
import io.github.gemini25.questlog.core.model.XpEventKind.BONUS_WEEKLY_GOAL
import io.github.gemini25.questlog.core.model.XpEventKind.DAILY_DONE
import io.github.gemini25.questlog.core.model.XpEventKind.ONCE_DONE
import io.github.gemini25.questlog.core.model.XpEventKind.STEP_DONE
import io.github.gemini25.questlog.core.model.XpEventKind.WEEKLY_DONE
import io.github.gemini25.questlog.core.rules.Achievements
import io.github.gemini25.questlog.core.rules.BoardNotice
import io.github.gemini25.questlog.core.rules.BoardNotices
import io.github.gemini25.questlog.core.rules.BoardSectionKind
import io.github.gemini25.questlog.core.rules.CardState
import io.github.gemini25.questlog.core.rules.CardTag
import io.github.gemini25.questlog.core.rules.Celebrations
import io.github.gemini25.questlog.core.rules.CompletePlan
import io.github.gemini25.questlog.core.rules.CompleteRejection
import io.github.gemini25.questlog.core.rules.DailySummary
import io.github.gemini25.questlog.core.rules.DailySummaryMessage
import io.github.gemini25.questlog.core.rules.DeleteMode
import io.github.gemini25.questlog.core.rules.DueStatus
import io.github.gemini25.questlog.core.rules.EditRules
import io.github.gemini25.questlog.core.rules.HeatDay
import io.github.gemini25.questlog.core.rules.LedgerInvariants
import io.github.gemini25.questlog.core.rules.LedgerQueries
import io.github.gemini25.questlog.core.rules.LevelProgress
import io.github.gemini25.questlog.core.rules.Leveling
import io.github.gemini25.questlog.core.rules.Planner
import io.github.gemini25.questlog.core.rules.Player
import io.github.gemini25.questlog.core.rules.QuestDetails
import io.github.gemini25.questlog.core.rules.QuestInput
import io.github.gemini25.questlog.core.rules.QuestInputError
import io.github.gemini25.questlog.core.rules.QuestListing
import io.github.gemini25.questlog.core.rules.QuestRules
import io.github.gemini25.questlog.core.rules.StatLeveling
import io.github.gemini25.questlog.core.rules.StatRank
import io.github.gemini25.questlog.core.rules.Statistics
import io.github.gemini25.questlog.core.rules.StepDeleteCheck
import io.github.gemini25.questlog.core.rules.StepInput
import io.github.gemini25.questlog.core.rules.StepState
import io.github.gemini25.questlog.core.rules.StreakState
import io.github.gemini25.questlog.core.rules.Streaks
import io.github.gemini25.questlog.core.rules.SummaryKind
import io.github.gemini25.questlog.core.rules.Titles
import io.github.gemini25.questlog.core.rules.UndoPlan
import io.github.gemini25.questlog.core.rules.UndoRejection
import io.github.gemini25.questlog.core.rules.WeeklyProgress
import io.github.gemini25.questlog.core.rules.Avatars
import io.github.gemini25.questlog.core.testing.World
import io.github.gemini25.questlog.core.testing.activeDaysLedger
import io.github.gemini25.questlog.core.testing.daysBetween
import io.github.gemini25.questlog.core.testing.dec
import io.github.gemini25.questlog.core.testing.inputsOf
import io.github.gemini25.questlog.core.testing.nov
import io.github.gemini25.questlog.core.testing.row
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * 리뷰 프로브. 기대값은 전부 10-game-rules.md / 20-content.md / 50-core-api.md의 문장에서 직접 계산했다.
 * 통과한 프로브는 회귀 테스트로 남긴다.
 */
class ReviewProbesTest {
    private fun kinds(rows: List<XpEvent>) = rows.map { it.kind to it.xp }

    private fun metric(ledger: List<XpEvent>, m: AchievementMetric): Int = Achievements.metrics(ledger).getValue(m)

    private fun achieved(ledger: List<XpEvent>, id: String): Boolean = id in Achievements.achievedIds(ledger)

    private fun mainInput(steps: List<StepInput>, title: String = "M") =
        QuestInput(title = title, type = QuestType.MAIN, difficulty = NORMAL, steps = steps)

    // ---------------------------------------------------------------- 주 경계 · 만든 주의 T · N 수정

    @Test
    fun probe_R17_weekBoundary_sundayCountsForOldWeek_mondayStartsAtZero_undoKeepsLastWeek() {
        val w = World()
        val q = w.weekly("W", target = 2)
        assertEquals(listOf(WEEKLY_DONE to 20, BONUS_DAY_FIRST to 10), kinds(w.completeOk(q.id, dec(5))))
        assertEquals(
            listOf(WEEKLY_DONE to 20, BONUS_WEEKLY_GOAL to 10, BONUS_DAY_FIRST to 10),
            kinds(w.completeOk(q.id, dec(6), time = LocalTime.of(23, 59))),
        )
        assertEquals(2, QuestRules.weeklyCount(q, w.ledger, dec(6)))
        assertEquals(0, QuestRules.weeklyCount(q, w.ledger, dec(7)))
        assertEquals(CardState.TODO, QuestRules.cardState(q, w.data, dec(7)))
        assertEquals(
            listOf(WEEKLY_DONE to 20, BONUS_DAY_FIRST to 10),
            kinds(w.completeOk(q.id, dec(7), time = LocalTime.MIDNIGHT)),
        )
        val lastWeek = w.ledger.filter { it.date <= dec(6) }
        w.undoOk(q.id, dec(7))
        assertEquals(lastWeek, w.ledger.filter { it.date <= dec(6) })
        assertTrue(w.ledger.none { it.date == dec(7) })
        assertEquals(WeeklyProgress(0, 2, false), QuestRules.weeklyProgress(q, w.ledger, dec(7)))
    }

    @Test
    fun probe_R6_2_weeklyN1_sundayThenMonday_eachWeekGetsItsOwnBonus() {
        val w = World()
        val q = w.weekly("W", target = 1)
        val expected = listOf(WEEKLY_DONE to 20, BONUS_WEEKLY_GOAL to 5, BONUS_DAY_FIRST to 10)
        assertEquals(expected, kinds(w.completeOk(q.id, dec(6))))
        assertEquals(expected, kinds(w.completeOk(q.id, dec(7))))
        assertEquals(CardState.LOCKED_DONE, QuestRules.cardState(q, w.data, dec(8)))
        assertTrue(LedgerInvariants.violations(w.data).isEmpty())
    }

    @Test
    fun probe_R6_2_createdWednesdayN6_targetFive_bonus25OnSunday_thenSixNextWeek() {
        val w = World()
        val q = w.weekly("W", target = 6, created = dec(2))
        assertEquals(5, QuestRules.weeklyTarget(q, dec(2)))
        assertEquals(5, QuestRules.weeklyTarget(q, dec(6)))
        assertEquals(6, QuestRules.weeklyTarget(q, dec(7)))
        for (d in 2..5) w.completeOk(q.id, dec(d))
        assertTrue(w.ledger.none { it.kind == BONUS_WEEKLY_GOAL })
        assertEquals(
            listOf(WEEKLY_DONE to 20, BONUS_WEEKLY_GOAL to 25, BONUS_DAY_FIRST to 10),
            kinds(w.completeOk(q.id, dec(6))),
        )
        assertEquals(WeeklyProgress(0, 6, false), QuestRules.weeklyProgress(q, w.ledger, dec(7)))
    }

    @Test
    fun probe_R6_2_creationWeekTarget_mondayKeepsN_saturdayCapsToTwo_bothDaysDue() {
        val w = World()
        val mon = w.weekly("월", target = 6, created = nov(30))
        assertEquals(6, QuestRules.weeklyTarget(mon, nov(30)))
        val sat = w.weekly("토", target = 3, created = dec(5))
        assertEquals(2, QuestRules.weeklyTarget(sat, dec(5)))
        assertTrue(QuestRules.isDueToday(sat, w.data, dec(5)))
        w.completeOk(sat.id, dec(5))
        assertTrue(QuestRules.isDueToday(sat, w.data, dec(6)))
        assertEquals(BONUS_WEEKLY_GOAL to 10, kinds(w.completeOk(sat.id, dec(6)))[1])
        assertEquals(3, QuestRules.weeklyTarget(sat, dec(7)))
    }

    @Test
    fun probe_R10_raiseNAfterBonus_reopens_noSecondBonus_thenLocksAtNewTarget() {
        val w = World()
        val q = w.weekly("W", target = 3)
        w.completeOk(q.id, nov(30))
        w.completeOk(q.id, dec(1))
        assertEquals(BONUS_WEEKLY_GOAL to 15, kinds(w.completeOk(q.id, dec(2)))[1])
        assertEquals(CardState.LOCKED_DONE, QuestRules.cardState(w.quest(q.id), w.data, dec(3)))
        val before = w.ledger.toList()
        w.update(q.id) { it.copy(weeklyTarget = 5) }
        assertEquals(before, w.ledger)
        assertEquals(CardState.TODO, QuestRules.cardState(w.quest(q.id), w.data, dec(3)))
        assertEquals(listOf(WEEKLY_DONE to 20, BONUS_DAY_FIRST to 10), kinds(w.completeOk(q.id, dec(3))))
        assertEquals(listOf(WEEKLY_DONE to 20, BONUS_DAY_FIRST to 10), kinds(w.completeOk(q.id, dec(4))))
        assertEquals(CardState.LOCKED_DONE, QuestRules.cardState(w.quest(q.id), w.data, dec(5)))
        assertEquals(CompleteRejection.WEEKLY_GOAL_REACHED, w.completeRejected(q.id, dec(5)))
        assertEquals(1, w.ledger.count { it.kind == BONUS_WEEKLY_GOAL })
    }

    @Test
    fun probe_R10_lowerNBelowCount_locksWithShownCapped_noBonusNoLedgerChange() {
        val w = World()
        val q = w.weekly("W", target = 5)
        for (d in listOf(nov(30), dec(1), dec(2))) w.completeOk(q.id, d)
        val before = w.ledger.toList()
        w.update(q.id) { it.copy(weeklyTarget = 2) }
        val p = QuestRules.weeklyProgress(w.quest(q.id), w.ledger, dec(3))
        assertEquals(3, p.count)
        assertEquals(2, p.target)
        assertTrue(p.goalReached)
        assertEquals(2, p.shown)
        val card = w.card(dec(3), q.id)!!
        assertEquals(CardState.LOCKED_DONE, card.state)
        assertEquals(CardTag.WeeklyReached, card.tag)
        assertFalse(card.isDueToday)
        assertEquals(CompleteRejection.WEEKLY_GOAL_REACHED, w.completeRejected(q.id, dec(3)))
        assertEquals(before, w.ledger)
        assertTrue(w.ledger.none { it.kind == BONUS_WEEKLY_GOAL })
    }

    @Test
    fun probe_R9_3_lowerNOnCompletionDay_undoThenRedo_paysBonusAtNewTarget() {
        val w = World()
        val q = w.weekly("W", target = 5)
        w.completeOk(q.id, nov(30))
        w.completeOk(q.id, dec(1))
        assertEquals(listOf(WEEKLY_DONE to 20, BONUS_DAY_FIRST to 10), kinds(w.completeOk(q.id, dec(2))))
        w.update(q.id) { it.copy(weeklyTarget = 3) }
        assertEquals(CardState.DONE_TODAY, QuestRules.cardState(w.quest(q.id), w.data, dec(2)))
        w.undoOk(q.id, dec(2))
        assertEquals(CardState.TODO, QuestRules.cardState(w.quest(q.id), w.data, dec(2)))
        assertEquals(
            listOf(WEEKLY_DONE to 20, BONUS_WEEKLY_GOAL to 15, BONUS_DAY_FIRST to 10),
            kinds(w.completeOk(q.id, dec(2))),
        )
    }

    @Test
    fun probe_R6_5_dueToday_weeklySlackExactlyZeroIsDue_slackOneIsNot() {
        val w = World()
        val w1 = w.weekly("W1", target = 4)
        val w2 = w.weekly("W2", target = 3)
        w.completeOk(w1.id, dec(1))
        w.completeOk(w2.id, dec(1))
        // 12/4(금) daysLeft 3: W1 T−count = 3 ≥ 3, W2 = 2 ≥ 3 아님
        assertTrue(w.card(dec(4), w1.id)!!.isDueToday)
        assertFalse(w.card(dec(4), w2.id)!!.isDueToday)
        val board = w.board(dec(4))
        assertEquals(1, board.remaining)
        assertEquals(2, board.todoTotal)
        assertEquals(3, board.weekDaysLeft)
    }

    // ---------------------------------------------------------------- 보관·삭제된 퀘스트와 능력치

    @Test
    fun probe_R10_archivedStat_xpStaysForTotalsAndAchievements_hiddenFromStandingsAndGuardian() {
        val w = World()
        val body = w.addStat("체력")
        val mind = w.addStat("마음")
        val q = w.daily("운동", statId = body.id)
        for (date in daysBetween(nov(26), dec(5))) w.completeOk(q.id, date)
        assertEquals(300, LedgerQueries.totalXp(w.ledger))
        w.stats[0] = body.copy(archived = true)
        assertEquals(mapOf(body.id to 200), LedgerQueries.xpByStat(w.ledger))
        assertEquals(5, metric(w.ledger, AchievementMetric.TOP_STAT_LEVEL))
        assertEquals(1, metric(w.ledger, AchievementMetric.STATS_AT_LEVEL_5))
        assertTrue(achieved(w.ledger, "stat_5"))
        assertEquals(listOf(mind.id), Statistics.statStandings(w.stats, w.ledger, dec(5)).map { it.stat.id })
        assertNull(Statistics.guardianStat(w.stats, w.ledger))
        assertNull(w.card(dec(6), q.id)!!.stat)
        val rows = w.completeOk(q.id, dec(6))
        assertNull(rows.first().statId)
        assertEquals(330, LedgerQueries.totalXp(w.ledger))
        assertEquals(mapOf(body.id to 200), LedgerQueries.xpByStat(w.ledger))
    }

    @Test
    fun probe_R10_weeklyLinkedToArchivedStat_completionAndBonusRecordNullStat() {
        val w = World()
        val body = w.addStat("체력")
        w.addStat("지혜")
        val q = w.weekly("W", target = 1, statId = body.id)
        w.stats[0] = body.copy(archived = true)
        val rows = w.completeOk(q.id, dec(5))
        assertEquals(listOf(WEEKLY_DONE, BONUS_WEEKLY_GOAL, BONUS_DAY_FIRST), rows.map { it.kind })
        assertTrue(rows.all { it.statId == null })
    }

    @Test
    fun probe_R17_archivingQuestWithHistory_changesNoStreakStatsOrAchievements_onlyBoardAndLimits() {
        val w = World()
        val q = w.daily("Q")
        for (date in daysBetween(dec(1), dec(5))) w.completeOk(q.id, date)
        val heat = Statistics.heatmap(w.ledger, dec(5))
        val report = Statistics.weeklyReport(w.ledger, dec(5))
        val streak = Streaks.compute(w.ledger, dec(5))
        val achievedBefore = Achievements.achievedIds(w.ledger)
        assertEquals(DeleteMode.ARCHIVE, EditRules.questDeleteMode(q.id, w.ledger))
        w.archive(q.id)
        assertEquals(heat, Statistics.heatmap(w.ledger, dec(5)))
        assertEquals(report, Statistics.weeklyReport(w.ledger, dec(5)))
        assertEquals(streak, Streaks.compute(w.ledger, dec(5)))
        assertEquals(achievedBefore, Achievements.achievedIds(w.ledger))
        assertNull(w.card(dec(5), q.id))
        assertEquals(0, EditRules.activeCount(w.data, QuestType.DAILY))
        val board = w.board(dec(5))
        assertTrue(board.isEmpty)
        assertFalse(board.neverPlayed)
        assertEquals(1, board.completionsToday) // 오늘 완료 1개는 원장에 그대로
        assertEquals(UndoRejection.QUEST_ARCHIVED, w.undoRejected(q.id, dec(5)))
        assertEquals(CompleteRejection.QUEST_ARCHIVED, w.completeRejected(q.id, dec(6)))
    }

    @Test
    fun probe_R10_restore_unfinishedNeedsFreeSlot_finishedRestoresAtLimit() {
        val w = World()
        repeat(12) { w.daily("D$it") }
        val archivedDaily = w.daily("보관")
        w.archive(archivedDaily.id)
        assertFalse(EditRules.canRestoreQuest(w.quest(archivedDaily.id), w.data))
        w.archive(w.quests.first().id)
        assertTrue(EditRules.canRestoreQuest(w.quest(archivedDaily.id), w.data))

        repeat(30) { w.once("O$it") }
        val doneOnce = w.once("끝난")
        w.completeOk(doneOnce.id, dec(1))
        w.archive(doneOnce.id)
        assertEquals(30, EditRules.activeCount(w.data, QuestType.ONCE))
        assertTrue(EditRules.canRestoreQuest(w.quest(doneOnce.id), w.data))
        val openOnce = w.once("열린")
        w.archive(openOnce.id)
        assertFalse(EditRules.canRestoreQuest(w.quest(openOnce.id), w.data))
    }

    @Test
    fun probe_R15_recap_topStatMayBeArchived_tieBreaksBySortOrder() {
        val w = World()
        val body = w.addStat("체력")
        val wisdom = w.addStat("지혜")
        val a = w.daily("A", HARD, statId = body.id)
        val b = w.daily("B", HARD, statId = wisdom.id)
        w.completeOk(a.id, nov(30))
        w.completeOk(b.id, nov(30))
        w.stats[0] = body.copy(archived = true)
        // 마지막 활동 11/30 → 12/7은 OUT. 복귀 카드는 이미 닫았다(comebackSeenFor = 11/30).
        val recap = assertIs<BoardNotice.WeeklyRecap>(BoardNotices.pick(w.data, dec(7), nov(30), null))
        assertEquals(body.id, recap.topStat?.id)
        assertEquals(30, recap.topStatXp)
        assertEquals(1, recap.activeDays)
        assertEquals(2, recap.completions)
        assertEquals(70, recap.xp)
    }

    // ---------------------------------------------------------------- 메인 단계 편집과 이미 받은 XP

    @Test
    fun probe_R10_reorderAndRenameAfterStepDone_keepsCompletion_nextStepFollowsNewOrder() {
        val w = World()
        val m = w.main("M", listOf("A", "B", "C"))
        val a = w.stepId(m.id, "A")
        val b = w.stepId(m.id, "B")
        val c = w.stepId(m.id, "C")
        w.completeOk(m.id, dec(1))
        val ledger = w.ledger.toList()
        val input = listOf(StepInput(c, "C"), StepInput(a, " A2 "), StepInput(b, "B"))
        assertTrue(EditRules.validateQuestEdit(mainInput(input), w.quest(m.id), w.data, dec(2)).isEmpty())
        w.editSteps(m.id, input)
        assertEquals(ledger, w.ledger)
        assertEquals(listOf("C", "A2", "B"), w.stepsOf(m.id).map { it.title })
        assertEquals(listOf(c, a, b), w.stepsOf(m.id).map { it.id })
        assertEquals(setOf(a), QuestRules.doneStepIds(m.id, w.ledger))
        assertEquals(c, QuestRules.nextStep(m.id, w.steps, w.ledger)?.id)
        val p = QuestRules.mainProgress(m.id, w.steps, w.ledger, dec(2))
        assertEquals(1, p.doneSteps)
        assertEquals(3, p.totalSteps)
        assertEquals(c, w.completeOk(m.id, dec(2)).first().stepId)
    }

    @Test
    fun probe_R10_removePendingStep_clearBonusUsesStepCountAtClearTime() {
        val w = World()
        val m = w.main("M", listOf("A", "B", "C"))
        w.completeOk(m.id, dec(1))
        val input = w.inputsOf(m.id, "A", "C")
        assertTrue(EditRules.validateQuestEdit(mainInput(input), w.quest(m.id), w.data, dec(2)).isEmpty())
        w.editSteps(m.id, input)
        assertEquals(
            listOf(STEP_DONE to 20, BONUS_MAIN_CLEAR to 40, BONUS_DAY_FIRST to 10),
            kinds(w.completeOk(m.id, dec(2))),
        )
        assertTrue(LedgerInvariants.violations(w.data).isEmpty())
    }

    @Test
    fun probe_R10_addStepMidway_clearBonusCountsAddedStep() {
        val w = World()
        val m = w.main("M", listOf("A", "B"), difficulty = EASY)
        w.completeOk(m.id, dec(1))
        assertTrue(EditRules.canAddStep(w.quest(m.id), w.inputsOf(m.id, "A", "B"), w.data))
        w.editSteps(m.id, w.inputsOf(m.id, "A", "B") + StepInput(null, "C"))
        assertEquals(listOf(STEP_DONE to 10, BONUS_DAY_FIRST to 10), kinds(w.completeOk(m.id, dec(2))))
        assertEquals(
            listOf(STEP_DONE to 10, BONUS_MAIN_CLEAR to 30, BONUS_DAY_FIRST to 10),
            kinds(w.completeOk(m.id, dec(3))),
        )
    }

    @Test
    fun probe_R10_clearedMain_addRemoveLocked_renameReorderAllowed_readOnlyNextDay() {
        val w = World()
        val m = w.main("M", listOf("A", "B"))
        w.completeOk(m.id, dec(4))
        w.completeOk(m.id, dec(5))
        val quest = w.quest(m.id)
        val a = w.stepId(m.id, "A")
        val b = w.stepId(m.id, "B")
        fun errors(steps: List<StepInput>) = EditRules.validateQuestEdit(mainInput(steps), quest, w.data, dec(5))
        assertTrue(QuestInputError.STEPS_LOCKED in errors(listOf(StepInput(a, "A"), StepInput(b, "B"), StepInput(null, "D"))))
        assertTrue(errors(listOf(StepInput(b, "B2"), StepInput(a, "A"))).isEmpty())
        assertFalse(EditRules.canAddStep(quest, listOf(StepInput(a, "A"), StepInput(b, "B")), w.data))
        assertEquals(StepDeleteCheck.QUEST_CLEARED, EditRules.checkStepDelete(w.stepsOf(m.id)[0], w.data))
        assertFalse(QuestRules.isReadOnly(quest, w.ledger, dec(5)))
        assertTrue(QuestRules.isReadOnly(quest, w.ledger, dec(6)))
    }

    @Test
    fun probe_R10_undoingClearOnSameDay_reopensStepEditingAndActiveSlot() {
        val w = World()
        val m = w.main("M", listOf("A", "B"))
        w.completeOk(m.id, dec(4))
        w.completeOk(m.id, dec(5))
        assertEquals(0, EditRules.activeCount(w.data, QuestType.MAIN))
        assertEquals(listOf(STEP_DONE, BONUS_MAIN_CLEAR, BONUS_DAY_FIRST), w.undoOk(m.id, dec(5)).map { it.kind })
        assertEquals(1, EditRules.activeCount(w.data, QuestType.MAIN))
        assertTrue(EditRules.canAddStep(w.quest(m.id), w.inputsOf(m.id, "A", "B"), w.data))
        val input = w.inputsOf(m.id, "A", "B") + StepInput(null, "C")
        assertTrue(EditRules.validateQuestEdit(mainInput(input), w.quest(m.id), w.data, dec(5)).isEmpty())
        assertEquals(CardState.TODO, QuestRules.cardState(w.quest(m.id), w.data, dec(5)))
    }

    @Test
    fun probe_R8_difficultyRaisedMidMain_pastStepKeepsXp_bonusUsesNewBaseXp() {
        val w = World()
        val m = w.main("M", listOf("A", "B"), difficulty = EASY)
        w.completeOk(m.id, dec(4))
        w.update(m.id) { it.copy(difficulty = HARD) }
        assertEquals(
            listOf(STEP_DONE to 30, BONUS_MAIN_CLEAR to 60, BONUS_DAY_FIRST to 10),
            kinds(w.completeOk(m.id, dec(5))),
        )
        assertEquals(listOf(10, 30), w.ledger.filter { it.kind == STEP_DONE }.sortedBy { it.id }.map { it.xp })
    }

    @Test
    fun probe_R10_checkStepDelete_lastPendingOfTwo_isTooFewSteps() {
        val w = World()
        val m = w.main("M", listOf("A", "B"))
        w.completeOk(m.id, dec(4))
        val steps = w.stepsOf(m.id)
        assertEquals(StepDeleteCheck.STEP_DONE, EditRules.checkStepDelete(steps[0], w.data))
        assertEquals(StepDeleteCheck.TOO_FEW_STEPS, EditRules.checkStepDelete(steps[1], w.data))
    }

    // ---------------------------------------------------------------- 같은 날 완료 → 취소 → 재완료, 보너스 회수

    @Test
    fun probe_R9_3_undoFirstOfThree_keepsFirstBonus_dropsGoal_redoRestoresGoal() {
        val w = World()
        val a = w.daily("A", EASY)
        val b = w.daily("B", NORMAL)
        val c = w.daily("C", NORMAL)
        listOf(a, b, c).forEach { w.completeOk(it.id, dec(5)) }
        assertEquals(75, LedgerQueries.xpOn(w.ledger, dec(5)))
        assertEquals(listOf(DAILY_DONE to 10, BONUS_DAY_GOAL to 15), kinds(w.undoOk(a.id, dec(5))))
        assertEquals(50, LedgerQueries.xpOn(w.ledger, dec(5)))
        assertEquals(listOf(DAILY_DONE to 10, BONUS_DAY_GOAL to 15), kinds(w.completeOk(a.id, dec(5))))
        assertEquals(75, LedgerQueries.xpOn(w.ledger, dec(5)))
        assertTrue(LedgerInvariants.violations(w.data).isEmpty())
    }

    @Test
    fun probe_R9_3_completeUndoRepeated_endsInSameShape_idsNeverReused() {
        val w = World()
        val q = w.daily("Q", EASY)
        val seen = mutableSetOf<Long>()
        repeat(5) {
            w.completeOk(q.id, dec(5)).forEach { assertTrue(seen.add(it.id)) }
            w.undoOk(q.id, dec(5))
            assertTrue(w.ledger.isEmpty())
        }
        assertEquals(listOf(DAILY_DONE to 10, BONUS_DAY_FIRST to 10), kinds(w.completeOk(q.id, dec(5))))
        assertEquals(20, LedgerQueries.totalXp(w.ledger))
    }

    @Test
    fun probe_R9_3_onceCompleteUndoRedo_sameDay_slotAndListsFollow() {
        val w = World()
        val o = w.once("O")
        assertEquals(1, EditRules.activeCount(w.data, QuestType.ONCE))
        w.completeOk(o.id, dec(5))
        assertEquals(0, EditRules.activeCount(w.data, QuestType.ONCE))
        assertEquals(listOf(o.id), QuestListing.build(w.data, dec(5)).finished.map { it.quest.id })
        assertFalse(QuestRules.isReadOnly(w.quest(o.id), w.ledger, dec(5)))
        w.undoOk(o.id, dec(5))
        assertEquals(1, EditRules.activeCount(w.data, QuestType.ONCE))
        assertEquals(CardState.TODO, w.card(dec(5), o.id)?.state)
        assertEquals(listOf(ONCE_DONE to 20, BONUS_DAY_FIRST to 10), kinds(w.completeOk(o.id, dec(5))))
        assertEquals(CardState.DONE_TODAY, w.card(dec(5), o.id)?.state)
        assertNull(w.card(dec(6), o.id))
        assertTrue(QuestRules.isReadOnly(w.quest(o.id), w.ledger, dec(6)))
    }

    @Test
    fun probe_R9_3_weeklyGoalDay_undoRedo_bonusRecreatedExactlyOnce() {
        val w = World()
        val q = w.weekly("W", target = 2)
        w.completeOk(q.id, dec(1))
        assertEquals(BONUS_WEEKLY_GOAL to 10, kinds(w.completeOk(q.id, dec(2)))[1])
        assertEquals(
            listOf(WEEKLY_DONE to 20, BONUS_WEEKLY_GOAL to 10, BONUS_DAY_FIRST to 10),
            kinds(w.undoOk(q.id, dec(2))),
        )
        assertEquals(CardState.TODO, QuestRules.cardState(q, w.data, dec(2)))
        w.completeOk(q.id, dec(2))
        assertEquals(1, w.ledger.count { it.kind == BONUS_WEEKLY_GOAL })
    }

    @Test
    fun probe_R9_2_mainClearedBySecondStepToday_undoingEarlierTodayStepAlsoRevokesClear() {
        val w = World()
        val m = w.main("M", listOf("A", "B", "C"))
        val b = w.stepId(m.id, "B")
        val c = w.stepId(m.id, "C")
        w.completeOk(m.id, dec(1))
        w.completeOk(m.id, dec(5), stepId = b)
        assertEquals(listOf(STEP_DONE to 20, BONUS_MAIN_CLEAR to 60), kinds(w.completeOk(m.id, dec(5), stepId = c)))
        assertEquals(listOf(STEP_DONE to 20, BONUS_MAIN_CLEAR to 60), kinds(w.undoOk(m.id, dec(5), stepId = b)))
        val p = QuestRules.mainProgress(m.id, w.steps, w.ledger, dec(5))
        assertEquals(2, p.doneSteps)
        assertFalse(p.cleared)
        assertEquals(b, p.nextStep?.id)
        assertEquals(c, p.todayStep?.id)
        assertEquals(CardState.DONE_TODAY, w.card(dec(5), m.id)?.state)
        assertTrue(w.ledger.any { it.kind == BONUS_DAY_FIRST && it.date == dec(5) })
        assertTrue(LedgerInvariants.violations(w.data).isEmpty())
    }

    @Test
    fun probe_R6_4_boardTapOnDoneCard_undoesHighestIdStep_evenIfEarlierInOrder() {
        val w = World()
        val m = w.main("M", listOf("A", "B", "C"))
        val a = w.stepId(m.id, "A")
        val c = w.stepId(m.id, "C")
        w.completeOk(m.id, dec(5), stepId = c)
        w.completeOk(m.id, dec(5), stepId = a)
        assertEquals(a, QuestRules.mainProgress(m.id, w.steps, w.ledger, dec(5)).todayStep?.id)
        val undone = assertIs<UndoPlan.Accepted>(Planner.planUndo(w.data, m.id, null, dec(5))).undone
        assertEquals(a, undone.stepId)
    }

    @Test
    fun probe_R9_2_weeklyBonusFromEarlierDay_survivesUndoOfLaterCompletionSameWeek() {
        val w = World()
        val q = w.weekly("W", target = 2)
        w.completeOk(q.id, nov(30))
        w.completeOk(q.id, dec(1))
        w.update(q.id) { it.copy(weeklyTarget = 3) }
        assertEquals(listOf(WEEKLY_DONE to 20, BONUS_DAY_FIRST to 10), kinds(w.completeOk(q.id, dec(2))))
        assertEquals(listOf(WEEKLY_DONE to 20, BONUS_DAY_FIRST to 10), kinds(w.undoOk(q.id, dec(2))))
        assertEquals(listOf(dec(1)), w.ledger.filter { it.kind == BONUS_WEEKLY_GOAL }.map { it.date })
    }

    @Test
    fun probe_R9_2_dayBonuses_goalRevokedOnlyBelowThree_firstOnlyAtZero() {
        val w = World()
        val qs = (1..4).map { w.daily("Q$it", EASY) }
        qs.forEach { w.completeOk(it.id, dec(5)) }
        assertEquals(listOf(DAILY_DONE to 10), kinds(w.undoOk(qs[3].id, dec(5))))
        assertEquals(listOf(DAILY_DONE to 10, BONUS_DAY_GOAL to 15), kinds(w.undoOk(qs[2].id, dec(5))))
        assertEquals(listOf(DAILY_DONE to 10), kinds(w.undoOk(qs[1].id, dec(5))))
        assertEquals(listOf(DAILY_DONE to 10, BONUS_DAY_FIRST to 10), kinds(w.undoOk(qs[0].id, dec(5))))
        assertTrue(w.ledger.isEmpty())
    }

    // ---------------------------------------------------------------- 시계 역행 (R5.1)

    @Test
    fun probe_R5_1_clockBack_futureRowsCountForXpOnly_todayStateUsesTodayRows() {
        val w = World()
        val q = w.daily("Q")
        w.completeOk(q.id, dec(5))
        val board = w.board(dec(3))
        assertEquals(CardState.TODO, w.card(dec(3), q.id)?.state)
        assertEquals(0, board.completionsToday)
        assertEquals(0, board.todayXp)
        assertEquals(30, Player.status(w.ledger, dec(3), Titles.AUTO, emptySet()).totalXp)
        val s = Streaks.compute(w.ledger, dec(3))
        assertEquals(0, s.current)
        assertEquals(StreakState.OUT, s.state)
        assertEquals(1, s.best)
        assertEquals(1, s.totalActiveDays)
        assertNull(s.lastActiveDate)
        assertEquals(listOf(DAILY_DONE to 20, BONUS_DAY_FIRST to 10), kinds(w.completeOk(q.id, dec(3))))
        assertEquals(CompleteRejection.ALREADY_DONE_TODAY, w.completeRejected(q.id, dec(5)))
        assertEquals(CardState.DONE_TODAY, w.card(dec(5), q.id)?.state)
    }

    @Test
    fun probe_R5_1_clockBack_onceFinishedInFuture_offBoard_cannotCompleteOrUndo() {
        val w = World()
        val o = w.once("O")
        w.completeOk(o.id, dec(5))
        val quest = w.quest(o.id)
        assertNull(QuestRules.cardState(quest, w.data, dec(3)))
        assertTrue(QuestRules.isFinished(quest, w.ledger))
        assertEquals(CompleteRejection.ALREADY_FINISHED, w.completeRejected(o.id, dec(3)))
        assertEquals(UndoRejection.NOT_DONE_TODAY, w.undoRejected(o.id, dec(3)))
        assertEquals(0, EditRules.activeCount(w.data, QuestType.ONCE))
    }

    @Test
    fun probe_R5_1_clockBack_sameWeekFutureWeeklyRowsCount_lockingTheCard() {
        val w = World()
        val q = w.weekly("W", target = 2)
        w.completeOk(q.id, dec(3))
        w.completeOk(q.id, dec(4))
        assertEquals(2, QuestRules.weeklyCount(q, w.ledger, dec(1)))
        assertEquals(CardState.LOCKED_DONE, QuestRules.cardState(q, w.data, dec(1)))
        assertEquals(CompleteRejection.WEEKLY_GOAL_REACHED, w.completeRejected(q.id, dec(1)))
    }

    @Test
    fun probe_R5_1_clockBack_statisticsDrawUpToTodayOnly_summaryCountsWholeLedger() {
        val w = World()
        val q = w.daily("Q")
        w.completeOk(q.id, dec(2))
        w.completeOk(q.id, dec(5))
        val week = Statistics.heatmap(w.ledger, dec(3)).last()
        assertEquals(HeatDay(dec(2), 1, 1, false), week.days[2])
        assertEquals(HeatDay(dec(3), 0, 0, true), week.days[3])
        assertTrue(week.days.drop(4).all { it == null })
        val report = Statistics.weeklyReport(w.ledger, dec(3)).last()
        assertEquals(30, report.totalXp)
        assertEquals(1, report.activeDays)
        assertEquals(listOf(dec(2), dec(2)), Statistics.recentEvents(w.ledger, dec(3), 10).map { it.date })
        val summary = Statistics.summary(w.ledger, dec(3))
        assertEquals(2, summary.totalCompletions)
        assertEquals(1, summary.currentStreak)
        assertEquals(1, summary.bestStreak)
        assertEquals(2, summary.totalActiveDays)
    }

    @Test
    fun probe_R5_1_clockBackMainExample_undoC_removesFutureClearAndThatDaysFirstBonusOnly() {
        val w = World()
        val m = w.main("M", listOf("A", "B", "C"))
        val a = w.stepId(m.id, "A")
        val b = w.stepId(m.id, "B")
        val c = w.stepId(m.id, "C")
        w.completeOk(m.id, dec(3), stepId = a)
        w.completeOk(m.id, dec(4), stepId = c)
        assertEquals(
            listOf(STEP_DONE to 20, BONUS_MAIN_CLEAR to 60, BONUS_DAY_FIRST to 10),
            kinds(w.completeOk(m.id, dec(5), stepId = b)),
        )
        val keep = w.ledger.filter { it.date != dec(4) && it.kind != BONUS_MAIN_CLEAR }
        assertEquals(
            listOf(STEP_DONE to 20, BONUS_MAIN_CLEAR to 60, BONUS_DAY_FIRST to 10),
            kinds(w.undoOk(m.id, dec(4), stepId = c)),
        )
        assertEquals(keep.sortedBy { it.id }, w.ledger.sortedBy { it.id })
        val p = QuestRules.mainProgress(m.id, w.steps, w.ledger, dec(4))
        assertEquals(2, p.doneSteps)
        assertFalse(p.cleared)
        assertTrue(LedgerInvariants.violations(w.data).isEmpty())
    }

    @Test
    fun probe_R5_1_clockBack_undoTodayWeekly_keepsFutureWeeklyBonus_redoPaysNoSecondBonus() {
        val w = World()
        val q = w.weekly("W", target = 2)
        w.completeOk(q.id, dec(3))
        assertEquals(BONUS_WEEKLY_GOAL to 10, kinds(w.completeOk(q.id, dec(4)))[1])
        // 시계를 12/3으로: R9.2 절차 2는 date = today인 주간 보너스만 지운다
        assertEquals(listOf(WEEKLY_DONE to 20, BONUS_DAY_FIRST to 10), kinds(w.undoOk(q.id, dec(3))))
        assertEquals(listOf(dec(4)), w.ledger.filter { it.kind == BONUS_WEEKLY_GOAL }.map { it.date })
        assertEquals(1, QuestRules.weeklyCount(q, w.ledger, dec(3)))
        // R8: 이번 주에 Q의 BONUS_WEEKLY_GOAL이 이미 있으므로 두 번째 보너스 없음
        assertEquals(listOf(WEEKLY_DONE to 20, BONUS_DAY_FIRST to 10), kinds(w.completeOk(q.id, dec(3))))
        assertEquals(1, w.ledger.count { it.kind == BONUS_WEEKLY_GOAL })
    }

    @Test
    fun probe_R5_1_clockBack_futureStepCountsAsDone_clearDatedToday_undoRemovesIt() {
        val w = World()
        val m = w.main("M", listOf("A", "B", "C"))
        val b = w.stepId(m.id, "B")
        val c = w.stepId(m.id, "C")
        w.completeOk(m.id, dec(5))
        assertEquals(listOf(STEP_DONE to 20, BONUS_DAY_FIRST to 10), kinds(w.completeOk(m.id, dec(3), stepId = b)))
        val clear = w.completeOk(m.id, dec(3), stepId = c)
        assertEquals(listOf(STEP_DONE to 20, BONUS_MAIN_CLEAR to 60), kinds(clear))
        assertEquals(dec(3), clear[1].date)
        assertTrue(LedgerInvariants.violations(w.data).isEmpty())
        assertEquals(listOf(STEP_DONE to 20, BONUS_MAIN_CLEAR to 60), kinds(w.undoOk(m.id, dec(3), stepId = c)))
        assertFalse(QuestRules.mainProgress(m.id, w.steps, w.ledger, dec(3)).cleared)
    }

    // ---------------------------------------------------------------- 레벨 경계 (정확히 cum(L))

    @Test
    fun probe_R3_everyTableRow_needAndCum_exactCumEntersLevel() {
        val table = listOf(
            Triple(1, 20, 0), Triple(2, 30, 20), Triple(3, 42, 50), Triple(4, 54, 92), Triple(5, 68, 146),
            Triple(6, 82, 214), Triple(7, 98, 296), Triple(8, 114, 394), Triple(9, 132, 508), Triple(10, 150, 640),
            Triple(11, 170, 790), Triple(12, 190, 960), Triple(13, 212, 1150), Triple(14, 234, 1362),
            Triple(15, 258, 1596), Triple(16, 282, 1854), Triple(17, 308, 2136), Triple(18, 334, 2444),
            Triple(19, 362, 2778), Triple(20, 390, 3140), Triple(25, 548, 5396), Triple(30, 730, 8490),
            Triple(35, 938, 12546), Triple(40, 1170, 17690), Triple(45, 1428, 24046), Triple(49, 1652, 30088),
            Triple(50, 1710, 31740), Triple(51, 1770, 33450), Triple(60, 2350, 51640), Triple(100, 5910, 209740),
        )
        for ((l, need, cum) in table) {
            assertEquals(need, Leveling.xpToNext(l), "need($l)")
            assertEquals(cum, Leveling.cumulativeXp(l), "cum($l)")
            assertEquals(l, Leveling.levelFor(cum), "level(cum($l))")
            if (l > 1) assertEquals(l - 1, Leveling.levelFor(cum - 1), "level(cum($l) - 1)")
            assertEquals(l, Leveling.levelFor(cum + need - 1), "level(cum($l+1) - 1)")
            val p = Leveling.progress(cum)
            assertEquals(LevelProgress(l, 0, need, cum), p)
            assertEquals(need, p.xpToNext)
        }
    }

    @Test
    fun probe_R4_statTable_exactBoundaries_andRankEdges() {
        val table = listOf(2 to 20, 3 to 60, 4 to 120, 5 to 200, 6 to 300, 10 to 900, 15 to 2100, 20 to 3800, 30 to 8700)
        for ((s, cum) in table) {
            assertEquals(cum, StatLeveling.cumulativeXp(s))
            assertEquals(s, StatLeveling.levelFor(cum))
            assertEquals(s - 1, StatLeveling.levelFor(cum - 1))
            assertEquals(20 * s, StatLeveling.xpToNext(s))
            assertEquals(LevelProgress(s, 0, 20 * s, cum), StatLeveling.progress(cum))
        }
        val ranks = mapOf(
            1 to StatRank.NOVICE, 4 to StatRank.NOVICE, 5 to StatRank.SKILLED, 9 to StatRank.SKILLED,
            10 to StatRank.EXPERT, 19 to StatRank.EXPERT, 20 to StatRank.MASTER, 29 to StatRank.MASTER,
            30 to StatRank.GRANDMASTER, 99 to StatRank.GRANDMASTER,
        )
        ranks.forEach { (level, rank) -> assertEquals(rank, StatLeveling.rank(level), "rank($level)") }
        assertEquals(listOf("입문", "숙련", "전문", "달인", "명인"), StatRank.entries.map { it.label })
    }

    @Test
    fun probe_R14_reachingExactlyCum10_isLevelUpWithStageAndTitle_oneShortIsNot() {
        val before = listOf(
            row(1, nov(1), DAILY_DONE, xp = 590, questId = 1),
            row(2, dec(5), DAILY_DONE, xp = 20, questId = 2),
            row(3, dec(5), BONUS_DAY_FIRST, xp = 10),
        )
        val short = Celebrations.outcome(
            before, listOf(row(4, dec(5), DAILY_DONE, xp = 19, questId = 3)), dec(5), 9, null, emptySet(),
        )
        assertEquals(9, short.levelAfter)
        assertNull(short.levelUp)
        val exact = Celebrations.outcome(
            before, listOf(row(4, dec(5), DAILY_DONE, xp = 20, questId = 3)), dec(5), 9, null, emptySet(),
        )
        assertEquals(9, exact.levelBefore)
        assertEquals(10, exact.levelAfter)
        val event = exact.levelUp!!
        assertEquals(9, event.fromLevel)
        assertEquals(10, event.toLevel)
        assertEquals(3, event.stageChange?.stage)
        assertEquals("어엿한", event.titleChange)
        assertEquals(
            listOf("모습이 달라졌다: 「어엿한 모험가」", "가죽 조끼를 걸치고 허리에 검을 찼다.", "새 칭호: 「어엿한」"),
            event.messageLines,
        )
        assertFalse(exact.streakExtended)
        assertFalse(exact.recordBroken)
    }

    @Test
    fun probe_R14_examples_140to160_redoAfterUndo_missedLevelFromCelebrated() {
        val before = listOf(
            row(1, nov(1), DAILY_DONE, xp = 120, questId = 1),
            row(2, dec(5), DAILY_DONE, xp = 10, questId = 2),
            row(3, dec(5), BONUS_DAY_FIRST, xp = 10),
        )
        val second = listOf(row(4, dec(5), DAILY_DONE, xp = 20, questId = 3))
        val o = Celebrations.outcome(before, second, dec(5), 4, null, emptySet())
        assertEquals(4, o.levelBefore)
        assertEquals(5, o.levelAfter)
        assertEquals(4, o.levelUp?.fromLevel)
        assertEquals(2, o.levelUp?.stageChange?.stage)
        assertEquals("견습", o.levelUp?.titleChange)
        assertEquals(
            listOf("모습이 달라졌다: 「견습 모험가」", "배낭을 메고 지팡이를 쥐었다.", "새 칭호: 「견습」"),
            o.levelUp?.messageLines,
        )
        assertFalse(o.streakExtended)
        // 취소 후 재완료: celebratedLevel 5 → 연출 없음
        assertNull(Celebrations.outcome(before, second, dec(5), 5, null, emptySet()).levelUp)
        // celebratedLevel 5인 채로 Lv.4에서 한 번에 Lv.6(cum 214) → 연출 5 → 6, 모습 변화 없음
        val big = listOf(row(4, dec(5), DAILY_DONE, xp = 74, questId = 3))
        val jump = Celebrations.outcome(before, big, dec(5), 5, null, emptySet())
        assertEquals(6, jump.levelAfter)
        assertEquals(5, jump.levelUp?.fromLevel)
        assertEquals(6, jump.levelUp?.toLevel)
        assertNull(jump.levelUp?.stageChange)
        assertNull(jump.levelUp?.titleChange)
        assertEquals(listOf("발걸음이 한결 가벼워졌다."), jump.levelUp?.messageLines)
    }

    @Test
    fun probe_R14_revalidate_undoneLevelAndClearAreDropped_achievementsKept() {
        val w = World()
        val m = w.main("M", listOf("A", "B"))
        w.completeOk(m.id, dec(4))
        val before = w.ledger.toList()
        val inserted = w.completeOk(m.id, dec(5))
        // 직전 30 XP(Lv.2), 직후 30 + 20 + 40 + 10 = 100 ≥ cum(4) 92 → Lv.4
        val outcome = Celebrations.outcome(before, inserted, dec(5), 2, null, emptySet())
        assertTrue(outcome.mainCleared)
        assertEquals(m.id, outcome.mainClearQuestId)
        assertEquals(2, outcome.levelBefore)
        assertEquals(4, outcome.levelAfter)
        assertEquals(2, outcome.levelUp?.fromLevel)
        val pending = io.github.gemini25.questlog.core.rules.PendingCelebrations().plus(outcome)
        val shown = Celebrations.revalidate(pending, w.data, dec(5), 2, null)
        assertEquals(listOf(m.id), shown.mainClearQuestIds)
        assertEquals(4, shown.levelUp?.toLevel)
        w.undoOk(m.id, dec(5))
        val queue = Celebrations.revalidate(pending, w.data, dec(5), 2, null)
        assertTrue(queue.mainClearQuestIds.isEmpty())
        assertNull(queue.levelUp)
        assertEquals(pending.achievements, queue.achievements)
    }

    @Test
    fun probe_R14_statLevelUp_countsQuestBonusRowOfSameStat() {
        val before = listOf(row(1, dec(1), DAILY_DONE, xp = 40, questId = 1, statId = 1))
        val inserted = listOf(
            row(2, dec(5), WEEKLY_DONE, xp = 10, questId = 2, statId = 1),
            row(3, dec(5), BONUS_WEEKLY_GOAL, xp = 10, questId = 2, statId = 1),
            row(4, dec(5), BONUS_DAY_FIRST, xp = 10),
        )
        val o = Celebrations.outcome(before, inserted, dec(5), 99, null, emptySet())
        assertEquals(io.github.gemini25.questlog.core.rules.StatLevelUp(1, 2, 3), o.statLevelUp)
        assertTrue(o.weeklyGoalReached)
        assertEquals(listOf(WEEKLY_DONE, BONUS_WEEKLY_GOAL, BONUS_DAY_FIRST), o.xpLines.map { it.kind })
        assertEquals(30, o.totalGained)
    }

    @Test
    fun probe_R14_levelUpEvent_49to50_24to25_29to31_50to51_10to14() {
        val e1 = Celebrations.levelUpEvent(49, 50)
        assertEquals(8, e1.stageChange?.stage)
        assertEquals("전설의", e1.titleChange)
        assertEquals(
            listOf("모습이 달라졌다: 「전설」", "별빛 망토를 걸쳤다. 당신의 모험은 전설이 되었다.", "새 칭호: 「전설의」"),
            e1.messageLines,
        )
        val e2 = Celebrations.levelUpEvent(24, 25)
        assertNull(e2.stageChange)
        assertEquals("이름난", e2.titleChange)
        assertEquals(listOf("어제의 나보다 조금 더 멀리 왔다.", "새 칭호: 「이름난」"), e2.messageLines)
        val e3 = Celebrations.levelUpEvent(29, 31)
        assertEquals(6, e3.stageChange?.stage)
        assertEquals("빛나는", e3.titleChange)
        assertEquals(
            listOf("모습이 달라졌다: 「은빛 기사」", "은빛 갑옷이 햇빛을 받아 빛난다.", "새 칭호: 「빛나는」"),
            e3.messageLines,
        )
        val e4 = Celebrations.levelUpEvent(50, 51)
        assertNull(e4.stageChange)
        assertNull(e4.titleChange)
        assertEquals(listOf("게시판 앞에 서는 자세가 달라졌다."), e4.messageLines)
        assertEquals(listOf("단숨에 4계단을 올랐다."), Celebrations.levelUpEvent(10, 14).messageLines)
    }

    @Test
    fun probe_R12_3_avatarStageEdges_andNextStage() {
        assertEquals(1, Avatars.stageFor(1).stage)
        assertEquals(6, Avatars.stageFor(39).stage)
        assertEquals(7, Avatars.stageFor(40).stage)
        assertEquals(7, Avatars.stageFor(49).stage)
        assertEquals(8, Avatars.stageFor(50).stage)
        assertEquals(50, Avatars.nextStage(49)?.minLevel)
        assertNull(Avatars.nextStage(50))
        assertEquals(5, Avatars.nextStage(1)?.minLevel)
        assertEquals(30, Avatars.nextStage(20)?.minLevel)
    }

    @Test
    fun probe_R12_2_unlockedAchievementWithoutTitle_fallsBackToLevelTitle() {
        assertEquals("풋내기", Titles.resolve("streak_3", 3, setOf("streak_3")))
        assertEquals("불씨지기", Titles.resolve("streak_7", 12, setOf("streak_7")))
        assertEquals("어엿한", Titles.resolve("streak_7", 12, emptySet()))
        assertEquals("어엿한", Titles.resolve("no_such_achievement", 12, setOf("no_such_achievement")))
        assertEquals("전설의", Titles.resolve(Titles.AUTO, 50, setOf("streak_7")))
        assertEquals("전설에 다가선 모험가", Titles.display(Titles.resolve(Titles.AUTO, 49, emptySet()), "모험가"))
        val options = Titles.options(12, setOf("streak_7"))
        assertEquals(20, options.size)
        assertEquals("어엿한", options.first().title)
        assertTrue(options.single { it.key == "streak_7" }.unlocked)
        assertEquals("이레의 모닥불", options.single { it.key == "streak_7" }.achievementName)
    }

    // ---------------------------------------------------------------- 업적 경계

    @Test
    fun probe_R12_1_1_lateSave_at2300Counts_2259DoesNot_needsActivePreviousDay() {
        fun ledger(t: LocalTime, previousActive: Boolean) = buildList {
            if (previousActive) add(row(1, dec(4), DAILY_DONE, questId = 1))
            add(row(2, dec(5), DAILY_DONE, questId = 1, time = t))
        }
        assertEquals(1, metric(ledger(LocalTime.of(23, 0), true), AchievementMetric.LATE_SAVES))
        assertTrue(achieved(ledger(LocalTime.of(23, 0), true), "late_save"))
        assertEquals(0, metric(ledger(LocalTime.of(22, 59, 59), true), AchievementMetric.LATE_SAVES))
        assertEquals(0, metric(ledger(LocalTime.of(23, 30), false), AchievementMetric.LATE_SAVES))
    }

    @Test
    fun probe_R12_1_1_lateSave_firstRowIsByLocalTimeNotById() {
        val laterIdEarlierTime = listOf(
            row(1, dec(4), DAILY_DONE, questId = 1),
            row(2, dec(5), DAILY_DONE, questId = 1, time = LocalTime.of(23, 30)),
            row(3, dec(5), ONCE_DONE, questId = 2, time = LocalTime.of(23, 10)),
        )
        assertEquals(1, metric(laterIdEarlierTime, AchievementMetric.LATE_SAVES))
        val morningLater = listOf(
            row(1, dec(4), DAILY_DONE, questId = 1),
            row(2, dec(5), DAILY_DONE, questId = 1, time = LocalTime.of(23, 10)),
            row(3, dec(5), ONCE_DONE, questId = 2, time = LocalTime.of(7, 30)),
        )
        assertEquals(0, metric(morningLater, AchievementMetric.LATE_SAVES))
        assertEquals(1, metric(morningLater, AchievementMetric.EARLY_DAYS))
        assertEquals(metric(morningLater.reversed(), AchievementMetric.LATE_SAVES), 0)
    }

    @Test
    fun probe_R12_1_1_early7_window05to08_completionRowsOnly_countedPerDate() {
        val rows = listOf(
            row(1, dec(1), DAILY_DONE, questId = 1, time = LocalTime.of(5, 0)),
            row(2, dec(1), ONCE_DONE, questId = 2, time = LocalTime.of(6, 0)),
            row(3, dec(2), DAILY_DONE, questId = 1, time = LocalTime.of(7, 59, 59)),
            row(4, dec(3), DAILY_DONE, questId = 1, time = LocalTime.of(8, 0)),
            row(5, dec(4), DAILY_DONE, questId = 1, time = LocalTime.of(4, 59, 59)),
            row(6, dec(5), BONUS_DAY_FIRST, time = LocalTime.of(6, 0)),
        )
        assertEquals(2, metric(rows, AchievementMetric.EARLY_DAYS))
        val seven = daysBetween(dec(1), dec(7)).mapIndexed { i, d ->
            row(i + 1L, d, DAILY_DONE, questId = 1, time = LocalTime.of(5, 30))
        }
        assertTrue(achieved(seven, "early_7"))
        assertFalse(achieved(seven.dropLast(1), "early_7"))
    }

    @Test
    fun probe_R12_1_weekend4_onlySaturdayPlusFollowingSunday() {
        val four = activeDaysLedger(nov(7), nov(8), nov(14), nov(15), nov(21), nov(22), nov(28), nov(29))
        assertEquals(4, metric(four, AchievementMetric.FULL_WEEKENDS))
        assertTrue(achieved(four, "weekend_4"))
        val sundayMonday = activeDaysLedger(nov(7), nov(8), nov(14), nov(15), nov(21), nov(22), nov(29), nov(30))
        assertEquals(3, metric(sundayMonday, AchievementMetric.FULL_WEEKENDS))
        assertFalse(achieved(sundayMonday, "weekend_4"))
        assertEquals(0, metric(activeDaysLedger(dec(4), dec(5)), AchievementMetric.FULL_WEEKENDS))
    }

    @Test
    fun probe_R12_1_weekFull_mondayToSundayOnly() {
        val tueToMon = activeDaysLedger(*daysBetween(dec(1), dec(7)).toTypedArray())
        assertEquals(6, metric(tueToMon, AchievementMetric.MAX_ACTIVE_DAYS_IN_WEEK))
        assertFalse(achieved(tueToMon, "week_full"))
        assertTrue(achieved(tueToMon, "streak_7"))
        val monToSun = activeDaysLedger(*daysBetween(nov(30), dec(6)).toTypedArray())
        assertEquals(7, metric(monToSun, AchievementMetric.MAX_ACTIVE_DAYS_IN_WEEK))
        assertTrue(achieved(monToSun, "week_full"))
    }

    @Test
    fun probe_R12_1_hard30_countsOnlyCompletionRowsWithXp30() {
        val rows = (1..29).map { row(it.toLong(), nov(1).plusDays(it.toLong()), DAILY_DONE, xp = 30, questId = 1) } +
            row(100, dec(5), BONUS_WEEKLY_GOAL, xp = 30, questId = 2) +
            row(101, dec(5), WEEKLY_DONE, xp = 20, questId = 2)
        assertEquals(29, metric(rows, AchievementMetric.HARD_COMPLETIONS))
        assertFalse(achieved(rows, "hard_30"))
        val thirty = rows + row(102, dec(6), STEP_DONE, xp = 30, questId = 3, stepId = 1)
        assertEquals(30, metric(thirty, AchievementMetric.HARD_COMPLETIONS))
        assertTrue(achieved(thirty, "hard_30"))
    }

    @Test
    fun probe_R12_1_statWide3_threeStatsAtXp200() {
        val three = (1L..3L).map { row(it, dec(1), DAILY_DONE, xp = 200, questId = it, statId = it) }
        assertEquals(3, metric(three, AchievementMetric.STATS_AT_LEVEL_5))
        assertTrue(achieved(three, "stat_wide_3"))
        val short = three.dropLast(1) + row(3, dec(1), DAILY_DONE, xp = 199, questId = 3, statId = 3)
        assertEquals(2, metric(short, AchievementMetric.STATS_AT_LEVEL_5))
        assertFalse(achieved(short, "stat_wide_3"))
        assertEquals(5, metric(three, AchievementMetric.TOP_STAT_LEVEL))
    }

    @Test
    fun probe_R12_1_newYear_completionOnJan1_bonusAloneOrDec31DoesNot() {
        val jan1 = LocalDate.of(2027, 1, 1)
        assertEquals(0, metric(listOf(row(1, jan1, BONUS_DAY_FIRST)), AchievementMetric.NEW_YEAR_COMPLETIONS))
        assertEquals(0, metric(listOf(row(1, dec(31), DAILY_DONE, questId = 1)), AchievementMetric.NEW_YEAR_COMPLETIONS))
        val ok = listOf(row(1, jan1, DAILY_DONE, questId = 1), row(2, jan1, BONUS_DAY_FIRST))
        assertEquals(1, metric(ok, AchievementMetric.NEW_YEAR_COMPLETIONS))
        assertTrue(achieved(ok, "new_year"))
    }

    @Test
    fun probe_R12_1_streakAgain_twoRunsOfSevenOrMore() {
        val two = activeDaysLedger(*(daysBetween(nov(1), nov(7)) + daysBetween(nov(20), nov(27))).toTypedArray())
        assertEquals(2, metric(two, AchievementMetric.RUNS_OF_7))
        assertTrue(achieved(two, "streak_again"))
        val one = activeDaysLedger(*(daysBetween(nov(1), nov(7)) + daysBetween(nov(20), nov(25))).toTypedArray())
        assertEquals(1, metric(one, AchievementMetric.RUNS_OF_7))
        assertFalse(achieved(one, "streak_again"))
    }

    @Test
    fun probe_R12_1_comeback_countsEveryGapOfFourOrMore() {
        val ledger = activeDaysLedger(dec(1), dec(5), dec(6), dec(10), dec(13))
        assertEquals(2, metric(ledger, AchievementMetric.COMEBACKS))
        assertTrue(achieved(ledger, "comeback"))
    }

    @Test
    fun probe_R12_1_allTypes_needsAllFourCompletionKinds_bonusKindsIgnored() {
        val three = listOf(
            row(1, dec(1), DAILY_DONE, questId = 1), row(2, dec(1), WEEKLY_DONE, questId = 2),
            row(3, dec(1), ONCE_DONE, questId = 3), row(4, dec(1), BONUS_MAIN_CLEAR, xp = 60, questId = 4),
        )
        assertEquals(3, metric(three, AchievementMetric.COMPLETION_KINDS))
        assertFalse(achieved(three, "all_types"))
        val four = three + row(5, dec(2), STEP_DONE, questId = 4, stepId = 1)
        assertTrue(achieved(four, "all_types"))
    }

    @Test
    fun probe_R12_1_progressCappedAtTarget_noStatRowsMeansTopStatLevelOne() {
        val ledger = activeDaysLedger(*daysBetween(nov(1), nov(15)).toTypedArray())
        val progress = Achievements.evaluate(ledger)
        val done10 = progress.single { it.def.id == "done_10" }
        assertEquals(10, done10.current)
        assertTrue(done10.achieved)
        val stat5 = progress.single { it.def.id == "stat_5" }
        assertEquals(1, stat5.current)
        assertEquals(5, stat5.target)
        assertEquals(15, progress.single { it.def.id == "done_50" }.current)
    }

    // ---------------------------------------------------------------- 연출 · 소식

    @Test
    fun probe_R14_recordBroken_requiresPriorBestAtLeastThree_andFirstCompletionOfDay() {
        fun outcome(before: List<XpEvent>, recordOn: LocalDate?) = Celebrations.outcome(
            before,
            listOf(
                row(100, dec(5), DAILY_DONE, questId = 1),
                row(101, dec(5), BONUS_DAY_FIRST),
            ),
            dec(5), 99, recordOn, emptySet(),
        )
        val small = activeDaysLedger(nov(26), nov(27), dec(3), dec(4))
        assertEquals(3, outcome(small, null).streakAfter.current)
        assertFalse(outcome(small, null).recordBroken)
        val big = activeDaysLedger(nov(24), nov(25), nov(26), dec(2), dec(3), dec(4))
        val o = outcome(big, null)
        assertEquals(4, o.streakAfter.current)
        assertEquals(3, o.streakAfter.priorBest)
        assertTrue(o.streakExtended)
        assertTrue(o.recordBroken)
        assertFalse(outcome(big, dec(5)).recordBroken)
        assertTrue(outcome(big, dec(4)).recordBroken)
    }

    @Test
    fun probe_R15_comeback_notWhileEmber_shownWhenOut_closedFallsBackToRecap() {
        val ledger = activeDaysLedger(*daysBetween(nov(20), nov(30)).toTypedArray())
        val data = io.github.gemini25.questlog.core.model.GameData(emptyList(), emptyList(), emptyList(), ledger)
        assertIs<BoardNotice.WeeklyRecap>(BoardNotices.pick(data, dec(1), null, null))
        assertEquals(
            BoardNotice.Comeback(lastActive = nov(30), lastRunLength = 11, best = 11, totalActiveDays = 11),
            BoardNotices.pick(data, dec(2), null, null),
        )
        val recap = assertIs<BoardNotice.WeeklyRecap>(BoardNotices.pick(data, dec(2), nov(30), null))
        assertEquals(nov(30), recap.thisWeekStart)
        assertEquals(7, recap.activeDays)
        assertEquals(7, recap.completions)
        assertEquals(140, recap.xp)
        assertNull(recap.topStat)
        assertEquals(0, recap.topStatXp)
        assertNull(BoardNotices.pick(data, dec(2), nov(30), nov(30)))
    }

    // ---------------------------------------------------------------- 통계 (히트맵 · 주간 리포트)

    @Test
    fun probe_R13_heatmap_onMonday_lastColumnHasOnlyToday_firstColumnAug24() {
        val heat = Statistics.heatmap(activeDaysLedger(dec(7)), dec(7))
        assertEquals(16, heat.size)
        assertEquals(LocalDate.of(2026, 8, 24), heat.first().weekStart)
        assertEquals(dec(7), heat.last().weekStart)
        val last = heat.last().days
        assertEquals(HeatDay(dec(7), 1, 1, true), last[0])
        assertTrue(last.drop(1).all { it == null })
        assertTrue(heat.dropLast(1).all { week -> week.days.all { it != null && !it.isToday } })
        assertEquals(112, heat.sumOf { it.days.size })
    }

    @Test
    fun probe_R13_heatmap_monthLabels_forDec5() {
        val labels = Statistics.heatmap(emptyList(), dec(5)).map { it.monthLabel }
        assertEquals(listOf(8, null, null, 9, null, null, null, 10, null, null, null, 11, null, null, null, null), labels)
    }

    @Test
    fun probe_R13_heatLevelsInCells_counts0_1_2_3_5_6() {
        var id = 0L
        val counts = listOf(0, 1, 2, 3, 5, 6)
        val rows = counts.flatMapIndexed { i, n ->
            (0 until n).map { k -> row(++id, nov(30).plusDays(i.toLong()), DAILY_DONE, questId = k + 1L) }
        }
        val days = Statistics.heatmap(rows, dec(5)).last().days
        assertEquals(listOf(0, 1, 1, 2, 2, 3), days.take(6).map { it!!.level })
        assertEquals(counts, days.take(6).map { it!!.count })
        assertNull(days[6])
    }

    @Test
    fun probe_R13_weeklyReport_eightWeeksFromOct12_sundayInItsWeek_futureExcluded() {
        val rows = listOf(
            row(1, nov(29), DAILY_DONE, xp = 20, questId = 1, statId = 1),
            row(2, nov(29), BONUS_DAY_FIRST, xp = 10),
            row(3, nov(30), DAILY_DONE, xp = 30, questId = 1, statId = 2),
            row(4, nov(30), BONUS_DAY_FIRST, xp = 10),
            row(5, dec(5), ONCE_DONE, xp = 10, questId = 2),
            row(6, dec(5), BONUS_DAY_FIRST, xp = 10),
            row(7, dec(6), DAILY_DONE, xp = 20, questId = 1, statId = 1),
            row(8, dec(6), BONUS_DAY_FIRST, xp = 10),
            row(9, LocalDate.of(2026, 10, 12), DAILY_DONE, xp = 20, questId = 1, statId = 1),
            row(10, LocalDate.of(2026, 10, 11), DAILY_DONE, xp = 20, questId = 1, statId = 1),
        )
        val report = Statistics.weeklyReport(rows, dec(5))
        assertEquals(8, report.size)
        assertEquals(LocalDate.of(2026, 10, 12), report.first().weekStart)
        assertEquals(List(7) { false } + true, report.map { it.isCurrent })
        assertEquals(20, report.first().totalXp)
        val previous = report[6]
        assertEquals(nov(23), previous.weekStart)
        assertEquals(30, previous.totalXp)
        assertEquals(mapOf<Long?, Int>(1L to 20, null to 10), previous.xpByStat)
        assertEquals(1, previous.activeDays)
        val current = report[7]
        assertEquals(60, current.totalXp)
        assertEquals(mapOf<Long?, Int>(2L to 30, null to 30), current.xpByStat)
        assertEquals(2, current.activeDays)
    }

    @Test
    fun probe_R13_statXpThisWeek_andLevelFourWeeksAgo_boundaryIsTodayMinus28() {
        val rows = listOf(
            row(1, nov(7), DAILY_DONE, xp = 20, questId = 1, statId = 1),
            row(2, nov(8), DAILY_DONE, xp = 40, questId = 1, statId = 1),
            row(3, nov(29), DAILY_DONE, xp = 30, questId = 1, statId = 1),
            row(4, nov(30), DAILY_DONE, xp = 30, questId = 1, statId = 1),
            row(5, dec(6), DAILY_DONE, xp = 30, questId = 1, statId = 1),
            row(6, dec(1), BONUS_DAY_FIRST, xp = 10),
        )
        assertEquals(mapOf(1L to 30), Statistics.statXpThisWeek(rows, dec(5)))
        assertEquals(mapOf(1L to 2), Statistics.statLevelsAsOf(rows, nov(7)))
        val stat = Stat(1, "체력", "stat_heart", 0, 0)
        val standing = Statistics.statStandings(listOf(stat), rows, dec(5)).single()
        assertEquals(2, standing.levelFourWeeksAgo)
        assertEquals(30, standing.xpThisWeek)
        assertEquals(150, standing.xp)
        assertEquals(StatLeveling.progress(150), standing.progress)
        assertEquals(4, standing.progress.level)
        assertEquals(StatRank.NOVICE, standing.rank)
    }

    // ---------------------------------------------------------------- DailySummary 분기 (게임 데이터에서)

    @Test
    fun probe_R16_goalAhead_twoDone_oneMoreForBonus() {
        val w = World()
        val qs = (1..3).map { w.daily("Q$it", EASY) }
        w.completeOk(qs[0].id, dec(5))
        w.completeOk(qs[1].id, dec(5))
        assertEquals(
            DailySummaryMessage(SummaryKind.GOAL_AHEAD, "오늘의 목표까지 1개", "벌써 2개 완료했어요. 1개만 더 하면 보너스 +15 XP."),
            DailySummary.build(w.data, dec(5), onboardedOn = dec(1)),
        )
    }

    @Test
    fun probe_R16_goalDone_threeDoneOneRemaining() {
        val w = World()
        val qs = (1..4).map { w.daily("Q$it", EASY) }
        qs.take(3).forEach { w.completeOk(it.id, dec(5)) }
        assertEquals(
            DailySummaryMessage(SummaryKind.GOAL_DONE, "오늘의 목표 달성!", "3개 완료, +55 XP. 남은 1개는 여유가 될 때만 하세요."),
            DailySummary.build(w.data, dec(5), onboardedOn = dec(1)),
        )
    }

    @Test
    fun probe_R16_allDone_fiveDayFire() {
        val w = World()
        val q = w.daily("Q", EASY)
        for (date in daysBetween(dec(1), dec(5))) w.completeOk(q.id, date)
        assertEquals(
            DailySummaryMessage(SummaryKind.ALL_DONE, "오늘 차례 완료!", "오늘 1개 완료, +20 XP. 모닥불은 5일째 타고 있어요."),
            DailySummary.build(w.data, dec(5), onboardedOn = nov(30)),
        )
    }

    @Test
    fun probe_R16_dueToday_mainDueTodayWithoutRemaining_dropsSecondSentence() {
        val w = World()
        w.main("이사 준비", due = dec(5))
        assertEquals(
            DailySummaryMessage(SummaryKind.DUE_TODAY, "오늘까지인 퀘스트 1개", "「이사 준비」의 기한이 오늘이에요."),
            DailySummary.build(w.data, dec(5), onboardedOn = dec(4)),
        )
    }

    @Test
    fun probe_R16_dueToday_onceDueToday_keepsRemainingSentence() {
        val w = World()
        w.once("서류 제출", due = dec(5))
        w.main("이사 준비", due = dec(5))
        assertEquals(
            DailySummaryMessage(
                SummaryKind.DUE_TODAY,
                "오늘까지인 퀘스트 2개",
                "「서류 제출」의 기한이 오늘이에요. 오늘 차례인 퀘스트는 모두 1개예요.",
            ),
            DailySummary.build(w.data, dec(5), onboardedOn = dec(4)),
        )
    }

    @Test
    fun probe_R16_keepFire_withAndWithoutRemainingSentence() {
        val w = World()
        val q = w.daily("A")
        w.completeOk(q.id, dec(3))
        w.completeOk(q.id, dec(4))
        assertEquals(
            DailySummaryMessage(
                SummaryKind.KEEP_FIRE,
                "모닥불이 장작을 기다려요",
                "2일째 이어 온 불, 오늘 퀘스트 하나면 3일째예요. 오늘 차례 1개.",
            ),
            DailySummary.build(w.data, dec(5), onboardedOn = nov(30)),
        )
        val w2 = World()
        val m = w2.main("M", listOf("A", "B", "C"))
        w2.completeOk(m.id, dec(4))
        assertEquals(
            DailySummaryMessage(SummaryKind.KEEP_FIRE, "모닥불이 장작을 기다려요", "1일째 이어 온 불, 오늘 퀘스트 하나면 2일째예요."),
            DailySummary.build(w2.data, dec(5), onboardedOn = nov(30)),
        )
    }

    @Test
    fun probe_R16_gentleReturn_idle3_withBest_andNeverActive_best0() {
        val w = World()
        val q = w.daily("A")
        for (date in daysBetween(nov(28), nov(30))) w.completeOk(q.id, date)
        assertEquals(
            DailySummaryMessage(
                SummaryKind.GENTLE_RETURN,
                "모닥불 자리는 그대로예요",
                "쉬어 가도 괜찮아요. 최고 기록 3일과 레벨은 그대로예요. 오늘 하나로 다시 시작해 볼까요?",
            ),
            DailySummary.build(w.data, dec(3), onboardedOn = nov(28)),
        )
        val w2 = World()
        w2.daily("A")
        assertEquals(
            DailySummaryMessage(
                SummaryKind.GENTLE_RETURN,
                "모닥불 자리는 그대로예요",
                "쉬어 가도 괜찮아요. 오늘 퀘스트 하나로 첫 불을 피워 볼까요?",
            ),
            DailySummary.build(w2.data, dec(4), onboardedOn = nov(30)),
        )
    }

    @Test
    fun probe_R16_freshStart_easiestTitle() {
        val w = World()
        w.daily("30분 걷기", NORMAL)
        w.daily("물 6잔 마시기", EASY)
        assertEquals(
            DailySummaryMessage(SummaryKind.FRESH_START, "오늘의 퀘스트 2개", "하나만 해도 모닥불이 붙어요. 「물 6잔 마시기」부터 어때요?"),
            DailySummary.build(w.data, dec(5), onboardedOn = dec(5)),
        )
    }

    @Test
    fun probe_R16_silentBeatsDueToday_pausingAtIdleSeven() {
        val w = World()
        val q = w.daily("A")
        w.once("서류 제출", due = dec(5))
        w.completeOk(q.id, nov(27))
        assertEquals(DailySummaryMessage(SummaryKind.SILENT, "", ""), DailySummary.build(w.data, dec(5), nov(1)))
        val w2 = World()
        val q2 = w2.daily("A")
        w2.completeOk(q2.id, nov(28))
        assertEquals(
            DailySummaryMessage(SummaryKind.PAUSING, "게시판은 언제든 열려 있어요", "당분간 알림을 쉴게요. 돌아오면 다시 알려 드릴게요."),
            DailySummary.build(w2.data, dec(5), nov(1)),
        )
    }

    @Test
    fun probe_R16_goalDone_xpOver1000_usesThousandsSeparator() {
        val w = World()
        val onces = (1..30).map { w.once("O$it", difficulty = HARD) }
        val dailies = (1..5).map { w.daily("D$it", HARD) }
        onces.forEach { w.completeOk(it.id, dec(5)) }
        dailies.take(4).forEach { w.completeOk(it.id, dec(5)) }
        assertEquals(1045, LedgerQueries.xpOn(w.ledger, dec(5)))
        assertEquals(
            DailySummaryMessage(SummaryKind.GOAL_DONE, "오늘의 목표 달성!", "34개 완료, +1,045 XP. 남은 1개는 여유가 될 때만 하세요."),
            DailySummary.build(w.data, dec(5), onboardedOn = dec(5)),
        )
    }

    @Test
    fun probe_R16_example_allDoneEvenWithMainTodoLeft() {
        val w = World()
        val qs = (1..4).map { w.daily("Q$it", EASY) }
        w.main("M")
        qs.forEach { w.completeOk(it.id, dec(5)) }
        assertEquals(
            DailySummaryMessage(SummaryKind.ALL_DONE, "오늘 차례 완료!", "오늘 4개 완료, +65 XP. 모닥불은 1일째 타고 있어요."),
            DailySummary.build(w.data, dec(5), onboardedOn = dec(5)),
        )
    }

    @Test
    fun probe_R16_example_dueTodayWithD2R3K1() {
        val w = World()
        val qs = (1..4).map { w.daily("Q$it", EASY) }
        w.once("서류", due = dec(5))
        w.completeOk(qs[0].id, dec(5))
        w.completeOk(qs[1].id, dec(5))
        assertEquals(
            DailySummaryMessage(SummaryKind.DUE_TODAY, "오늘까지인 퀘스트 1개", "「서류」의 기한이 오늘이에요. 오늘 차례인 퀘스트는 모두 3개예요."),
            DailySummary.build(w.data, dec(5), onboardedOn = dec(5)),
        )
    }

    @Test
    fun probe_R16_kExcludesQuestFinishedToday_fallsToGoalAhead() {
        val w = World()
        val o = w.once("서류", due = dec(5))
        w.daily("A", EASY)
        w.completeOk(o.id, dec(5))
        assertEquals(
            DailySummaryMessage(SummaryKind.GOAL_AHEAD, "오늘의 목표까지 2개", "벌써 1개 완료했어요. 2개만 더 하면 보너스 +15 XP."),
            DailySummary.build(w.data, dec(5), onboardedOn = dec(5)),
        )
    }

    @Test
    fun probe_R16_idleNegativeClampsToZero_onboardingAfterToday() {
        val w = World()
        w.daily("물 마시기", EASY)
        assertEquals(
            DailySummaryMessage(SummaryKind.FRESH_START, "오늘의 퀘스트 1개", "하나만 해도 모닥불이 붙어요. 「물 마시기」부터 어때요?"),
            DailySummary.build(w.data, dec(5), onboardedOn = dec(9)),
        )
    }

    // ---------------------------------------------------------------- R11 입력 경계

    @Test
    fun probe_R11_weeklyTargetRange1to6_stepsCount2to10_stepTitle30() {
        val w = World()
        fun weekly(n: Int?) = EditRules.validateNewQuest(
            QuestInput(title = "W", type = QuestType.WEEKLY, difficulty = EASY, weeklyTarget = n), w.data, dec(5),
        )
        assertEquals(setOf(QuestInputError.WEEKLY_TARGET_OUT_OF_RANGE), weekly(0))
        assertTrue(weekly(1).isEmpty())
        assertTrue(weekly(6).isEmpty())
        assertEquals(setOf(QuestInputError.WEEKLY_TARGET_OUT_OF_RANGE), weekly(7))
        fun main(steps: List<String>) = EditRules.validateNewQuest(
            mainInput(steps.map { StepInput(null, it) }), w.data, dec(5),
        )
        assertEquals(setOf(QuestInputError.TOO_FEW_STEPS), main(listOf("a")))
        assertTrue(main(listOf("a", "b")).isEmpty())
        assertTrue(main(List(10) { "s$it" }).isEmpty())
        assertEquals(setOf(QuestInputError.TOO_MANY_STEPS), main(List(11) { "s$it" }))
        assertTrue(main(listOf("가".repeat(30), "b")).isEmpty())
        assertEquals(setOf(QuestInputError.STEP_TITLE_TOO_LONG), main(listOf("가".repeat(31), "b")))
        assertEquals(setOf(QuestInputError.STEP_TITLE_EMPTY), main(listOf("  ", "b")))
        assertFalse(EditRules.canAddStep(null, List(10) { StepInput(null, "s") }, w.data))
        assertTrue(EditRules.canAddStep(null, List(9) { StepInput(null, "s") }, w.data))
    }

    @Test
    fun probe_R11_dueDate_newMustBeTodayOrLater_keptPastDueAllowedOnEdit() {
        val w = World()
        fun once(due: LocalDate) = QuestInput(title = "O", type = QuestType.ONCE, difficulty = EASY, dueDate = due)
        assertTrue(EditRules.validateNewQuest(once(dec(5)), w.data, dec(5)).isEmpty())
        assertEquals(setOf(QuestInputError.DUE_DATE_IN_PAST), EditRules.validateNewQuest(once(dec(4)), w.data, dec(5)))
        val o = w.once("O", due = dec(1))
        assertTrue(EditRules.validateQuestEdit(once(dec(1)), w.quest(o.id), w.data, dec(5)).isEmpty())
        assertEquals(
            setOf(QuestInputError.DUE_DATE_IN_PAST),
            EditRules.validateQuestEdit(once(dec(2)), w.quest(o.id), w.data, dec(5)),
        )
        assertTrue(EditRules.validateQuestEdit(once(dec(5)), w.quest(o.id), w.data, dec(5)).isEmpty())
    }

    @Test
    fun probe_R11_activeLimits_perType_andFinishingFreesSlot() {
        val w = World()
        repeat(7) { w.weekly("W$it") }
        assertTrue(EditRules.canCreate(w.data, QuestType.WEEKLY))
        w.weekly("W7")
        assertFalse(EditRules.canCreate(w.data, QuestType.WEEKLY))
        assertTrue(EditRules.canCreate(w.data, QuestType.DAILY))
        repeat(30) { w.once("O$it") }
        assertFalse(EditRules.canCreate(w.data, QuestType.ONCE))
        w.completeOk(w.quests.first { it.type == QuestType.ONCE }.id, dec(5))
        assertTrue(EditRules.canCreate(w.data, QuestType.ONCE))
        val newOnce = w.once("새")
        assertFalse(EditRules.canCreate(w.data, QuestType.ONCE))
        w.undoOk(w.quests.first { it.type == QuestType.ONCE }.id, dec(5))
        assertEquals(31, EditRules.activeCount(w.data, QuestType.ONCE))
        w.archive(newOnce.id)
        assertEquals(30, EditRules.activeCount(w.data, QuestType.ONCE))
        assertFalse(EditRules.canCreate(w.data, QuestType.ONCE))
    }

    @Test
    fun probe_R11_activeStats1to8() {
        val stats = (1L..8L).map { Stat(it, "s$it", "stat_heart", 0, it.toInt()) }
        assertFalse(EditRules.canAddStat(stats))
        assertTrue(EditRules.canAddStat(stats.take(7)))
        assertTrue(EditRules.canAddStat(stats.take(7) + stats[7].copy(archived = true)))
        assertFalse(EditRules.canDeleteStat(stats.take(1)))
        assertFalse(EditRules.canDeleteStat(stats.take(1) + stats[1].copy(archived = true)))
        assertTrue(EditRules.canDeleteStat(stats.take(2)))
    }

    // ---------------------------------------------------------------- 원장 순서 무관 (50-core-api 원칙 4)

    @Test
    fun probe_principle4_everyDerivationIgnoresLedgerListOrder() {
        val w = World()
        val body = w.addStat("체력")
        val mind = w.addStat("마음")
        val d1 = w.daily("D1", EASY, statId = body.id)
        val d2 = w.daily("D2", HARD, statId = mind.id)
        val wk = w.weekly("W", target = 2, statId = body.id)
        val o = w.once("O", due = dec(9))
        val m = w.main("M", listOf("A", "B", "C", "D"), statId = mind.id)
        for (date in daysBetween(nov(20), dec(5))) {
            if (date.dayOfMonth % 4 != 0) w.completeOk(d1.id, date, time = LocalTime.of(23, 10))
            if (date.dayOfMonth % 3 == 0) w.completeOk(d2.id, date, time = LocalTime.of(6, 30))
        }
        w.completeOk(wk.id, dec(1))
        w.completeOk(wk.id, dec(3))
        w.completeOk(m.id, dec(5), stepId = w.stepId(m.id, "C"))
        w.completeOk(m.id, dec(5), stepId = w.stepId(m.id, "A"))
        w.completeOk(o.id, dec(5))
        val sorted = w.data
        val n = sorted.ledger.size
        val shuffled = listOf(
            sorted.copy(ledger = sorted.ledger.reversed()),
            sorted.copy(ledger = sorted.ledger.indices.map { sorted.ledger[(it * 7) % n] }.let { if (it.toSet().size == n) it else sorted.ledger.reversed() }),
            sorted.copy(ledger = sorted.ledger.sortedBy { it.kind.ordinal * 1000 - it.id }),
        )
        val today = dec(5)
        fun snapshot(data: io.github.gemini25.questlog.core.model.GameData): List<Any?> {
            val l = data.ledger
            return listOf(
                io.github.gemini25.questlog.core.rules.Board.build(data, today),
                QuestListing.build(data, today),
                data.quests.map { QuestDetails.build(data, it.id, today) },
                Statistics.heatmap(l, today),
                Statistics.weeklyReport(l, today),
                Statistics.summary(l, today),
                Statistics.recentEvents(l, today, 50),
                Statistics.statStandings(data.stats, l, today),
                Streaks.compute(l, today),
                Streaks.compute(l, dec(6)),
                Achievements.evaluate(l),
                Player.status(l, today, Titles.AUTO, emptySet()),
                DailySummary.build(data, today, nov(1)),
                DailySummary.build(data, dec(6), nov(1)),
                BoardNotices.pick(data, dec(7), null, null),
                LedgerQueries.totalXp(l),
                LedgerQueries.xpByStat(l),
                LedgerInvariants.violations(data),
                data.quests.map { Planner.planUndo(data, it.id, null, today) },
                data.quests.map { Planner.planComplete(data, it.id, null, dec(6), Instant.EPOCH, LocalTime.NOON) },
            )
        }
        val expected = snapshot(sorted)
        for (data in shuffled) {
            val actual = snapshot(data)
            expected.indices.forEach { i -> assertEquals(expected[i], actual[i], "snapshot[$i]") }
        }
    }

    // ---------------------------------------------------------------- 그 밖의 R17

    @Test
    fun probe_R17_severalMainStepsOneDay_thirdStepGivesDayGoal_noClear() {
        val w = World()
        val m = w.main("M", listOf("A", "B", "C", "D"))
        val ids = listOf("A", "B", "C").map { w.stepId(m.id, it) }
        assertEquals(listOf(STEP_DONE to 20, BONUS_DAY_FIRST to 10), kinds(w.completeOk(m.id, dec(5), ids[0])))
        assertEquals(listOf(STEP_DONE to 20), kinds(w.completeOk(m.id, dec(5), ids[1])))
        assertEquals(listOf(STEP_DONE to 20, BONUS_DAY_GOAL to 15), kinds(w.completeOk(m.id, dec(5), ids[2])))
        assertEquals(3, LedgerQueries.completionCount(w.ledger, dec(5)))
        val p = QuestRules.mainProgress(m.id, w.steps, w.ledger, dec(5))
        assertFalse(p.cleared)
        assertEquals(ids[2], p.todayStep?.id)
        assertEquals(3, w.board(dec(5)).dayGoalCount)
    }

    @Test
    fun probe_R17_onlyLockedWeekly_boardBannerAndSummaryEmptyBoard() {
        val w = World()
        val q = w.weekly("W", target = 1)
        w.completeOk(q.id, dec(1))
        val board = w.board(dec(3))
        assertEquals(listOf(BoardSectionKind.WEEKLY), board.sections.map { it.kind })
        assertEquals(CardState.LOCKED_DONE, board.sections.single().cards.single().state)
        assertTrue(board.nothingDueNoneDone)
        assertFalse(board.allDone)
        assertEquals(0, board.todoTotal)
        assertEquals(0, board.remaining)
        assertFalse(board.onlyStale)
        assertFalse(board.isEmpty)
        assertEquals(SummaryKind.EMPTY_BOARD, DailySummary.build(w.data, dec(3), nov(23)).kind)
    }

    @Test
    fun probe_R17_zeroActiveQuests_emptyBoard_neverPlayedOnlyWithoutAnyQuestOrRow() {
        val w = World()
        val empty = w.board(dec(5))
        assertTrue(empty.isEmpty)
        assertTrue(empty.neverPlayed)
        assertTrue(empty.ledgerIsEmpty)
        assertTrue(empty.sections.isEmpty())
        assertNull(empty.easiestTodoQuestId)
        assertEquals(SummaryKind.EMPTY_BOARD, DailySummary.build(w.data, dec(5), dec(5)).kind)
        val q = w.daily("Q")
        w.archive(q.id)
        val archivedOnly = w.board(dec(5))
        assertTrue(archivedOnly.isEmpty)
        assertFalse(archivedOnly.neverPlayed)
    }

    @Test
    fun probe_R6_3_staleTodoCard_tagIsOverdue_excludedFromSummaryValues() {
        val w = World()
        val o = w.once("O", due = nov(27))
        val board = w.board(dec(5))
        val stale = board.staleCards.single()
        assertEquals(o.id, stale.quest.id)
        assertEquals(CardTag.Due(DueStatus.Overdue(8)), stale.tag)
        assertFalse(stale.isDueToday)
        assertTrue(board.onlyStale)
        assertFalse(board.isEmpty)
        assertEquals(0, board.remaining)
        assertEquals(0, board.todoTotal)
        assertFalse(board.allDone)
        assertFalse(board.nothingDueNoneDone)
        assertNull(board.easiestTodoQuestId)
        // 하루 전(7일 지남)에는 일회성 구역의 오늘 차례 카드
        val dayBefore = w.board(dec(4))
        assertEquals(listOf(BoardSectionKind.ONCE), dayBefore.sections.map { it.kind })
        assertTrue(dayBefore.sections.single().cards.single().isDueToday)
    }

    @Test
    fun probe_R6_4_detail_stepStatesAndPreview() {
        val w = World()
        val m = w.main("M", listOf("A", "B", "C"))
        w.completeOk(m.id, dec(3))
        w.completeOk(m.id, dec(5))
        val detail = QuestDetails.build(w.data, m.id, dec(5))!!
        assertEquals(listOf(StepState.LOCKED, StepState.DONE_TODAY, StepState.TODO), detail.steps.map { it.state })
        assertEquals(listOf(dec(3), dec(5), null), detail.steps.map { it.doneDate })
        assertEquals(60, detail.clearBonusPreview)
        assertEquals(40, detail.stepXpTotal)
        assertEquals(40, detail.totalXp)
        assertEquals(2, detail.totalCompletions)
        assertEquals(20, detail.nextCompleteXp)
        assertNull(detail.clearBonusXp)
        assertEquals(CardState.DONE_TODAY, detail.state)
        assertFalse(detail.readOnly)
        assertEquals(DueStatus.None, detail.dueStatus)
    }

    @Test
    fun probe_R9_1_stepIdIgnoredForNonMain_andForeignStepIsStepNotFound() {
        val w = World()
        val d = w.daily("D")
        val m1 = w.main("M1", listOf("A", "B"))
        val m2 = w.main("M2", listOf("X", "Y"))
        val foreign = w.stepId(m2.id, "X")
        val plan = assertIs<CompletePlan.Accepted>(
            Planner.planComplete(w.data, d.id, foreign, dec(5), Instant.EPOCH, LocalTime.NOON),
        )
        assertNull(plan.completedStepId)
        assertTrue(plan.changes.inserts.all { it.stepId == null })
        assertEquals(CompleteRejection.STEP_NOT_FOUND, w.completeRejected(m1.id, dec(5), foreign))
    }

    @Test
    fun probe_R11_undoReturningFinishedMainOverLimit_isAllowed_thenCreateAndRestoreBlocked() {
        val w = World()
        val m1 = w.main("M1", listOf("A", "B"))
        w.completeOk(m1.id, dec(4))
        w.completeOk(m1.id, dec(5))
        w.main("M2")
        w.main("M3")
        w.main("M4")
        assertEquals(3, EditRules.activeCount(w.data, QuestType.MAIN))
        assertFalse(EditRules.canCreate(w.data, QuestType.MAIN))
        w.undoOk(m1.id, dec(5))
        assertEquals(4, EditRules.activeCount(w.data, QuestType.MAIN))
        val archived = w.main("M5")
        w.archive(archived.id)
        assertFalse(EditRules.canRestoreQuest(w.quest(archived.id), w.data))
        val input = mainInput(listOf(StepInput(null, "a"), StepInput(null, "b")), title = "M6")
        assertTrue(QuestInputError.LIMIT_REACHED in EditRules.validateNewQuest(input, w.data, dec(5)))
    }

    @Test
    fun probe_R11_textLimits_countCodePoints_nicknameAndStatName() {
        val w = World()
        fun errors(title: String, memo: String = "") = EditRules.validateNewQuest(
            QuestInput(title = title, memo = memo, type = QuestType.DAILY, difficulty = EASY), w.data, dec(5),
        )
        val astral = "𝔸" // 𝔸 (코드 포인트 1개, UTF-16 2자)
        assertTrue(errors(astral.repeat(30)).isEmpty())
        assertEquals(setOf(QuestInputError.TITLE_TOO_LONG), errors(astral.repeat(31)))
        assertEquals(setOf(QuestInputError.TITLE_EMPTY), errors("   "))
        assertTrue(errors("  가  ", memo = "가".repeat(200)).isEmpty())
        assertEquals(setOf(QuestInputError.MEMO_TOO_LONG), errors("가", memo = "가".repeat(201)))
        assertEquals("모험가", EditRules.normalizeNickname("   "))
        assertEquals("용사", EditRules.normalizeNickname("  용사  "))
        assertEquals("가나다라마바사아", EditRules.normalizeNickname("가나다라마바사아자"))
        assertEquals(astral.repeat(8), EditRules.normalizeNickname(astral.repeat(9)))
        assertTrue(EditRules.isValidStatName("  체력  "))
        assertTrue(EditRules.isValidStatName("가나다라마바"))
        assertFalse(EditRules.isValidStatName("가나다라마바사"))
        assertFalse(EditRules.isValidStatName("  "))
    }

    @Test
    fun probe_R6_3_questListing_finishedNewestFirst_archivedByTypeThenSortOrder() {
        val w = World()
        val o1 = w.once("O1")
        val m = w.main("M", listOf("A", "B"))
        val o2 = w.once("O2")
        val wk = w.weekly("W")
        val d = w.daily("D")
        w.completeOk(o1.id, dec(3))
        w.completeOk(m.id, dec(3))
        w.completeOk(m.id, dec(4))
        w.completeOk(o2.id, dec(5))
        w.archive(wk.id)
        w.archive(d.id)
        val lists = QuestListing.build(w.data, dec(5))
        assertEquals(listOf(o2.id, m.id, o1.id), lists.finished.map { it.quest.id })
        assertEquals(listOf(dec(5), dec(4), dec(3)), lists.finished.map { it.finishedDate })
        assertEquals(listOf(d.id, wk.id), lists.archived.map { it.quest.id })
        assertTrue(lists.active.values.all { it.isEmpty() })
    }
}
