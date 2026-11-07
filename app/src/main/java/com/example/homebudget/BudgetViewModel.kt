package com.example.homebudget

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.homebudget.data.BudgetDao
import com.example.homebudget.data.GroupEntity
import com.example.homebudget.data.IncomeEntity
import com.example.homebudget.data.ItemEntity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class BudgetUiState(
    val income: Income = Income(),
    val groups: List<ExpenseGroup> = emptyList()
)

class BudgetViewModel(private val dao: BudgetDao) : ViewModel() {

    val state: StateFlow<BudgetUiState> =
        combine(dao.groups(), dao.items(), dao.income()) { groups, items, income ->
            val groupMap = groups.map { g ->
                ExpenseGroup(
                    id = g.id,
                    name = g.name,
                    color = Color(g.colorArgb.toInt()),
                    items = items
                        .filter { it.groupId == g.id }
                        .sortedBy { it.sortOrder }
                        .map { item ->
                            ExpenseItem(
                                id = item.id,
                                name = item.name,
                                amount = item.amount,
                                frequency = runCatching { Frequency.valueOf(item.frequencyName) }
                                    .getOrDefault(Frequency.MONTHLY)
                            )
                        }
                )
            }

            val incomeUi = income?.let {
                Income(
                    amount = it.amount,
                    frequency = runCatching { Frequency.valueOf(it.frequencyName) }
                        .getOrDefault(Frequency.WEEKLY)
                )
            } ?: Income()

            BudgetUiState(income = incomeUi, groups = groupMap)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = BudgetUiState()
        )

    fun updateItemAmount(itemId: String, amount: Double, freq: Frequency) {
        viewModelScope.launch {
            dao.updateItemAmount(itemId, amount, freq.name)
        }
    }

    fun updateIncome(amount: Double, freq: Frequency) {
        viewModelScope.launch {
            dao.upsertIncome(IncomeEntity(1, amount, freq.name))
        }
    }

    // --- NEW FUNCTIONS ---
    fun addGroup(name: String, colorArgb: Long) {
        viewModelScope.launch {
            val newGroup = GroupEntity(
                id = UUID.randomUUID().toString(),
                name = name,
                colorArgb = colorArgb,
                sortOrder = 99
            )
            dao.upsertGroup(newGroup)
        }
    }

    fun addItem(groupId: String, name: String) {
        viewModelScope.launch {
            val newItem = ItemEntity(
                id = UUID.randomUUID().toString(),
                groupId = groupId,
                name = name,
                amount = 0.0,
                frequencyName = "MONTHLY",
                sortOrder = 99
            )
            dao.upsertItem(newItem)
        }
    }

    fun deleteItem(itemId: String) {
        viewModelScope.launch {
            dao.deleteItemById(itemId)
        }
    }

    fun deleteGroup(groupId: String) {
        viewModelScope.launch {
            dao.deleteGroupById(groupId)
        }
    }

    fun updateGroupName(groupId: String, newName: String, currentColorArgb: Long) {
        viewModelScope.launch {
            dao.upsertGroup(
                GroupEntity(
                    id = groupId,
                    name = newName,
                    colorArgb = currentColorArgb,
                    sortOrder = 0
                )
            )
        }
    }

    // --- ADD THE NEW FUNCTION HERE ---
    fun clearAllValues() {
        viewModelScope.launch {
            dao.resetAllItems()
            dao.resetIncome()
        }
    }
    // ---------------------------------

} // <-- This is the closing bracket for class BudgetViewModel