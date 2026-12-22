package com.example.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*
import com.example.ui.BecomeViewModel
import com.example.ui.CoachUiState
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun BecomeCoachScreen(viewModel: BecomeViewModel, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val prefs by viewModel.localPrefs.collectAsStateWithLifecycle()
    val messages by viewModel.coachMessages.collectAsStateWithLifecycle()
    val uiState by viewModel.coachUiState.collectAsStateWithLifecycle()
    val organized by viewModel.organizedDump.collectAsStateWithLifecycle()

    var mode by remember { mutableIntStateOf(0) } // 0=Chat, 1=Brain Dump
    var inputText by remember { mutableStateOf("") }
    var includeContext by remember { mutableStateOf(true) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenTopBar("MY BECOMÉ COACH", "Supportive AI guidance (optional)", onBack)

        if (!prefs.aiConsentGranted) {
            Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                EditorialCard {
                    Icon(Icons.Outlined.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
                    Spacer(Modifier.height(10.dp))
                    Text("Before we begin", style = MaterialTheme.typography.headlineMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "MY BECOMÉ COACH uses Gemini via Firebase AI Logic to organize brain dumps, suggest daily wins, and answer coaching questions. " +
                            "When you send a prompt, only your prompt and (if toggled on) a summary of your goals, habits, and finances are sent — never your private journal entries.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = { viewModel.setAiConsent(true) },
                        modifier = Modifier.fillMaxWidth().testTag("accept_ai_consent_btn"),
                        shape = RoundedCornerShape(50)
                    ) { Text("Enable MY BECOMÉ COACH") }
                }
            }
            return@Column
        }

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            SegmentedButton(selected = mode == 0, onClick = { mode = 0 }, shape = SegmentedButtonDefaults.itemShape(0, 2)) { Text("Coach Chat") }
            SegmentedButton(selected = mode == 1, onClick = { mode = 1 }, shape = SegmentedButtonDefaults.itemShape(1, 2)) { Text("Brain Dump") }
        }
        Spacer(Modifier.height(8.dp))

        if (mode == 0) {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (messages.isEmpty()) {
                    item {
                        EditorialCard(containerColor = MaterialTheme.colorScheme.secondaryContainer) {
                            Text("Quick Coaching Prompts", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(8.dp))
                            val prompts = listOf(
                                "Suggest 3 realistic Daily Wins for today.",
                                "Help me build a 7-day cybersecurity study schedule.",
                                "Give me a gentle weekly review & encouragement."
                            )
                            prompts.forEach { p ->
                                TextButton(onClick = { viewModel.sendCoachMessage(p, includeContext) }) {
                                    Text("• $p", color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
                items(messages) { msg ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (msg.fromUser) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            color = if (msg.fromUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(18.dp),
                            tonalElevation = 1.dp,
                            modifier = Modifier.widthIn(max = 310.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = if (msg.text.isBlank() && msg.streaming) "Thinking..." else msg.text,
                                    color = if (msg.fromUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
                if (uiState is CoachUiState.Error) {
                    item {
                        Text(
                            text = (uiState as CoachUiState.Error).message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Share goals, habits & finance summary",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Switch(
                        checked = includeContext,
                        onCheckedChange = { includeContext = it },
                        modifier = Modifier.testTag("coach_context_switch")
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = { Text("Ask your coach...") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(24.dp),
                        maxLines = 3
                    )
                    FilledIconButton(
                        onClick = {
                            if (inputText.isNotBlank()) {
                                viewModel.sendCoachMessage(inputText, includeContext)
                                inputText = ""
                            }
                        },
                        enabled = uiState !is CoachUiState.Loading
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, "Send")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    EditorialCard {
                        Text("Unrestricted Brain Dump", style = MaterialTheme.typography.titleLarge)
                        Text("Pour out your dreams, fears, tasks, and ideas — AI suggests categories, and you stay in full control.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            placeholder = { Text("Everything on my mind for 2027...") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 5
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = { viewModel.organizeBrainDumpWithAi(inputText) },
                            enabled = inputText.isNotBlank() && uiState !is CoachUiState.Loading,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(50)
                        ) {
                            if (uiState is CoachUiState.Loading) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                            }
                            Text("Organize with AI Coach")
                        }
                    }
                }
                if (uiState is CoachUiState.Error) {
                    item {
                        Text((uiState as CoachUiState.Error).message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
                organized?.let { dump ->
                    item {
                        EditorialCard(containerColor = MaterialTheme.colorScheme.secondaryContainer) {
                            Text("AI Suggestions (Review & Save)", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(4.dp))
                            Text(dump.summary, style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.height(10.dp))
                            dump.goals.forEach { sg ->
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Goal: ${sg.title}", style = MaterialTheme.typography.bodyMedium)
                                        Text(sg.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                    TextButton(onClick = { viewModel.saveGoal(Goal(title = sg.title, category = sg.category, motivation = sg.motivation)) }) { Text("Add") }
                                }
                            }
                            dump.habits.forEach { sh ->
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Habit: ${sh.name}", style = MaterialTheme.typography.bodyMedium)
                                        Text("${sh.category} • ${sh.preferredTime}", style = MaterialTheme.typography.labelSmall, color = CategoryFitness)
                                    }
                                    TextButton(onClick = { viewModel.saveHabit(Habit(name = sh.name, category = sh.category, preferredTime = sh.preferredTime)) }) { Text("Add") }
                                }
                            }
                            dump.dailyWins.forEach { sw ->
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Win: ${sw.title}", style = MaterialTheme.typography.bodyMedium)
                                        Text("${sw.estimatedMinutes} min • ${sw.priority}", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                                    }
                                    TextButton(onClick = { viewModel.saveDailyWin(DailyWin(title = sw.title, estimatedMinutes = sw.estimatedMinutes.toLong(), priority = sw.priority)) }) { Text("Add") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AnalyticsAndReviewScreen(viewModel: BecomeViewModel, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val goals by viewModel.goals.collectAsStateWithLifecycle()
    val habits by viewModel.habits.collectAsStateWithLifecycle()
    val wellness by viewModel.wellnessLogs.collectAsStateWithLifecycle()
    val txs by viewModel.transactions.collectAsStateWithLifecycle()
    val cyber by viewModel.cyberItems.collectAsStateWithLifecycle()
    val focus by viewModel.focusSessions.collectAsStateWithLifecycle()
    val journals by viewModel.journalEntries.collectAsStateWithLifecycle()
    val prefs by viewModel.localPrefs.collectAsStateWithLifecycle()
    val currency = profile?.currency ?: "KES"
    val today = remember { todayDateKey() }

    var reflectionDraft by remember { mutableStateOf("") }

    val achievedGoals = goals.count { it.status == "Completed" }
    val totalIncome = txs.filter { it.txType == "INCOME" }.sumOf { it.amount }
    val totalExpense = txs.filter { it.txType == "EXPENSE" }.sumOf { it.amount }
    val totalSteps = wellness.sumOf { it.steps } + computeSensorStepsToday(prefs, today)
    val workouts = wellness.count { it.logKind == "WORKOUT" }
    val totalFocusMin = focus.sumOf { it.durationMinutes }
    val cyberDone = cyber.count { it.completed || it.progress >= 100L }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenTopBar("Analytics & 2027 Review", "Look how far you have come", onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                EditorialCard(containerColor = MaterialTheme.colorScheme.primary) {
                    Text("DECEMBER 2027", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                    Spacer(Modifier.height(4.dp))
                    Text("Look How Far You Have Come", style = MaterialTheme.typography.headlineLarge, color = WarmCream)
                    Spacer(Modifier.height(6.dp))
                    Text("Every figure below reflects only what you genuinely recorded in BECOMÉ.", style = MaterialTheme.typography.bodySmall, color = SoftBlush)
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "BECOMÉ — My 2027 Review")
                                putExtra(Intent.EXTRA_TEXT, viewModel.buildAnnual2027SummaryText())
                            }
                            try {
                                context.startActivity(Intent.createChooser(send, "Share / Export 2027 Report"))
                            } catch (_: Exception) {
                                Toast.makeText(context, "No share app available on this device.", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold, contentColor = Charcoal),
                        shape = RoundedCornerShape(50)
                    ) {
                        Icon(Icons.Outlined.Share, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Export Annual Report")
                    }
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile("Goals Achieved", "$achievedGoals / ${goals.size}", Icons.Outlined.EmojiEvents, CategoryGoals, Modifier.weight(1f))
                    StatTile("Focus Minutes", "${totalFocusMin}m", Icons.Outlined.Timer, CategoryStudy, Modifier.weight(1f))
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile("Recorded Steps", "$totalSteps", Icons.Outlined.DirectionsWalk, CategoryFitness, Modifier.weight(1f))
                    StatTile("Cyber Done", "$cyberDone / ${cyber.size}", Icons.Outlined.Security, CategoryStudy, Modifier.weight(1f))
                }
            }
            item {
                EditorialCard {
                    Text("Real Data Overview", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(10.dp))
                    MiniBarChart(
                        values = listOf(
                            "Goals" to goals.size.toFloat(),
                            "Habits" to habits.size.toFloat(),
                            "Wrkout" to workouts.toFloat(),
                            "Cyber" to cyber.size.toFloat(),
                            "Focus" to focus.size.toFloat(),
                            "Jrnl" to journals.size.toFloat()
                        ),
                        barColor = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("Income: ${formatMoney(totalIncome, currency)} • Expenses: ${formatMoney(totalExpense, currency)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            item {
                EditorialCard {
                    Text("End-of-Year Reflection", style = MaterialTheme.typography.titleLarge)
                    Text("What did you learn, overcome, and want to bring into 2028?", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = reflectionDraft, onValueChange = { reflectionDraft = it }, modifier = Modifier.fillMaxWidth(), minLines = 4, placeholder = { Text("Write your 2027 reflection...") })
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            if (reflectionDraft.isNotBlank()) {
                                viewModel.saveAiReflectionDirect("ANNUAL_REVIEW", "2027 Reflection", reflectionDraft)
                                reflectionDraft = ""
                            }
                        },
                        shape = RoundedCornerShape(50)
                    ) { Text("Save Reflection") }
                }
            }
        }
    }
}
