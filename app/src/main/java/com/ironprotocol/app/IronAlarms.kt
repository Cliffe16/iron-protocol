package com.ironprotocol.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.ZonedDateTime

/**
 * Alarms behind the notifications. The page hands over its reminder settings and the end
 * time of each rest; they are kept in SharedPreferences so a reboot can reschedule them.
 */
object IronAlarms {
    const val ACTION_REST = "com.ironprotocol.app.REST_DONE"
    const val ACTION_REST_ADD = "com.ironprotocol.app.REST_ADD"
    const val ACTION_REMINDER = "com.ironprotocol.app.REMINDER"
    const val ACTION_REPING = "com.ironprotocol.app.REPING"
    const val ACTION_SNOOZE = "com.ironprotocol.app.SNOOZE"
    const val ACTION_SNOOZE_DUE = "com.ironprotocol.app.SNOOZE_DUE"

    /** An ignored reminder pings again this many times, this far apart. */
    const val REPINGS = 3
    private const val REPING_MS = 10 * 60_000L
    private const val SNOOZE_MS = 10 * 60_000L

    private const val PREFS = "iron_alarms"
    private const val RC_REST = 10
    private const val RC_REMINDER_BASE = 20
    private const val RC_REPING_BASE = 30
    private const val RC_SNOOZE_BASE = 60
    private val KINDS = IronNotifications.KINDS

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private fun alarms(ctx: Context) = ctx.getSystemService(AlarmManager::class.java)

    /** Android 12+ needs the user's OK for on-time alarms; without it, rests use a looser alarm. */
    fun canExact(ctx: Context) =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms(ctx).canScheduleExactAlarms()

    private fun pending(
        ctx: Context,
        action: String,
        requestCode: Int,
        kind: String? = null,
        ping: Int = 0,
        slot: Int = 0,
        total: Int = 0
    ): PendingIntent {
        val intent = Intent(ctx, AlarmReceiver::class.java).setAction(action)
        if (kind != null) intent.putExtra("kind", kind)
        intent.putExtra("ping", ping)
        if (slot > 0) intent.putExtra("slot", slot)
        if (total > 0) intent.putExtra("total", total)
        return PendingIntent.getBroadcast(ctx, requestCode, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    // --- Rest timer ---

    fun scheduleRest(ctx: Context, endAt: Long, title: String, text: String) {
        prefs(ctx).edit().putLong("restEnd", endAt).putString("restTitle", title).putString("restText", text).apply()
        val pi = pending(ctx, ACTION_REST, RC_REST)
        if (canExact(ctx)) {
            alarms(ctx).setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endAt, pi)
        } else {
            alarms(ctx).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endAt, pi)
        }
    }

    fun cancelRest(ctx: Context) {
        alarms(ctx).cancel(pending(ctx, ACTION_REST, RC_REST))
        prefs(ctx).edit().remove("restEnd").apply()
        IronNotifications.cancelRestNotifications(ctx)
    }

    /** +15s from the lock-screen countdown: moves the alarm and the countdown. */
    fun addRest(ctx: Context, seconds: Int) {
        val (end, title, text) = activeRest(ctx) ?: return
        val newEnd = end + seconds * 1000L
        scheduleRest(ctx, newEnd, title, text)
        IronNotifications.countdown(ctx, newEnd, title, text)
    }

    /** The rest still running, as (end time, title, text), or null. */
    fun activeRest(ctx: Context): Triple<Long, String, String>? {
        val p = prefs(ctx)
        val end = p.getLong("restEnd", 0L)
        if (end <= System.currentTimeMillis()) return null
        return Triple(end, p.getString("restTitle", null) ?: "Rest over", p.getString("restText", null) ?: "")
    }

    /** Title and text of the rest that just ended; clears it. */
    fun takeRest(ctx: Context): Pair<String, String> {
        val p = prefs(ctx)
        val result = (p.getString("restTitle", null) ?: "Rest over") to (p.getString("restText", null) ?: "")
        p.edit().remove("restEnd").apply()
        return result
    }

    // --- Reminders ---

    fun saveReminders(ctx: Context, json: String) {
        prefs(ctx).edit().putString("reminders", json).apply()
        rescheduleReminders(ctx)
    }

    private fun config(ctx: Context) =
        prefs(ctx).getString("reminders", null)?.let { runCatching { JSONObject(it) }.getOrNull() }

    /** Today's session for a reminder, as (title, detail), from the labels the page sends. */
    fun todayLabel(ctx: Context, kind: String): Pair<String, String>? {
        val labels = config(ctx)?.optJSONObject(kind)?.optJSONArray("labels") ?: return null
        val item = labels.optJSONArray(ZonedDateTime.now().dayOfWeek.value % 7) ?: return null
        val title = item.optString(0)
        return if (title.isBlank()) null else title to item.optString(1)
    }

