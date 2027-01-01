package com.mctech.learnit.reminder

import java.time.LocalDateTime
import java.time.LocalTime

/** One reminder per module. */
enum class ReminderKind { KNOWLEDGES, WORDS }

data class ReminderConfig(
    val on: Boolean = false,
    val hour: Int = 20,
    val minute: Int = 0,
) {
    val label: String get() = "%02d:%02d".format(hour, minute)

    /** Next alarm; now if today's was missed. */
    fun nextAt(now: LocalDateTime, lastHandled: LocalDateTime): LocalDateTime {
        val today = now.toLocalDate().atTime(LocalTime.of(hour, minute))
        return when {
            now.isBefore(today) -> today
            lastHandled.isBefore(today) -> now
            else -> today.plusDays(1)
        }
    }
}
