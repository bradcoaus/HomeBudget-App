package com.example.homebudget

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.homebudget.data.BudgetDao

class BudgetViewModelFactory(
    private val dao: BudgetDao
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return BudgetViewModel(dao) as T
    }
}