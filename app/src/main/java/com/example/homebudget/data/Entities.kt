package com.example.homebudget.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "groups")
data class GroupEntity(
    @PrimaryKey val id: String,
    val name: String,
    val colorArgb: Long,
    val sortOrder: Int
)

@Entity(tableName = "items")
data class ItemEntity(
    @PrimaryKey val id: String,
    val groupId: String,
    val name: String,
    val amount: Double,
    val frequencyName: String,
    val sortOrder: Int
)

@Entity(tableName = "income")
data class IncomeEntity(
    @PrimaryKey val id: Int = 1,
    val amount: Double,
    val frequencyName: String
)