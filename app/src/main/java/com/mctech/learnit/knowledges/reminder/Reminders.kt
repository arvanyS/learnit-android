package com.mctech.learnit.knowledges.reminder

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.mctech.learnit.MainActivity
import com.mctech.learnit.R
import com.mctech.learnit.knowledges.data.AppSettings
import com.mctech.learnit.knowledges.data.Repository
import com.mctech.learnit.knowledges.data.Schedule
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/** Daily reminder notification. */
object Reminders {
    private const val CHANNEL = "daily_reminder"
    private const val NOTIFICATION_ID = 42
    private const val REQUEST = 7

    fun schedule(context: Context, s: AppSettings) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = alarmIntent(context)
        am.cancel(pi)
        if (!s.reminderOn) return
        val now = LocalDateTime.now()
        var at = LocalDateTime.of(LocalDate.now(), LocalTime.of(s.reminderHour, s.reminderMinute))
        if (!at.isAfter(now.plusSeconds(30))) at = at.plusDays(1)
        val millis = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        // Inexact, Doze-friendly.
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
    }

    private fun alarmIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            REQUEST,
            Intent(context, ReminderReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    fun canNotify(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    fun showIfDue(context: Context) {
        val repo = Repository(context)
        val settings = repo.loadSettings()
        if (!settings.reminderOn) return
        val (reviews, learn) = Schedule.pendingToday(repo.load(), LocalDate.now(), settings.showMissed)
        Log.i("Reminders", "due: reviews=$reviews learn=$learn notify=${canNotify(context)}")
        if (reviews == 0 && learn == 0) return
        if (!canNotify(context)) return
        ensureChannel(context)

        val title = when {
            reviews > 0 -> "$reviews ${if (reviews == 1) "review" else "reviews"} waiting today"
            else -> "$learn new ${if (learn == 1) "set" else "sets"} to learn today"
        }
        val text = when {
            reviews > 0 && learn > 0 -> "Plus $learn new to learn. A few minutes keeps it fresh."
            reviews > 0 -> "Tap ✓ if you remember, ✗ to start that one over."
            else -> "Start today's learning sets."
        }
        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_KNOWLEDGES, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_learnit)
            .setContentTitle(title)
            .setContentText(text)
            .setColor(0xFF5B6CFF.toInt())
            .setContentIntent(open)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, n)
        } catch (e: SecurityException) {
            Log.w("Reminders", "notify failed", e)
        }
    }

    private fun ensureChannel(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        if (nm.getNotificationChannel(CHANNEL) != null) return
        val ch = NotificationChannel(
            CHANNEL,
            context.getString(R.string.reminder_channel),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply { description = context.getString(R.string.reminder_channel_desc) }
        nm.createNotificationChannel(ch)
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        runCatching { Reminders.showIfDue(context) }.onFailure { Log.w("Reminders", "reminder failed", it) }
        Reminders.schedule(context, Repository(context).loadSettings())
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Reminders.schedule(context, Repository(context).loadSettings())
    }
}
