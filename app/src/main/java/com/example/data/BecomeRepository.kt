package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class BecomeRepository(private val db: FirebaseFirestore) {

    private val auth get() = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to access your BECOMÉ space.")
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private inline fun <reified T : Any> observeCollection(collectionName: String): Flow<List<T>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/$collectionName"
        emitAll(
            userDoc(uid).collection(collectionName)
                .snapshots()
                .map { snap ->
                    snap.toObjects(T::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeProfile(): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            userDoc(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val firestoreErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreErr ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeGoals(): Flow<List<Goal>> = observeCollection("goals")
    fun observeDailyWins(): Flow<List<DailyWin>> = observeCollection("dailyWins")
    fun observeHabits(): Flow<List<Habit>> = observeCollection("habits")
    fun observeVisionItems(): Flow<List<VisionItem>> = observeCollection("visionItems")
    fun observeWellnessLogs(): Flow<List<WellnessLog>> = observeCollection("wellnessLogs")
    fun observeTransactions(): Flow<List<FinanceTransaction>> = observeCollection("transactions")
    fun observeSavingsGoals(): Flow<List<SavingsGoal>> = observeCollection("savingsGoals")
    fun observeBudgets(): Flow<List<CategoryBudget>> = observeCollection("budgets")
    fun observeCyberItems(): Flow<List<CyberItem>> = observeCollection("cyberItems")
    fun observeJournalEntries(): Flow<List<JournalEntry>> = observeCollection("journalEntries")
    fun observeSpiritualEntries(): Flow<List<SpiritualEntry>> = observeCollection("spiritualEntries")
    fun observeRelationships(): Flow<List<RelationshipItem>> = observeCollection("relationships")
    fun observeCalendarEvents(): Flow<List<CalendarEvent>> = observeCollection("calendarEvents")
    fun observeFocusSessions(): Flow<List<FocusSession>> = observeCollection("focusSessions")
    fun observeReminders(): Flow<List<ReminderItem>> = observeCollection("reminders")
    fun observeAiReflections(): Flow<List<AiReflection>> = observeCollection("aiReflections")

    suspend fun fetchProfileOnce(): Result<UserProfile?> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            path = ref.path
            val snap = ref.get().await()
            val profile = if (snap.exists()) {
                snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else null
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun upsertProfile(profile: UserProfile, isCreate: Boolean): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            path = ref.path
            val baseMap = mutableMapOf<String, Any?>(
                "displayName" to profile.displayName.ifBlank { "Friend" }.take(100),
                "bio" to profile.bio.take(1000),
                "vision2027" to profile.vision2027.take(2000),
                "affirmation" to profile.affirmation.take(500),
                "currency" to profile.currency.ifBlank { "KES" }.take(10),
                "units" to profile.units.ifBlank { "METRIC" }.take(20),
                "timeZone" to profile.timeZone.ifBlank { "Africa/Nairobi" }.take(64),
                "birthday" to profile.birthday.take(32),
                "photoUri" to profile.photoUri.take(1000),
                "themeMode" to (if (profile.themeMode in listOf("LIGHT", "DARK", "SYSTEM")) profile.themeMode else "LIGHT"),
                "dailyStepGoal" to profile.dailyStepGoal.coerceIn(500L, 100000L),
                "waterGoalMl" to profile.waterGoalMl.coerceIn(250L, 15000L),
                "onboardingCompleted" to profile.onboardingCompleted,
                "notificationsEnabled" to profile.notificationsEnabled,
                "quietHoursStart" to profile.quietHoursStart.take(10),
                "quietHoursEnd" to profile.quietHoursEnd.take(10),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isCreate) {
                baseMap["userId"] = uid
                baseMap["createdAt"] = FieldValue.serverTimestamp()
                ref.set(baseMap.filterValues { it != null }).await()
            } else {
                ref.update(baseMap.filterValues { it != null }).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun createDoc(collection: String, fields: Map<String, Any?>, customId: String? = null): Result<String> {
        var path = "users/$collection"
        return try {
            val uid = requireUserId()
            val col = userDoc(uid).collection(collection)
            val ref = if (!customId.isNullOrBlank()) col.document(customId) else col.document()
            path = ref.path
            val payload = fields.toMutableMap().apply {
                put("userId", uid)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }.filterValues { it != null }
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private suspend fun updateDoc(collection: String, docId: String, fields: Map<String, Any?>): Result<Unit> {
        var path = "users/$collection/$docId"
        return try {
            val uid = requireUserId()
            require(docId.isNotBlank()) { "Document ID required" }
            val ref = userDoc(uid).collection(collection).document(docId)
            path = ref.path
            val payload = fields.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }.filterValues { it != null }
            ref.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDoc(collection: String, docId: String): Result<Unit> {
        var path = "users/$collection/$docId"
        return try {
            val uid = requireUserId()
            require(docId.isNotBlank()) { "Document ID required" }
            val ref = userDoc(uid).collection(collection).document(docId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // Goals
    suspend fun saveGoal(goal: Goal): Result<Unit> {
        val map = mapOf<String, Any?>(
            "title" to goal.title.trim().take(160),
            "description" to goal.description.trim().take(2000),
            "category" to goal.category.ifBlank { "Personal development" }.take(60),
            "motivation" to goal.motivation.trim().take(1000),
            "period" to goal.period.take(30),
            "priority" to goal.priority.take(20),
            "status" to goal.status.ifBlank { "In progress" }.take(30),
            "progress" to goal.progress.coerceIn(0L, 100L),
            "startDate" to goal.startDate.take(32),
            "deadline" to goal.deadline.take(32),
            "notes" to goal.notes.take(2000),
            "milestones" to goal.milestones.take(50)
        )
        return if (goal.id.isBlank()) createDoc("goals", map).map { } else updateDoc("goals", goal.id, map)
    }

    // Daily Wins
    suspend fun saveDailyWin(win: DailyWin): Result<Unit> {
        val map = mapOf<String, Any?>(
            "dateKey" to win.dateKey.ifBlank { todayDateKey() },
            "title" to win.title.trim().take(160),
            "description" to win.description.trim().take(1000),
            "goalId" to win.goalId.take(128),
            "estimatedMinutes" to win.estimatedMinutes.coerceIn(1L, 720L),
            "priority" to win.priority.take(20),
            "completed" to win.completed,
            "reminderTime" to win.reminderTime.take(20)
        )
        return if (win.id.isBlank()) createDoc("dailyWins", map).map { } else updateDoc("dailyWins", win.id, map)
    }

    suspend fun toggleDailyWin(win: DailyWin): Result<Unit> =
        updateDoc("dailyWins", win.id, mapOf("completed" to !win.completed))

    // Habits
    suspend fun saveHabit(habit: Habit): Result<Unit> {
        val map = mapOf<String, Any?>(
            "name" to habit.name.trim().take(120),
            "description" to habit.description.trim().take(1000),
            "category" to habit.category.ifBlank { "Personal development" }.take(60),
            "frequency" to habit.frequency.take(40),
            "preferredTime" to habit.preferredTime.take(40),
            "targetCount" to habit.targetCount.coerceIn(1L, 100L),
            "streakCount" to habit.streakCount.coerceIn(0L, 10000L),
            "bestStreak" to habit.bestStreak.coerceIn(0L, 10000L),
            "completedDates" to habit.completedDates.take(400),
            "reminderEnabled" to habit.reminderEnabled
        )
        return if (habit.id.isBlank()) createDoc("habits", map).map { } else updateDoc("habits", habit.id, map)
    }

    suspend fun toggleHabitForDate(habit: Habit, dateKey: String): Result<Unit> {
        val updatedDates = habit.completedDates.toMutableList()
        if (updatedDates.contains(dateKey)) updatedDates.remove(dateKey) else updatedDates.add(dateKey)
        val sorted = updatedDates.distinct().sortedDescending()
        var streak = 0L
        var offset = 0
        while (sorted.contains(dateKeyForOffsetDays(-offset)) && offset < 365) {
            streak++
            offset++
        }
        val best = maxOf(habit.bestStreak, streak)
        return updateDoc(
            "habits",
            habit.id,
            mapOf(
                "completedDates" to sorted.take(400),
                "streakCount" to streak,
                "bestStreak" to best
            )
        )
    }

    // Vision Board
    suspend fun saveVisionItem(item: VisionItem): Result<Unit> {
        val map = mapOf<String, Any?>(
            "boardCategory" to item.boardCategory.ifBlank { "The woman I am becoming" }.take(80),
            "title" to item.title.trim().take(160),
            "caption" to item.caption.trim().take(1000),
            "quoteText" to item.quoteText.trim().take(800),
            "imageUri" to item.imageUri.take(1000),
            "goalId" to item.goalId.take(128),
            "accentColorKey" to item.accentColorKey.take(40),
            "cardSize" to item.cardSize.take(20)
        )
        return if (item.id.isBlank()) createDoc("visionItems", map).map { } else updateDoc("visionItems", item.id, map)
    }

    // Wellness Logs
    suspend fun saveWellnessLog(log: WellnessLog): Result<Unit> {
        val map = mapOf<String, Any?>(
            "dateKey" to log.dateKey.ifBlank { todayDateKey() },
            "logKind" to log.logKind.ifBlank { "STEPS" }.take(30),
            "steps" to log.steps.coerceIn(0L, 200000L),
            "waterMl" to log.waterMl.coerceIn(0L, 20000L),
            "sleepHours" to log.sleepHours.coerceIn(0.0, 24.0),
            "weightKg" to log.weightKg.coerceIn(0.0, 500.0),
            "mood" to log.mood.take(40),
            "energyLevel" to log.energyLevel.coerceIn(0L, 10L),
            "title" to log.title.trim().take(160),
            "activityType" to log.activityType.take(60),
            "durationMinutes" to log.durationMinutes.coerceIn(0L, 1440L),
            "calories" to log.calories.coerceIn(0L, 20000L),
            "notes" to log.notes.take(2000)
        )
        return if (log.id.isBlank()) createDoc("wellnessLogs", map).map { } else updateDoc("wellnessLogs", log.id, map)
    }

    // Finance
    suspend fun saveTransaction(tx: FinanceTransaction): Result<Unit> {
        val map = mapOf<String, Any?>(
            "title" to tx.title.trim().take(160),
            "amount" to tx.amount.coerceIn(0.0, 1_000_000_000.0),
            "txType" to (if (tx.txType == "INCOME") "INCOME" else "EXPENSE"),
            "category" to tx.category.ifBlank { "Other" }.take(60),
            "dateKey" to tx.dateKey.ifBlank { todayDateKey() },
            "paymentMethod" to tx.paymentMethod.take(60),
            "notes" to tx.notes.take(1000)
        )
        return if (tx.id.isBlank()) createDoc("transactions", map).map { } else updateDoc("transactions", tx.id, map)
    }

    suspend fun saveSavingsGoal(goal: SavingsGoal): Result<Unit> {
        val map = mapOf<String, Any?>(
            "name" to goal.name.trim().take(140),
            "category" to goal.category.take(60),
            "targetAmount" to goal.targetAmount.coerceIn(1.0, 1_000_000_000.0),
            "currentAmount" to goal.currentAmount.coerceIn(0.0, 1_000_000_000.0),
            "deadline" to goal.deadline.take(32),
            "notes" to goal.notes.take(1000)
        )
        return if (goal.id.isBlank()) createDoc("savingsGoals", map).map { } else updateDoc("savingsGoals", goal.id, map)
    }

    suspend fun saveBudget(budget: CategoryBudget): Result<Unit> {
        val map = mapOf<String, Any?>(
            "category" to budget.category.ifBlank { "Food" }.take(60),
            "monthlyLimit" to budget.monthlyLimit.coerceIn(1.0, 1_000_000_000.0),
            "monthKey" to budget.monthKey.ifBlank { currentMonthKey() }
        )
        return if (budget.id.isBlank()) createDoc("budgets", map).map { } else updateDoc("budgets", budget.id, map)
    }

    // Cybersecurity HQ
    suspend fun saveCyberItem(item: CyberItem): Result<Unit> {
        val safeType = if (item.itemType in listOf("TOPIC", "LAB", "PROJECT", "CERT", "CAREER", "SAFETY")) item.itemType else "TOPIC"
        val map = mapOf<String, Any?>(
            "itemType" to safeType,
            "title" to item.title.trim().take(180),
            "subtitle" to item.subtitle.trim().take(120),
            "difficulty" to item.difficulty.take(30),
            "status" to item.status.ifBlank { "Not started" }.take(40),
            "progress" to item.progress.coerceIn(0L, 100L),
            "targetDate" to item.targetDate.take(32),
            "toolsOrLink" to item.toolsOrLink.take(500),
            "costText" to item.costText.take(60),
            "notes" to item.notes.take(4000),
            "completed" to item.completed
        )
        return if (item.id.isBlank()) createDoc("cyberItems", map).map { } else updateDoc("cyberItems", item.id, map)
    }

    // Journal
    suspend fun saveJournalEntry(entry: JournalEntry): Result<Unit> {
        val map = mapOf<String, Any?>(
            "title" to entry.title.trim().ifBlank { "Untitled reflection" }.take(180),
            "content" to entry.content.trim().take(20000),
            "category" to entry.category.ifBlank { "Daily journal" }.take(60),
            "mood" to entry.mood.take(40),
            "dateKey" to entry.dateKey.ifBlank { todayDateKey() },
            "imageUri" to entry.imageUri.take(1000),
            "tags" to entry.tags.take(20)
        )
        return if (entry.id.isBlank()) createDoc("journalEntries", map).map { } else updateDoc("journalEntries", entry.id, map)
    }

    // Spirituality
    suspend fun saveSpiritualEntry(entry: SpiritualEntry): Result<Unit> {
        val safeType = if (entry.entryType in listOf("SCRIPTURE", "PRAYER", "GRATITUDE", "ROUTINE", "EVENT")) entry.entryType else "PRAYER"
        val map = mapOf<String, Any?>(
            "entryType" to safeType,
            "title" to entry.title.trim().take(180),
            "content" to entry.content.trim().take(5000),
            "referenceText" to entry.referenceText.trim().take(120),
            "answered" to entry.answered,
            "dateKey" to entry.dateKey.ifBlank { todayDateKey() }
        )
        return if (entry.id.isBlank()) createDoc("spiritualEntries", map).map { } else updateDoc("spiritualEntries", entry.id, map)
    }

    // Relationships
    suspend fun saveRelationship(item: RelationshipItem): Result<Unit> {
        val map = mapOf<String, Any?>(
            "personName" to item.personName.trim().take(120),
            "relation" to item.relation.take(60),
            "eventTitle" to item.eventTitle.trim().take(160),
            "eventType" to item.eventType.take(60),
            "dateKey" to item.dateKey.ifBlank { todayDateKey() },
            "actionNote" to item.actionNote.take(1000),
            "reminderEnabled" to item.reminderEnabled,
            "done" to item.done
        )
        return if (item.id.isBlank()) createDoc("relationships", map).map { } else updateDoc("relationships", item.id, map)
    }

    // Calendar Events
    suspend fun saveCalendarEvent(event: CalendarEvent): Result<Unit> {
        val map = mapOf<String, Any?>(
            "title" to event.title.trim().take(160),
            "description" to event.description.trim().take(2000),
            "category" to event.category.ifBlank { "GOALS" }.take(40),
            "dateKey" to event.dateKey.ifBlank { todayDateKey() },
            "startTime" to event.startTime.ifBlank { "09:00" }.take(20),
            "endTime" to event.endTime.ifBlank { "10:00" }.take(20),
            "location" to event.location.take(200),
            "recurring" to event.recurring.take(40),
            "completed" to event.completed,
            "source" to event.source.ifBlank { "LOCAL" }.take(20),
            "goalId" to event.goalId.take(128),
            "reminderMinutes" to event.reminderMinutes.coerceIn(0L, 10080L)
        )
        return if (event.id.isBlank()) createDoc("calendarEvents", map).map { } else updateDoc("calendarEvents", event.id, map)
    }

    // Focus Sessions
    suspend fun saveFocusSession(session: FocusSession): Result<Unit> {
        val map = mapOf<String, Any?>(
            "taskTitle" to session.taskTitle.trim().ifBlank { "Deep Focus" }.take(160),
            "category" to session.category.ifBlank { "Cybersecurity" }.take(60),
            "durationMinutes" to session.durationMinutes.coerceIn(1L, 480L),
            "completed" to session.completed,
            "dateKey" to session.dateKey.ifBlank { todayDateKey() },
            "startedAtMs" to session.startedAtMs,
            "goalId" to session.goalId.take(128),
            "notes" to session.notes.take(1000)
        )
        return if (session.id.isBlank()) createDoc("focusSessions", map).map { } else updateDoc("focusSessions", session.id, map)
    }

    // Reminders
    suspend fun saveReminder(item: ReminderItem): Result<String> {
        val map = mapOf<String, Any?>(
            "title" to item.title.trim().take(160),
            "message" to item.message.trim().take(500),
            "category" to item.category.ifBlank { "Habits" }.take(60),
            "timeText" to item.timeText.ifBlank { "07:00" }.take(20),
            "repeatType" to item.repeatType.take(40),
            "enabled" to item.enabled,
            "priority" to item.priority.take(20),
            "snoozeMinutes" to item.snoozeMinutes.coerceIn(1L, 120L),
            "relatedId" to item.relatedId.take(128),
            "status" to item.status.take(30)
        )
        return if (item.id.isBlank()) createDoc("reminders", map)
        else updateDoc("reminders", item.id, map).map { item.id }
    }

    // AI Reflections & Annual Review
    suspend fun saveAiReflection(reflection: AiReflection): Result<Unit> {
        val map = mapOf<String, Any?>(
            "kind" to reflection.kind.ifBlank { "COACH" }.take(40),
            "prompt" to reflection.prompt.trim().ifBlank { "Reflection" }.take(8000),
            "responseText" to reflection.responseText.trim().ifBlank { "Saved reflection." }.take(20000)
        )
        return if (reflection.id.isBlank()) createDoc("aiReflections", map).map { }
        else updateDoc("aiReflections", reflection.id, map)
    }

    // Delete all user-scoped records when explicitly confirmed
    suspend fun clearAllUserData(): Result<Unit> {
        return try {
            val uid = requireUserId()
            val collections = listOf(
                "goals", "dailyWins", "habits", "visionItems", "wellnessLogs",
                "transactions", "savingsGoals", "budgets", "cyberItems", "journalEntries",
                "spiritualEntries", "relationships", "calendarEvents", "focusSessions",
                "reminders", "aiReflections"
            )
            for (c in collections) {
                val snap = userDoc(uid).collection(c).get().await()
                for (doc in snap.documents) {
                    doc.reference.delete().await()
                }
            }
            userDoc(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users")
            Result.failure(e)
        }
    }
}
