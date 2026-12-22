package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemeMode
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.becomeDataStore: DataStore<Preferences> by preferencesDataStore(name = "become_prefs")

data class LocalPrefsState(
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val focusEndEpochMs: Long = 0L,
    val focusTotalSeconds: Int = 25 * 60,
    val focusPausedRemainingSec: Int = 25 * 60,
    val focusRunning: Boolean = false,
    val focusTaskTitle: String = "Cybersecurity Deep Work",
    val focusCategory: String = "Cybersecurity",
    val focusPhase: String = "FOCUS", // FOCUS, SHORT_BREAK, LONG_BREAK
    val focusCompletedRounds: Int = 0,
    val focusCustomMin: Int = 25,
    val shortBreakCustomMin: Int = 5,
    val longBreakCustomMin: Int = 15,
    val sensorBaselineDate: String = "",
    val sensorBaselineCount: Float = -1f,
    val lastSensorTotal: Float = -1f,
    val masterNotifications: Boolean = true,
    val quietHoursStart: String = "22:00",
    val quietHoursEnd: String = "06:00",
    val disabledNotifCategories: Set<String> = emptySet(),
    val aiConsentGranted: Boolean = false,
    val dashboardOrder: List<String> = listOf("WINS", "HABITS", "WELLNESS", "FINANCE", "CYBER", "SCHEDULE", "JOURNAL")
)

fun computeSensorStepsToday(prefs: LocalPrefsState, today: String): Long {
    if (prefs.sensorBaselineDate != today || prefs.sensorBaselineCount < 0f || prefs.lastSensorTotal < prefs.sensorBaselineCount) {
        return 0L
    }
    return (prefs.lastSensorTotal - prefs.sensorBaselineCount).toLong().coerceAtLeast(0L)
}

