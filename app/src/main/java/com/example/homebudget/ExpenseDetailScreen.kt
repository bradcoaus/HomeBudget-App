package com.example.homebudget

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.Delete

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseDetailScreen(
    group: ExpenseGroup,
    displayFreq: Frequency,
    onBack: () -> Unit,
    onSave: (itemId: String, amount: Double, freq: Frequency) -> Unit,
    onAddItem: (String) -> Unit,
    onDeleteItem: (String) -> Unit,          // NEW
    onRenameGroup: (String) -> Unit          // NEW
) {
    var showAddItemDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(group.name, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                // --- ADD THIS BLOCK HERE ---
                actions = {
                    TextButton(onClick = { showRenameDialog = true }) {
                        Text("Rename", color = Color.DarkGray)
                    }
                },
                // ---------------------------
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = group.color.copy(alpha = 0.3f)
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddItemDialog = true },
                containerColor = group.color,
                contentColor = Color.White
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add Item")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .background(Color(0xFFF5F5F5))
        ) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(group.items) { item ->
                    ExpenseItemEditor(
                        item = item,
                        displayFreq = displayFreq,
                        onSave = onSave,
                        onDelete = { onDeleteItem(item.id) } // <-- Make sure this line is there!
                    )
                }
                if (group.items.isEmpty()) {
                    item {
                        Text(
                            "No items yet. Tap + to add one!",
                            color = Color.Gray,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shadowElevation = 8.dp,
                color = group.color.copy(alpha = 0.15f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("${group.name} total", fontWeight = FontWeight.Bold)
                    Text(
                        formatMoney(group.groupTotal(displayFreq)) + " / ${displayFreq.label.lowercase()}",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }

    if (showAddItemDialog) {
        var newItemName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddItemDialog = false },
            title = { Text("New Sub-item") },
            text = {
                OutlinedTextField(
                    value = newItemName,
                    onValueChange = { newItemName = it },
                    label = { Text("Name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newItemName.isNotBlank()) {
                            onAddItem(newItemName)
                            showAddItemDialog = false
                        }
                    }
                ) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = { showAddItemDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseItemEditor(
    item: ExpenseItem,
    displayFreq: Frequency,
    onSave: (itemId: String, amount: Double, freq: Frequency) -> Unit,
    onDelete: () -> Unit
) {
    var amountText by remember(item.id) {
        mutableStateOf(if (item.amount == 0.0) "" else item.amount.toString())
    }
    var freq by remember(item.id) { mutableStateOf(item.frequency) }
    var freqMenuOpen by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(item.name, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Spacer(Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { new ->
                        if (new.isEmpty() || new.matches(Regex("^\\d*\\.?\\d*$"))) {
                            amountText = new
                            onSave(item.id, new.toDoubleOrNull() ?: 0.0, freq)
                        }
                    },
                    prefix = { Text("$") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))

                Box {
                    OutlinedButton(
                        onClick = { freqMenuOpen = true },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(freq.label, fontSize = 13.sp)
                    }
                    DropdownMenu(
                        expanded = freqMenuOpen,
                        onDismissRequest = { freqMenuOpen = false }
                    ) {
                        Frequency.values().forEach { f ->
                            DropdownMenuItem(
                                text = { Text(f.label) },
                                onClick = {
                                    freq = f
                                    freqMenuOpen = false
                                    onSave(item.id, amountText.toDoubleOrNull() ?: 0.0, f)
                                }
                            )
                        }
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = androidx.compose.material.icons.Icons.Filled.Delete,
                        contentDescription = "Delete Item",
                        tint = Color.Red
                    )
                }

            }

            if (amountText.toDoubleOrNull() != null && amountText.toDouble() > 0.0 && freq != displayFreq) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "= ${formatMoney((amountText.toDouble()) * freq.timesPerYear / displayFreq.timesPerYear)} / ${displayFreq.label.lowercase()}",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }
        }
    }
}