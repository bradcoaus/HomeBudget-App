package com.example.homebudget

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.homebudget.data.BudgetDatabase
import com.example.homebudget.ui.theme.HomebudgetTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val db = BudgetDatabase.get(applicationContext)
        val dao = db.dao()

        setContent {
            HomebudgetTheme {
                val factory = BudgetViewModelFactory(dao)
                BudgetApp(factory)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetApp(factory: BudgetViewModelFactory) {
    val viewModel: BudgetViewModel = viewModel(factory = factory)
    val uiState by viewModel.state.collectAsStateWithLifecycle()

    var selectedFrequency by remember { mutableStateOf(Frequency.MONTHLY) }
    var openGroup by remember { mutableStateOf<ExpenseGroup?>(null) }
    var showAddGroupDialog by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }
    var showSummary by remember { mutableStateOf(false) }

    val expandedIds = remember { mutableStateListOf<String>() }

    var showCalculator by remember { mutableStateOf(false) }

    // Safely seed the database on first launch
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            BudgetDatabase.seedIfEmpty(context, BudgetDatabase.get(context))
        }
    }

    // Intercept physical back button
    BackHandler(enabled = openGroup != null || showSummary || showCalculator) {
        if (openGroup != null) {
            openGroup = null
        } else if (showSummary) {
            showSummary = false
        } else if (showCalculator) {
            showCalculator = false
        }
    }

    if (showSummary) {
        SummaryScreen(
            groups = uiState.groups,
            income = uiState.income,
            displayFreq = selectedFrequency,
            onBack = { showSummary = false }
        )
        return
    }

    if (showCalculator) {
        CalculatorScreen(onBack = { showCalculator = false })
        return
    }

    if (openGroup != null) {
        val currentGroup = uiState.groups.find { it.id == openGroup!!.id } ?: openGroup!!
        val groupId = currentGroup.id
        val groupColor = currentGroup.color.toArgb().toLong()

        ExpenseDetailScreen(
            group = currentGroup,
            displayFreq = selectedFrequency,
            onBack = { openGroup = null },
            onSave = { itemId, amount, freq ->
                viewModel.updateItemAmount(itemId, amount, freq)
            },
            onAddItem = { newName ->
                viewModel.addItem(groupId, newName)
            },
            onDeleteItem = { itemId ->
                viewModel.deleteItem(itemId)
            },
            onRenameGroup = { newName ->
                viewModel.updateGroupName(groupId, newName)
            },
            onDeleteGroup = {
                viewModel.deleteGroup(groupId)
            }
        )
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text("🏠 My Budget", fontWeight = FontWeight.Bold)
                },
                actions = {
                    TextButton(onClick = { showSummary = true }) {
                        Text("Summary", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                    TextButton(onClick = { showCalculator = true }) {
                        Text("Calculator", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = { showClearDialog = true }) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "Clear All Values",
                            tint = Color.Red
                        )
                    }
                    IconButton(onClick = { showAddGroupDialog = true }) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Add Category",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            CompactIncomeBar(
                income = uiState.income,
                displayFreq = selectedFrequency,
                onIncomeChanged = { amount, freq -> viewModel.updateIncome(amount, freq) }
            )

            FrequencySelector(
                selected = selectedFrequency,
                onSelect = { selectedFrequency = it }
            )

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(uiState.groups) { group ->
                    val isExpanded = group.id in expandedIds
                    GroupCard(
                        group = group,
                        displayFreq = selectedFrequency,
                        isExpanded = isExpanded,
                        onToggleExpand = {
                            if (isExpanded) expandedIds.remove(group.id)
                            else expandedIds.add(group.id)
                        },
                        onOpen = { openGroup = group }
                    )
                }
            }

            val totalExpenses = uiState.groups.sumOf { it.groupTotal(selectedFrequency) }
            val totalIncome = uiState.income.convertedAmount(selectedFrequency)
            BottomSummaryBar(
                income = totalIncome,
                expenses = totalExpenses,
                freq = selectedFrequency
            )
        }
    }

    if (showAddGroupDialog) {
        AddCategoryDialog(
            onDismiss = { showAddGroupDialog = false },
            onAdd = { name, colorArgb ->
                viewModel.addGroup(name, colorArgb)
                showAddGroupDialog = false
            }
        )
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear All Values?") },
            text = { Text("This will reset your income and all expense amounts to $0. Your categories and items will be kept.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.clearAllValues()
                        showClearDialog = false
                    }
                ) {
                    Text("Clear All", color = Color.Red)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun AddCategoryDialog(onDismiss: () -> Unit, onAdd: (String, Long) -> Unit) {
    var name by remember { mutableStateOf("") }
    val colors = listOf(
        0xFF4DB6AC, 0xFFFFB74D, 0xFFBA68C8, 0xFF64B5F6, 0xFFF06292,
        0xFF81C784, 0xFFE57373, 0xFFA1887F, 0xFF90A4AE, 0xFFFFD54F
    )
    var selectedColor by remember { mutableStateOf(colors[0]) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Category") },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Category Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text("Pick a colour:", fontSize = 14.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    colors.chunked(5).forEach { rowColors ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            rowColors.forEach { c ->
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .background(Color(c), RoundedCornerShape(18.dp))
                                        .clickable { selectedColor = c }
                                        .then(
                                            if (selectedColor == c) Modifier.border(3.dp, Color.Black, RoundedCornerShape(18.dp))
                                            else Modifier
                                        )
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (name.isNotBlank()) onAdd(name, selectedColor) },
                enabled = name.isNotBlank()
            ) { Text("Add") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun CompactIncomeBar(income: Income, displayFreq: Frequency, onIncomeChanged: (Double, Frequency) -> Unit) {
    var amountText by remember(income.amount) {
        val initialText = if (income.amount == 0.0) ""
        else if (income.amount % 1.0 == 0.0) income.amount.toInt().toString()
        else income.amount.toString()
        mutableStateOf(initialText)
    }
    var menuOpen by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant, // Uses a subtle background colour
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp) // <--- THIS FORCES THE HEIGHT TO BE SMALL
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("\uD83D\uDCB0 Income", fontWeight = FontWeight.Medium, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.width(10.dp))

            // Just a simple inline text field (no big white box)
            Text("$", fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(4.dp))
            BasicTextField(
                value = amountText,
                onValueChange = { new ->
                    if (new.isEmpty() || new.matches(Regex("^\\d*\\.?\\d*$"))) {
                        amountText = new
                        onIncomeChanged(new.toDoubleOrNull() ?: 0.0, income.frequency)
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                textStyle = TextStyle(fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier.weight(1f)
            )

            Spacer(Modifier.width(8.dp))

            // Clickable text instead of a bulky button
            Box(
                modifier = Modifier
                    .clickable { menuOpen = true }
                    .padding(vertical = 4.dp, horizontal = 4.dp)
            ) {
                Text(
                    text = income.frequency.label,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    INCOME_FREQUENCIES.forEach { f ->
                        DropdownMenuItem(
                            text = { Text(f.label) },
                            onClick = {
                                menuOpen = false
                                onIncomeChanged(income.amount, f)
                            }
                        )
                    }
                }
            }
        }
    }
}


@Composable
fun FrequencySelector(selected: Frequency, onSelect: (Frequency) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Frequency.values().forEach { freq ->
            val isSelected = freq == selected
            Button(
                onClick = { onSelect(freq) },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                    contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                ),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                Text(text = freq.label, fontSize = 11.sp)
            }
        }
    }
}

@Composable
fun GroupCard(
    group: ExpenseGroup,
    displayFreq: Frequency,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onOpen: () -> Unit
) {
    val total = group.groupTotal(displayFreq)

    Card(
        modifier = Modifier
            .fillMaxWidth(),

        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onOpen() }
                        .padding(vertical = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .background(group.color, RoundedCornerShape(3.dp))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(group.name, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }

                Text(
                    text = formatMoney(total),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(4.dp))
                IconButton(
                    onClick = onToggleExpand,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Filled.KeyboardArrowUp
                        else Icons.Filled.KeyboardArrowDown,
                        contentDescription = if (isExpanded) "Collapse" else "Expand",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Column {
                    Spacer(modifier = Modifier.height(6.dp))
                    if (group.items.none { it.amount > 0.0 }) {
                        Text(
                            "Tap the name above to add amounts.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        group.items.forEach { item ->
                            if (item.amount > 0.0) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(item.name, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        formatMoney(item.convertedAmount(displayFreq)),
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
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
fun BottomSummaryBar(income: Double, expenses: Double, freq: Frequency) {
    val leftOver = income - expenses
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shadowElevation = 8.dp,
        color = MaterialTheme.colorScheme.primaryContainer
    ) {
        // Reduced padding from 24.dp/14.dp to 16.dp/6.dp
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Reduced font size to 12.sp
                Text("Income", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(formatMoney(income), fontSize = 12.sp, fontWeight = FontWeight.Bold,color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Expenses", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(formatMoney(expenses), fontSize = 12.sp, fontWeight = FontWeight.Bold,color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            // Reduced divider padding
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Left over (${freq.label})", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(
                    formatMoney(leftOver),
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp, // Slightly smaller than before
                    color = if (leftOver < 0) Color(0xFFD32F2F) else Color(0xFF2E7D32)
                )
            }
        }
    }
}

fun formatMoney(amount: Double): String =
    String.format(Locale.getDefault(), "$%.2f", amount)