    /** Sets (or clears) the next alarm for each reminder. Runs after each one fires and after a reboot. */
    fun rescheduleReminders(ctx: Context) {
        val config = config(ctx)
        KINDS.forEachIndexed { i, kind ->
            val pi = pending(ctx, ACTION_REMINDER, RC_REMINDER_BASE + i, kind)
            alarms(ctx).cancel(pi)
            val cfg = config?.optJSONObject(kind)
            if (cfg == null || !cfg.optBoolean("on")) {
                cancelRepings(ctx, kind)
                return@forEachIndexed
            }
            if (kind == "gtg" && cfg.optString("skipDate") == ZonedDateTime.now().toLocalDate().toString()) {
                cancelRepings(ctx, kind)
                IronNotifications.cancelReminder(ctx, kind)
            }
            val (next, slot, total) = nextAlarm(kind, cfg) ?: return@forEachIndexed
            val armed = pending(ctx, ACTION_REMINDER, RC_REMINDER_BASE + i, kind, slot = slot, total = total)
            // A few minutes late is fine for a reminder, so no exact alarm needed
            alarms(ctx).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, armed)
        }
    }

    /** Next ping of an ignored reminder, 10 minutes on; GtG nudges once so 5 daily sets stay polite. */
    fun scheduleReping(ctx: Context, kind: String, ping: Int, slot: Int = 0, total: Int = 0) {
        val maxPings = if (kind == "gtg") 1 else REPINGS
        if (ping > maxPings) return
        val pi = pending(ctx, ACTION_REPING, RC_REPING_BASE + KINDS.indexOf(kind), kind, ping, slot, total)
        alarms(ctx).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + REPING_MS, pi)
    }

    fun cancelRepings(ctx: Context, kind: String) {
        alarms(ctx).cancel(pending(ctx, ACTION_REPING, RC_REPING_BASE + KINDS.indexOf(kind), kind))
    }

    /** Snooze: the reminder goes away and comes back in 10 minutes (then re-pings as usual). */
    fun snooze(ctx: Context, kind: String, slot: Int = 0, total: Int = 0) {
        cancelRepings(ctx, kind)
        IronNotifications.cancelReminder(ctx, kind)
        val pi = pending(ctx, ACTION_SNOOZE_DUE, RC_SNOOZE_BASE + KINDS.indexOf(kind), kind, slot = slot, total = total)
        alarms(ctx).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + SNOOZE_MS, pi)
    }

    private fun parseTime(raw: String, fallbackHour: Int = 7): Pair<Int, Int> {
        val parts = raw.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: fallbackHour
        val minute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
        return hour to minute
    }

    /** Returns (trigger epoch ms, slot 1..N or 0, total slots or 0). */
    private fun nextAlarm(kind: String, cfg: JSONObject): Triple<Long, Int, Int>? {
        val now = ZonedDateTime.now()
        // JavaScript weekdays sent by the page: 0 = Sunday ... 6 = Saturday
        val days = cfg.optJSONArray("days")
            ?.let { a -> (0 until a.length()).map { a.getInt(it) }.toSet() }
            ?: emptySet()

        if (kind == "gtg") {
            if (days.isEmpty()) return null
            val timesArr = cfg.optJSONArray("times") ?: return null
            val slots = (0 until timesArr.length())
                .map { parseTime(timesArr.optString(it, "09:00"), 9) }
                .distinct()
                .sortedWith(compareBy({ it.first }, { it.second }))
            if (slots.isEmpty()) return null
            val skipDate = cfg.optString("skipDate", "")
            for (dayOffset in 0 until 62) {
                val day = now.plusDays(dayOffset.toLong())
                if (day.dayOfWeek.value % 7 !in days) continue
                if (skipDate.isNotEmpty() && day.toLocalDate().toString() == skipDate) continue
                for (idx in slots.indices) {
                    val (h, m) = slots[idx]
                    val t = day.withHour(h).withMinute(m).withSecond(0).withNano(0)
                    if (t.isAfter(now)) return Triple(t.toInstant().toEpochMilli(), idx + 1, slots.size)
                }
            }
            return null
        }

        val (hour, minute) = parseTime(cfg.optString("time", "07:00"))
        var t = now.withHour(hour).withMinute(minute).withSecond(0).withNano(0)
        if (!t.isAfter(now)) t = t.plusDays(1)

        val weekly = cfg.optString("freq") == "weekly"
        fun fits(z: ZonedDateTime): Boolean = when (kind) {
            "pm" -> z.dayOfWeek.value % 7 in days
            "weigh" -> if (weekly) z.dayOfWeek == DayOfWeek.MONDAY else z.dayOfMonth == 1
            "report" -> z.dayOfMonth == 1
            else -> true
        }
        repeat(62) {
            if (fits(t)) return Triple(t.toInstant().toEpochMilli(), 0, 0)
            t = t.plusDays(1)
        }
        return null
    }
}
