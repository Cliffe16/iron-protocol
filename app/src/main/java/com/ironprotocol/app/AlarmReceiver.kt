package com.ironprotocol.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Fires for rest ends, reminders, re-pings, snoozes and +15s. Not exported. */
class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val kind = intent.getStringExtra("kind")
        val slot = intent.getIntExtra("slot", 0)
        val total = intent.getIntExtra("total", 0)
        when (intent.action) {
            IronAlarms.ACTION_REST -> {
                val (title, text) = IronAlarms.takeRest(context)
                IronNotifications.cancelCountdown(context)
                // With the app on screen, the page beeps and vibrates itself
                if (!MainActivity.isVisible) IronNotifications.restDone(context, title, text)
            }
            IronAlarms.ACTION_REST_ADD -> IronAlarms.addRest(context, 15)
            IronAlarms.ACTION_REMINDER -> {
                if (kind == null) return
                IronNotifications.reminder(context, kind, 0, slot, total)
                IronAlarms.scheduleReping(context, kind, 1, slot, total)
                IronAlarms.rescheduleReminders(context)
            }
            IronAlarms.ACTION_SNOOZE -> if (kind != null) IronAlarms.snooze(context, kind, slot, total)
            IronAlarms.ACTION_SNOOZE_DUE -> {
                if (kind == null) return
                IronNotifications.reminder(context, kind, 0, slot, total)
                IronAlarms.scheduleReping(context, kind, 1, slot, total)
            }
            IronAlarms.ACTION_REPING -> {
                if (kind == null) return
                // Opened or swiped away since: stop. Otherwise ping again, up to 3 times (1 for GtG).
                if (!IronNotifications.isShowing(context, kind)) return
                val ping = intent.getIntExtra("ping", 1)
                IronNotifications.reminder(context, kind, ping, slot, total)
                IronAlarms.scheduleReping(context, kind, ping + 1, slot, total)
            }
        }
    }
}

/** Alarms are cleared on reboot, app update and clock changes; set the reminders again. */
class RescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action in ALLOWED_ACTIONS) {
            IronAlarms.rescheduleReminders(context)
        }
    }

    private companion object {
        val ALLOWED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED
        )
    }
}
