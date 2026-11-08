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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseDetailScreen(
    group: ExpenseGroup,
    displayFreq: Frequency,
    onBack: () -> Unit,
    onSave: (itemId: String, amount: Double, freq: Frequency) -> Unit,
    onAddItem: (String) -> Unit,
    onDeleteItem: (String) -> Unit,
    onRenameGroup: (String) -> Unit,
    onDeleteGroup: () -> Unit // <-- NEW
) {
    var showAddItemDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showDeleteGroupDialog by remember { mutableStateOf(false) } // <-- NEW

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(group.name, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(onClick = { showRenameDialog = true }) {
                        Text("Rename", color = MaterialTheme.colorScheme.onSurface)
                    }
                    // NEW: Delete Category Button
                    IconButton(onClick = { showDeleteGroupDialog = true }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete Category", tint = Color.Red)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = group.color.copy(alpha = 0.3f)
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddItemDialog = true },
                containerColor = group.color,
                contentColor = Color.White,
                modifier = Modifier.padding(bottom = 48.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add Item")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 80.dp), // <-- Added bottom padding
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(group.items) { item ->
                    ExpenseItemEditor(
                        item = item,
                        displayFreq = displayFreq,
                        onSave = onSave,
                        onDelete = { onDeleteItem(item.id) }
                    )
                }
                if (group.items.isEmpty()) {
                    item {
                        Text(
                            "No items yet. Tap + to add one!",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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

    if (showRenameDialog) {
        var newName by remember { mutableStateOf(group.name) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Rename Category") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Category Name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newName.isNotBlank()) {
                        onRenameGroup(newName)
                        showRenameDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) { Text("Cancel") }
            }
        )
    }

    // NEW: Delete Group Confirmation Dialog
    if (showDeleteGroupDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteGroupDialog = false },
            title = { Text("Delete Category?") },
            text = { Text("Are you sure you want to delete '${group.name}' and all its sub-items? This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteGroup()
                    showDeleteGroupDialog = false
                    onBack() // Automatically go back to main screen after deleting
                }) { Text("Delete", color = Color.Red) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteGroupDialog = false }) { Text("Cancel") }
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
            Text(item.name, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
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
                        imageVector = Icons.Filled.Delete,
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
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}