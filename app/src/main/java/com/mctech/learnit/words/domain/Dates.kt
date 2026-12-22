package com.mctech.learnit.words.domain

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

object Dates {
    private val L = Locale.ENGLISH
    private val shortFmt = DateTimeFormatter.ofPattern("EEE, MMM d", L)
    private val shortYearFmt = DateTimeFormatter.ofPattern("MMM d, yyyy", L)
    private val monthDayFmt = DateTimeFormatter.ofPattern("MMMM d", L)
    private val monthDayYearFmt = DateTimeFormatter.ofPattern("MMMM d, yyyy", L)

    private fun thisYear(d: LocalDate) = d.year == LocalDate.now().year

    fun short(day: Long): String =
        LocalDate.ofEpochDay(day).let { (if (thisYear(it)) shortFmt else shortYearFmt).format(it) }

    fun relative(day: Long, today: Long): String = when (day - today) {
        0L -> "Today"
        1L -> "Tomorrow"
        -1L -> "Yesterday"
        else -> short(day)
    }

    /** "Today" or the weekday name. */
    fun dayTitle(day: Long, today: Long): String =
        if (day - today in -1L..1L) relative(day, today)
        else LocalDate.ofEpochDay(day).dayOfWeek.getDisplayName(TextStyle.FULL, L)

    /** "December 13" (+ year). */
    fun monthDay(day: Long): String =
        LocalDate.ofEpochDay(day).let { if (thisYear(it)) monthDayFmt.format(it) else monthDayYearFmt.format(it) }
}
