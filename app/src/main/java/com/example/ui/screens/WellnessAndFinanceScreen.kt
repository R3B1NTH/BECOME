package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*
import com.example.ui.BecomeViewModel
import com.example.ui.components.*
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun WellnessAndFinanceScreen(viewModel: BecomeViewModel) {
    var selectedTab by remember { mutableIntStateOf(0) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text("Wellness & Wealth", style = MaterialTheme.typography.headlineLarge)
            Text("Your physical vitality & financial stewardship", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(12.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 2)
                ) { Text("My Wellness Era") }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 2)
                ) { Text("Finance (KES)") }
            }
        }
        if (selectedTab == 0) WellnessTabContent(viewModel) else FinanceTabContent(viewModel)
    }
}

@Composable
private fun WellnessTabContent(viewModel: BecomeViewModel) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val logs by viewModel.wellnessLogs.collectAsStateWithLifecycle()
    val prefs by viewModel.localPrefs.collectAsStateWithLifecycle()
    val today = remember { todayDateKey() }

    var hasActivityPerm by remember { mutableStateOf(viewModel.hasStepPermission()) }
    val activityPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasActivityPerm = granted
        if (granted) viewModel.tryStartStepSensor()
    }

    val manualStepsToday = logs.filter { it.dateKey == today && it.logKind == "STEPS" }.sumOf { it.steps }
    val sensorStepsToday = computeSensorStepsToday(prefs, today)
    val totalSteps = manualStepsToday + sensorStepsToday
    val stepGoal = profile?.dailyStepGoal ?: 8000L
    val waterToday = logs.filter { it.dateKey == today && it.logKind == "WATER" }.sumOf { it.waterMl }
    val waterGoal = profile?.waterGoalMl ?: 2500L

    val last7Chart = remember(logs, sensorStepsToday) {
        (6 downTo 0).map { offset ->
            val key = dateKeyForOffsetDays(-offset)
            val label = try {
                val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(key)
                SimpleDateFormat("E", Locale.US).format(parsed ?: Date()).take(1)
            } catch (_: Exception) { "D" }
            val sum = logs.filter { it.dateKey == key && it.logKind == "STEPS" }.sumOf { it.steps } +
                if (offset == 0) sensorStepsToday else 0L
            label to sum.toFloat()
        }
    }

    var showLogWorkout by remember { mutableStateOf(false) }
    var showLogSteps by remember { mutableStateOf(false) }
    var showLogMeal by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Steps Ring Hero
        item {
            EditorialCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    ProgressRing(
                        progress = (totalSteps.toFloat() / stepGoal.coerceAtLeast(1L)).coerceIn(0f, 1f),
                        size = 94.dp,
                        strokeWidth = 9.dp,
                        indicatorColor = CategoryFitness
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$totalSteps", style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily))
                            Text("steps", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Daily Step Goal: $stepGoal", style = MaterialTheme.typography.titleMedium)
                        Text("${(stepGoal - totalSteps).coerceAtLeast(0L)} steps remaining", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            if (viewModel.isStepHardwareAvailable && hasActivityPerm)
                                "Live hardware sensor active (+ manual logs)"
                            else if (viewModel.isStepHardwareAvailable)
                                "Hardware sensor available — allow Activity Recognition for auto count."
                            else
                                "No step counter sensor detected — use manual step entry.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { showLogSteps = true }, shape = RoundedCornerShape(50), modifier = Modifier.weight(1f)) {
                        Text("Log Steps")
                    }
                    if (viewModel.isStepHardwareAvailable && !hasActivityPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        OutlinedButton(
                            onClick = { activityPermLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION) },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.weight(1f)
                        ) { Text("Enable Sensor") }
                    }
                }
            }
        }

        // 7-day trend chart
        item {
            EditorialCard {
                Text("Weekly Step Trends", style = MaterialTheme.typography.titleLarge)
                Text("Based strictly on recorded sensor & manual entries.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                MiniBarChart(values = last7Chart, barColor = CategoryFitness)
            }
        }

        // Water & Quick Actions
        item {
            EditorialCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("Water Intake", style = MaterialTheme.typography.titleLarge)
                        Text("${waterToday}ml / ${waterGoal}ml", style = MaterialTheme.typography.bodySmall, color = CategoryStudy)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { viewModel.addQuickWater(250L) }, shape = RoundedCornerShape(50)) { Text("+250") }
                        Button(onClick = { viewModel.addQuickWater(500L) }, shape = RoundedCornerShape(50)) { Text("+500") }
                    }
                }
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { (waterToday.toFloat() / waterGoal.coerceAtLeast(1L)).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50)),
                    color = CategoryStudy
                )
            }
        }

        // Quick Log Buttons
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { showLogWorkout = true }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(50)) {
                    Icon(Icons.Outlined.FitnessCenter, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Workout")
                }
                OutlinedButton(onClick = { showLogMeal = true }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(50)) {
                    Icon(Icons.Outlined.Restaurant, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Meal / Log")
                }
            }
        }

        // Recent Wellness History
        val history = logs.filter { it.logKind != "WATER" }.sortedByDescending { it.dateKey }.take(15)
        if (history.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.DirectionsWalk,
                    title = "No workouts logged yet",
                    message = "Log your walks, gym sessions, Kenyan meals, or daily sleep hours."
                )
            }
        } else {
            items(history, key = { it.id }) { log ->
                EditorialCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(log.title.ifBlank { log.activityType.ifBlank { log.logKind } }, style = MaterialTheme.typography.titleMedium)
                            val detail = buildString {
                                append(log.dateKey)
                                if (log.steps > 0) append(" • ${log.steps} steps")
                                if (log.durationMinutes > 0) append(" • ${log.durationMinutes} min")
                                if (log.sleepHours > 0) append(" • ${log.sleepHours}h sleep")
                                if (log.mood.isNotBlank()) append(" • ${log.mood}")
                            }
                            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { viewModel.deleteWellnessLog(log.id) }) {
                            Icon(Icons.Outlined.Delete, "Delete log", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    if (showLogSteps) {
        var stepsText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showLogSteps = false },
            title = { Text("Manual Step Entry") },
            text = { OutlinedTextField(value = stepsText, onValueChange = { stepsText = it.filter(Char::isDigit) }, label = { Text("Steps to add today") }, modifier = Modifier.fillMaxWidth()) },
            confirmButton = {
                Button(onClick = {
                    val s = stepsText.toLongOrNull() ?: 0L
                    if (s > 0L) {
                        viewModel.saveWellnessLog(WellnessLog(dateKey = today, logKind = "STEPS", steps = s, title = "Manual steps ($s)"))
                        showLogSteps = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showLogSteps = false }) { Text("Cancel") } }
        )
    }

    if (showLogWorkout) {
        var type by remember { mutableStateOf(BecomeCatalogs.workoutTypes.first()) }
        var mins by remember { mutableStateOf("30") }
        var notes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showLogWorkout = false },
            title = { Text("Log Workout") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ScrollableChipRow(BecomeCatalogs.workoutTypes, type, { type = it })
                    OutlinedTextField(value = mins, onValueChange = { mins = it.filter(Char::isDigit) }, label = { Text("Duration (minutes)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveWellnessLog(
                        WellnessLog(
                            dateKey = today, logKind = "WORKOUT", activityType = type,
                            title = type, durationMinutes = mins.toLongOrNull() ?: 30L, notes = notes
                        )
                    )
                    showLogWorkout = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showLogWorkout = false }) { Text("Cancel") } }
        )
    }

    if (showLogMeal) {
        var meal by remember { mutableStateOf(BecomeCatalogs.kenyanMeals.first()) }
        var sleepHrs by remember { mutableStateOf("7.5") }
        var mood by remember { mutableStateOf("Peaceful") }
        AlertDialog(
            onDismissRequest = { showLogMeal = false },
            title = { Text("Log Kenyan Meal & Check-In") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ScrollableChipRow(BecomeCatalogs.kenyanMeals.map { it.substringBefore("+").trim() }, meal.substringBefore("+").trim(), { sel ->
                        meal = BecomeCatalogs.kenyanMeals.firstOrNull { it.startsWith(sel) } ?: sel
                    })
                    OutlinedTextField(value = meal, onValueChange = { meal = it }, label = { Text("Meal") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = sleepHrs, onValueChange = { sleepHrs = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Sleep hours (optional)") }, modifier = Modifier.fillMaxWidth())
                    ScrollableChipRow(BecomeCatalogs.moods, mood, { mood = it })
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveWellnessLog(
                        WellnessLog(
                            dateKey = today, logKind = "MEAL", title = meal,
                            sleepHours = sleepHrs.toDoubleOrNull() ?: 0.0, mood = mood
                        )
                    )
                    showLogMeal = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showLogMeal = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun FinanceTabContent(viewModel: BecomeViewModel) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val txs by viewModel.transactions.collectAsStateWithLifecycle()
    val savings by viewModel.savingsGoals.collectAsStateWithLifecycle()
    val budgets by viewModel.budgets.collectAsStateWithLifecycle()
    val currency = profile?.currency ?: "KES"
    val month = remember { currentMonthKey() }

    val income = txs.filter { it.txType == "INCOME" }.sumOf { it.amount }
    val expense = txs.filter { it.txType == "EXPENSE" }.sumOf { it.amount }
    val balance = income - expense
    val totalSaved = savings.sumOf { it.currentAmount }

    val spendByCat = remember(txs, month) {
        txs.filter { it.txType == "EXPENSE" && it.dateKey.startsWith(month) }
            .groupBy { it.category }
            .map { (k, v) -> k.take(4) to v.sumOf { it.amount }.toFloat() }
            .sortedByDescending { it.second }
            .take(6)
    }

    var showTxDialog by remember { mutableStateOf(false) }
    var showSavingsDialog by remember { mutableStateOf(false) }
    var showBudgetDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            EditorialCard(containerColor = MaterialTheme.colorScheme.primary) {
                Text("AVAILABLE BALANCE", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                Spacer(Modifier.height(4.dp))
                Text(formatMoney(balance, currency), style = MaterialTheme.typography.displayMedium, color = WarmCream)
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("Income", style = MaterialTheme.typography.labelSmall, color = SoftBlush)
                        Text(formatMoney(income, currency), style = MaterialTheme.typography.titleMedium, color = WarmCream)
                    }
                    Column {
                        Text("Expenses", style = MaterialTheme.typography.labelSmall, color = SoftBlush)
                        Text(formatMoney(expense, currency), style = MaterialTheme.typography.titleMedium, color = WarmCream)
                    }
                    Column {
                        Text("Saved", style = MaterialTheme.typography.labelSmall, color = SoftBlush)
                        Text(formatMoney(totalSaved, currency), style = MaterialTheme.typography.titleMedium, color = ChampagneGold)
                    }
                }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { showTxDialog = true }, modifier = Modifier.weight(1f).testTag("add_tx_btn"), shape = RoundedCornerShape(50)) {
                    Text("+ Transaction")
                }
                OutlinedButton(onClick = { showSavingsDialog = true }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(50)) {
                    Text("+ Savings")
                }
            }
        }
        if (spendByCat.isNotEmpty()) {
            item {
                EditorialCard {
                    Text("Monthly Spending Breakdown", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(8.dp))
                    MiniBarChart(values = spendByCat, barColor = Wine)
                }
            }
        }
        // Budgets
        item {
            EditorialCard {
                SectionHeader(title = "Category Budgets", actionLabel = "+ Limit", onAction = { showBudgetDialog = true })
                if (budgets.isEmpty()) {
                    Text("Set monthly limits for Food, Transport, Rent, or Bills.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    budgets.forEach { b ->
                        val spent = txs.filter { it.txType == "EXPENSE" && it.category == b.category && it.dateKey.startsWith(b.monthKey) }.sumOf { it.amount }
                        val ratio = (spent / b.monthlyLimit.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f)
                        Column(modifier = Modifier.padding(vertical = 6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(b.category, style = MaterialTheme.typography.titleSmall)
                                Text("${formatMoney(spent, currency)} / ${formatMoney(b.monthlyLimit, currency)}", style = MaterialTheme.typography.labelSmall, color = if (spent > b.monthlyLimit) ErrorCrimson else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            LinearProgressIndicator(
                                progress = { ratio },
                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp).height(6.dp).clip(RoundedCornerShape(50)),
                                color = if (spent > b.monthlyLimit) ErrorCrimson else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
        // Savings Goals
        if (savings.isNotEmpty()) {
            item { SectionHeader(title = "Savings Goals") }
            items(savings, key = { it.id }) { sg ->
                EditorialCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(sg.name, style = MaterialTheme.typography.titleMedium)
                            Text("${formatMoney(sg.currentAmount, currency)} of ${formatMoney(sg.targetAmount, currency)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { viewModel.deleteSavingsGoal(sg.id) }) {
                            Icon(Icons.Outlined.Delete, "Delete savings goal", modifier = Modifier.size(18.dp))
                        }
                    }
                    LinearProgressIndicator(
                        progress = { (sg.currentAmount / sg.targetAmount.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp).height(6.dp).clip(RoundedCornerShape(50)),
                        color = ChampagneGold
                    )
                }
            }
        }
        // Recent Transactions
        item { SectionHeader(title = "Recent Transactions") }
        if (txs.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.AccountBalanceWallet,
                    title = "No transactions recorded",
                    message = "Track your M-Pesa, bank, and cash flow with clarity in $currency."
                )
            }
        } else {
            items(txs.sortedByDescending { it.dateKey }, key = { it.id }) { tx ->
                EditorialCard {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tx.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${tx.category} • ${tx.paymentMethod} • ${tx.dateKey}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            text = (if (tx.txType == "INCOME") "+" else "-") + formatMoney(tx.amount, currency),
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                            color = if (tx.txType == "INCOME") SuccessGreen else ErrorCrimson
                        )
                        IconButton(onClick = { viewModel.deleteTransaction(tx.id) }) {
                            Icon(Icons.Outlined.Delete, "Delete transaction", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    if (showTxDialog) {
        var title by remember { mutableStateOf("") }
        var amount by remember { mutableStateOf("") }
        var txType by remember { mutableStateOf("EXPENSE") }
        var category by remember { mutableStateOf("Food") }
        var method by remember { mutableStateOf("M-Pesa") }
        AlertDialog(
            onDismissRequest = { showTxDialog = false },
            title = { Text("Add Transaction") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ScrollableChipRow(listOf("EXPENSE", "INCOME"), txType, { txType = it })
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = amount, onValueChange = { amount = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Amount ($currency)") }, modifier = Modifier.fillMaxWidth())
                    ScrollableChipRow(BecomeCatalogs.financeCategories, category, { category = it })
                    ScrollableChipRow(BecomeCatalogs.paymentMethods, method, { method = it })
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = amount.toDoubleOrNull() ?: 0.0
                    if (title.isNotBlank() && amt > 0.0) {
                        viewModel.saveTransaction(FinanceTransaction(title = title, amount = amt, txType = txType, category = category, paymentMethod = method))
                        showTxDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showTxDialog = false }) { Text("Cancel") } }
        )
    }

    if (showSavingsDialog) {
        var name by remember { mutableStateOf("") }
        var target by remember { mutableStateOf("50000") }
        var current by remember { mutableStateOf("0") }
        AlertDialog(
            onDismissRequest = { showSavingsDialog = false },
            title = { Text("New Savings Goal") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Goal name (e.g. Emergency fund)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = target, onValueChange = { target = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Target ($currency)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = current, onValueChange = { current = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Saved so far ($currency)") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    val t = target.toDoubleOrNull() ?: 0.0
                    if (name.isNotBlank() && t > 0.0) {
                        viewModel.saveSavingsGoal(SavingsGoal(name = name, targetAmount = t, currentAmount = current.toDoubleOrNull() ?: 0.0))
                        showSavingsDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showSavingsDialog = false }) { Text("Cancel") } }
        )
    }

    if (showBudgetDialog) {
        var category by remember { mutableStateOf("Food") }
        var limit by remember { mutableStateOf("10000") }
        AlertDialog(
            onDismissRequest = { showBudgetDialog = false },
            title = { Text("Set Monthly Budget") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ScrollableChipRow(BecomeCatalogs.financeCategories, category, { category = it })
                    OutlinedTextField(value = limit, onValueChange = { limit = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Monthly limit ($currency)") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    val l = limit.toDoubleOrNull() ?: 0.0
                    if (l > 0.0) {
                        viewModel.saveBudget(CategoryBudget(category = category, monthlyLimit = l, monthKey = month))
                        showBudgetDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showBudgetDialog = false }) { Text("Cancel") } }
        )
    }
}
