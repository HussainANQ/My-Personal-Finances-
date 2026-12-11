package com.example.core.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.core.data.local.entity.IncomeEntity
import kotlinx.coroutines.flow.Flow

/**
 * Room Data Access Object (DAO) for querying and mutating [IncomeEntity] records.
 *
 * 1. Input Data:
 *    Accepts [IncomeEntity] objects for persistence, record `id`s for targeted deletion, and
 *    optional epoch-millisecond boundaries (`startMillis`, `endMillis`) or recurrence flags.
 * 2. Processing & Transformation:
 *    Executes SQLite queries sorted chronologically (`date_epoch_millis DESC`) and computes
 *    aggregated monthly/total sums directly in SQLite. Suspending write calls run off the main thread.
 * 3. Output & Flow Destination:
 *    Emits reactive `Flow<List<IncomeEntity>>` and `Flow<Double>` streams to [FinanceRepository],
 *    automatically re-emitting whenever the `incomes` table is modified.
 * 4. End-to-End Data Flow:
 *    IncomeViewModel -> FinanceRepository -> IncomeDao -> SQLite (`incomes`) -> Flow emission ->
 *    ViewModel `combine()` -> StateFlow -> Dashboard & Income Compose Screens.
 */
@Dao
interface IncomeDao {

    @Query("SELECT * FROM incomes ORDER BY date_epoch_millis DESC, created_at DESC")
    fun observeAllIncomes(): Flow<List<IncomeEntity>>

    @Query(
        """
        SELECT * FROM incomes
        WHERE date_epoch_millis BETWEEN :startMillis AND :endMillis
        ORDER BY date_epoch_millis DESC
        """
    )
    fun observeIncomesInRange(startMillis: Long, endMillis: Long): Flow<List<IncomeEntity>>

    @Query("SELECT * FROM incomes WHERE is_recurring = :isRecurring ORDER BY date_epoch_millis DESC")
    fun observeIncomesByRecurrence(isRecurring: Boolean): Flow<List<IncomeEntity>>

    @Query("SELECT DISTINCT source_name FROM incomes ORDER BY source_name ASC")
    fun observeDistinctSources(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertIncome(income: IncomeEntity): Long

    @Update
    suspend fun updateIncome(income: IncomeEntity)

    @Query("DELETE FROM incomes WHERE id = :incomeId")
    suspend fun deleteIncomeById(incomeId: Long)
}
