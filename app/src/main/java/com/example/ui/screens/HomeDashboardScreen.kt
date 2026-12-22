package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.*
import com.example.ui.BecomeViewModel
import com.example.ui.components.*
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun HomeDashboardScreen(
    viewModel: BecomeViewModel,
    onNavigateTab: (Int) -> Unit,
    onOpenModule: (String) -> Unit,
    onOpenOnboarding: () -> Unit
) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val goals by viewModel.goals.collectAsStateWithLifecycle()
    val wins by viewModel.dailyWins.collectAsStateWithLifecycle()
    val habits by viewModel.habits.collectAsStateWithLifecycle()
    val wellness by viewModel.wellnessLogs.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val cyberItems by viewModel.cyberItems.collectAsStateWithLifecycle()
    val events by viewModel.calendarEvents.collectAsStateWithLifecycle()
    val journals by viewModel.journalEntries.collectAsStateWithLifecycle()
    val relationships by viewModel.relationships.collectAsStateWithLifecycle()
    val prefs by viewModel.localPrefs.collectAsStateWithLifecycle()
    val remainingSec by viewModel.remainingSeconds.collectAsStateWithLifecycle()

    val today = remember { todayDateKey() }
    val locale = LocalLocale.current.platformLocale
    val dateLabel = remember(locale) { SimpleDateFormat("EEEE, d MMMM yyyy", locale).format(Date()) }
    val todayWins = remember(wins, today) { wins.filter { it.dateKey == today } }
    val currency = profile?.currency ?: "KES"

    var showAddWinDialog by remember { mutableStateOf(false) }
    var showReorderSheet by remember { mutableStateOf(false) }

    val activeGoals = goals.count { it.status != "Completed" && it.status != "Cancelled" }
    val completedGoals = goals.count { it.status == "Completed" }
    val habitDoneCount = habits.count { it.completedDates.contains(today) }
    val habitPct = if (habits.isEmpty()) 0 else (habitDoneCount * 100 / habits.size)

    val loggedStepsToday = wellness.filter { it.dateKey == today && it.logKind == "STEPS" }.sumOf { it.steps }
    val totalStepsToday = loggedStepsToday + computeSensorStepsToday(prefs, today)
    val stepGoal = profile?.dailyStepGoal ?: 8000L
    val waterToday = wellness.filter { it.dateKey == today && it.logKind == "WATER" }.sumOf { it.waterMl }
    val waterGoal = profile?.waterGoalMl ?: 2500L

    val income = transactions.filter { it.txType == "INCOME" }.sumOf { it.amount }
    val expense = transactions.filter { it.txType == "EXPENSE" }.sumOf { it.amount }
    val balance = income - expense

    val cyberProgress = if (cyberItems.isEmpty()) 0 else cyberItems.map { it.progress }.average().toInt()
    val todayEvents = events.filter { it.dateKey == today }.sortedBy { it.startTime }

    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 4..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Editorial Welcome Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_dashboard),
                    contentDescription = "Morning reflection desk",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(212.dp),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(212.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0x66241118), Color(0xD93E1022))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(212.dp)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = dateLabel.uppercase(locale),
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampagneGold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "$greeting, ${profile?.displayName ?: "Friend"}",
                                style = MaterialTheme.typography.headlineLarge,
                                color = WarmCream,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            color = WarmCream.copy(alpha = 0.16f),
                            shape = CircleShape,
                            modifier = Modifier.clickable { showReorderSheet = true }
                        ) {
                            Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Tune,
                                    contentDescription = "Customize dashboard order",
                                    tint = WarmCream
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ProgressRing(
                            progress = viewModel.annual2027Progress().coerceAtLeast(0.02f),
                            size = 64.dp,
                            strokeWidth = 6.dp,
                            indicatorColor = ChampagneGold,
                            trackColor = WarmCream.copy(alpha = 0.25f)
                        ) {
                            Text(
                                text = "${(viewModel.annual2027Progress() * 100).toInt()}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = WarmCream
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${viewModel.daysRemainingIn2027()} days remaining in 2027",
                                style = MaterialTheme.typography.titleMedium,
                                color = WarmCream
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "\"${profile?.affirmation ?: "I show up with grace, discipline, and quiet confidence."}\"",
                                style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                                color = SoftBlush,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Onboarding prompt card if not completed
        if (profile != null && profile?.onboardingCompleted == false) {
            item {
                EditorialCard(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    onClick = onOpenOnboarding
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Filled.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Design Your 2027 Vision", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Set your intentions & share a free-flow brain dump anytime.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(Icons.Filled.ChevronRight, "Open onboarding")
                    }
                }
            }
        }

        // Quick Stats Overview Grid
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(
                    label = "Active Goals",
                    value = "$activeGoals",
                    subtitle = "$completedGoals completed",
                    icon = Icons.Outlined.Flag,
                    tint = CategoryGoals,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateTab(1) }
                )
                StatTile(
                    label = "Habits Today",
                    value = "$habitPct%",
                    subtitle = "$habitDoneCount of ${habits.size} done",
                    icon = Icons.Outlined.CheckCircle,
                    tint = CategoryFitness,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateTab(1) }
                )
            }
        }

        // Active Pomodoro indicator if running
        if (prefs.focusRunning) {
            item {
                val min = remainingSec / 60
                val sec = remainingSec % 60
                EditorialCard(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    onClick = { onNavigateTab(3) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Filled.Timer, null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text("Deep Focus in progress", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                Text(prefs.focusTaskTitle, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Text(
                            text = "%02d:%02d".format(min, sec),
                            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Ordered Customizable Sections
        prefs.dashboardOrder.forEach { sectionKey ->
            when (sectionKey) {
                "WINS" -> item(key = "section_wins") {
                    EditorialCard {
                        SectionHeader(
                            title = "Three Daily Wins",
                            subtitle = "${todayWins.count { it.completed }} / 3 completed today",
                            actionLabel = if (todayWins.size < 3) "+ Add Win" else "Coach",
                            onAction = {
                                if (todayWins.size < 3) showAddWinDialog = true
                                else onOpenModule("COACH")
                            }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        if (todayWins.isEmpty()) {
                            Text(
                                text = "Choose up to three meaningful tasks that will move today forward with calm intention.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { showAddWinDialog = true },
                                    modifier = Modifier.testTag("add_daily_win_btn"),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text("Add Daily Win")
                                }
                                OutlinedButton(
                                    onClick = { onOpenModule("COACH") },
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Icon(Icons.Outlined.AutoAwesome, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Ask Coach")
                                }
                            }
                        } else {
                            todayWins.forEach { win ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = win.completed,
                                        onCheckedChange = { viewModel.toggleDailyWin(win) }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = win.title,
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                textDecoration = if (win.completed) TextDecoration.LineThrough else TextDecoration.None
                                            ),
                                            color = if (win.completed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${win.estimatedMinutes} min • ${win.priority}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { viewModel.deleteDailyWin(win.id) }) {
                                        Icon(Icons.Outlined.Close, "Remove win", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                "WELLNESS" -> item(key = "section_wellness") {
                    EditorialCard(onClick = { onNavigateTab(2) }) {
                        SectionHeader(title = "Wellness Snapshot", actionLabel = "Open", onAction = { onNavigateTab(2) })
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("STEPS TODAY", style = MaterialTheme.typography.labelSmall, color = CategoryFitness)
                                Text("$totalStepsToday / $stepGoal", style = MaterialTheme.typography.titleLarge)
                                LinearProgressIndicator(
                                    progress = { (totalStepsToday.toFloat() / stepGoal.coerceAtLeast(1L)).coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp).height(6.dp).clip(RoundedCornerShape(50)),
                                    color = CategoryFitness
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("HYDRATION", style = MaterialTheme.typography.labelSmall, color = CategoryStudy)
                                Text("${waterToday}ml / ${waterGoal}ml", style = MaterialTheme.typography.titleLarge)
                                LinearProgressIndicator(
                                    progress = { (waterToday.toFloat() / waterGoal.coerceAtLeast(1L)).coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp).height(6.dp).clip(RoundedCornerShape(50)),
                                    color = CategoryStudy
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        TextButton(onClick = { viewModel.addQuickWater(250L) }) {
                            Icon(Icons.Outlined.WaterDrop, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Quick add +250ml water")
                        }
                    }
                }

                "FINANCE" -> item(key = "section_finance") {
                    EditorialCard(onClick = { onNavigateTab(2) }) {
                        SectionHeader(title = "Financial Snapshot", subtitle = "Currency: $currency", actionLabel = "Manage", onAction = { onNavigateTab(2) })
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(formatMoney(balance, currency), style = MaterialTheme.typography.displayMedium, color = MaterialTheme.colorScheme.primary)
                        Text("Available balance", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Income: ${formatMoney(income, currency)}", style = MaterialTheme.typography.labelMedium, color = SuccessGreen)
                            Text("Expenses: ${formatMoney(expense, currency)}", style = MaterialTheme.typography.labelMedium, color = ErrorCrimson)
                        }
                    }
                }

                "CYBER" -> item(key = "section_cyber") {
                    EditorialCard(onClick = { onOpenModule("CYBER") }) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(
                                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(CategoryStudy.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.Security, "Cybersecurity HQ", tint = CategoryStudy)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Cybersecurity HQ", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    if (cyberItems.isEmpty()) "Tap to initialize your 15-topic roadmap"
                                    else "${cyberItems.size} items tracked • $cyberProgress% average progress",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text("$cyberProgress%", style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily), color = CategoryStudy)
                        }
                    }
                }

                "HABITS" -> item(key = "section_habits") {
                    EditorialCard(onClick = { onNavigateTab(1) }) {
                        SectionHeader(title = "Today's Habits", actionLabel = "All", onAction = { onNavigateTab(1) })
                        Spacer(modifier = Modifier.height(8.dp))
                        if (habits.isEmpty()) {
                            Text("Add gentle daily routines to build quiet consistency.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            habits.take(4).forEach { habit ->
                                val done = habit.completedDates.contains(today)
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable { viewModel.toggleHabitToday(habit) }.padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (done) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                        contentDescription = habit.name,
                                        tint = if (done) CategoryFitness else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(habit.name, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                                    CategoryBadge("${habit.streakCount}d", ChampagneGold)
                                }
                            }
                        }
                    }
                }

                "SCHEDULE" -> item(key = "section_schedule") {
                    EditorialCard(onClick = { onNavigateTab(3) }) {
                        SectionHeader(title = "Today's Schedule", actionLabel = "Planner", onAction = { onNavigateTab(3) })
                        Spacer(modifier = Modifier.height(8.dp))
                        if (todayEvents.isEmpty()) {
                            Text("Open calendar — enjoy your space or add a focused study block.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            todayEvents.take(4).forEach { evt ->
                                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.width(4.dp).height(30.dp).clip(RoundedCornerShape(4.dp)).background(calendarCategoryColor(evt.category)))
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(evt.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${evt.startTime} – ${evt.endTime}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }

                "JOURNAL" -> item(key = "section_journal") {
                    EditorialCard(onClick = { onOpenModule("JOURNAL") }) {
                        SectionHeader(title = "Recent Reflection", actionLabel = "Write", onAction = { onOpenModule("JOURNAL") })
                        Spacer(modifier = Modifier.height(8.dp))
                        val latest = journals.sortedByDescending { it.dateKey }.firstOrNull()
                        if (latest == null) {
                            Text("Your private journal awaits your thoughts, wins, and gratitude.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            Text(latest.title, style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(latest.content, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        if (relationships.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            val nextRel = relationships.firstOrNull { !it.done }
                            if (nextRel != null) {
                                Text(
                                    "Upcoming: ${nextRel.eventTitle} (${nextRel.personName} • ${nextRel.dateKey})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CategoryFamily
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom Editorial Action Links
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                EditorialCard(modifier = Modifier.weight(1f), containerColor = MaterialTheme.colorScheme.primary, onClick = { onOpenModule("COACH") }) {
                    Icon(Icons.Filled.AutoAwesome, "AI Coach", tint = ChampagneGold)
                    Spacer(Modifier.height(6.dp))
                    Text("MY BECOMÉ\nCOACH", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimary)
                }
                EditorialCard(modifier = Modifier.weight(1f), containerColor = MaterialTheme.colorScheme.secondaryContainer, onClick = { onOpenModule("ANALYTICS") }) {
                    Icon(Icons.Outlined.Insights, "2027 Review", tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(6.dp))
                    Text("2027 Review\n& Analytics", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
                }
            }
        }
    }

    if (showAddWinDialog) {
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var mins by remember { mutableStateOf("30") }
        var priority by remember { mutableStateOf("High") }

        AlertDialog(
            onDismissRequest = { showAddWinDialog = false },
            title = { Text("Add Daily Win", style = MaterialTheme.typography.headlineMedium) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Task title") }, modifier = Modifier.fillMaxWidth().testTag("win_title_input"))
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description (optional)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = mins, onValueChange = { mins = it.filter(Char::isDigit) }, label = { Text("Estimated minutes") }, modifier = Modifier.fillMaxWidth())
                    ScrollableChipRow(BecomeCatalogs.priorities, priority, { priority = it })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            viewModel.saveDailyWin(
                                DailyWin(
                                    title = title,
                                    description = desc,
                                    estimatedMinutes = mins.toLongOrNull() ?: 30L,
                                    priority = priority,
                                    dateKey = today
                                )
                            )
                            showAddWinDialog = false
                        }
                    },
                    modifier = Modifier.testTag("save_daily_win_btn")
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddWinDialog = false }) { Text("Cancel") } }
        )
    }

    if (showReorderSheet) {
        AlertDialog(
            onDismissRequest = { showReorderSheet = false },
            title = { Text("Customize Dashboard") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    prefs.dashboardOrder.forEachIndexed { idx, key ->
                        val label = when (key) {
                            "WINS" -> "Three Daily Wins"
                            "HABITS" -> "Today's Habits"
                            "WELLNESS" -> "Wellness Snapshot"
                            "FINANCE" -> "Financial Snapshot"
                            "CYBER" -> "Cybersecurity HQ"
                            "SCHEDULE" -> "Today's Schedule"
                            else -> "Journal & Occasions"
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            IconButton(onClick = { viewModel.moveDashboardSection(key, -1) }, enabled = idx > 0) {
                                Icon(Icons.Filled.ArrowUpward, "Move up")
                            }
                            IconButton(onClick = { viewModel.moveDashboardSection(key, 1) }, enabled = idx < prefs.dashboardOrder.lastIndex) {
                                Icon(Icons.Filled.ArrowDownward, "Move down")
                            }
                        }
                    }
                }
            },
            confirmButton = { Button(onClick = { showReorderSheet = false }) { Text("Done") } }
        )
    }
}
