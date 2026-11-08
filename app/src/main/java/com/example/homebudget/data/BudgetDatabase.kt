package com.example.homebudget.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Database(
    entities = [GroupEntity::class, ItemEntity::class, IncomeEntity::class],
    version = 1,
    exportSchema = false
)
abstract class BudgetDatabase : RoomDatabase() {
    abstract fun dao(): BudgetDao

    companion object {
        @Volatile private var INSTANCE: BudgetDatabase? = null

        fun get(context: Context): BudgetDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BudgetDatabase::class.java,
                    "budget.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }

        suspend fun seedIfEmpty(context: Context, db: BudgetDatabase) {
            withContext(Dispatchers.IO) {
                if (db.dao().groupCount() > 0) return@withContext

                val home = listOf(
                    "Rent" to "rent", "Contents Insurance" to "contents",
                    "Groceries" to "groceries", "Power" to "power",
                    "Gas" to "gas", "Water" to "water"
                )
                val car = listOf(
                    "Rego" to "rego", "Insurance" to "car_ins",
                    "Servicing" to "service", "Unexpected cost" to "car_unexpected"
                )
                val ent = listOf("Movies" to "movies", "Dinner" to "dinner")

                val groups = listOf(
                    Triple("home", "🏠 Home", 0xFF4DB6AC.toLong()),
                    Triple("car", "🚗 Car", 0xFFFFB74D.toLong()),
                    Triple("subs", "📺 Subscriptions", 0xFFBA68C8.toLong()),
                    Triple("holiday", "✈️ Holiday", 0xFF64B5F6.toLong()),
                    Triple("ent", "🍿 Entertainment", 0xFFF06292.toLong()),
                    Triple("misc", "📦 Miscellaneous", 0xFFA1887F.toLong()),
                )
                groups.forEachIndexed { idx, (id, name, colour) ->
                    db.dao().upsertGroup(GroupEntity(id, name, colour, idx))
                }

                // We now call a helper function that lives outside this block
                insertItems(db, "home", home)
                insertItems(db, "car", car)
                insertItems(db, "ent", ent)

                db.dao().upsertIncome(IncomeEntity(id = 1, amount = 0.0, frequencyName = "WEEKLY"))
            }
        }

        // This is the helper function, moved outside of the coroutine block
        private suspend fun insertItems(db: BudgetDatabase, groupId: String, items: List<Pair<String, String>>) {
            items.forEachIndexed { idx, (name, id) ->
                db.dao().upsertItem(
                    ItemEntity(
                        id = id,
                        groupId = groupId,
                        name = name,
                        amount = 0.0,
                        frequencyName = "MONTHLY",
                        sortOrder = idx
                    )
                )
            }
        }
    }
}