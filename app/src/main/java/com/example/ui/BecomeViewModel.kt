package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.BecomeCoachService
import com.example.ai.OrganizedBrainDump
import com.example.data.*
import com.example.notifications.BecomeNotificationHelper
import com.example.ui.theme.ThemeMode
import com.example.wellness.StepSensorManager
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

data class CoachChatMessage(
    val fromUser: Boolean,
    val text: String,
    val streaming: Boolean = false
)

sealed interface CoachUiState {
    data object Idle : CoachUiState
    data object Loading : CoachUiState
    data class Success(val message: String) : CoachUiState
    data class Error(val message: String) : CoachUiState
}

class BecomeViewModel(
    private val appContext: Context,
    private val repository: BecomeRepository,
    val preferencesStore: PreferencesStore,
    private val coachService: BecomeCoachService = BecomeCoachService()
) : ViewModel() {

    private val stepSensorManager = StepSensorManager(appContext)
    val isStepHardwareAvailable: Boolean get() = stepSensorManager.isHardwareAvailable
    fun hasStepPermission(): Boolean = stepSensorManager.hasActivityPermission()

    val localPrefs: StateFlow<LocalPrefsState> = preferencesStore.state
        .stateIn(viewModelScope, SharingStarted.Eagerly, LocalPrefsState())

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()
    fun clearToast() { _toastMessage.value = null }
    private fun showToast(msg: String) { _toastMessage.value = msg }

    private val _dataError = MutableStateFlow<String?>(null)
    val dataError: StateFlow<String?> = _dataError.asStateFlow()
    fun clearDataError() { _dataError.value = null }

    private fun <T> Flow<List<T>>.safeListState(): StateFlow<List<T>> =
        this.catch { error ->
            val firestoreErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreErr == null && error is CancellationException) throw error
            _dataError.value = friendlyFirestoreMessage(firestoreErr ?: error, "Unable to sync one section.")
            emit(emptyList())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val profile: StateFlow<UserProfile?> = repository.observeProfile()
        .catch { error ->
            val firestoreErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreErr == null && error is CancellationException) throw error
            _dataError.value = friendlyFirestoreMessage(firestoreErr ?: error, "Unable to load profile.")
            emit(null)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val goals = repository.observeGoals().safeListState()
    val dailyWins = repository.observeDailyWins().safeListState()
    val habits = repository.observeHabits().safeListState()
    val visionItems = repository.observeVisionItems().safeListState()
    val wellnessLogs = repository.observeWellnessLogs().safeListState()
    val transactions = repository.observeTransactions().safeListState()
    val savingsGoals = repository.observeSavingsGoals().safeListState()
    val budgets = repository.observeBudgets().safeListState()
    val cyberItems = repository.observeCyberItems().safeListState()
    val journalEntries = repository.observeJournalEntries().safeListState()
    val spiritualEntries = repository.observeSpiritualEntries().safeListState()
    val relationships = repository.observeRelationships().safeListState()
    val calendarEvents = repository.observeCalendarEvents().safeListState()
    val focusSessions = repository.observeFocusSessions().safeListState()
    val reminders = repository.observeReminders().safeListState()
    val aiReflections = repository.observeAiReflections().safeListState()

    // Countdown tick for background-safe Pomodoro timer
    private val _remainingSeconds = MutableStateFlow(25 * 60)
    val remainingSeconds: StateFlow<Int> = _remainingSeconds.asStateFlow()

    // Coach state
    private val _coachMessages = MutableStateFlow<List<CoachChatMessage>>(emptyList())
    val coachMessages: StateFlow<List<CoachChatMessage>> = _coachMessages.asStateFlow()

    private val _coachUiState = MutableStateFlow<CoachUiState>(CoachUiState.Idle)
    val coachUiState: StateFlow<CoachUiState> = _coachUiState.asStateFlow()

    private val _organizedDump = MutableStateFlow<OrganizedBrainDump?>(null)
    val organizedDump: StateFlow<OrganizedBrainDump?> = _organizedDump.asStateFlow()
    fun clearOrganizedDump() { _organizedDump.value = null }

    init {
        startPomodoroTicker()
        ensureProfileInitialized()
        tryStartStepSensor()
    }

    fun tryStartStepSensor() {
        if (!stepSensorManager.isHardwareAvailable || !stepSensorManager.hasActivityPermission()) return
        stepSensorManager.startListening { rawValue ->
            viewModelScope.launch {
                val today = todayDateKey()
                preferencesStore.saveSensorReading(today, rawValue)
            }
        }
    }

    override fun onCleared() {
        stepSensorManager.stopListening()
        super.onCleared()
    }

    private fun ensureProfileInitialized() {
        viewModelScope.launch {
            val prefs = preferencesStore.state.first()
            BecomeNotificationHelper.syncRuntimePrefs(
                appContext,
                prefs.masterNotifications,
                prefs.quietHoursStart,
                prefs.quietHoursEnd,
                prefs.disabledNotifCategories
            )
            val user = Firebase.auth.currentUser ?: return@launch
            val fetchResult = repository.fetchProfileOnce()
            if (fetchResult.isFailure) {
                return@launch
            }
            val current = fetchResult.getOrNull()
            if (current == null) {
                val defaultName = user.displayName?.substringBefore(" ")?.takeIf { it.isNotBlank() } ?: "Friend"
                repository.upsertProfile(
                    UserProfile(
                        userId = user.uid,
                        displayName = defaultName,
                        currency = "KES",
                        themeMode = prefs.themeMode.name,
                        onboardingCompleted = false
                    ),
                    isCreate = true
                )
            } else {
                val savedTheme = ThemeMode.entries.firstOrNull { it.name == current.themeMode }
                if (savedTheme != null && savedTheme != prefs.themeMode) {
                    preferencesStore.setThemeMode(savedTheme)
                }
            }
        }
    }

    fun currentSensorStepsToday(): Long =
        computeSensorStepsToday(localPrefs.value, todayDateKey())

    // Theme & Preferences
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesStore.setThemeMode(mode)
            val existing = profile.value
            if (existing != null) {
                repository.upsertProfile(existing.copy(themeMode = mode.name), isCreate = false)
            }
        }
    }

    fun setAiConsent(granted: Boolean) {
        viewModelScope.launch { preferencesStore.setAiConsent(granted) }
    }

    fun moveDashboardSection(sectionKey: String, direction: Int) {
        viewModelScope.launch {
            val list = localPrefs.value.dashboardOrder.toMutableList()
            val idx = list.indexOf(sectionKey)
            if (idx == -1) return@launch
            val target = (idx + direction).coerceIn(0, list.lastIndex)
            if (target != idx) {
                list.removeAt(idx)
                list.add(target, sectionKey)
                preferencesStore.setDashboardOrder(list)
            }
        }
    }

    fun saveProfile(updated: UserProfile) {
        viewModelScope.launch {
            val isCreate = profile.value == null
            val res = repository.upsertProfile(updated, isCreate = isCreate)
            if (res.isSuccess) {
                val mode = ThemeMode.entries.firstOrNull { it.name == updated.themeMode } ?: ThemeMode.LIGHT
                preferencesStore.setThemeMode(mode)
                showToast("Profile saved.")
            } else {
                val err = res.exceptionOrNull()
                showToast(
                    if (err != null) friendlyFirestoreMessage(err, "Could not save profile.")
                    else "Could not save profile."
                )
            }
        }
    }

    fun completeOnboarding(displayName: String, vision2027: String, affirmation: String, stepGoal: Long) {
        val current = profile.value ?: UserProfile(userId = Firebase.auth.currentUser?.uid.orEmpty())
        saveProfile(
            current.copy(
                displayName = displayName.ifBlank { current.displayName },
                vision2027 = vision2027,
                affirmation = affirmation.ifBlank { current.affirmation },
                dailyStepGoal = stepGoal.coerceIn(1000L, 50000L),
                onboardingCompleted = true
            )
        )
    }

    // Generic mutation runner
    private fun runMutation(action: suspend () -> Result<Unit>, successMsg: String? = null) {
        viewModelScope.launch {
            val result = action()
            if (result.isSuccess) {
                if (successMsg != null) showToast(successMsg)
            } else {
                val err = result.exceptionOrNull()
                if (err != null) showToast(friendlyFirestoreMessage(err, "Action could not be completed."))
            }
        }
    }

    // CRUD: Goals
    fun saveGoal(goal: Goal) = runMutation({ repository.saveGoal(goal) }, "Goal saved.")
    fun deleteGoal(id: String) = runMutation({ repository.deleteDoc("goals", id) }, "Goal deleted.")

    // CRUD: Daily Wins
    fun saveDailyWin(win: DailyWin) = runMutation({ repository.saveDailyWin(win) }, "Daily win added.")
    fun toggleDailyWin(win: DailyWin) = runMutation({ repository.toggleDailyWin(win) })
    fun deleteDailyWin(id: String) = runMutation({ repository.deleteDoc("dailyWins", id) }, "Daily win removed.")

    // CRUD: Habits
    fun saveHabit(habit: Habit) = runMutation({ repository.saveHabit(habit) }, "Habit saved.")
    fun toggleHabitToday(habit: Habit, dateKey: String = todayDateKey()) =
        runMutation({ repository.toggleHabitForDate(habit, dateKey) })
    fun deleteHabit(id: String) = runMutation({ repository.deleteDoc("habits", id) }, "Habit deleted.")

    // CRUD: Vision Board
    fun saveVisionItem(item: VisionItem) = runMutation({ repository.saveVisionItem(item) }, "Added to vision board.")
    fun deleteVisionItem(id: String) = runMutation({ repository.deleteDoc("visionItems", id) }, "Item removed.")

    // CRUD: Wellness
    fun saveWellnessLog(log: WellnessLog) = runMutation({ repository.saveWellnessLog(log) }, "Wellness entry saved.")
    fun deleteWellnessLog(id: String) = runMutation({ repository.deleteDoc("wellnessLogs", id) }, "Log deleted.")
    fun addQuickWater(amountMl: Long = 250L) {
        saveWellnessLog(
            WellnessLog(
                dateKey = todayDateKey(),
                logKind = "WATER",
                waterMl = amountMl,
                title = "Water intake (+${amountMl}ml)"
            )
        )
    }

    // CRUD: Finance
    fun saveTransaction(tx: FinanceTransaction) = runMutation({ repository.saveTransaction(tx) }, "Transaction saved.")
    fun deleteTransaction(id: String) = runMutation({ repository.deleteDoc("transactions", id) }, "Transaction deleted.")
    fun saveSavingsGoal(goal: SavingsGoal) = runMutation({ repository.saveSavingsGoal(goal) }, "Savings goal saved.")
    fun deleteSavingsGoal(id: String) = runMutation({ repository.deleteDoc("savingsGoals", id) }, "Savings goal removed.")
    fun saveBudget(budget: CategoryBudget) = runMutation({ repository.saveBudget(budget) }, "Budget saved.")
    fun deleteBudget(id: String) = runMutation({ repository.deleteDoc("budgets", id) }, "Budget removed.")

    // CRUD: Cybersecurity HQ
    fun saveCyberItem(item: CyberItem) = runMutation({ repository.saveCyberItem(item) }, "Saved to Cybersecurity HQ.")
    fun deleteCyberItem(id: String) = runMutation({ repository.deleteDoc("cyberItems", id) }, "Removed item.")
    fun seedCyberRoadmap() {
        viewModelScope.launch {
            val existingTitles = cyberItems.value.map { it.title.lowercase() }.toSet()
            var failures = 0
            BecomeCatalogs.cyberRoadmapDefaults.forEach { topic ->
                if (topic.lowercase() !in existingTitles) {
                    val res = repository.saveCyberItem(CyberItem(itemType = "TOPIC", title = topic, subtitle = "Roadmap", status = "Not started", progress = 0L))
                    if (res.isFailure) failures++
                }
            }
            BecomeCatalogs.cyberCertDefaults.forEach { cert ->
                if (cert.lowercase() !in existingTitles) {
                    val res = repository.saveCyberItem(CyberItem(itemType = "CERT", title = cert, subtitle = "Certification", status = "Not started", progress = 0L))
                    if (res.isFailure) failures++
                }
            }
            BecomeCatalogs.digitalSafetyDefaults.forEach { safety ->
                if (safety.lowercase() !in existingTitles) {
                    val res = repository.saveCyberItem(CyberItem(itemType = "SAFETY", title = safety, subtitle = "Digital Hygiene", status = "Not started", progress = 0L))
                    if (res.isFailure) failures++
                }
            }
            if (failures == 0) {
                showToast("Cybersecurity roadmap & checklist loaded.")
            } else {
                showToast("Roadmap partially loaded ($failures item(s) could not sync).")
            }
        }
    }

    // CRUD: Journal
    fun saveJournalEntry(entry: JournalEntry) = runMutation({ repository.saveJournalEntry(entry) }, "Journal entry saved.")
    fun deleteJournalEntry(id: String) = runMutation({ repository.deleteDoc("journalEntries", id) }, "Entry deleted.")

    // CRUD: Spirituality
    fun saveSpiritualEntry(entry: SpiritualEntry) = runMutation({ repository.saveSpiritualEntry(entry) }, "Saved to Spiritual Growth.")
    fun deleteSpiritualEntry(id: String) = runMutation({ repository.deleteDoc("spiritualEntries", id) }, "Removed.")

    // CRUD: Relationships
    fun saveRelationship(item: RelationshipItem) = runMutation({ repository.saveRelationship(item) }, "Saved.")
    fun deleteRelationship(id: String) = runMutation({ repository.deleteDoc("relationships", id) }, "Removed.")

    // CRUD: Calendar Events
    fun saveCalendarEvent(event: CalendarEvent) = runMutation({ repository.saveCalendarEvent(event) }, "Event saved.")
    fun deleteCalendarEvent(id: String) = runMutation({ repository.deleteDoc("calendarEvents", id) }, "Event deleted.")

    // CRUD: Reminders + Real Android AlarmManager Scheduling
    fun saveReminder(item: ReminderItem) {
        viewModelScope.launch {
            val res = repository.saveReminder(item)
            if (res.isSuccess) {
                val id = res.getOrNull().orEmpty()
                val reqCode = (id.hashCode() and 0x7FFF) + 2000
                if (item.enabled && localPrefs.value.masterNotifications && item.category !in localPrefs.value.disabledNotifCategories) {
                    val parsed = BecomeNotificationHelper.parseTimeHm(item.timeText)
                    val (h, m) = parsed ?: (8 to 0)
                    BecomeNotificationHelper.scheduleDailyReminder(
                        appContext, reqCode, item.title, item.message,
                        item.category, h, m, item.snoozeMinutes.toInt()
                    )
                } else {
                    BecomeNotificationHelper.cancelReminder(appContext, reqCode)
                }
                showToast(if (item.enabled) "Reminder saved & scheduled." else "Reminder paused.")
            } else {
                val err = res.exceptionOrNull()
                showToast(
                    if (err != null) friendlyFirestoreMessage(err, "Could not save reminder.")
                    else "Could not save reminder."
                )
            }
        }
    }

    fun deleteReminder(item: ReminderItem) {
        viewModelScope.launch {
            val reqCode = (item.id.hashCode() and 0x7FFF) + 2000
            BecomeNotificationHelper.cancelReminder(appContext, reqCode)
            val res = repository.deleteDoc("reminders", item.id)
            if (res.isSuccess) showToast("Reminder removed.")
            else showToast("Could not delete reminder from cloud.")
        }
    }

    fun updateNotificationPrefs(master: Boolean, quietStart: String, quietEnd: String, disabledCats: Set<String>) {
        viewModelScope.launch {
            preferencesStore.setNotificationPrefs(master, quietStart, quietEnd, disabledCats)
            BecomeNotificationHelper.syncRuntimePrefs(appContext, master, quietStart, quietEnd, disabledCats)
            if (master) {
                BecomeNotificationHelper.rescheduleAllSaved(appContext)
            } else {
                BecomeNotificationHelper.cancelAllSavedAlarms(appContext)
            }
            val p = profile.value
            if (p != null) {
                repository.upsertProfile(
                    p.copy(notificationsEnabled = master, quietHoursStart = quietStart, quietHoursEnd = quietEnd),
                    isCreate = false
                )
            }
            showToast("Notification settings updated.")
        }
    }

    // Timestamp-based Pomodoro Timer
    private fun startPomodoroTicker() {
        viewModelScope.launch {
            while (true) {
                val prefs = localPrefs.value
                if (prefs.focusRunning && prefs.focusEndEpochMs > 0L) {
                    val rem = ((prefs.focusEndEpochMs - System.currentTimeMillis()) / 1000L).toInt()
                    if (rem <= 0) {
                        _remainingSeconds.value = 0
                        onFocusTimerFinished(prefs)
                    } else {
                        _remainingSeconds.value = rem
                    }
                } else {
                    _remainingSeconds.value = prefs.focusPausedRemainingSec.coerceAtLeast(0)
                }
                delay(500L)
            }
        }
    }

    private suspend fun onFocusTimerFinished(prefs: LocalPrefsState) {
        val completedFocus = prefs.focusPhase == "FOCUS"
        val nextRounds = if (completedFocus) prefs.focusCompletedRounds + 1 else prefs.focusCompletedRounds
        val nextPhase = when {
            !completedFocus -> "FOCUS"
            nextRounds % 4 == 0 -> "LONG_BREAK"
            else -> "SHORT_BREAK"
        }
        val nextSec = when (nextPhase) {
            "FOCUS" -> prefs.focusCustomMin * 60
            "SHORT_BREAK" -> prefs.shortBreakCustomMin * 60
            else -> prefs.longBreakCustomMin * 60
        }
        // Reset local state & cancel scheduled alarm BEFORE awaiting cloud write so offline never stalls the timer
        BecomeNotificationHelper.cancelReminder(appContext, 77001)
        preferencesStore.saveFocusState(
            running = false,
            endEpochMs = 0L,
            totalSeconds = nextSec,
            pausedRemainingSec = nextSec,
            taskTitle = prefs.focusTaskTitle,
            category = prefs.focusCategory,
            phase = nextPhase,
            completedRounds = nextRounds
        )
        BecomeNotificationHelper.showNotification(
            context = appContext,
            id = 77001,
            title = if (completedFocus) "Focus Session Complete" else "Break Complete",
            message = if (completedFocus) "Lovely work on \"${prefs.focusTaskTitle}\". Enjoy your break." else "Ready for your next deep focus block?",
            category = "Pomodoro sessions",
            ignoreQuietHours = true
        )
        showToast(if (completedFocus) "Focus session logged!" else "Break finished — ready when you are.")
        if (completedFocus) {
            val session = FocusSession(
                taskTitle = prefs.focusTaskTitle,
                category = prefs.focusCategory,
                durationMinutes = (prefs.focusTotalSeconds / 60).coerceAtLeast(1).toLong(),
                completed = true,
                dateKey = todayDateKey(),
                startedAtMs = System.currentTimeMillis() - prefs.focusTotalSeconds * 1000L
            )
            viewModelScope.launch {
                val res = repository.saveFocusSession(session)
                if (res.isFailure) {
                    showToast("Session saved locally; will sync when online.")
                }
            }
        }
    }

    fun startFocusTimer(taskTitle: String? = null, category: String? = null) {
        viewModelScope.launch {
            val prefs = localPrefs.value
            val title = taskTitle?.ifBlank { null } ?: prefs.focusTaskTitle
            val cat = category?.ifBlank { null } ?: prefs.focusCategory
            val remaining = if (prefs.focusPausedRemainingSec > 0) {
                prefs.focusPausedRemainingSec
            } else {
                prefs.focusTotalSeconds.coerceAtLeast(60)
            }
            val endMs = System.currentTimeMillis() + remaining * 1000L
            preferencesStore.saveFocusState(
                running = true,
                endEpochMs = endMs,
                totalSeconds = prefs.focusTotalSeconds.coerceAtLeast(remaining),
                pausedRemainingSec = remaining,
                taskTitle = title,
                category = cat,
                phase = prefs.focusPhase,
                completedRounds = prefs.focusCompletedRounds
            )
            BecomeNotificationHelper.scheduleFocusEndAlert(appContext, endMs, title)
        }
    }

    fun pauseFocusTimer() {
        viewModelScope.launch {
            val prefs = localPrefs.value
            val rem = if (prefs.focusRunning) {
                ((prefs.focusEndEpochMs - System.currentTimeMillis()) / 1000L).toInt().coerceAtLeast(0)
            } else prefs.focusPausedRemainingSec
            preferencesStore.saveFocusState(
                running = false,
                endEpochMs = 0L,
                totalSeconds = prefs.focusTotalSeconds,
                pausedRemainingSec = rem,
                taskTitle = prefs.focusTaskTitle,
                category = prefs.focusCategory,
                phase = prefs.focusPhase,
                completedRounds = prefs.focusCompletedRounds
            )
            BecomeNotificationHelper.cancelReminder(appContext, 77001)
        }
    }

    fun resetFocusTimer(phase: String? = null) {
        viewModelScope.launch {
            val prefs = localPrefs.value
            val p = phase ?: prefs.focusPhase
            val sec = when (p) {
                "SHORT_BREAK" -> prefs.shortBreakCustomMin * 60
                "LONG_BREAK" -> prefs.longBreakCustomMin * 60
                else -> prefs.focusCustomMin * 60
            }
            preferencesStore.saveFocusState(
                running = false,
                endEpochMs = 0L,
                totalSeconds = sec,
                pausedRemainingSec = sec,
                taskTitle = prefs.focusTaskTitle,
                category = prefs.focusCategory,
                phase = p,
                completedRounds = prefs.focusCompletedRounds
            )
            BecomeNotificationHelper.cancelReminder(appContext, 77001)
        }
    }

    fun updateFocusMeta(taskTitle: String, category: String) {
        viewModelScope.launch {
            val prefs = localPrefs.value
            preferencesStore.saveFocusState(
                running = prefs.focusRunning,
                endEpochMs = prefs.focusEndEpochMs,
                totalSeconds = prefs.focusTotalSeconds,
                pausedRemainingSec = prefs.focusPausedRemainingSec,
                taskTitle = taskTitle.ifBlank { "Deep Focus" },
                category = category,
                phase = prefs.focusPhase,
                completedRounds = prefs.focusCompletedRounds
            )
        }
    }

    fun saveCustomFocusDurations(focusMin: Int, shortMin: Int, longMin: Int) {
        viewModelScope.launch {
            preferencesStore.saveCustomPomodoroDurations(focusMin, shortMin, longMin)
            val prefs = localPrefs.value
            if (!prefs.focusRunning) {
                val sec = when (prefs.focusPhase) {
                    "SHORT_BREAK" -> shortMin.coerceIn(1, 60) * 60
                    "LONG_BREAK" -> longMin.coerceIn(1, 90) * 60
                    else -> focusMin.coerceIn(1, 180) * 60
                }
                preferencesStore.saveFocusState(
                    false, 0L, sec, sec, prefs.focusTaskTitle,
                    prefs.focusCategory, prefs.focusPhase, prefs.focusCompletedRounds
                )
            }
            showToast("Pomodoro durations updated.")
        }
    }

    fun endAndLogFocusEarly() {
        viewModelScope.launch {
            val prefs = localPrefs.value
            val elapsedMin = ((prefs.focusTotalSeconds - _remainingSeconds.value) / 60).coerceAtLeast(1)
            if (prefs.focusPhase == "FOCUS") {
                repository.saveFocusSession(
                    FocusSession(
                        taskTitle = prefs.focusTaskTitle,
                        category = prefs.focusCategory,
                        durationMinutes = elapsedMin.toLong(),
                        completed = false,
                        dateKey = todayDateKey()
                    )
                )
            }
            resetFocusTimer("FOCUS")
            showToast("Session ended and saved ($elapsedMin min).")
        }
    }

    // AI Coach (Real Firebase AI Logic, explicit user consent only)
    private fun buildApprovedLifeSummary(): String {
        val activeGoals = goals.value.filter { it.status != "Completed" }.take(6)
            .joinToString("; ") { "${it.title} (${it.category}, ${it.progress}%)" }
        val todayHabits = habits.value.take(6).joinToString(", ") { it.name }
        val currency = profile.value?.currency ?: "KES"
        val income = transactions.value.filter { it.txType == "INCOME" }.sumOf { it.amount }
        val expense = transactions.value.filter { it.txType == "EXPENSE" }.sumOf { it.amount }
        return buildString {
            append("Active goals: ${activeGoals.ifBlank { "none yet" }}.\n")
            append("Habits tracked: ${todayHabits.ifBlank { "none yet" }}.\n")
            append("Recorded income: $currency $income, recorded expenses: $currency $expense.\n")
            append("Cybersecurity items tracked: ${cyberItems.value.size}. ")
            append("Journal entries are strictly excluded for privacy.")
        }
    }

    fun sendCoachMessage(prompt: String, includeContext: Boolean = true) {
        if (prompt.isBlank()) return
        viewModelScope.launch {
            _coachMessages.value = _coachMessages.value + CoachChatMessage(true, prompt.trim()) +
                CoachChatMessage(false, "", streaming = true)
            _coachUiState.value = CoachUiState.Loading
            try {
                val context = if (includeContext) buildApprovedLifeSummary() else ""
                val finalReply = coachService.streamCoachReply(prompt.trim(), context) { partial ->
                    val list = _coachMessages.value.toMutableList()
                    if (list.isNotEmpty() && !list.last().fromUser) {
                        list[list.lastIndex] = CoachChatMessage(false, partial, streaming = true)
                        _coachMessages.value = list
                    }
                }
                val list = _coachMessages.value.toMutableList()
                if (list.isNotEmpty() && !list.last().fromUser) {
                    list[list.lastIndex] = CoachChatMessage(false, finalReply.ifBlank { "I'm here with you. Try asking in a slightly different way." }, streaming = false)
                    _coachMessages.value = list
                }
                _coachUiState.value = CoachUiState.Success(finalReply)
                if (finalReply.isNotBlank()) {
                    repository.saveAiReflection(AiReflection(kind = "COACH", prompt = prompt.trim(), responseText = finalReply))
                }
            } catch (e: TimeoutCancellationException) {
                Log.e("BecomeCoach", "Coach timed out", e)
                _coachUiState.value = CoachUiState.Error("MY BECOMÉ COACH timed out. Please try again.")
                trimPendingStreamBubble("Request timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("BecomeCoach", "Coach error", e)
                val msg = e.localizedMessage ?: "Could not reach MY BECOMÉ COACH."
                _coachUiState.value = CoachUiState.Error(msg)
                trimPendingStreamBubble("Error: $msg")
            }
        }
    }

    private fun trimPendingStreamBubble(fallbackText: String) {
        val list = _coachMessages.value.toMutableList()
        if (list.isNotEmpty() && list.last().streaming) {
            list[list.lastIndex] = CoachChatMessage(false, fallbackText, streaming = false)
            _coachMessages.value = list
        }
    }

    fun organizeBrainDumpWithAi(rawText: String) {
        if (rawText.isBlank()) return
        viewModelScope.launch {
            _coachUiState.value = CoachUiState.Loading
            try {
                val result = coachService.organizeBrainDump(rawText.trim(), buildApprovedLifeSummary())
                _organizedDump.value = result
                _coachUiState.value = CoachUiState.Success("Brain dump organized!")
                repository.saveAiReflection(
                    AiReflection(kind = "BRAIN_DUMP", prompt = rawText.trim(), responseText = result.summary)
                )
            } catch (e: TimeoutCancellationException) {
                Log.e("BecomeCoach", "Brain dump organize timed out", e)
                _coachUiState.value = CoachUiState.Error("Organization timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("BecomeCoach", "Brain dump organize failed", e)
                _coachUiState.value = CoachUiState.Error(e.localizedMessage ?: "Failed to organize brain dump.")
            }
        }
    }

    fun saveAiReflectionDirect(kind: String, prompt: String, text: String) {
        runMutation({ repository.saveAiReflection(AiReflection(kind = kind, prompt = prompt, responseText = text)) }, "Reflection saved.")
    }

    // Real Data Export (Complete JSON backup across profile and all 16 collections)
    fun buildJsonBackup(): String {
        val root = JSONObject()
        root.put("app", "BECOMÉ")
        root.put("exportedAt", System.currentTimeMillis())
        profile.value?.let { p ->
            root.put(
                "profile",
                JSONObject()
                    .put("displayName", p.displayName)
                    .put("vision2027", p.vision2027)
                    .put("affirmation", p.affirmation)
                    .put("currency", p.currency)
                    .put("dailyStepGoal", p.dailyStepGoal)
                    .put("waterGoalMl", p.waterGoalMl)
                    .put("themeMode", p.themeMode)
            )
        }
        root.put("currency", profile.value?.currency ?: "KES")
        root.put("goals", JSONArray(goals.value.map { JSONObject().put("title", it.title).put("category", it.category).put("period", it.period).put("progress", it.progress).put("status", it.status).put("deadline", it.deadline) }))
        root.put("dailyWins", JSONArray(dailyWins.value.map { JSONObject().put("dateKey", it.dateKey).put("title", it.title).put("priority", it.priority).put("completed", it.completed) }))
        root.put("habits", JSONArray(habits.value.map { JSONObject().put("name", it.name).put("category", it.category).put("streak", it.streakCount).put("bestStreak", it.bestStreak).put("completedDates", JSONArray(it.completedDates)) }))
        root.put("visionItems", JSONArray(visionItems.value.map { JSONObject().put("board", it.boardCategory).put("title", it.title).put("quote", it.quoteText) }))
        root.put("wellnessLogs", JSONArray(wellnessLogs.value.map { JSONObject().put("dateKey", it.dateKey).put("kind", it.logKind).put("steps", it.steps).put("waterMl", it.waterMl).put("title", it.title).put("durationMinutes", it.durationMinutes) }))
        root.put("transactions", JSONArray(transactions.value.map { JSONObject().put("title", it.title).put("amount", it.amount).put("type", it.txType).put("category", it.category).put("paymentMethod", it.paymentMethod).put("date", it.dateKey) }))
        root.put("savingsGoals", JSONArray(savingsGoals.value.map { JSONObject().put("name", it.name).put("currentAmount", it.currentAmount).put("targetAmount", it.targetAmount) }))
        root.put("budgets", JSONArray(budgets.value.map { JSONObject().put("category", it.category).put("monthlyLimit", it.monthlyLimit).put("monthKey", it.monthKey) }))
        root.put("cyberItems", JSONArray(cyberItems.value.map { JSONObject().put("type", it.itemType).put("title", it.title).put("status", it.status).put("progress", it.progress).put("completed", it.completed) }))
        root.put("journalEntries", JSONArray(journalEntries.value.map { JSONObject().put("title", it.title).put("category", it.category).put("mood", it.mood).put("date", it.dateKey).put("content", it.content) }))
        root.put("spiritualEntries", JSONArray(spiritualEntries.value.map { JSONObject().put("type", it.entryType).put("title", it.title).put("reference", it.referenceText).put("answered", it.answered).put("date", it.dateKey) }))
        root.put("relationships", JSONArray(relationships.value.map { JSONObject().put("personName", it.personName).put("eventTitle", it.eventTitle).put("date", it.dateKey).put("done", it.done) }))
        root.put("calendarEvents", JSONArray(calendarEvents.value.map { JSONObject().put("title", it.title).put("category", it.category).put("date", it.dateKey).put("startTime", it.startTime).put("endTime", it.endTime) }))
        root.put("focusSessions", JSONArray(focusSessions.value.map { JSONObject().put("taskTitle", it.taskTitle).put("category", it.category).put("durationMinutes", it.durationMinutes).put("completed", it.completed).put("date", it.dateKey) }))
        root.put("reminders", JSONArray(reminders.value.map { JSONObject().put("title", it.title).put("category", it.category).put("time", it.timeText).put("enabled", it.enabled) }))
        root.put("aiReflections", JSONArray(aiReflections.value.map { JSONObject().put("kind", it.kind).put("prompt", it.prompt).put("responseText", it.responseText) }))
        return root.toString(2)
    }

    fun buildAnnual2027SummaryText(): String {
        val currency = profile.value?.currency ?: "KES"
        val achieved = goals.value.count { it.status == "Completed" }
        val totalIncome = transactions.value.filter { it.txType == "INCOME" }.sumOf { it.amount }
        val totalExpense = transactions.value.filter { it.txType == "EXPENSE" }.sumOf { it.amount }
        val totalSteps = wellnessLogs.value.sumOf { it.steps } + currentSensorStepsToday()
        val workouts = wellnessLogs.value.count { it.logKind == "WORKOUT" }
        val labsDone = cyberItems.value.count { it.itemType == "LAB" && (it.completed || it.progress >= 100L) }
        val focusMin = focusSessions.value.sumOf { it.durationMinutes }
        return buildString {
            appendLine("BECOMÉ — 2027: LOOK HOW FAR YOU HAVE COME")
            appendLine("Goals Achieved: $achieved / ${goals.value.size}")
            appendLine("Recorded Steps: $totalSteps • Workouts Completed: $workouts")
            appendLine("Total Income: $currency $totalIncome • Total Expenses: $currency $totalExpense")
            appendLine("Cybersecurity Labs Completed: $labsDone • Deep Focus Minutes: $focusMin")
            appendLine("Journal Reflections Saved: ${journalEntries.value.size}")
        }
    }

    fun deleteAllData(onDone: () -> Unit) {
        viewModelScope.launch {
            val res = repository.clearAllUserData()
            if (res.isSuccess) {
                showToast("All your cloud data has been deleted.")
                onDone()
            } else {
                showToast("Could not delete all data right now.")
            }
        }
    }

    // 2027 Countdown & Progress Helpers
    fun daysRemainingIn2027(): Int {
        val now = Calendar.getInstance()
        val end2027 = Calendar.getInstance().apply { set(2027, Calendar.DECEMBER, 31, 23, 59, 59) }
        val diff = ((end2027.timeInMillis - now.timeInMillis) / (1000L * 60 * 60 * 24)).toInt()
        return diff.coerceAtLeast(0)
    }

    fun annual2027Progress(): Float {
        val start2027 = Calendar.getInstance().apply { set(2027, Calendar.JANUARY, 1, 0, 0, 0) }.timeInMillis
        val end2027 = Calendar.getInstance().apply { set(2027, Calendar.DECEMBER, 31, 23, 59, 59) }.timeInMillis
        val now = System.currentTimeMillis()
        if (now < start2027) return 0f
        if (now > end2027) return 1f
        return ((now - start2027).toFloat() / (end2027 - start2027).toFloat()).coerceIn(0f, 1f)
    }
}
