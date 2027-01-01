package com.mctech.learnit.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.mctech.learnit.LearnitApp
import kotlinx.coroutines.launch

/** Fires at the reminder time. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val kind = Reminders.kindOf(intent) ?: return
        runAsync(context) { Reminders.fire(context, kind) }
    }
}

/** Reboot, app update and clock changes. */
class SystemEventReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        runAsync(context) { Reminders.scheduleAll(context) }
    }
}

private fun BroadcastReceiver.runAsync(context: Context, block: suspend () -> Unit) {
    val pending = goAsync()
    (context.applicationContext as LearnitApp).container.appScope.launch {
        try {
            block()
        } catch (e: Exception) {
            Log.w("Reminders", "reminder failed", e)
        } finally {
            pending.finish()
        }
    }
}
