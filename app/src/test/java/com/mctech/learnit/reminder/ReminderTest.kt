package com.mctech.learnit.reminder

import com.mctech.learnit.knowledges.data.AppData
import com.mctech.learnit.knowledges.data.Category
import com.mctech.learnit.knowledges.data.ManualReview
import com.mctech.learnit.knowledges.data.Schedule
import com.mctech.learnit.knowledges.data.StudySet
import com.mctech.learnit.words.data.DeckEntity
import com.mctech.learnit.words.data.DeckWithStats
import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReminderTest {
    private val day = LocalDate.of(2027, 1, 1)
    private val config = ReminderConfig(on = true, hour = 20, minute = 0)
    private fun at(h: Int, m: Int = 0, d: LocalDate = day): LocalDateTime = d.atTime(h, m)

    @Test
    fun alarmIsTodayBeforeTheTime() =
        assertEquals(at(20), config.nextAt(at(9), lastHandled = at(20, d = day.minusDays(1))))

    @Test
    fun alarmIsTomorrowOnceHandled() =
        assertEquals(at(20, d = day.plusDays(1)), config.nextAt(at(20, 5), lastHandled = at(20)))

    @Test
    fun missedAlarmFiresNow() =
        assertEquals(at(21), config.nextAt(at(21), lastHandled = at(20, d = day.minusDays(1))))

    @Test
    fun knowledgesRowsFollowCategoryOrder() {
        val cats = listOf(Category(1, "Math", "➗", 1), Category(2, "German", "🇩🇪", 2))
        val data = AppData(
            sets = listOf(
                StudySet(3, "A", 0, day.minusDays(1).toString(), categoryId = 2),
                StudySet(4, "B", 0, day.toString(), categoryId = 2),
                StudySet(5, "C", 0, day.minusDays(3).toString(), categoryId = 1),
            ),
            manualReviews = listOf(ManualReview(6, "D", 0, day.toString())),
            categories = cats,
        )
        val c = knowledgesReminder(Schedule.pending(Schedule.buildIndex(data), day), cats)!!
        assertEquals("3 reviews and 1 new today", c.title)
        assertEquals(listOf("Math", "German", "Uncategorized"), c.rows.map { it.name })
        assertEquals("1 review" to "+1 new", c.rows[1].pill to c.rows[1].detail)
        assertNull(knowledgesReminder(emptyList(), cats))
    }

    @Test
    fun wordsRowsShowDueAndTopBox() {
        fun deck(name: String, due: Int, box: Int) =
            DeckWithStats(DeckEntity(1, name, "📚", 0, 8, 0, 0), 50, 0, due, box, 8)
        val c = wordsReminder(listOf(deck("English", 2, 1), deck("French", 0, 0), deck("German", 9, 5)))!!
        assertEquals("11 words due today", c.title)
        assertEquals(listOf("German" to "Box 5", "English" to "Box 1"), c.rows.map { it.name to it.pill })
        assertNull(wordsReminder(listOf(deck("French", 0, 0))))
    }
}