class PreferencesStore(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val FOCUS_END_MS = longPreferencesKey("focus_end_ms")
        val FOCUS_TOTAL_SEC = intPreferencesKey("focus_total_sec")
        val FOCUS_PAUSED_SEC = intPreferencesKey("focus_paused_sec")
        val FOCUS_RUNNING = booleanPreferencesKey("focus_running")
        val FOCUS_TASK = stringPreferencesKey("focus_task")
        val FOCUS_CAT = stringPreferencesKey("focus_cat")
        val FOCUS_PHASE = stringPreferencesKey("focus_phase")
        val FOCUS_ROUNDS = intPreferencesKey("focus_rounds")
        val FOCUS_CUSTOM_MIN = intPreferencesKey("focus_custom_min")
        val SHORT_BREAK_MIN = intPreferencesKey("short_break_min")
        val LONG_BREAK_MIN = intPreferencesKey("long_break_min")
        val SENSOR_DATE = stringPreferencesKey("sensor_date")
        val SENSOR_BASE = floatPreferencesKey("sensor_base")
        val SENSOR_LAST = floatPreferencesKey("sensor_last")
        val MASTER_NOTIF = booleanPreferencesKey("master_notif")
        val QUIET_START = stringPreferencesKey("quiet_start")
        val QUIET_END = stringPreferencesKey("quiet_end")
        val DISABLED_CATS = stringPreferencesKey("disabled_notif_cats")
        val AI_CONSENT = booleanPreferencesKey("ai_consent")
        val DASHBOARD_ORDER = stringPreferencesKey("dashboard_order")
    }

    val state: Flow<LocalPrefsState> = context.becomeDataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { p ->
        val rawTheme = p[Keys.THEME_MODE] ?: "LIGHT"
        val theme = ThemeMode.entries.firstOrNull { it.name == rawTheme } ?: ThemeMode.LIGHT
        val disabled = p[Keys.DISABLED_CATS].orEmpty()
            .split("|").filter { it.isNotBlank() }.toSet()
        val order = p[Keys.DASHBOARD_ORDER].orEmpty()
            .split(",").filter { it.isNotBlank() }
            .ifEmpty { listOf("WINS", "HABITS", "WELLNESS", "FINANCE", "CYBER", "SCHEDULE", "JOURNAL") }
        LocalPrefsState(
            themeMode = theme,
            focusEndEpochMs = p[Keys.FOCUS_END_MS] ?: 0L,
            focusTotalSeconds = p[Keys.FOCUS_TOTAL_SEC] ?: (25 * 60),
            focusPausedRemainingSec = p[Keys.FOCUS_PAUSED_SEC] ?: (25 * 60),
            focusRunning = p[Keys.FOCUS_RUNNING] ?: false,
            focusTaskTitle = p[Keys.FOCUS_TASK] ?: "Cybersecurity Deep Work",
            focusCategory = p[Keys.FOCUS_CAT] ?: "Cybersecurity",
            focusPhase = p[Keys.FOCUS_PHASE] ?: "FOCUS",
            focusCompletedRounds = p[Keys.FOCUS_ROUNDS] ?: 0,
            focusCustomMin = p[Keys.FOCUS_CUSTOM_MIN] ?: 25,
            shortBreakCustomMin = p[Keys.SHORT_BREAK_MIN] ?: 5,
            longBreakCustomMin = p[Keys.LONG_BREAK_MIN] ?: 15,
            sensorBaselineDate = p[Keys.SENSOR_DATE] ?: "",
            sensorBaselineCount = p[Keys.SENSOR_BASE] ?: -1f,
            lastSensorTotal = p[Keys.SENSOR_LAST] ?: -1f,
            masterNotifications = p[Keys.MASTER_NOTIF] ?: true,
            quietHoursStart = p[Keys.QUIET_START] ?: "22:00",
            quietHoursEnd = p[Keys.QUIET_END] ?: "06:00",
            disabledNotifCategories = disabled,
            aiConsentGranted = p[Keys.AI_CONSENT] ?: false,
            dashboardOrder = order
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.becomeDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAiConsent(granted: Boolean) {
        context.becomeDataStore.edit { it[Keys.AI_CONSENT] = granted }
    }

    suspend fun setDashboardOrder(order: List<String>) {
        context.becomeDataStore.edit { it[Keys.DASHBOARD_ORDER] = order.joinToString(",") }
    }

    suspend fun saveFocusState(
        running: Boolean,
        endEpochMs: Long,
        totalSeconds: Int,
        pausedRemainingSec: Int,
        taskTitle: String,
        category: String,
        phase: String,
        completedRounds: Int
    ) {
        context.becomeDataStore.edit {
            it[Keys.FOCUS_RUNNING] = running
            it[Keys.FOCUS_END_MS] = endEpochMs
            it[Keys.FOCUS_TOTAL_SEC] = totalSeconds
            it[Keys.FOCUS_PAUSED_SEC] = pausedRemainingSec
            it[Keys.FOCUS_TASK] = taskTitle
            it[Keys.FOCUS_CAT] = category
            it[Keys.FOCUS_PHASE] = phase
            it[Keys.FOCUS_ROUNDS] = completedRounds
        }
    }

    suspend fun saveCustomPomodoroDurations(focusMin: Int, shortMin: Int, longMin: Int) {
        context.becomeDataStore.edit {
            it[Keys.FOCUS_CUSTOM_MIN] = focusMin.coerceIn(1, 180)
            it[Keys.SHORT_BREAK_MIN] = shortMin.coerceIn(1, 60)
            it[Keys.LONG_BREAK_MIN] = longMin.coerceIn(1, 90)
        }
    }

    suspend fun saveSensorReading(dateKey: String, rawCounterValue: Float) {
        context.becomeDataStore.edit { prefs ->
            val savedDate = prefs[Keys.SENSOR_DATE] ?: ""
            val savedBase = prefs[Keys.SENSOR_BASE] ?: -1f
            if (savedDate != dateKey || savedBase < 0f || rawCounterValue < savedBase) {
                prefs[Keys.SENSOR_DATE] = dateKey
                prefs[Keys.SENSOR_BASE] = rawCounterValue
            }
            prefs[Keys.SENSOR_LAST] = rawCounterValue
        }
    }

    suspend fun setNotificationPrefs(
        master: Boolean,
        quietStart: String,
        quietEnd: String,
        disabledCategories: Set<String>
    ) {
        context.becomeDataStore.edit {
            it[Keys.MASTER_NOTIF] = master
            it[Keys.QUIET_START] = quietStart
            it[Keys.QUIET_END] = quietEnd
            it[Keys.DISABLED_CATS] = disabledCategories.joinToString("|")
        }
    }
}
