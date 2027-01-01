package com.mctech.learnit.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.mctech.learnit.LearnitApp
import com.mctech.learnit.knowledges.data.Repository
import com.mctech.learnit.knowledges.data.Schedule
import com.mctech.learnit.words.domain.DayClock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.flow.first

/** Daily reminder alarms. */
object Reminders {
    private const val PREFS = "reminders"
    private const val EXTRA_KIND = "kind"

    /** Restores alarms after launch, reboot or clock change. */
    suspend fun scheduleAll(context: Context) {
        ReminderKind.entries.forEach { schedule(context, it, config(context, it)) }
    }

    /** A passed time starts tomorrow. */
    fun onConfigChanged(context: Context, kind: ReminderKind, config: ReminderConfig) {
        setHandledNow(context, kind)
        schedule(context, kind, config)
    }

    /** Shows the reminder and plans the next. */
    suspend fun fire(context: Context, kind: ReminderKind) {
        val config = config(context, kind)
        setHandledNow(context, kind)
        schedule(context, kind, config)
        if (config.on) content(context, kind)?.let { ReminderNotifications.show(context, kind, it) }
    }

    fun kindOf(intent: Intent): ReminderKind? =
        ReminderKind.entries.firstOrNull { it.name == intent.getStringExtra(EXTRA_KIND) }

    private fun schedule(context: Context, kind: ReminderKind, config: ReminderConfig) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = PendingIntent.getBroadcast(
            context,
            kind.ordinal,
            Intent(context, ReminderReceiver::class.java).putExtra(EXTRA_KIND, kind.name),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        am.cancel(pi)
        if (!config.on) return
        val zone = ZoneId.systemDefault()
        val at = config.nextAt(LocalDateTime.now(), handledAt(context, kind, zone))
        val millis = at.atZone(zone).toInstant().toEpochMilli()
        // Inexact only if exact is denied.
        if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
        }
    }

    private suspend fun config(context: Context, kind: ReminderKind): ReminderConfig = when (kind) {
        ReminderKind.KNOWLEDGES -> Repository(context).loadSettings().reminder
        ReminderKind.WORDS -> container(context).settings.settings.first().wordsReminder
    }

    private suspend fun content(context: Context, kind: ReminderKind): ReminderContent? = when (kind) {
        ReminderKind.KNOWLEDGES -> {
            val data = Repository(context).load()
            knowledgesReminder(Schedule.pending(Schedule.buildIndex(data), LocalDate.now()), data.categories)
        }
        ReminderKind.WORDS -> wordsReminder(container(context).repository.observeDecks(DayClock.today()).first())
    }

    private fun container(context: Context) = (context.applicationContext as LearnitApp).container

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun setHandledNow(context: Context, kind: ReminderKind) {
        prefs(context).edit().putLong(kind.name, System.currentTimeMillis()).apply()
    }

    private fun handledAt(context: Context, kind: ReminderKind, zone: ZoneId): LocalDateTime {
        // First run after an update
        if (!prefs(context).contains(kind.name)) setHandledNow(context, kind)
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(prefs(context).getLong(kind.name, 0L)), zone)
    }
}
