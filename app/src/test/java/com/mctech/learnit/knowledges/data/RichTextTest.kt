package com.mctech.learnit.knowledges.data

import org.junit.Assert.assertEquals
import org.junit.Test

class RichTextTest {
    @Test
    fun marksRoundTrip() {
        val marks = listOf(TextMark(0, 3, b = true), TextMark(5, 8, color = 0xFFE53935, size = 1.25f))
        val styles = RichText.styles("abcdefghij", marks)
        assertEquals(marks, RichText.marks(styles))
    }

    @Test
    fun adjacentEqualRunsMerge() {
        val styles = RichText.styles("abcdef", listOf(TextMark(0, 2, i = true), TextMark(2, 4, i = true)))
        assertEquals(listOf(TextMark(0, 4, i = true)), RichText.marks(styles))
    }

    @Test
    fun trimShiftsMarks() {
        val (text, marks) = RichText.trim("  hello world \n", listOf(TextMark(2, 7, b = true)))
        assertEquals("hello world", text)
        assertEquals(listOf(TextMark(0, 5, b = true)), marks)
    }

    @Test
    fun blankTrimsToEmpty() {
        assertEquals("" to emptyList<TextMark>(), RichText.trim("  \n ", listOf(TextMark(0, 2, u = true))))
    }

    @Test
    fun itemsTakeCategoryColor() {
        val d = AppData(
            categories = listOf(Category(1, "Math", "➗", 0xFF6FD9F7)),
            sets = listOf(
                StudySet(2, "a", 0xFF000000, "2026-12-01", categoryId = 1),
                StudySet(3, "b", 0xFF000000, "2026-12-01"),
            ),
        ).withCategoryDefaults()
        assertEquals(0xFF6FD9F7, d.sets[0].color)
        assertEquals(NO_CATEGORY_COLOR, d.sets[1].color)
    }
}

class ReviewCountTest {
    private val cat = Category(1, "Lang", "🌍", 0xFF6FD9F7, reviews = 10)

    @Test
    fun setsFollowCategoryUnlessOwn() {
        val d = AppData(
            categories = listOf(cat),
            sets = listOf(
                StudySet(2, "a", 0, "2026-01-01", categoryId = 1),
                StudySet(3, "b", 0, "2026-01-01", categoryId = 1, ownReviews = 12),
                StudySet(4, "c", 0, "2026-01-01"),
            ),
        ).withCategoryDefaults()
        assertEquals(listOf(10, 12, 8), d.sets.map { it.reviewCount })
    }

    @Test
    fun extraOffsetsDouble() {
        assertEquals(listOf(480, 960, 1920, 3840), Schedule.offsets(12).drop(8))
        assertEquals(8, Schedule.offsets(3).size) // clamped to the minimum
    }

    @Test
    fun masteredNeedsLastExtraReview() {
        val start = java.time.LocalDate.parse("2020-01-01")
        val d = AppData(
            categories = listOf(cat),
            sets = listOf(
                StudySet(2, "a", 0, start.toString(), categoryId = 1,
                    results = mapOf(start.plusDays(240).toString() to RESULT_OK)),
            ),
        ).withCategoryDefaults()
        val set = d.sets.single()
        assertEquals(false, Schedule.isMastered(set))
        val marks = Schedule.marks(set).filter { it.kind == ItemKind.REVIEW }
        assertEquals(10, marks.size)
        assertEquals(true, marks.last().isLastReview)
        assertEquals(960, marks.last().offset)
        val done = set.copy(results = set.results + (start.plusDays(960).toString() to RESULT_OK))
        assertEquals(true, Schedule.isMastered(done))
    }
}
