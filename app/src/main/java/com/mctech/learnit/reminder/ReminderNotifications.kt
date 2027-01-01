package com.mctech.learnit.reminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.mctech.learnit.MainActivity
import com.mctech.learnit.R
import com.mctech.learnit.ui.theme.BrandStart
import com.mctech.learnit.ui.theme.forWhiteText

/** Builds the reminder notifications. */
object ReminderNotifications {
    private const val MAX_ROWS = 5

    fun canNotify(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    fun show(context: Context, kind: ReminderKind, content: ReminderContent) {
        if (!canNotify(context)) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = channel(context, kind)
        nm.createNotificationChannel(channel)
        val open = PendingIntent.getActivity(
            context,
            kind.ordinal,
            Intent(context, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_OPEN, kind.name)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val n = NotificationCompat.Builder(context, channel.id)
            .setSmallIcon(R.drawable.ic_stat_learnit)
            .setContentTitle(content.title)
            .setContentText(content.summary)
            .setColor(BrandStart.toArgb())
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomBigContentView(expandedView(context, content))
            .setContentIntent(open)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .build()
        nm.notify(kind.name, 0, n)
    }

    private fun expandedView(context: Context, content: ReminderContent): RemoteViews {
        val root = RemoteViews(context.packageName, R.layout.notification_reminder)
        root.setTextViewText(R.id.title, content.title)
        root.removeAllViews(R.id.rows)
        // Keep room for the "more" line
        val shown = if (content.rows.size > MAX_ROWS) MAX_ROWS - 1 else content.rows.size
        content.rows.take(shown).forEach { root.addView(R.id.rows, rowView(context, it)) }
        val hidden = content.rows.size - shown
        root.setViewVisibility(R.id.more, if (hidden > 0) View.VISIBLE else View.GONE)
        root.setTextViewText(R.id.more, "+$hidden more")
        return root
    }

    private fun rowView(context: Context, row: ReminderRow) =
        RemoteViews(context.packageName, R.layout.notification_reminder_row).apply {
            setTextViewText(R.id.emoji, row.emoji)
            setTextViewText(R.id.name, row.name)
            setTextViewText(R.id.detail, row.detail)
            setTextViewText(R.id.pill, row.pill)
            setInt(R.id.emoji_bg, "setColorFilter", Color(row.color).copy(alpha = 0.35f).toArgb())
            setInt(R.id.pill_bg, "setColorFilter", Color(row.pillColor).forWhiteText().toArgb())
        }

    private fun channel(context: Context, kind: ReminderKind): NotificationChannel {
        val (id, name) = when (kind) {
            ReminderKind.KNOWLEDGES -> "daily_reminder" to R.string.reminder_knowledges
            ReminderKind.WORDS -> "words_reminder" to R.string.reminder_words
        }
        return NotificationChannel(id, context.getString(name), NotificationManager.IMPORTANCE_DEFAULT)
            .apply { description = context.getString(R.string.reminder_channel_desc) }
    }
}
