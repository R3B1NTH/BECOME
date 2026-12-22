package com.example.notifications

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
import com.example.MainActivity
import com.example.R
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

data class SavedReminderSchedule(
    val requestCode: Int,
    val title: String,
    val message: String,
    val category: String,
    val hour: Int,
    val minute: Int,
    val snoozeMinutes: Int
)

object BecomeNotificationHelper {
    const val CHANNEL_REMINDERS = "become_reminders"
    const val CHANNEL_FOCUS = "become_focus"
    const val CHANNEL_WELLNESS = "become_wellness"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_MESSAGE = "extra_message"
    const val EXTRA_CATEGORY = "extra_category"
    const val EXTRA_NOTIF_ID = "extra_notif_id"
    const val EXTRA_SNOOZE_MIN = "extra_snooze_min"
    const val EXTRA_ACTION = "extra_action"
    const val ACTION_SNOOZE = "com.example.ACTION_SNOOZE"
    const val ACTION_COMPLETE = "com.example.ACTION_COMPLETE"

    private const val PREFS_NAME = "become_notif_runtime_prefs"
    private const val KEY_MASTER = "master_enabled"
    private const val KEY_QUIET_START = "quiet_start"
    private const val KEY_QUIET_END = "quiet_end"
    private const val KEY_DISABLED_CATS = "disabled_cats"
    private const val KEY_SCHEDULES = "saved_schedules"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(NotificationManager::class.java) ?: return
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_REMINDERS,
                    "BECOMÉ Reminders",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply { description = "Daily wins, habits, calendar events, and personal growth reminders." }
            )
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_FOCUS,
                    "Deep Focus & Pomodoro",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply { description = "Session completion alerts and break reminders." }
            )
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_WELLNESS,
                    "Wellness & Hydration",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply { description = "Water intake, movement, and evening wind-down prompts." }
            )
        }
    }

    fun hasPostPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else true
    }

    fun syncRuntimePrefs(
        context: Context,
        master: Boolean,
        quietStart: String,
        quietEnd: String,
        disabledCategories: Set<String>
    ) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_MASTER, master)
            .putString(KEY_QUIET_START, quietStart)
            .putString(KEY_QUIET_END, quietEnd)
            .putStringSet(KEY_DISABLED_CATS, disabledCategories)
            .apply()
    }

    fun isMasterEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY_MASTER, true)

    fun isCategoryEnabled(context: Context, category: String): Boolean {
        val disabled = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getStringSet(KEY_DISABLED_CATS, emptySet()).orEmpty()
        return category !in disabled
    }

    fun savedQuietStart(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_QUIET_START, "22:00") ?: "22:00"

    fun savedQuietEnd(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_QUIET_END, "06:00") ?: "06:00"

    private fun saveSchedules(context: Context, schedules: List<SavedReminderSchedule>) {
        val arr = JSONArray()
        schedules.forEach { s ->
            arr.put(
                JSONObject()
                    .put("requestCode", s.requestCode)
                    .put("title", s.title)
                    .put("message", s.message)
                    .put("category", s.category)
                    .put("hour", s.hour)
                    .put("minute", s.minute)
                    .put("snoozeMinutes", s.snoozeMinutes)
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SCHEDULES, arr.toString())
            .apply()
    }

    fun loadSchedules(context: Context): List<SavedReminderSchedule> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_SCHEDULES, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        SavedReminderSchedule(
                            requestCode = o.optInt("requestCode"),
                            title = o.optString("title"),
                            message = o.optString("message"),
                            category = o.optString("category", "Habits"),
                            hour = o.optInt("hour", 8),
                            minute = o.optInt("minute", 0),
                            snoozeMinutes = o.optInt("snoozeMinutes", 10)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun rescheduleAllSaved(context: Context) {
        if (!isMasterEnabled(context)) return
        val schedules = loadSchedules(context)
        schedules.forEach { s ->
            if (isCategoryEnabled(context, s.category)) {
                scheduleDailyReminderInternal(context, s)
            }
        }
    }

    fun cancelAllSavedAlarms(context: Context) {
        val schedules = loadSchedules(context)
        schedules.forEach { s -> cancelAlarmOnly(context, s.requestCode) }
    }

    fun parseTimeHm(timeText: String): Pair<Int, Int>? {
        val parts = timeText.trim().split(":")
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h to m
    }

    fun showNotification(
        context: Context,
        id: Int,
        title: String,
        message: String,
        category: String = "Habits",
        snoozeMinutes: Int = 10,
        quietStart: String = savedQuietStart(context),
        quietEnd: String = savedQuietEnd(context),
        ignoreQuietHours: Boolean = false
    ) {
        ensureChannels(context)
        if (!hasPostPermission(context)) return
        if (!ignoreQuietHours) {
            if (!isMasterEnabled(context)) return
            if (!isCategoryEnabled(context, category)) return
            if (isWithinQuietHours(quietStart, quietEnd)) {
                Log.d("BecomeNotif", "Suppressed notification during quiet hours: $title")
                return
            }
        }
        val channelId = when {
            category.contains("Focus", true) || category.contains("Pomodoro", true) -> CHANNEL_FOCUS
            category.contains("Water", true) || category.contains("Fitness", true) ||
                category.contains("Workout", true) -> CHANNEL_WELLNESS
            else -> CHANNEL_REMINDERS
        }
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            context, id, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, ReminderActionReceiver::class.java).apply {
            putExtra(EXTRA_ACTION, ACTION_SNOOZE)
            putExtra(EXTRA_NOTIF_ID, id)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_MESSAGE, message)
            putExtra(EXTRA_CATEGORY, category)
            putExtra(EXTRA_SNOOZE_MIN, snoozeMinutes)
        }
        val snoozePending = PendingIntent.getBroadcast(
            context, id + 10000, snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val completeIntent = Intent(context, ReminderActionReceiver::class.java).apply {
            putExtra(EXTRA_ACTION, ACTION_COMPLETE)
            putExtra(EXTRA_NOTIF_ID, id)
        }
        val completePending = PendingIntent.getBroadcast(
            context, id + 20000, completeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setContentIntent(openPending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .addAction(0, "Done", completePending)
            .addAction(0, "Snooze ${snoozeMinutes}m", snoozePending)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(id, notification)
        } catch (e: SecurityException) {
            Log.w("BecomeNotif", "Notification permission denied: ${e.message}")
        }
    }

    fun scheduleDailyReminder(
        context: Context,
        requestCode: Int,
        title: String,
        message: String,
        category: String,
        hour: Int,
        minute: Int,
        snoozeMinutes: Int = 10
    ) {
        val schedule = SavedReminderSchedule(
            requestCode = requestCode,
            title = title,
            message = message,
            category = category,
            hour = hour.coerceIn(0, 23),
            minute = minute.coerceIn(0, 59),
            snoozeMinutes = snoozeMinutes.coerceIn(1, 120)
        )
        val existing = loadSchedules(context).filterNot { it.requestCode == requestCode }
        saveSchedules(context, existing + schedule)
        scheduleDailyReminderInternal(context, schedule)
    }

    private fun scheduleDailyReminderInternal(context: Context, schedule: SavedReminderSchedule) {
        ensureChannels(context)
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_NOTIF_ID, schedule.requestCode)
            putExtra(EXTRA_TITLE, schedule.title)
            putExtra(EXTRA_MESSAGE, schedule.message)
            putExtra(EXTRA_CATEGORY, schedule.category)
            putExtra(EXTRA_SNOOZE_MIN, schedule.snoozeMinutes)
        }
        val pi = PendingIntent.getBroadcast(
            context, schedule.requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, schedule.hour.coerceIn(0, 23))
            set(Calendar.MINUTE, schedule.minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        try {
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                cal.timeInMillis,
                AlarmManager.INTERVAL_DAY,
                pi
            )
        } catch (e: Exception) {
            Log.w("BecomeNotif", "Unable to schedule reminder: ${e.message}")
        }
    }

    fun cancelReminder(context: Context, requestCode: Int) {
        cancelAlarmOnly(context, requestCode)
        val remaining = loadSchedules(context).filterNot { it.requestCode == requestCode }
        saveSchedules(context, remaining)
    }

    private fun cancelAlarmOnly(context: Context, requestCode: Int) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, ReminderReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pi)
    }

    fun scheduleFocusEndAlert(context: Context, endEpochMs: Long, taskTitle: String) {
        ensureChannels(context)
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_NOTIF_ID, 77001)
            putExtra(EXTRA_TITLE, "Focus Session Complete")
            putExtra(EXTRA_MESSAGE, "Well done on \"$taskTitle\". Take a gentle breath and enjoy your break.")
            putExtra(EXTRA_CATEGORY, "Pomodoro sessions")
            putExtra(EXTRA_SNOOZE_MIN, 5)
        }
        val pi = PendingIntent.getBroadcast(
            context, 77001, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endEpochMs, pi)
        } catch (e: Exception) {
            Log.w("BecomeNotif", "Unable to schedule focus alert: ${e.message}")
        }
    }

    fun isWithinQuietHours(start: String, end: String, nowMinutesOfDay: Int = currentMinutesOfDay()): Boolean {
        val sMin = parseMinutes(start) ?: return false
        val eMin = parseMinutes(end) ?: return false
        if (sMin == eMin) return false
        return if (sMin < eMin) nowMinutesOfDay in sMin until eMin else (nowMinutesOfDay >= sMin || nowMinutesOfDay < eMin)
    }

    private fun currentMinutesOfDay(): Int {
        val now = Calendar.getInstance()
        return now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
    }

    private fun parseMinutes(hhMm: String): Int? {
        val (h, m) = parseTimeHm(hhMm) ?: return null
        return h * 60 + m
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra(BecomeNotificationHelper.EXTRA_NOTIF_ID, 1001)
        val title = intent.getStringExtra(BecomeNotificationHelper.EXTRA_TITLE) ?: "BECOMÉ"
        val message = intent.getStringExtra(BecomeNotificationHelper.EXTRA_MESSAGE) ?: "Time to show up for yourself."
        val category = intent.getStringExtra(BecomeNotificationHelper.EXTRA_CATEGORY) ?: "Habits"
        val snooze = intent.getIntExtra(BecomeNotificationHelper.EXTRA_SNOOZE_MIN, 10)
        BecomeNotificationHelper.showNotification(
            context = context,
            id = id,
            title = title,
            message = message,
            category = category,
            snoozeMinutes = snooze,
            ignoreQuietHours = category == "Pomodoro sessions"
        )
    }
}

class ReminderActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra(BecomeNotificationHelper.EXTRA_NOTIF_ID, 1001)
        val action = intent.getStringExtra(BecomeNotificationHelper.EXTRA_ACTION)
        NotificationManagerCompat.from(context).cancel(id)
        if (action == BecomeNotificationHelper.ACTION_SNOOZE) {
            val snoozeMin = intent.getIntExtra(BecomeNotificationHelper.EXTRA_SNOOZE_MIN, 10)
            val title = intent.getStringExtra(BecomeNotificationHelper.EXTRA_TITLE) ?: "BECOMÉ"
            val message = intent.getStringExtra(BecomeNotificationHelper.EXTRA_MESSAGE) ?: "Gentle reminder."
            val category = intent.getStringExtra(BecomeNotificationHelper.EXTRA_CATEGORY) ?: "Habits"
            val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
            val retry = Intent(context, ReminderReceiver::class.java).apply {
                putExtra(BecomeNotificationHelper.EXTRA_NOTIF_ID, id)
                putExtra(BecomeNotificationHelper.EXTRA_TITLE, title)
                putExtra(BecomeNotificationHelper.EXTRA_MESSAGE, message)
                putExtra(BecomeNotificationHelper.EXTRA_CATEGORY, category)
                putExtra(BecomeNotificationHelper.EXTRA_SNOOZE_MIN, snoozeMin)
            }
            val pi = PendingIntent.getBroadcast(
                context, id + 30000, retry,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                System.currentTimeMillis() + snoozeMin * 60_000L,
                pi
            )
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Log.d("BecomeNotif", "Device event received (${intent.action}); verifying channels and rescheduling reminders.")
        BecomeNotificationHelper.ensureChannels(context)
        BecomeNotificationHelper.rescheduleAllSaved(context)
    }
}
