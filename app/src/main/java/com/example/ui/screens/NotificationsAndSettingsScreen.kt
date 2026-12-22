package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import android.widget.Toast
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
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.*
import com.example.notifications.BecomeNotificationHelper
import com.example.ui.BecomeViewModel
import com.example.ui.auth.signOutBecome
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun NotificationsScreen(viewModel: BecomeViewModel, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val prefs by viewModel.localPrefs.collectAsStateWithLifecycle()
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()

    var hasPerm by remember { mutableStateOf(BecomeNotificationHelper.hasPostPermission(context)) }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPerm = granted
        if (!granted) {
            Toast.makeText(context, "Notification permission denied. Enable in device Settings to receive alerts.", Toast.LENGTH_LONG).show()
        }
    }
    var showAdd by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenTopBar("Smart Reminders", "Real Android notifications & quiet hours", onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!hasPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                item {
                    EditorialCard(containerColor = MaterialTheme.colorScheme.secondaryContainer) {
                        Text("Allow Android Notifications", style = MaterialTheme.typography.titleMedium)
                        Text("Required to send real daily reminders, habit nudges, and Focus completion alerts.", style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = { permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }, shape = RoundedCornerShape(50)) {
                            Text("Grant Permission")
                        }
                    }
                }
            }
            item {
                EditorialCard {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("Master Notifications", style = MaterialTheme.typography.titleMedium)
                            Text("Quiet hours: ${prefs.quietHoursStart} – ${prefs.quietHoursEnd}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = prefs.masterNotifications,
                            onCheckedChange = {
                                viewModel.updateNotificationPrefs(it, prefs.quietHoursStart, prefs.quietHoursEnd, prefs.disabledNotifCategories)
                            }
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            if (!hasPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                BecomeNotificationHelper.showNotification(
                                    context, 9991, "BECOMÉ Reminder",
                                    "Good morning. Time to show up for yourself.",
                                    category = "Habits", ignoreQuietHours = true
                                )
                            }
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Send Test Notification") }
                }
            }
            item {
                Button(onClick = { showAdd = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(50)) {
                    Text("+ Create Custom Reminder")
                }
            }
            items(reminders, key = { it.id }) { rem ->
                EditorialCard {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rem.title, style = MaterialTheme.typography.titleMedium)
                            Text(rem.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${rem.timeText} • ${rem.category} • Snooze ${rem.snoozeMinutes}m", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Switch(checked = rem.enabled, onCheckedChange = { viewModel.saveReminder(rem.copy(enabled = it)) })
                        IconButton(onClick = { viewModel.deleteReminder(rem) }) {
                            Icon(Icons.Outlined.Delete, "Delete reminder", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            item {
                EditorialCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Text("Android Reliability Note", style = MaterialTheme.typography.titleSmall)
                    Text("Some Android manufacturers apply aggressive battery optimization that can delay background alarms. Exclude BECOMÉ from battery restrictions in phone Settings for the most punctual reminders.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    if (showAdd) {
        var title by remember { mutableStateOf("") }
        var message by remember { mutableStateOf("Your future cybersecurity career is built one study session at a time.") }
        var time by remember { mutableStateOf("08:00") }
        var category by remember { mutableStateOf("Cybersecurity study") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Custom Reminder") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = message, onValueChange = { message = it }, label = { Text("Personalized message") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = time, onValueChange = { time = it }, label = { Text("Time (HH:mm, 24-hour)") }, modifier = Modifier.fillMaxWidth())
                    ScrollableChipRow(BecomeCatalogs.notificationCategories, category, { category = it })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (BecomeNotificationHelper.parseTimeHm(time) == null) {
                        Toast.makeText(context, "Enter a valid 24-hour time like 08:00 or 21:30.", Toast.LENGTH_SHORT).show()
                    } else if (title.isNotBlank() && message.isNotBlank()) {
                        viewModel.saveReminder(ReminderItem(title = title, message = message, category = category, timeText = time.trim(), enabled = true))
                        showAdd = false
                    }
                }) { Text("Schedule") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun SettingsScreen(viewModel: BecomeViewModel, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val prefs by viewModel.localPrefs.collectAsStateWithLifecycle()

    var name by remember(profile?.displayName) { mutableStateOf(profile?.displayName ?: "") }
    var vision by remember(profile?.vision2027) { mutableStateOf(profile?.vision2027 ?: "") }
    var affirmation by remember(profile?.affirmation) { mutableStateOf(profile?.affirmation ?: "") }
    var currency by remember(profile?.currency) { mutableStateOf(profile?.currency ?: "KES") }
    var stepGoal by remember(profile?.dailyStepGoal) { mutableStateOf((profile?.dailyStepGoal ?: 8000L).toString()) }
    var waterGoal by remember(profile?.waterGoalMl) { mutableStateOf((profile?.waterGoalMl ?: 2500L).toString()) }
    var confirmDelete by remember { mutableStateOf(false) }

    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null && profile != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: SecurityException) { }
            viewModel.saveProfile(profile!!.copy(photoUri = uri.toString()))
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenTopBar("Settings & Profile", "Appearance, currency & data controls", onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                EditorialCard {
                    Text("Appearance", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(8.dp))
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        ThemeMode.entries.forEachIndexed { idx, mode ->
                            SegmentedButton(
                                selected = prefs.themeMode == mode,
                                onClick = { viewModel.setThemeMode(mode) },
                                shape = SegmentedButtonDefaults.itemShape(idx, ThemeMode.entries.size)
                            ) { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) }
                        }
                    }
                }
            }
            item {
                EditorialCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (!profile?.photoUri.isNullOrBlank()) {
                            AsyncImage(
                                model = profile?.photoUri,
                                contentDescription = "Profile photo",
                                modifier = Modifier.size(56.dp).clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Box(
                                modifier = Modifier.size(56.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) { Icon(Icons.Outlined.Person, null, tint = MaterialTheme.colorScheme.primary) }
                        }
                        OutlinedButton(onClick = { avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, shape = RoundedCornerShape(50)) {
                            Text("Change Photo")
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Display name") }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = vision, onValueChange = { vision = it }, label = { Text("2027 Vision statement") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = affirmation, onValueChange = { affirmation = it }, label = { Text("Daily affirmation") }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    Text("Preferred Currency", style = MaterialTheme.typography.labelMedium)
                    ScrollableChipRow(BecomeCatalogs.currencies, currency, { currency = it })
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = stepGoal, onValueChange = { stepGoal = it.filter(Char::isDigit) }, label = { Text("Step goal") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = waterGoal, onValueChange = { waterGoal = it.filter(Char::isDigit) }, label = { Text("Water (ml)") }, modifier = Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            val base = profile ?: UserProfile()
                            viewModel.saveProfile(
                                base.copy(
                                    displayName = name.ifBlank { "Friend" },
                                    vision2027 = vision,
                                    affirmation = affirmation,
                                    currency = currency,
                                    dailyStepGoal = stepGoal.toLongOrNull() ?: 8000L,
                                    waterGoalMl = waterGoal.toLongOrNull() ?: 2500L
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(50)
                    ) { Text("Save Profile") }
                }
            }
            item {
                EditorialCard {
                    Text("Data Backup & Account", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            val json = viewModel.buildJsonBackup()
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "application/json"
                                putExtra(Intent.EXTRA_SUBJECT, "BECOMÉ Data Backup")
                                putExtra(Intent.EXTRA_TEXT, json)
                            }
                            try {
                                context.startActivity(Intent.createChooser(send, "Export BECOMÉ Backup"))
                            } catch (_: Exception) {
                                Toast.makeText(context, "No share app available on this device.", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(50)
                    ) {
                        Icon(Icons.Outlined.Download, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Export JSON Backup")
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { signOutBecome(credentialManager, scope) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(50)
                    ) { Text("Sign Out") }
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = { confirmDelete = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Delete All My Cloud Data", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete all data?") },
            text = { Text("This permanently deletes your goals, habits, journal entries, finances, and settings from cloud storage. This cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDelete = false
                        viewModel.deleteAllData { onBack() }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete Everything") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun OnboardingDialog(viewModel: BecomeViewModel, onDismiss: () -> Unit) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    var name by remember { mutableStateOf(profile?.displayName ?: "") }
    var vision by remember { mutableStateOf("") }
    var affirmation by remember { mutableStateOf("I show up with grace, discipline, and quiet confidence.") }
    var stepGoal by remember { mutableStateOf("8000") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Welcome to Your 2027 Era", style = MaterialTheme.typography.headlineMedium) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Share as much or as little as you'd like — you can edit everything anytime.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Your name") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = vision, onValueChange = { vision = it }, label = { Text("What kind of woman are you becoming in 2027?") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                OutlinedTextField(value = affirmation, onValueChange = { affirmation = it }, label = { Text("Personal affirmation") }, modifier = Modifier.fillMaxWidth())
                ScrollableChipRow(listOf("5000", "8000", "10000"), stepGoal, { stepGoal = it })
            }
        },
        confirmButton = {
            Button(onClick = {
                viewModel.completeOnboarding(name, vision, affirmation, stepGoal.toLongOrNull() ?: 8000L)
                onDismiss()
            }) { Text("Begin 2027") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Skip for now") } }
    )
}
