package com.ironprotocol.app

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.AudioAttributes
import android.net.Uri
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap

/**
 * The app's notifications. All share one look: the lime accent, the app icon as the large
 * icon, the Iron Protocol chime, and the session or measure in the title.
 */
object IronNotifications {
    // Channel sounds can't change once created, so the branded channels have new ids
    private const val CH_REST = "rest_over_v2"
    private const val CH_COUNTDOWN = "rest_countdown"
    private const val CH_REMINDERS = "reminders_v2"
    private val OLD_CHANNELS = listOf("rest_over", "reminders")

    private const val ID_REST_DONE = 1
    private const val ID_COUNTDOWN = 2
    private const val ID_REMINDER_BASE = 100

    private const val LIME = 0xFFC6F24E.toInt()
    val KINDS = listOf("am", "pm", "weigh", "report", "gtg")

    // What each reminder opens: the session, the scan form, the report, or logging a GtG set
    private val ACTIONS = mapOf("am" to "start", "pm" to "start", "weigh" to "scan", "report" to "report", "gtg" to "gtg")
    private val ACTION_LABELS = mapOf("start" to "Start session", "scan" to "Log scan", "report" to "Open report", "gtg" to "Log set")

    private fun chime(ctx: Context): Uri = Uri.parse("android.resource://${ctx.packageName}/${R.raw.iron_chime}")

    fun ensureChannels(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        OLD_CHANNELS.forEach { nm.deleteNotificationChannel(it) }
        val sound = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        nm.createNotificationChannels(
            listOf(
                NotificationChannel(CH_REST, "Rest over", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "When a rest or hold ends while the screen is off"
                    setSound(chime(ctx), sound)
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0, 180, 120, 180)
                },
                NotificationChannel(CH_COUNTDOWN, "Rest countdown", NotificationManager.IMPORTANCE_LOW).apply {
                    description = "Time left in a rest, on the lock screen"
                    setShowBadge(false)
                },
                NotificationChannel(CH_REMINDERS, "Reminders", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Sessions, weigh-ins and the monthly report"
                    setSound(chime(ctx), sound)
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0, 180, 120, 180)
                }
            )
        )
    }

    fun enabled(ctx: Context) = NotificationManagerCompat.from(ctx).areNotificationsEnabled()

    // singleTask in the manifest: tapping brings back the open app instead of starting a second one
    fun openApp(ctx: Context, action: String? = null, kind: String? = null): PendingIntent {
        val intent = Intent(ctx, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        if (action != null) intent.putExtra("action", action).putExtra("kind", kind)
        val code = if (action == null) 0 else 50 + KINDS.indexOf(kind)
        return PendingIntent.getActivity(ctx, code, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    private fun broadcast(ctx: Context, action: String, code: Int, kind: String? = null, slot: Int = 0, total: Int = 0): PendingIntent {
        val intent = Intent(ctx, AlarmReceiver::class.java).setAction(action)
        if (kind != null) intent.putExtra("kind", kind)
        if (slot > 0) intent.putExtra("slot", slot)
        if (total > 0) intent.putExtra("total", total)
        return PendingIntent.getBroadcast(ctx, code, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    private fun largeIcon(ctx: Context): Bitmap? =
        ContextCompat.getDrawable(ctx, R.mipmap.ic_launcher)?.toBitmap(128, 128)

    private fun brand(ctx: Context, b: NotificationCompat.Builder) = b
        .setSmallIcon(R.drawable.ic_stat_iron)
        .setLargeIcon(largeIcon(ctx))
        .setColor(LIME)
        // No sub-text: Android already shows the app name in the header

    @SuppressLint("MissingPermission") // checked by enabled()
    private fun post(ctx: Context, id: Int, notification: Notification) {
        if (enabled(ctx)) NotificationManagerCompat.from(ctx).notify(id, notification)
    }

    fun restDone(ctx: Context, title: String, text: String) {
        post(
            ctx, ID_REST_DONE,
            brand(ctx, NotificationCompat.Builder(ctx, CH_REST))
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

    /** Live countdown on the lock screen while the app is in the background, with +15s. */
    fun countdown(ctx: Context, endAt: Long, doneTitle: String, text: String) {
        post(
            ctx, ID_COUNTDOWN,
            brand(ctx, NotificationCompat.Builder(ctx, CH_COUNTDOWN))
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
                .addAction(0, "+15s", broadcast(ctx, IronAlarms.ACTION_REST_ADD, 11))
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

    fun reminderId(kind: String) = ID_REMINDER_BASE + KINDS.indexOf(kind)

    /** Whether this reminder is still in the shade (not opened, not swiped away). */
    fun isShowing(ctx: Context, kind: String): Boolean =
        ctx.getSystemService(NotificationManager::class.java).activeNotifications.any { it.id == reminderId(kind) }

    fun cancelReminder(ctx: Context, kind: String) {
        NotificationManagerCompat.from(ctx).cancel(reminderId(kind))
    }

    /**
     * A reminder, titled with today's session from the page ("Evening · Back & Core").
     * [ping] counts re-pings of an ignored reminder (0 = first).
     */
    fun reminder(ctx: Context, kind: String, ping: Int = 0, slot: Int = 0, total: Int = 0) {
        val label = IronAlarms.todayLabel(ctx, kind)
        val (title, text) = when (kind) {
            "am" -> (if (label != null) "Morning · ${label.first}" else "Morning session") to (label?.second ?: "Your morning session is ready.")
            "pm" -> (if (label != null) "Evening · ${label.first}" else "Evening session") to (label?.second ?: "Time for tonight’s session.")
            "weigh" -> "Weigh-in" to "Step on the scale before eating."
            "report" -> "Monthly report" to "Last month’s report is ready."
            "gtg" -> {
                val baseTitle = label?.first ?: "GtG practice"
                val setTitle = if (slot > 0 && total > 0) "$baseTitle · Set $slot of $total" else baseTitle
                setTitle to (label?.second ?: "Time for a crisp practice set.")
            }
            else -> return
        }
        val action = ACTIONS.getValue(kind)
        post(
            ctx, reminderId(kind),
            brand(ctx, NotificationCompat.Builder(ctx, CH_REMINDERS))
                .setContentTitle(title)
                .setContentText(text)
                // Re-pings replace the same notification and alert again
                .setOnlyAlertOnce(false)
                .setWhen(System.currentTimeMillis())
                .setShowWhen(ping == 0)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(openApp(ctx, action, kind))
                .addAction(0, ACTION_LABELS.getValue(action), openApp(ctx, action, kind))
                .addAction(0, "Snooze 10 min", broadcast(ctx, IronAlarms.ACTION_SNOOZE, 40 + KINDS.indexOf(kind), kind, slot, total))
                .setAutoCancel(true)
                .build()
        )
    }
}
