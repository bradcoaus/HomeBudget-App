package com.example.homebudget.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface BudgetDao {
    @Query("SELECT * FROM 'groups' ORDER BY sortOrder")
    fun groups(): Flow<List<GroupEntity>>

    @Query("SELECT * FROM items ORDER BY sortOrder")
    fun items(): Flow<List<ItemEntity>>

    @Query("SELECT * FROM income WHERE id = 1")
    fun income(): Flow<IncomeEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGroup(group: GroupEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItem(item: ItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertIncome(income: IncomeEntity)

    @Delete
    suspend fun deleteItem(item: ItemEntity)

    @Query("SELECT COUNT(*) FROM 'groups'")
    suspend fun groupCount(): Int

    @Query("UPDATE items SET amount = :amount, frequencyName = :freqName WHERE id = :id")
    suspend fun updateItemAmount(id: String, amount: Double, freqName: String)

    @Query("DELETE FROM items WHERE id = :id")
    suspend fun deleteItemById(id: String)

    @Query("DELETE FROM 'groups' WHERE id = :id")
    suspend fun deleteGroupById(id: String)

    @Query("UPDATE items SET amount = 0.0")
    suspend fun resetAllItems()

    @Query("UPDATE income SET amount = 0.0 WHERE id = 1")
    suspend fun resetIncome()

    @Query("UPDATE 'groups' SET name = :newName WHERE id = :id")
    suspend fun updateGroupName(id: String, newName: String)
}

