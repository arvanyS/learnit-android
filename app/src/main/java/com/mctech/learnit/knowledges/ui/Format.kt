package com.mctech.learnit.knowledges.ui

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

object Dates {
    private val L = Locale.ENGLISH
    private val fullFmt = DateTimeFormatter.ofPattern("EEEE, MMMM d", L)
    private val fullYearFmt = DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy", L)
    private val shortFmt = DateTimeFormatter.ofPattern("EEE, MMM d", L)
    private val shortYearFmt = DateTimeFormatter.ofPattern("MMM d, yyyy", L)
    private val tinyFmt = DateTimeFormatter.ofPattern("MMM d", L)

    fun full(d: LocalDate): String =
        if (d.year == LocalDate.now().year) fullFmt.format(d) else fullYearFmt.format(d)

    fun short(d: LocalDate): String =
        if (d.year == LocalDate.now().year) shortFmt.format(d) else shortYearFmt.format(d)

    fun tiny(d: LocalDate): String =
        if (d.year == LocalDate.now().year) tinyFmt.format(d) else shortYearFmt.format(d)

    fun relative(d: LocalDate, today: LocalDate): String = when (ChronoUnit.DAYS.between(today, d)) {
        0L -> "Today"
        1L -> "Tomorrow"
        -1L -> "Yesterday"
        else -> short(d)
    }

    /** "in 3 days", "today" … */
    fun distance(d: LocalDate, today: LocalDate): String {
        val n = ChronoUnit.DAYS.between(today, d)
        return when {
            n == 0L -> "today"
            n == 1L -> "tomorrow"
            n == -1L -> "yesterday"
            n > 0 -> "in $n days"
            else -> "${-n} days ago"
        }
    }

    private val monthDayFmt = DateTimeFormatter.ofPattern("MMMM d", L)
    private val monthDayYearFmt = DateTimeFormatter.ofPattern("MMMM d, yyyy", L)

    /** "December 14" (+ year). */
    fun monthDay(d: LocalDate): String =
        if (d.year == LocalDate.now().year) monthDayFmt.format(d) else monthDayYearFmt.format(d)

    /** "Today" or weekday. */
    fun dayTitle(d: LocalDate, today: LocalDate): String = when (ChronoUnit.DAYS.between(today, d)) {
        0L, 1L, -1L -> relative(d, today)
        else -> d.dayOfWeek.getDisplayName(TextStyle.FULL, L)
    }
}
