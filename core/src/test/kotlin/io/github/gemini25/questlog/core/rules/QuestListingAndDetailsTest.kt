package io.github.gemini25.questlog.core.rules

import io.github.gemini25.questlog.core.model.Difficulty.HARD
import io.github.gemini25.questlog.core.model.QuestType
import io.github.gemini25.questlog.core.testing.World
import io.github.gemini25.questlog.core.testing.dec
import io.github.gemini25.questlog.core.testing.nov
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class QuestListingAndDetailsTest {
    @Test
    fun R6_3_questLists_activeFinishedArchived() {
        val world = World()
        val d1 = world.daily("D1")
        val d2 = world.daily("D2")
        world.update(d1.id) { it.copy(sortOrder = 3) }
        val w = world.weekly("W")
        val o1 = world.once("O1")
        val o2 = world.once("O2")
        val o3 = world.once("O3")
        val m = world.main("M", listOf("A", "B"))
        val archivedMain = world.main("AM", listOf("A", "B"))
        world.archive(archivedMain.id)
        world.archive(w.id)
        world.completeOk(o1.id, dec(3))
        world.completeOk(o2.id, dec(5))
        world.completeOk(o3.id, dec(5))
        world.completeOk(m.id, dec(4))
        world.completeOk(m.id, dec(4))

        val lists = QuestListing.build(world.data, dec(5))
        assertEquals(QuestType.entries.toSet(), lists.active.keys)
        assertEquals(listOf(d2.id, d1.id), lists.active.getValue(QuestType.DAILY).map { it.quest.id })
        assertTrue(lists.active.getValue(QuestType.WEEKLY).isEmpty())
        assertTrue(lists.active.getValue(QuestType.ONCE).isEmpty())
        assertTrue(lists.active.getValue(QuestType.MAIN).isEmpty())
        assertEquals(listOf(o3.id, o2.id, m.id, o1.id), lists.finished.map { it.quest.id })
        assertEquals(listOf(dec(5), dec(5), dec(4), dec(3)), lists.finished.map { it.finishedDate })
        assertEquals(listOf(w.id, archivedMain.id), lists.archived.map { it.quest.id })
        assertEquals(WeeklyProgress(0, 3, false), lists.archived[0].weekly)
        assertEquals(2, lists.finished[2].main?.doneSteps)
    }

    @Test
    fun R6_1_detail_dailyHistoryAndTotals() {
        val world = World()
        val body = world.addStat("체력")
        val q = world.daily("Q", HARD, statId = body.id)
        world.completeOk(q.id, nov(29))
        world.completeOk(q.id, dec(1))
        world.completeOk(q.id, dec(3))
        world.completeOk(q.id, dec(5))
        val detail = QuestDetails.build(world.data, q.id, dec(5))!!
        assertEquals(body, detail.stat)
        assertEquals(CardState.DONE_TODAY, detail.state)
        assertFalse(detail.readOnly)
        assertEquals(DueStatus.None, detail.dueStatus)
        assertEquals(4, detail.totalCompletions)
        assertEquals(120, detail.totalXp)
        assertEquals(listOf(true, false, true, false, true, false, true), detail.last7Days)
        assertFalse(QuestDetails.build(world.data, q.id, dec(6))!!.last7Days.last())
        assertEquals(30, detail.nextCompleteXp)
        assertNull(detail.weekly)
        assertNull(detail.main)
        assertTrue(detail.steps.isEmpty())
        assertNull(detail.clearBonusPreview)
        assertNull(QuestDetails.build(world.data, 999, dec(5)))
    }

    @Test
    fun R6_2_detail_weeklyGoalWeeks() {
        val world = World()
        val w = world.weekly("W", target = 1)
        world.completeOk(w.id, nov(24))
        world.completeOk(w.id, dec(1))
        world.completeOk(w.id, dec(8))
        val detail = QuestDetails.build(world.data, w.id, dec(9))!!
        assertEquals(3, detail.weeklyGoalWeeks)
        assertEquals(WeeklyProgress(1, 1, true), detail.weekly)
        assertEquals(CardState.LOCKED_DONE, detail.state)
        assertEquals(3 * 20 + 3 * 5, detail.totalXp)
    }

    @Test
    fun R6_4_detail_mainStepStatesAndBonusPreview() {
        val world = World()
        val q = world.main("Q", listOf("A", "B", "C"), due = dec(10))
        world.completeOk(q.id, nov(30), world.stepId(q.id, "A"))
        world.completeOk(q.id, dec(5), world.stepId(q.id, "C"))
        val detail = QuestDetails.build(world.data, q.id, dec(5))!!
        assertEquals(
            listOf("A" to StepState.LOCKED, "B" to StepState.TODO, "C" to StepState.DONE_TODAY),
            detail.steps.map { it.step.title to it.state },
        )
        assertEquals(listOf(nov(30), null, dec(5)), detail.steps.map { it.doneDate })
        assertEquals(60, detail.clearBonusPreview)
        assertEquals(40, detail.stepXpTotal)
        assertNull(detail.clearBonusXp)
        assertEquals(DueStatus.DueIn(5), detail.dueStatus)
        assertEquals("B", detail.main?.nextStep?.title)
        assertEquals("C", detail.main?.todayStep?.title)

        world.completeOk(q.id, dec(5))
        val cleared = QuestDetails.build(world.data, q.id, dec(5))!!
        assertEquals(60, cleared.clearBonusXp)
        assertNull(cleared.clearBonusPreview)
        assertEquals(DueStatus.None, cleared.dueStatus)
        assertEquals(dec(5), cleared.finishedDate)
        assertEquals(120, cleared.totalXp)
        assertTrue(QuestDetails.build(world.data, q.id, dec(6))!!.readOnly)
    }
}
