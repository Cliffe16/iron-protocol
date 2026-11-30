package com.ironprotocol.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Fires for rest ends and reminders scheduled by IronAlarms. Not exported. */
class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            IronAlarms.ACTION_REST -> {
                val (title, text) = IronAlarms.takeRest(context)
                IronNotifications.cancelCountdown(context)
                // With the app on screen, the page beeps and vibrates itself
                if (!MainActivity.isVisible) IronNotifications.restDone(context, title, text)
            }
            IronAlarms.ACTION_REMINDER -> {
                val kind = intent.getStringExtra("kind") ?: return
                IronNotifications.reminder(context, kind)
                IronAlarms.rescheduleReminders(context)
            }
        }
    }
}

/** Alarms are cleared on reboot, app update and clock changes; set the reminders again. */
class RescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        IronAlarms.rescheduleReminders(context)
    }
}
