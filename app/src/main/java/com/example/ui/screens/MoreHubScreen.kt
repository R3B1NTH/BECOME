package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.*
import com.example.ui.BecomeViewModel
import com.example.ui.components.*
import com.example.ui.theme.*

data class HubEntry(val key: String, val title: String, val subtitle: String, val icon: ImageVector, val color: Color)

@Composable
fun MoreHubScreen(
    viewModel: BecomeViewModel,
    onOpenModule: (String) -> Unit
) {
    val entries = remember {
        listOf(
            HubEntry("CYBER", "Cybersecurity HQ", "Roadmap, labs, certs & projects", Icons.Outlined.Security, CategoryStudy),
            HubEntry("COACH", "MY BECOMÉ COACH", "AI assistant & brain dump organizer", Icons.Outlined.AutoAwesome, DeepBurgundy),
            HubEntry("SPIRIT", "Spiritual Growth", "Scriptures, prayer & gratitude", Icons.Outlined.MenuBook, CategorySpirit),
            HubEntry("FAMILY", "Family & Relationships", "Birthdays, events & check-ins", Icons.Outlined.FavoriteBorder, CategoryFamily),
            HubEntry("JOURNAL", "Private Journal", "Reflections, moods & letters", Icons.Outlined.EditNote, Wine),
            HubEntry("ANALYTICS", "Analytics & 2027", "Look how far you have come", Icons.Outlined.Insights, ChampagneGold),
            HubEntry("NOTIFICATIONS", "Smart Reminders", "Custom Android alerts & quiet hours", Icons.Outlined.NotificationsActive, CategoryFitness),
            HubEntry("SETTINGS", "Settings & Profile", "Theme, KES currency, backup & lock", Icons.Outlined.Settings, CategoryGeneral)
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Life Command Centre", style = MaterialTheme.typography.headlineLarge)
            Text("Every pillar of your 2027 transformation", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        items(entries.chunked(2)) { pair ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { entry ->
                    EditorialCard(
                        modifier = Modifier.weight(1f).testTag("hub_${entry.key.lowercase()}"),
                        onClick = { onOpenModule(entry.key) }
                    ) {
                        Box(
                            modifier = Modifier.size(42.dp).clip(CircleShape).background(entry.color.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(entry.icon, entry.title, tint = entry.color, modifier = Modifier.size(22.dp))
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(entry.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(2.dp))
                        Text(entry.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
fun SubScreenTopBar(title: String, subtitle: String? = null, onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun CybersecurityHqScreen(viewModel: BecomeViewModel, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val items by viewModel.cyberItems.collectAsStateWithLifecycle()
    var tab by remember { mutableStateOf("TOPIC") }
    var showAdd by remember { mutableStateOf(false) }
    val tabs = listOf("TOPIC" to "Roadmap", "LAB" to "Labs", "PROJECT" to "Projects", "CERT" to "Certs", "SAFETY" to "Safety")

    val filtered = remember(items, tab) { items.filter { it.itemType == tab } }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenTopBar("Cybersecurity HQ", "Business Admin → Tech Career Roadmap", onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                EditorialCard(containerColor = Charcoal) {
                    Text("AUTHORIZED LABS ONLY", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                    Spacer(Modifier.height(4.dp))
                    Text("Practice exclusively on owned or authorized platforms (TryHackMe, HTB, PortSwigger, local VMs). Never store passwords or keys here.", style = MaterialTheme.typography.bodySmall, color = WarmCream.copy(alpha = 0.85f))
                }
            }
            item {
                ScrollableChipRow(
                    items = tabs.map { it.second },
                    selected = tabs.first { it.first == tab }.second,
                    onSelect = { label -> tab = tabs.first { it.second == label }.first }
                )
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { showAdd = true }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(50)) {
                        Text("+ Add ${tabs.first { it.first == tab }.second}")
                    }
                    if (items.isEmpty()) {
                        OutlinedButton(onClick = { viewModel.seedCyberRoadmap() }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(50)) {
                            Text("Load Roadmap")
                        }
                    }
                }
            }
            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.Security,
                        title = "Start this track",
                        message = "Tap 'Load Roadmap' to populate all 15 cybersecurity topics, certifications, and digital safety hygiene items."
                    )
                }
            } else {
                items(filtered, key = { it.id }) { item ->
                    EditorialCard {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            if (item.itemType == "SAFETY") {
                                Checkbox(
                                    checked = item.completed,
                                    onCheckedChange = { checked ->
                                        viewModel.saveCyberItem(item.copy(completed = checked, progress = if (checked) 100L else 0L, status = if (checked) "Completed" else "Not started"))
                                    }
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.titleMedium)
                                val meta = listOfNotNull(item.subtitle.takeIf { it.isNotBlank() }, item.difficulty.takeIf { it.isNotBlank() }, item.status).joinToString(" • ")
                                Text(meta, style = MaterialTheme.typography.labelSmall, color = CategoryStudy)
                                if (item.toolsOrLink.isNotBlank()) {
                                    Text(item.toolsOrLink, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            IconButton(onClick = { viewModel.deleteCyberItem(item.id) }) {
                                Icon(Icons.Outlined.Delete, "Delete item", modifier = Modifier.size(18.dp))
                            }
                        }
                        if (item.itemType != "SAFETY") {
                            var sliderVal by remember(item.id, item.progress) { mutableFloatStateOf(item.progress.toFloat()) }
                            Spacer(Modifier.height(6.dp))
                            Slider(
                                value = sliderVal,
                                onValueChange = { sliderVal = it },
                                onValueChangeFinished = {
                                    val next = sliderVal.toLong().coerceIn(0L, 100L)
                                    val st = when {
                                        next == 100L -> "Proficient"
                                        next >= 50L -> "Practising"
                                        next > 0L -> "Learning"
                                        else -> "Not started"
                                    }
                                    viewModel.saveCyberItem(item.copy(progress = next, status = st, completed = next == 100L))
                                },
                                valueRange = 0f..100f
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("${sliderVal.toInt()}% complete", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily))
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TextButton(onClick = {
                                        val next = (item.progress + 25L).coerceAtMost(100L)
                                        val st = when {
                                            next == 100L -> "Proficient"
                                            next >= 50L -> "Practising"
                                            else -> "Learning"
                                        }
                                        viewModel.saveCyberItem(item.copy(progress = next, status = st, completed = next == 100L))
                                    }) { Text("+25%") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var title by remember { mutableStateOf("") }
        var sub by remember { mutableStateOf(if (tab == "LAB") "TryHackMe" else "") }
        var tools by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Add to Cybersecurity HQ") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = sub, onValueChange = { sub = it }, label = { Text(if (tab == "LAB") "Platform" else "Subtitle / Domain") }, modifier = Modifier.fillMaxWidth())
                    if (tab == "LAB") ScrollableChipRow(BecomeCatalogs.cyberPlatforms, sub, { sub = it })
                    OutlinedTextField(value = tools, onValueChange = { tools = it }, label = { Text("Tools / GitHub URL") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Lessons learnt / Notes") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        viewModel.saveCyberItem(CyberItem(itemType = tab, title = title, subtitle = sub, toolsOrLink = tools, notes = notes, status = "Learning"))
                        showAdd = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun SpiritualityScreen(viewModel: BecomeViewModel, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val entries by viewModel.spiritualEntries.collectAsStateWithLifecycle()
    var filter by remember { mutableStateOf("PRAYER") }
    var showAdd by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenTopBar("Spiritual Growth", "Scripture, prayer journal & gratitude", onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item { ScrollableChipRow(listOf("PRAYER", "SCRIPTURE", "GRATITUDE", "ROUTINE", "EVENT"), filter, { filter = it }) }
            item {
                Button(onClick = { showAdd = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(50)) {
                    Text("+ New $filter Entry")
                }
            }
            val list = entries.filter { it.entryType == filter }.sortedByDescending { it.dateKey }
            if (list.isEmpty()) {
                item { EmptyStateCard(Icons.Outlined.MenuBook, "Quiet space for reflection", "Record daily scriptures, prayers, answered prayers, or church gatherings.") }
            } else {
                items(list, key = { it.id }) { e ->
                    EditorialCard {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(e.title, style = MaterialTheme.typography.titleMedium)
                                if (e.referenceText.isNotBlank()) Text(e.referenceText, style = MaterialTheme.typography.labelSmall, color = CategorySpirit)
                                if (e.content.isNotBlank()) Text(e.content, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (e.entryType == "PRAYER") {
                                TextButton(onClick = { viewModel.saveSpiritualEntry(e.copy(answered = !e.answered)) }) {
                                    Text(if (e.answered) "Answered ✓" else "Mark Answered", color = if (e.answered) SuccessGreen else MaterialTheme.colorScheme.primary)
                                }
                            }
                            IconButton(onClick = { viewModel.deleteSpiritualEntry(e.id) }) {
                                Icon(Icons.Outlined.Delete, "Delete", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var title by remember { mutableStateOf("") }
        var ref by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Add $filter") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = ref, onValueChange = { ref = it }, label = { Text("Scripture / Reference (optional)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Reflection / Prayer") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        viewModel.saveSpiritualEntry(SpiritualEntry(entryType = filter, title = title, referenceText = ref, content = body))
                        showAdd = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun FamilyRelationshipsScreen(viewModel: BecomeViewModel, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val items by viewModel.relationships.collectAsStateWithLifecycle()
    var showAdd by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenTopBar("Family & Relationships", "Birthdays, occasions & thoughtful actions", onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Button(onClick = { showAdd = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(50)) {
                    Text("+ Add Occasion or Check-In")
                }
            }
            if (items.isEmpty()) {
                item { EmptyStateCard(Icons.Outlined.FavoriteBorder, "Nurture what matters", "Keep birthdays, anniversaries, visits, and thoughtful calls close to heart.") }
            } else {
                items(items.sortedBy { it.dateKey }, key = { it.id }) { rel ->
                    EditorialCard {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Checkbox(checked = rel.done, onCheckedChange = { viewModel.saveRelationship(rel.copy(done = it)) })
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${rel.eventTitle} — ${rel.personName}", style = MaterialTheme.typography.titleMedium)
                                Text("${rel.relation} • ${rel.eventType} • ${rel.dateKey}", style = MaterialTheme.typography.labelSmall, color = CategoryFamily)
                                if (rel.actionNote.isNotBlank()) Text(rel.actionNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { viewModel.deleteRelationship(rel.id) }) {
                                Icon(Icons.Outlined.Delete, "Delete", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var title by remember { mutableStateOf("") }
        var date by remember { mutableStateOf(todayDateKey()) }
        var action by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Add Important Occasion") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Person's name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Occasion / Birthday") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Date (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = action, onValueChange = { action = it }, label = { Text("Thoughtful action") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank() && title.isNotBlank()) {
                        viewModel.saveRelationship(RelationshipItem(personName = name, eventTitle = title, dateKey = date, actionNote = action))
                        showAdd = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun PrivateJournalScreen(viewModel: BecomeViewModel, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val entries by viewModel.journalEntries.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("All") }
    var showAdd by remember { mutableStateOf(false) }

    val filtered = remember(entries, query, category) {
        entries.filter {
            (category == "All" || it.category == category) &&
                (query.isBlank() || it.title.contains(query, true) || it.content.contains(query, true))
        }.sortedByDescending { it.dateKey }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenTopBar("Private Journal", "Never shared with AI automatically", onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Search reflections...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, null) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(50)
                )
            }
            item { ScrollableChipRow(listOf("All") + BecomeCatalogs.journalCategories, category, { category = it }) }
            item {
                Button(onClick = { showAdd = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(50)) {
                    Icon(Icons.Outlined.EditNote, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Write New Entry")
                }
            }
            if (filtered.isEmpty()) {
                item { EmptyStateCard(Icons.Outlined.Book, "Your sanctuary on paper", "Write freely, express gratitude, capture lessons, or leave a letter for future you.") }
            } else {
                items(filtered, key = { it.id }) { e ->
                    EditorialCard {
                        if (e.imageUri.isNotBlank()) {
                            AsyncImage(
                                model = e.imageUri,
                                contentDescription = e.title,
                                modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(12.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            CategoryBadge(e.category, Wine)
                            Text("${e.mood} • ${e.dateKey}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(e.title, style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(4.dp))
                        Text(e.content, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            IconButton(onClick = { viewModel.deleteJournalEntry(e.id) }) {
                                Icon(Icons.Outlined.Delete, "Delete entry", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        val context = LocalContext.current
        var title by remember { mutableStateOf("") }
        var content by remember { mutableStateOf("") }
        var cat by remember { mutableStateOf("Daily journal") }
        var mood by remember { mutableStateOf("Peaceful") }
        var imageUri by remember { mutableStateOf("") }
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                try {
                    context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                } catch (_: SecurityException) { }
                imageUri = uri.toString()
            }
        }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("New Journal Entry") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Write freely...") }, modifier = Modifier.fillMaxWidth(), minLines = 4)
                    ScrollableChipRow(BecomeCatalogs.journalCategories, cat, { cat = it })
                    ScrollableChipRow(BecomeCatalogs.moods, mood, { mood = it })
                    OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (imageUri.isBlank()) "Attach photo (optional)" else "Photo attached ✓")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (content.isNotBlank()) {
                        viewModel.saveJournalEntry(JournalEntry(title = title.ifBlank { "Reflection" }, content = content, category = cat, mood = mood, imageUri = imageUri))
                        showAdd = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
        )
    }
}
