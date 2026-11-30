package com.ironprotocol.app

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

/** The app's notification channels and the notifications it posts. */
object IronNotifications {
    private const val CH_REST = "rest_over"
    private const val CH_COUNTDOWN = "rest_countdown"
    private const val CH_REMINDERS = "reminders"

    private const val ID_REST_DONE = 1
    private const val ID_COUNTDOWN = 2
    private const val ID_REMINDER_BASE = 100

    private val REMINDERS = mapOf(
        "am" to ("Morning session" to "Your morning workout is ready."),
        "pm" to ("Evening session" to "Time for tonight’s workout."),
        "weigh" to ("Body scan" to "Step on the scale before eating, then log the scan in Iron Protocol."),
        "report" to ("Monthly report" to "Last month’s report is ready. Open History, then Report.")
    )

    fun ensureChannels(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannels(
            listOf(
                NotificationChannel(CH_REST, "Rest over", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Alerts when a rest or hold ends while the screen is off"
                    enableVibration(true)
                },
                NotificationChannel(CH_COUNTDOWN, "Rest countdown", NotificationManager.IMPORTANCE_LOW).apply {
                    description = "Time left in a rest, on the lock screen"
                    setShowBadge(false)
                },
                NotificationChannel(CH_REMINDERS, "Reminders", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "Workout, body scan and monthly report reminders"
                }
            )
        )
    }

    fun enabled(ctx: Context) = NotificationManagerCompat.from(ctx).areNotificationsEnabled()

    // singleTop in the manifest: tapping brings back the open app instead of restarting it
    private fun openApp(ctx: Context): PendingIntent {
        val intent = Intent(ctx, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        return PendingIntent.getActivity(ctx, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    @SuppressLint("MissingPermission") // checked by enabled()
    private fun post(ctx: Context, id: Int, notification: Notification) {
        if (enabled(ctx)) NotificationManagerCompat.from(ctx).notify(id, notification)
    }

    fun restDone(ctx: Context, title: String, text: String) {
        post(
            ctx, ID_REST_DONE,
            NotificationCompat.Builder(ctx, CH_REST)
                .setSmallIcon(R.drawable.ic_stat_iron)
                .setContentTitle(title)
                .setContentText(text.ifBlank { "Back to your workout." })
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setContentIntent(openApp(ctx))
                .setAutoCancel(true)
                .setTimeoutAfter(10 * 60 * 1000L)
                .build()
        )
    }

    /** Live countdown on the lock screen while the app is in the background. */
    fun countdown(ctx: Context, endAt: Long, doneTitle: String, text: String) {
        post(
            ctx, ID_COUNTDOWN,
            NotificationCompat.Builder(ctx, CH_COUNTDOWN)
                .setSmallIcon(R.drawable.ic_stat_iron)
                .setContentTitle(if (doneTitle == "Hold done") "Holding" else "Resting")
                .setContentText(text)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
                .setWhen(endAt)
                .setShowWhen(true)
                .setOngoing(true)
                .setSilent(true)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setContentIntent(openApp(ctx))
                .setTimeoutAfter((endAt - System.currentTimeMillis()).coerceAtLeast(1000L))
                .build()
        )
    }

    fun cancelCountdown(ctx: Context) {
        NotificationManagerCompat.from(ctx).cancel(ID_COUNTDOWN)
    }

    /** Back in the app or rest cancelled: neither the countdown nor "Rest over" is needed. */
    fun cancelRestNotifications(ctx: Context) {
        val nm = NotificationManagerCompat.from(ctx)
        nm.cancel(ID_COUNTDOWN)
        nm.cancel(ID_REST_DONE)
    }

    fun reminder(ctx: Context, kind: String) {
        val (title, text) = REMINDERS[kind] ?: return
        post(
            ctx, ID_REMINDER_BASE + REMINDERS.keys.indexOf(kind),
            NotificationCompat.Builder(ctx, CH_REMINDERS)
                .setSmallIcon(R.drawable.ic_stat_iron)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setContentIntent(openApp(ctx))
                .setAutoCancel(true)
                .build()
        )
    }
}
