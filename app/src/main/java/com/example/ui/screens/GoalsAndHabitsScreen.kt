package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import android.content.Intent
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.*
import com.example.ui.BecomeViewModel
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun GoalsAndHabitsScreen(viewModel: BecomeViewModel) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Goals", "Habits", "Vision")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text("Growth Studio", style = MaterialTheme.typography.headlineLarge)
            Text("Goals, gentle habits & your 2027 vision boards", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(12.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                tabs.forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
                        modifier = Modifier.testTag("growth_tab_$idx")
                    ) { Text(label) }
                }
            }
        }

        when (selectedTab) {
            0 -> GoalsTabContent(viewModel)
            1 -> HabitsTabContent(viewModel)
            else -> VisionBoardTabContent(viewModel)
        }
    }
}

@Composable
private fun GoalsTabContent(viewModel: BecomeViewModel) {
    val goals by viewModel.goals.collectAsStateWithLifecycle()
    var filterCat by remember { mutableStateOf("All") }
    var editingGoal by remember { mutableStateOf<Goal?>(null) }
    var showDialog by remember { mutableStateOf(false) }

    val filtered = remember(goals, filterCat) {
        if (filterCat == "All") goals else goals.filter { it.category == filterCat }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ScrollableChipRow(
                items = listOf("All") + BecomeCatalogs.goalCategories,
                selected = filterCat,
                onSelect = { filterCat = it }
            )
        }
        item {
            Button(
                onClick = { editingGoal = null; showDialog = true },
                modifier = Modifier.fillMaxWidth().testTag("new_goal_btn"),
                shape = RoundedCornerShape(50)
            ) {
                Icon(Icons.Filled.Add, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Create 2027 Goal")
            }
        }
        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Flag,
                    title = "No goals yet",
                    message = "Capture what matters most for 2027 — break big dreams into calm, doable milestones."
                )
            }
        } else {
            items(filtered, key = { it.id }) { goal ->
                EditorialCard(onClick = { editingGoal = goal; showDialog = true }) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        CategoryBadge(goal.category, calendarCategoryColor(goal.category))
                        Text(goal.status, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(goal.title, style = MaterialTheme.typography.titleLarge)
                    if (goal.motivation.isNotBlank()) {
                        Text("Why: ${goal.motivation}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LinearProgressIndicator(
                            progress = { (goal.progress.toFloat() / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier.weight(1f).height(7.dp).clip(RoundedCornerShape(50))
                        )
                        Text("${goal.progress}%", style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily))
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${goal.period} • Due ${goal.deadline.ifBlank { "2027-12-31" }}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        IconButton(onClick = { viewModel.deleteGoal(goal.id) }) {
                            Icon(Icons.Outlined.Delete, "Delete goal", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        GoalEditorDialog(
            initial = editingGoal,
            onDismiss = { showDialog = false },
            onSave = {
                viewModel.saveGoal(it)
                showDialog = false
            }
        )
    }
}

@Composable
private fun GoalEditorDialog(initial: Goal?, onDismiss: () -> Unit, onSave: (Goal) -> Unit) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: "Personal development") }
    var period by remember { mutableStateOf(initial?.period ?: "Annual") }
    var status by remember { mutableStateOf(initial?.status ?: "In progress") }
    var motivation by remember { mutableStateOf(initial?.motivation ?: "") }
    var deadline by remember { mutableStateOf(initial?.deadline ?: "2027-12-31") }
    var progress by remember { mutableFloatStateOf((initial?.progress ?: 0L).toFloat()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New Goal" else "Edit Goal", style = MaterialTheme.typography.headlineMedium) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Goal title") }, modifier = Modifier.fillMaxWidth().testTag("goal_title_input"))
                OutlinedTextField(value = motivation, onValueChange = { motivation = it }, label = { Text("Why this matters") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = deadline, onValueChange = { deadline = it }, label = { Text("Deadline (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth())
                Text("Category", style = MaterialTheme.typography.labelMedium)
                ScrollableChipRow(BecomeCatalogs.goalCategories, category, { category = it })
                Text("Period", style = MaterialTheme.typography.labelMedium)
                ScrollableChipRow(BecomeCatalogs.goalPeriods, period, { period = it })
                Text("Status", style = MaterialTheme.typography.labelMedium)
                ScrollableChipRow(BecomeCatalogs.goalStatuses, status, { status = it })
                Text("Progress: ${progress.toInt()}%", style = MaterialTheme.typography.labelLarge)
                Slider(value = progress, onValueChange = { progress = it }, valueRange = 0f..100f)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onSave(
                            (initial ?: Goal()).copy(
                                title = title,
                                category = category,
                                period = period,
                                status = if (progress.toInt() == 100) "Completed" else status,
                                motivation = motivation,
                                deadline = deadline,
                                progress = progress.toLong()
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("save_goal_btn")
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun HabitsTabContent(viewModel: BecomeViewModel) {
    val habits by viewModel.habits.collectAsStateWithLifecycle()
    val today = remember { todayDateKey() }
    val last14Days = remember { (13 downTo 0).map { dateKeyForOffsetDays(-it) } }
    var showAddDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            EditorialCard(containerColor = MaterialTheme.colorScheme.secondaryContainer) {
                Text(
                    "Missed a day? Restart gently — progress isn't perfection.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
        item {
            Button(
                onClick = { showAddDialog = true },
                modifier = Modifier.fillMaxWidth().testTag("new_habit_btn"),
                shape = RoundedCornerShape(50)
            ) {
                Icon(Icons.Filled.Add, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add Habit or Routine")
            }
        }
        if (habits.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.SelfImprovement,
                    title = "Build Your Rhythms",
                    message = "Start with morning prayer, water, reading, or cybersecurity study."
                )
            }
        } else {
            items(habits, key = { it.id }) { habit ->
                val doneToday = habit.completedDates.contains(today)
                EditorialCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = doneToday,
                            onCheckedChange = { viewModel.toggleHabitToday(habit, today) }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(habit.name, style = MaterialTheme.typography.titleLarge)
                            Text("${habit.category} • ${habit.preferredTime}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        CategoryBadge("${habit.streakCount}d streak", ChampagneGold)
                    }
                    Spacer(Modifier.height(8.dp))
                    ActivityHeatmap(
                        completedSet = habit.completedDates.toSet(),
                        dateKeys = last14Days,
                        activeColor = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Last 14 days • Best: ${habit.bestStreak}d", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        IconButton(onClick = { viewModel.deleteHabit(habit.id) }) {
                            Icon(Icons.Outlined.Delete, "Delete habit", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Morning routine") }
        var timeSlot by remember { mutableStateOf("Morning") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("New Habit") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Habit name") }, modifier = Modifier.fillMaxWidth())
                    ScrollableChipRow(listOf("Morning routine", "Wellness", "Spirituality", "Cybersecurity", "Finances", "Reading", "Self-care"), category, { category = it })
                    ScrollableChipRow(listOf("Morning", "Afternoon", "Evening", "Anytime"), timeSlot, { timeSlot = it })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        viewModel.saveHabit(Habit(name = name, category = category, preferredTime = timeSlot))
                        showAddDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun VisionBoardTabContent(viewModel: BecomeViewModel) {
    val items by viewModel.visionItems.collectAsStateWithLifecycle()
    var selectedBoard by remember { mutableStateOf("All") }
    var showAddDialog by remember { mutableStateOf(false) }

    val filtered = remember(items, selectedBoard) {
        if (selectedBoard == "All") items else items.filter { it.boardCategory == selectedBoard }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ScrollableChipRow(
                items = listOf("All") + BecomeCatalogs.visionBoards,
                selected = selectedBoard,
                onSelect = { selectedBoard = it }
            )
        }
        item {
            Button(
                onClick = { showAddDialog = true },
                modifier = Modifier.fillMaxWidth().testTag("add_vision_btn"),
                shape = RoundedCornerShape(50)
            ) {
                Icon(Icons.Outlined.AddPhotoAlternate, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add Vision Card or Photo")
            }
        }
        // Featured inspiration cards using curated bundled drawables
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                EditorialCard(modifier = Modifier.weight(1f)) {
                    Image(
                        painter = painterResource(id = R.drawable.img_vision_cyber),
                        contentDescription = "Career and cybersecurity inspiration",
                        modifier = Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("Career & Cyber", style = MaterialTheme.typography.titleMedium)
                    Text("Transitioning into tech with poise.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                EditorialCard(modifier = Modifier.weight(1f)) {
                    Image(
                        painter = painterResource(id = R.drawable.img_vision_wellness),
                        contentDescription = "Wellness and morning calm inspiration",
                        modifier = Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("My Wellness Era", style = MaterialTheme.typography.titleMedium)
                    Text("Movement, hydration & serene mornings.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (filtered.isNotEmpty()) {
            items(filtered, key = { it.id }) { card ->
                EditorialCard {
                    if (card.imageUri.isNotBlank()) {
                        AsyncImage(
                            model = card.imageUri,
                            contentDescription = card.title,
                            modifier = Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(14.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        CategoryBadge(card.boardCategory, ChampagneGold)
                        IconButton(onClick = { viewModel.deleteVisionItem(card.id) }) {
                            Icon(Icons.Outlined.Delete, "Remove vision card", modifier = Modifier.size(18.dp))
                        }
                    }
                    Text(card.title, style = MaterialTheme.typography.titleLarge)
                    if (card.quoteText.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text("\"${card.quoteText}\"", style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic), color = MaterialTheme.colorScheme.primary)
                    }
                    if (card.caption.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(card.caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        val context = LocalContext.current
        var title by remember { mutableStateOf("") }
        var quote by remember { mutableStateOf("") }
        var board by remember { mutableStateOf(BecomeCatalogs.visionBoards.first()) }
        var imageUri by remember { mutableStateOf("") }
        val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                try {
                    context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                } catch (_: SecurityException) { }
                imageUri = uri.toString()
            }
        }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add to Vision Board") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = quote, onValueChange = { quote = it }, label = { Text("Affirmation or quote") }, modifier = Modifier.fillMaxWidth())
                    ScrollableChipRow(BecomeCatalogs.visionBoards, board, { board = it })
                    OutlinedButton(
                        onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.PhotoLibrary, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (imageUri.isBlank()) "Pick photo from device" else "Photo selected ✓")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        viewModel.saveVisionItem(VisionItem(boardCategory = board, title = title, quoteText = quote, imageUri = imageUri))
                        showAddDialog = false
                    }
                }) { Text("Pin") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } }
        )
    }
}
