package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

fun todayDateKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
fun currentMonthKey(): String = SimpleDateFormat("yyyy-MM", Locale.US).format(Date())

fun dateKeyForOffsetDays(offsetDays: Int): String {
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_YEAR, offsetDays)
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Friend",
    val bio: String = "",
    val vision2027: String = "",
    val affirmation: String = "I show up with grace, discipline, and quiet confidence.",
    val currency: String = "KES",
    val units: String = "METRIC",
    val timeZone: String = "Africa/Nairobi",
    val birthday: String = "",
    val photoUri: String = "",
    val themeMode: String = "LIGHT",
    val dailyStepGoal: Long = 8000L,
    val waterGoalMl: Long = 2500L,
    val onboardingCompleted: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val quietHoursStart: String = "22:00",
    val quietHoursEnd: String = "06:00",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Goal(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "Personal development",
    val motivation: String = "",
    val period: String = "Annual",
    val priority: String = "High",
    val status: String = "In progress",
    val progress: Long = 0L,
    val startDate: String = todayDateKey(),
    val deadline: String = "2027-12-31",
    val notes: String = "",
    val milestones: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyWin(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = todayDateKey(),
    val title: String = "",
    val description: String = "",
    val goalId: String = "",
    val estimatedMinutes: Long = 30L,
    val priority: String = "High",
    val completed: Boolean = false,
    val reminderTime: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Habit(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val description: String = "",
    val category: String = "Personal development",
    val frequency: String = "Daily",
    val preferredTime: String = "Morning",
    val targetCount: Long = 1L,
    val streakCount: Long = 0L,
    val bestStreak: Long = 0L,
    val completedDates: List<String> = emptyList(),
    val reminderEnabled: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VisionItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val boardCategory: String = "The woman I am becoming",
    val title: String = "",
    val caption: String = "",
    val quoteText: String = "",
    val imageUri: String = "",
    val goalId: String = "",
    val accentColorKey: String = "BURGUNDY",
    val cardSize: String = "MEDIUM",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WellnessLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = todayDateKey(),
    val logKind: String = "STEPS", // STEPS, WATER, WORKOUT, SLEEP, WEIGHT, MOOD, MEAL
    val steps: Long = 0L,
    val waterMl: Long = 0L,
    val sleepHours: Double = 0.0,
    val weightKg: Double = 0.0,
    val mood: String = "",
    val energyLevel: Long = 0L,
    val title: String = "",
    val activityType: String = "",
    val durationMinutes: Long = 0L,
    val calories: Long = 0L,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FinanceTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val amount: Double = 0.0,
    val txType: String = "EXPENSE", // INCOME or EXPENSE
    val category: String = "Food",
    val dateKey: String = todayDateKey(),
    val paymentMethod: String = "M-Pesa",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavingsGoal(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = "Emergency fund",
    val targetAmount: Double = 10000.0,
    val currentAmount: Double = 0.0,
    val deadline: String = "2027-12-31",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CategoryBudget(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = "Food",
    val monthlyLimit: Double = 15000.0,
    val monthKey: String = currentMonthKey(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CyberItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val itemType: String = "TOPIC", // TOPIC, LAB, PROJECT, CERT, CAREER, SAFETY
    val title: String = "",
    val subtitle: String = "",
    val difficulty: String = "Beginner",
    val status: String = "Not started",
    val progress: Long = 0L,
    val targetDate: String = "",
    val toolsOrLink: String = "",
    val costText: String = "",
    val notes: String = "",
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class JournalEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val content: String = "",
    val category: String = "Daily journal",
    val mood: String = "Peaceful",
    val dateKey: String = todayDateKey(),
    val imageUri: String = "",
    val tags: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SpiritualEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val entryType: String = "PRAYER", // SCRIPTURE, PRAYER, GRATITUDE, ROUTINE, EVENT
    val title: String = "",
    val content: String = "",
    val referenceText: String = "",
    val answered: Boolean = false,
    val dateKey: String = todayDateKey(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RelationshipItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val personName: String = "",
    val relation: String = "Family",
    val eventTitle: String = "",
    val eventType: String = "Birthday",
    val dateKey: String = todayDateKey(),
    val actionNote: String = "",
    val reminderEnabled: Boolean = true,
    val done: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CalendarEvent(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "GOALS", // GOALS, WELLNESS, FITNESS, STUDY, FAMILY, SPIRIT, GENERAL
    val dateKey: String = todayDateKey(),
    val startTime: String = "09:00",
    val endTime: String = "10:00",
    val location: String = "",
    val recurring: String = "None",
    val completed: Boolean = false,
    val source: String = "LOCAL",
    val goalId: String = "",
    val reminderMinutes: Long = 15L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FocusSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val taskTitle: String = "",
    val category: String = "Cybersecurity",
    val durationMinutes: Long = 25L,
    val completed: Boolean = true,
    val dateKey: String = todayDateKey(),
    val startedAtMs: Long = System.currentTimeMillis(),
    val goalId: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReminderItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val message: String = "",
    val category: String = "Habits",
    val timeText: String = "07:00",
    val repeatType: String = "Daily",
    val enabled: Boolean = true,
    val priority: String = "High",
    val snoozeMinutes: Long = 10L,
    val relatedId: String = "",
    val status: String = "Scheduled",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiReflection(
    @DocumentId val id: String = "",
    val userId: String = "",
    val kind: String = "COACH", // COACH, BRAIN_DUMP, WEEKLY_REVIEW, ANNUAL_REVIEW
    val prompt: String = "",
    val responseText: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object BecomeCatalogs {
    val goalCategories = listOf(
        "Health", "Mental wellbeing", "Spirituality", "Finances", "Education",
        "Career", "Cybersecurity", "Business", "Family", "Relationships",
        "Friendships", "Lifestyle", "Self-care", "Travel", "Personal development"
    )
    val goalPeriods = listOf("Daily", "Weekly", "Monthly", "Quarterly", "Annual")
    val goalStatuses = listOf("Not started", "In progress", "On hold", "Completed", "Cancelled")
    val priorities = listOf("High", "Medium", "Low")

    val visionBoards = listOf(
        "The woman I am becoming", "Financial freedom", "Health and fitness",
        "Career and cybersecurity", "Education", "Spiritual growth",
        "Family and relationships", "Lifestyle and experiences", "Personal development",
        "Travel and adventures", "Self-care and beauty", "Business and entrepreneurship"
    )

    val financeCategories = listOf(
        "Food", "Transport", "Rent", "Bills", "Education", "Shopping",
        "Healthcare", "Entertainment", "Personal care", "Family", "Savings", "Business", "Other"
    )
    val paymentMethods = listOf("M-Pesa", "Bank", "Cash", "Card")
    val currencies = listOf("KES", "USD", "EUR", "GBP", "UGX", "TZS")

    val workoutTypes = listOf(
        "Walking", "Running", "Cycling", "Gym workout", "Home workout",
        "Stretching", "Yoga", "Dancing", "Other"
    )
    val kenyanMeals = listOf(
        "Ugali + Sukuma Wiki + Grilled Chicken",
        "Githeri with Avocado",
        "Chapati + Ndengu (Green Grams)",
        "Brown Rice + Beans + Kachumbari",
        "Sweet Potatoes (Ngwaci) + Tea",
        "Omena + Ugali + Cabbage",
        "Pilau + Kachumbari",
        "Arrowroots (Nduma) + Boiled Eggs"
    )

    val cyberRoadmapDefaults = listOf(
        "Computer fundamentals", "Networking fundamentals", "Linux", "Windows",
        "Python", "Bash", "PowerShell", "Cybersecurity fundamentals",
        "Ethical hacking", "Web application security", "Penetration testing",
        "Digital forensics", "Security operations", "Incident response", "Cloud security"
    )
    val cyberPlatforms = listOf(
        "TryHackMe", "Hack The Box", "OverTheWire",
        "PortSwigger Web Security Academy", "Kali Linux", "Windows VM", "Local Lab"
    )
    val cyberCertDefaults = listOf(
        "CompTIA Security+", "CompTIA Network+", "CCNA",
        "ISC2 Certified in Cybersecurity", "eJPT", "Microsoft SC-900 / SC-200"
    )
    val digitalSafetyDefaults = listOf(
        "Unique strong passwords via password manager",
        "Two-factor authentication on key accounts",
        "Operating system and app updates enabled",
        "Encrypted 3-2-1 backups configured",
        "Phishing & social engineering check routine",
        "Social media privacy settings reviewed",
        "Account recovery email & backup phone verified",
        "Full-disk encryption & screen lock enabled"
    )

    val journalCategories = listOf(
        "Daily journal", "Brain dumps", "Gratitude", "Mood reflections",
        "Emotional reflections", "Achievements", "Lessons learnt",
        "Letters to my future self", "Things I want to release", "Things I want to celebrate"
    )

    val focusCategories = listOf(
        "Cybersecurity", "University", "Reading", "Personal projects",
        "Business", "Work", "Journaling", "Financial planning", "Other"
    )

    val notificationCategories = listOf(
        "Daily goals", "Three Daily Wins", "Habits", "Fitness and steps",
        "Water intake", "Workout reminders", "Cybersecurity study",
        "University assignments", "Pomodoro sessions", "Calendar events",
        "Birthdays", "Family occasions", "Spiritual routines",
        "Financial reminders", "Journal reminders", "Sleep and bedtime",
        "Weekly reviews", "Monthly reviews"
    )

    val moods = listOf("Peaceful", "Motivated", "Grateful", "Focused", "Reflective", "Tired", "Anxious")
}
