package io.github.gemini25.questlog.core.rules

import io.github.gemini25.questlog.core.model.QuestType
import io.github.gemini25.questlog.core.model.XpEventKind.BONUS_DAY_FIRST
import io.github.gemini25.questlog.core.model.XpEventKind.ONCE_DONE
import io.github.gemini25.questlog.core.testing.World
import io.github.gemini25.questlog.core.testing.dec
import io.github.gemini25.questlog.core.testing.nov
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OnceQuestTest {
    @Test
    fun R6_3_overdueOnce_staysInOnceSection_fullXp_thenLeavesBoard() {
        val world = World()
        val q = world.once("Q", due = dec(3))
        assertEquals(DueStatus.Overdue(2), QuestRules.dueStatus(q.dueDate, dec(5)))
        assertEquals(CardTag.Due(DueStatus.Overdue(2)), world.card(dec(5), q.id)?.tag)
        assertTrue(world.board(dec(5)).sections.single().kind == BoardSectionKind.ONCE)

        assertEquals(
            listOf(ONCE_DONE to 20, BONUS_DAY_FIRST to 10),
            world.completeOk(q.id, dec(5)).map { it.kind to it.xp },
        )
        assertEquals(CardState.DONE_TODAY, world.card(dec(5), q.id)?.state)
        assertNull(world.card(dec(6), q.id))

        val untouched = World()
        val p = untouched.once("P", due = dec(3))
        assertTrue(QuestRules.isStale(p, untouched.ledger, dec(11)))
        assertEquals(listOf(p.id), untouched.board(dec(11)).staleCards.map { it.quest.id })
        assertFalse(QuestRules.isStale(p, untouched.ledger, dec(10)))
        assertEquals(BoardSectionKind.ONCE, untouched.board(dec(10)).sections.single().kind)
    }

    @Test
    fun R6_3_completingStaleCard_keepsItInStaleBucketForTheDay() {
        val world = World()
        val q = world.once("Q", due = nov(30))
        assertEquals(DueStatus.Overdue(8), QuestRules.dueStatus(q.dueDate, dec(8)))
        assertEquals(CardState.TODO, world.board(dec(8)).staleCards.single().state)
        world.completeOk(q.id, dec(8))
        val board = world.board(dec(8))
        assertTrue(board.sections.isEmpty())
        assertEquals(listOf(q.id to CardState.DONE_TODAY), board.staleCards.map { it.quest.id to it.state })
        assertNull(world.card(dec(9), q.id))
    }

    @Test
    fun R6_3_alreadyFinishedOnce_cannotBeCompletedAgainOnAnyDay() {
        val world = World()
        val q = world.once("Q")
        world.completeOk(q.id, dec(4))
        assertEquals(CompleteRejection.ALREADY_FINISHED, world.completeRejected(q.id, dec(4)))
        assertEquals(CompleteRejection.ALREADY_FINISHED, world.completeRejected(q.id, dec(5)))
    }

    @Test
    fun R17_finishedOnce_movesToFinishedListAndFreesSlotImmediately() {
        val world = World()
        val q = world.once("Q")
        repeat(29) { world.once("filler$it") }
        assertFalse(EditRules.canCreate(world.data, QuestType.ONCE))
        world.completeOk(q.id, dec(5))
        assertTrue(EditRules.canCreate(world.data, QuestType.ONCE))
        val lists = QuestListing.build(world.data, dec(5))
        assertEquals(listOf(q.id), lists.finished.map { it.quest.id })
        assertEquals(29, lists.active.getValue(QuestType.ONCE).size)
        assertEquals(CardState.DONE_TODAY, world.card(dec(5), q.id)?.state)
        assertFalse(QuestDetails.build(world.data, q.id, dec(5))!!.readOnly)
        assertTrue(QuestDetails.build(world.data, q.id, dec(6))!!.readOnly)
    }
}
