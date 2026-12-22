package com.example.ui.screens

import android.content.Intent
import android.provider.CalendarContract
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*
import com.example.ui.BecomeViewModel
import com.example.ui.components.*
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun PlannerAndFocusScreen(viewModel: BecomeViewModel) {
    var selectedTab by remember { mutableIntStateOf(0) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text("Planner & Deep Focus", style = MaterialTheme.typography.headlineLarge)
            Text("Intentional days & distraction-free Pomodoro blocks", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(12.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 2)
                ) { Text("Calendar") }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 2)
                ) { Text("Deep Focus") }
            }
        }
        if (selectedTab == 0) CalendarTabContent(viewModel) { selectedTab = 1 } else DeepFocusTabContent(viewModel)
    }
}

@Composable
private fun CalendarTabContent(viewModel: BecomeViewModel, onStartFocus: () -> Unit) {
    val events by viewModel.calendarEvents.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showAddDialog by remember { mutableStateOf(false) }
    var filterCategory by remember { mutableStateOf("All") }
    val categories = listOf("All", "GOALS", "WELLNESS", "FITNESS", "STUDY", "FAMILY", "SPIRIT", "GENERAL")

    val filtered = remember(events, filterCategory) {
        (if (filterCategory == "All") events else events.filter { it.category == filterCategory })
            .sortedWith(compareBy({ it.dateKey }, { it.startTime }))
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { ScrollableChipRow(categories, filterCategory, { filterCategory = it }) }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { showAddDialog = true }, modifier = Modifier.weight(1f).testTag("add_event_btn"), shape = RoundedCornerShape(50)) {
                    Icon(Icons.Filled.Add, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("New Event")
                }
                OutlinedButton(
                    onClick = {
                        val intent = Intent(Intent.ACTION_INSERT).apply {
                            data = CalendarContract.Events.CONTENT_URI
                            putExtra(CalendarContract.Events.TITLE, "BECOMÉ Study Session")
                        }
                        try {
                            context.startActivity(intent)
                        } catch (_: Exception) {
                            Toast.makeText(context, "No calendar app found on this device.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(50)
                ) {
                    Icon(Icons.Outlined.Event, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Phone Cal")
                }
            }
        }
        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.CalendarMonth,
                    title = "Your calendar is clear",
                    message = "Schedule study sessions, walks, church events, and routines — and launch Deep Focus straight from any event."
                )
            }
        } else {
            items(filtered, key = { it.id }) { evt ->
                EditorialCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.width(5.dp).height(48.dp).clip(RoundedCornerShape(6.dp)).background(calendarCategoryColor(evt.category)))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(evt.title, style = MaterialTheme.typography.titleMedium)
                            Text("${evt.dateKey} • ${evt.startTime} – ${evt.endTime}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (evt.location.isNotBlank()) {
                                Text(evt.location, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        IconButton(onClick = {
                            viewModel.updateFocusMeta(evt.title, if (evt.category == "STUDY") "Cybersecurity" else "Personal projects")
                            onStartFocus()
                        }) {
                            Icon(Icons.Outlined.PlayCircle, "Start Focus for event", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { viewModel.deleteCalendarEvent(evt.id) }) {
                            Icon(Icons.Outlined.Delete, "Delete event", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var dateKey by remember { mutableStateOf(todayDateKey()) }
        var startTime by remember { mutableStateOf("18:00") }
        var endTime by remember { mutableStateOf("19:00") }
        var category by remember { mutableStateOf("STUDY") }
        var location by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Create Event") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Event title") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = dateKey, onValueChange = { dateKey = it }, label = { Text("Date (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = startTime, onValueChange = { startTime = it }, label = { Text("Start") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = endTime, onValueChange = { endTime = it }, label = { Text("End") }, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Location (optional)") }, modifier = Modifier.fillMaxWidth())
                    ScrollableChipRow(listOf("GOALS", "WELLNESS", "FITNESS", "STUDY", "FAMILY", "SPIRIT", "GENERAL"), category, { category = it })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        viewModel.saveCalendarEvent(
                            CalendarEvent(title = title, dateKey = dateKey, startTime = startTime, endTime = endTime, category = category, location = location)
                        )
                        showAddDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun DeepFocusTabContent(viewModel: BecomeViewModel) {
    val prefs by viewModel.localPrefs.collectAsStateWithLifecycle()
    val remainingSec by viewModel.remainingSeconds.collectAsStateWithLifecycle()
    val sessions by viewModel.focusSessions.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var focusModeActive by remember { mutableStateOf(false) }
    var showDurationsDialog by remember { mutableStateOf(false) }
    var taskDraft by remember(prefs.focusTaskTitle) { mutableStateOf(prefs.focusTaskTitle) }

    val progress = if (prefs.focusTotalSeconds > 0) {
        1f - (remainingSec.toFloat() / prefs.focusTotalSeconds.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val minutes = remainingSec / 60
    val seconds = remainingSec % 60
    val totalFocusMin = sessions.sumOf { it.durationMinutes }

    if (focusModeActive) {
        BackHandler { focusModeActive = false }
        // Distraction-free full Focus Mode view
        Surface(modifier = Modifier.fillMaxSize(), color = DarkBackground) {
            Column(
                modifier = Modifier.fillMaxSize().padding(28.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("FOCUS MODE", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                    Spacer(Modifier.height(6.dp))
                    Text(prefs.focusTaskTitle, style = MaterialTheme.typography.headlineMedium, color = WarmCream)
                    Text(prefs.focusCategory, style = MaterialTheme.typography.bodySmall, color = SoftBlush)
                }
                ProgressRing(progress = progress, size = 240.dp, strokeWidth = 12.dp, indicatorColor = ChampagneGold, trackColor = WarmCream.copy(alpha = 0.16f)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("%02d:%02d".format(minutes, seconds), style = MaterialTheme.typography.displayLarge.copy(fontFamily = JetBrainsMonoFamily, fontSize = 46.sp), color = WarmCream)
                        Text(prefs.focusPhase.replace("_", " "), style = MaterialTheme.typography.labelSmall, color = SoftBlush)
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(
                            onClick = { if (prefs.focusRunning) viewModel.pauseFocusTimer() else viewModel.startFocusTimer() },
                            colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold, contentColor = Charcoal),
                            shape = RoundedCornerShape(50)
                        ) { Text(if (prefs.focusRunning) "Pause" else "Start") }
                        OutlinedButton(onClick = { viewModel.endAndLogFocusEarly() }, shape = RoundedCornerShape(50)) {
                            Text("End & Log", color = WarmCream)
                        }
                    }
                    TextButton(onClick = { focusModeActive = false }) { Text("Exit Focus View", color = SoftBlush) }
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            EditorialCard {
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    ScrollableChipRow(
                        listOf("FOCUS", "SHORT_BREAK", "LONG_BREAK"),
                        prefs.focusPhase,
                        { viewModel.resetFocusTimer(it) }
                    )
                    Spacer(Modifier.height(16.dp))
                    ProgressRing(progress = progress, size = 196.dp, strokeWidth = 11.dp, indicatorColor = MaterialTheme.colorScheme.primary) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("%02d:%02d".format(minutes, seconds), style = MaterialTheme.typography.displayLarge.copy(fontFamily = JetBrainsMonoFamily))
                            Text("Round ${prefs.focusCompletedRounds + 1}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    OutlinedTextField(
                        value = taskDraft,
                        onValueChange = { taskDraft = it; viewModel.updateFocusMeta(it, prefs.focusCategory) },
                        label = { Text("What are you focusing on?") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    ScrollableChipRow(BecomeCatalogs.focusCategories, prefs.focusCategory, { viewModel.updateFocusMeta(taskDraft, it) })
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { if (prefs.focusRunning) viewModel.pauseFocusTimer() else viewModel.startFocusTimer(taskDraft, prefs.focusCategory) },
                            modifier = Modifier.weight(1f).testTag("focus_start_pause_btn"),
                            shape = RoundedCornerShape(50)
                        ) {
                            Icon(if (prefs.focusRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (prefs.focusRunning) "Pause" else "Start")
                        }
                        OutlinedButton(onClick = { viewModel.resetFocusTimer() }, shape = RoundedCornerShape(50)) { Text("Reset") }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { focusModeActive = true }) { Text("Distraction-Free Mode") }
                        TextButton(onClick = { showDurationsDialog = true }) { Text("Timer Settings") }
                    }
                    TextButton(
                        onClick = {
                            try {
                                context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
                            } catch (_: Exception) {
                                Toast.makeText(context, "Unable to open Do Not Disturb settings.", Toast.LENGTH_SHORT).show()
                            }
                        }
                    ) {
                        Icon(Icons.Outlined.DoNotDisturbOn, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Open Android Do Not Disturb Settings")
                    }
                }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("Total Focus", "${totalFocusMin}m", Icons.Outlined.Timer, CategoryStudy, Modifier.weight(1f))
                StatTile("Sessions", "${sessions.count { it.completed }}", Icons.Outlined.CheckCircle, CategoryFitness, Modifier.weight(1f))
            }
        }
        items(sessions.sortedByDescending { it.startedAtMs }.take(12), key = { it.id }) { s ->
            EditorialCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(s.taskTitle, style = MaterialTheme.typography.titleMedium)
                        Text("${s.category} • ${s.dateKey}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    CategoryBadge("${s.durationMinutes} min", if (s.completed) CategoryFitness else ChampagneGold)
                }
            }
        }
    }

    if (showDurationsDialog) {
        var fMin by remember { mutableStateOf(prefs.focusCustomMin.toString()) }
        var sMin by remember { mutableStateOf(prefs.shortBreakCustomMin.toString()) }
        var lMin by remember { mutableStateOf(prefs.longBreakCustomMin.toString()) }
        AlertDialog(
            onDismissRequest = { showDurationsDialog = false },
            title = { Text("Custom Pomodoro Durations") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = fMin, onValueChange = { fMin = it.filter(Char::isDigit) }, label = { Text("Focus (minutes)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = sMin, onValueChange = { sMin = it.filter(Char::isDigit) }, label = { Text("Short break (minutes)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = lMin, onValueChange = { lMin = it.filter(Char::isDigit) }, label = { Text("Long break (minutes)") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveCustomFocusDurations(fMin.toIntOrNull() ?: 25, sMin.toIntOrNull() ?: 5, lMin.toIntOrNull() ?: 15)
                    showDurationsDialog = false
                }) { Text("Apply") }
            },
            dismissButton = { TextButton(onClick = { showDurationsDialog = false }) { Text("Cancel") } }
        )
    }
}
