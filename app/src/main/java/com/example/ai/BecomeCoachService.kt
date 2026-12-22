package com.example.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "BecomeCoachAI"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

data class OrganizedBrainDump(
    val summary: String,
    val goals: List<SuggestedGoal>,
    val habits: List<SuggestedHabit>,
    val dailyWins: List<SuggestedWin>
)

data class SuggestedGoal(val title: String, val category: String, val motivation: String)
data class SuggestedHabit(val name: String, val category: String, val preferredTime: String)
data class SuggestedWin(val title: String, val estimatedMinutes: Int, val priority: String)

internal fun extractJsonObject(raw: String): JSONObject {
    val trimmed = raw.trim()
        .removePrefix("```json")
        .removePrefix("```JSON")
        .removePrefix("```")
        .removeSuffix("```")
        .trim()
    val start = trimmed.indexOf('{')
    val end = trimmed.lastIndexOf('}')
    val candidate = if (start != -1 && end > start) trimmed.substring(start, end + 1) else trimmed
    return JSONObject(candidate)
}

internal fun parseOrganizedBrainDump(rawJson: String): OrganizedBrainDump {
    val json = extractJsonObject(rawJson)
    val summary = json.optString("summary", "Here is a gentle starting plan from your thoughts.")
    val goalsArr = json.optJSONArray("goals")
    val goals = buildList {
        if (goalsArr != null) {
            for (i in 0 until goalsArr.length()) {
                val o = goalsArr.optJSONObject(i) ?: continue
                val title = o.optString("title").trim()
                if (title.isNotBlank()) {
                    add(
                        SuggestedGoal(
                            title = title.take(150),
                            category = o.optString("category", "Personal development").take(50),
                            motivation = o.optString("motivation", "").take(500)
                        )
                    )
                }
            }
        }
    }
    val habitsArr = json.optJSONArray("habits")
    val habits = buildList {
        if (habitsArr != null) {
            for (i in 0 until habitsArr.length()) {
                val o = habitsArr.optJSONObject(i) ?: continue
                val name = o.optString("name").trim()
                if (name.isNotBlank()) {
                    add(
                        SuggestedHabit(
                            name = name.take(110),
                            category = o.optString("category", "Personal development").take(50),
                            preferredTime = o.optString("preferredTime", "Morning").take(30)
                        )
                    )
                }
            }
        }
    }
    val winsArr = json.optJSONArray("dailyWins")
    val wins = buildList {
        if (winsArr != null) {
            for (i in 0 until winsArr.length()) {
                val o = winsArr.optJSONObject(i) ?: continue
                val title = o.optString("title").trim()
                if (title.isNotBlank()) {
                    add(
                        SuggestedWin(
                            title = title.take(150),
                            estimatedMinutes = o.optInt("estimatedMinutes", 30).coerceIn(5, 240),
                            priority = o.optString("priority", "Medium").take(20)
                        )
                    )
                }
            }
        }
    }
    return OrganizedBrainDump(summary = summary, goals = goals, habits = habits, dailyWins = wins)
}

class BecomeCoachService {

    private val coachSystemInstruction = content {
        text(
            "You are MY BECOMÉ COACH, a warm, grounded, supportive, practical, non-judgmental " +
                "personal development coach inside the BECOMÉ 2027 life management app. " +
                "Help the user organize goals, cybersecurity career transition (from Business Administration), " +
                "wellness, KES personal finances, habits, spirituality, and daily routines. " +
                "Never shame missed habits. Never invent fake numbers, balances, steps, or completed records. " +
                "Clearly label suggestions as suggestions. Keep responses concise, structured, and actionable."
        )
    }

    private fun createTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = coachSystemInstruction
        )

    private val primaryTextModel by lazy {
        createTextModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackTextModel by lazy {
        createTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val brainDumpSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "Brief encouraging summary of the user's brain dump"),
            "goals" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(),
                        "category" to Schema.string(),
                        "motivation" to Schema.string()
                    )
                ),
                description = "Up to 4 realistic achievable goals extracted from the brain dump"
            ),
            "habits" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string(),
                        "category" to Schema.string(),
                        "preferredTime" to Schema.string()
                    )
                ),
                description = "Up to 4 gentle recurring habits"
            ),
            "dailyWins" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(),
                        "estimatedMinutes" to Schema.integer(),
                        "priority" to Schema.string()
                    )
                ),
                description = "Exactly 3 realistic tasks for today"
            )
        )
    )

    private fun createStructuredModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = brainDumpSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = coachSystemInstruction
        )

    private val primaryStructuredModel by lazy {
        createStructuredModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackStructuredModel by lazy {
        createStructuredModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamCoachReply(
        prompt: String,
        lifeContextSummary: String,
        onChunk: (String) -> Unit
    ): String {
        val fullPrompt = if (lifeContextSummary.isNotBlank()) {
            "User-approved context from BECOMÉ:\n$lifeContextSummary\n\nUser question:\n$prompt"
        } else {
            prompt
        }
        return runWithFallback(primaryTextModel, fallbackTextModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(fullPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    suspend fun organizeBrainDump(rawText: String, contextSummary: String): OrganizedBrainDump {
        val prompt = buildString {
            append("Organize the following personal brain dump into supportive, achievable ")
            append("goals, habits, and exactly 3 realistic Daily Wins. ")
            append("Use categories from: Health, Mental wellbeing, Spirituality, Finances, ")
            append("Education, Career, Cybersecurity, Business, Family, Relationships, Personal development.\n")
            if (contextSummary.isNotBlank()) {
                append("Existing context: ").append(contextSummary).append("\n")
            }
            append("\nBrain dump:\n").append(rawText)
        }
        val rawJson = runWithFallback(primaryStructuredModel, fallbackStructuredModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        return parseOrganizedBrainDump(rawJson)
    }
}
