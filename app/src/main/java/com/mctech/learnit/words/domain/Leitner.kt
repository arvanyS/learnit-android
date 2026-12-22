package com.mctech.learnit.words.domain

import java.time.LocalDate
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow

/** Leitner rules. */
object Leitner {
    const val LEARNED = 0
    const val DEFAULT_BOX_COUNT = 8
    const val MAX_BOX_COUNT = 15

    fun intervalDays(box: Int): Long = 1L shl (box - 1).coerceIn(0, 30)

    fun isScheduled(box: Int, day: Long, startDay: Long): Boolean =
        Math.floorMod(day - startDay, intervalDays(box)) == 0L

    fun nextScheduledAfter(box: Int, day: Long, startDay: Long): Long {
        val interval = intervalDays(box)
        val k = Math.floorDiv(day - startDay, interval) + 1
        return startDay + k * interval
    }

    fun nextScheduledOnOrAfter(box: Int, day: Long, startDay: Long): Long =
        if (isScheduled(box, day, startDay)) day else nextScheduledAfter(box, day, startDay)

    fun targetBox(currentBox: Int, correct: Boolean, boxCount: Int): Int = when {
        !correct -> 1
        currentBox >= boxCount -> LEARNED
        else -> currentBox + 1
    }

    /** Due day after a move. */
    fun dueDayAfterMove(box: Int, today: Long, startDay: Long): Long = when (box) {
        LEARNED -> 0L
        1 -> today + 1
        else -> nextScheduledAfter(box, today, startDay)
    }

    fun intervalLabel(box: Int): String {
        val d = intervalDays(box)
        return if (d == 1L) "Every day" else "Every $d days"
    }

    fun boxName(box: Int): String = if (box == LEARNED) "Learned" else "Box $box"
}

object DayClock {
    fun today(): Long = LocalDate.now().toEpochDay()

    /** Today, re-emitted at midnight. */
    fun todayFlow(): Flow<Long> = flow {
        while (true) {
            emit(today())
            delay(15_000)
        }
    }.distinctUntilChanged()
}
