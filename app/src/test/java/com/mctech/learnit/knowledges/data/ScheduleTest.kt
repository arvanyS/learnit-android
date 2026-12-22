package com.mctech.learnit.knowledges.data

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleTest {
    private val d0 = LocalDate.of(2026, 11, 1)
    private fun iso(n: Long) = d0.plusDays(n).toString()

    @Test
    fun firstRoundHasLearningDayAndEightReviews() {
        val marks = Schedule.marks(StudySet(1, "A", 0, iso(0)))
        assertEquals(9, marks.size)
        assertEquals(ItemKind.LEARN, marks.first().kind)
        assertEquals(listOf(1L, 3, 7, 15, 30, 60, 120, 240), marks.drop(1).map { it.date.toEpochDay() - d0.toEpochDay() })
        assertTrue(marks.all { it.current })
    }

    @Test
    fun forgettingStartsANewRoundAndKeepsHistory() {
        // Forgot +3; restarted on day 5.
        val set = StudySet(
            1, "A", 0, iso(0),
            cycleStart = iso(5),
            pastCycles = listOf(PastCycle(iso(0), iso(3))),
            results = mapOf(iso(1) to RESULT_OK, iso(3) to RESULT_FAIL),
        )
        val marks = Schedule.marks(set)
        val old = marks.filter { !it.current }
        assertEquals(listOf(iso(0), iso(1), iso(3)), old.map { it.date.toString() })
        assertEquals(Status.FAILED, old.last().status)
        val cur = marks.filter { it.current }
        assertEquals(8, cur.size) // no second learning day
        assertEquals(LocalDate.parse(iso(6)), cur.first().date)
        assertTrue(cur.all { it.round == 2 })
    }

    @Test
    fun overdueShowsOnlyLatestMissedPerSet() {
        val set = StudySet(1, "A", 0, iso(0))
        val data = AppData(sets = listOf(set), trackSince = iso(0))
        val today = d0.plusDays(10) // +1, +3, +7 all missed
        val od = Schedule.overdue(data, today)
        assertEquals(1, od.size)
        assertEquals(7, od.single().offset)
    }

    @Test
    fun overdueIgnoresOlderWhenLaterIsMarked() {
        val set = StudySet(1, "A", 0, iso(0), results = mapOf(iso(7) to RESULT_OK))
        val data = AppData(sets = listOf(set), trackSince = iso(0))
        assertTrue(Schedule.overdue(data, d0.plusDays(10)).isEmpty())
    }

    @Test
    fun overdueRespectsTrackSince() {
        val set = StudySet(1, "A", 0, iso(0))
        val data = AppData(sets = listOf(set), trackSince = iso(9))
        assertTrue(Schedule.overdue(data, d0.plusDays(10)).isEmpty())
    }

    @Test
    fun masteredAfterLastReviewRemembered() {
        val set = StudySet(1, "A", 0, iso(0), results = mapOf(iso(240) to RESULT_OK))
        assertTrue(Schedule.isMastered(set))
        assertFalse(Schedule.isMastered(set.copy(results = emptyMap())))
    }

    @Test
    fun streakSkipsEmptyDaysAndTolerantOfUnfinishedToday() {
        val set = StudySet(1, "A", 0, iso(0), results = mapOf(iso(1) to RESULT_OK, iso(3) to RESULT_FAIL))
        val data = AppData(sets = listOf(set), trackSince = iso(0))
        val idx = Schedule.buildIndex(data)
        val st = Schedule.stats(data, idx, d0.plusDays(5))
        assertEquals(2, st.streak)
        assertEquals(50, st.recall)
    }
}
