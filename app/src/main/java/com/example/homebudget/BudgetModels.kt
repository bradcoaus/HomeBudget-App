package com.example.homebudget

import androidx.compose.ui.graphics.Color
import java.util.UUID

enum class Frequency(val timesPerYear: Double, val label: String) {
    WEEKLY(52.0, "Weekly"),
    FORTNIGHTLY(26.0, "Fortnightly"),
    MONTHLY(12.0, "Monthly"),
    YEARLY(1.0, "Yearly")
}

// Frequencies allowed for income (per your request: weekly, fortnightly, yearly)
val INCOME_FREQUENCIES = listOf(Frequency.WEEKLY, Frequency.FORTNIGHTLY, Frequency.YEARLY)

data class ExpenseItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    var amount: Double = 0.0,
    var frequency: Frequency = Frequency.MONTHLY
)

data class ExpenseGroup(
    val id: String,
    val name: String,
    val color: Color,
    val items: List<ExpenseItem> = emptyList()
)

data class Income(
    var amount: Double = 0.0,
    var frequency: Frequency = Frequency.WEEKLY
)

// ---- calculations ----

fun ExpenseItem.convertedAmount(targetFreq: Frequency): Double {
    if (amount == 0.0) return 0.0
    return (amount * frequency.timesPerYear) / targetFreq.timesPerYear
}

fun ExpenseGroup.groupTotal(targetFreq: Frequency): Double =
    items.sumOf { it.convertedAmount(targetFreq) }

fun Income.convertedAmount(targetFreq: Frequency): Double {
    if (amount == 0.0) return 0.0
    return (amount * frequency.timesPerYear) / targetFreq.timesPerYear
}

// ---- seed data ----

fun getInitialGroups(): List<ExpenseGroup> {
    return listOf(
        ExpenseGroup(
            id = "home", name = "Home", color = Color(0xFF4DB6AC),
            items = mutableListOf(
                ExpenseItem("rent", "Rent"),
                ExpenseItem("contents", "Contents Insurance"),
                ExpenseItem("groceries", "Groceries"),
                ExpenseItem("power", "Power"),
                ExpenseItem("gas", "Gas"),
                ExpenseItem("water", "Water")
            )
        ),
        ExpenseGroup(
            id = "car", name = "Car", color = Color(0xFFFFB74D),
            items = mutableListOf(
                ExpenseItem("rego", "Rego"),
                ExpenseItem("car_ins", "Insurance"),
                ExpenseItem("service", "Servicing"),
                ExpenseItem("car_unexpected", "Unexpected cost")
            )
        ),
        ExpenseGroup(id = "subs", name = "Subscriptions", color = Color(0xFFBA68C8)),
        ExpenseGroup(id = "holiday", name = "Holiday", color = Color(0xFF64B5F6)),
        ExpenseGroup(
            id = "ent", name = "Entertainment", color = Color(0xFFF06292),
            items = mutableListOf(
                ExpenseItem("movies", "Movies"),
                ExpenseItem("dinner", "Dinner")
            )
        )
    )
}