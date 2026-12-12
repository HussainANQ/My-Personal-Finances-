package com.example.core.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.core.data.local.entity.ExpenseEntity
import kotlinx.coroutines.flow.Flow

/**
 * SQLite projection for category-level expense totals consumed by Dashboard analytics.
 */
data class CategoryTotalTuple(
    val categoryId: Long,
    val totalAmountE4: Long
)

/**
 * Room Data Access Object (DAO) for [ExpenseEntity] featuring active-ledger queries,
 * live search/category filtering, soft delete, restore, and permanent hard delete.
 *
 * 1. Input Data:
 *    Receives [ExpenseEntity] payloads, search query strings, optional `categoryId`,
 *    expense `id`s, and deletion timestamps.
 * 2. Processing & Transformation:
 *    Separates active records (`is_deleted = 0`) from recoverable Trash records (`is_deleted = 1`).
 *    Soft delete marks `is_deleted = 1` with timestamp; restore clears those flags; hard delete
 *    executes a permanent SQL `DELETE`.
 * 3. Output & Flow Destination:
 *    Emits reactive `Flow` streams of active expenses, trashed expenses, and top category totals
 *    to [FinanceRepository], driving immediate UI recomposition when balances change.
 * 4. End-to-End Data Flow:
 *    ExpensesScreen / DashboardScreen -> ViewModel -> FinanceRepository -> ExpenseDao -> Room
 *    -> Reactive Flow emission -> ViewModel StateFlow -> Compose UI.
 */
@Dao
interface ExpenseDao {

    @Query(
        """
        SELECT * FROM expenses
        WHERE is_deleted = 0
          AND (:categoryId IS NULL OR category_id = :categoryId)
          AND (:searchQuery = '' OR title LIKE '%' || :searchQuery || '%' OR notes LIKE '%' || :searchQuery || '%')
        ORDER BY date_epoch_millis DESC, created_at DESC
        """
    )
    fun observeActiveExpenses(
        searchQuery: String = "",
        categoryId: Long? = null
    ): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses WHERE is_deleted = 0 ORDER BY date_epoch_millis DESC")
    fun observeAllActiveExpenses(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses WHERE is_deleted = 1 ORDER BY deleted_at DESC")
    fun observeTrashedExpenses(): Flow<List<ExpenseEntity>>

    @Query(
        """
        SELECT category_id AS categoryId, SUM(amount_e4) AS totalAmountE4
        FROM expenses
        WHERE is_deleted = 0
        GROUP BY category_id
        ORDER BY totalAmountE4 DESC
        """
    )
    fun observeTopCategories(): Flow<List<CategoryTotalTuple>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExpense(expense: ExpenseEntity): Long

    @Update
    suspend fun updateExpense(expense: ExpenseEntity)

    /** Soft Delete: marks record as deleted without destroying row or receipt link. */
    @Query("UPDATE expenses SET is_deleted = 1, deleted_at = :deletedAt WHERE id = :expenseId")
    suspend fun softDeleteExpense(
        expenseId: Long,
        deletedAt: Long = System.currentTimeMillis()
    )

    /** Restore: returns a soft-deleted record back to the active ledger. */
    @Query("UPDATE expenses SET is_deleted = 0, deleted_at = NULL WHERE id = :expenseId")
    suspend fun restoreExpense(expenseId: Long)

    /** Hard Delete: permanently removes a single expense row from SQLite. */
    @Query("DELETE FROM expenses WHERE id = :expenseId")
    suspend fun hardDeleteExpense(expenseId: Long)

    /** Empties all soft-deleted records permanently from SQLite. */
    @Query("DELETE FROM expenses WHERE is_deleted = 1")
    suspend fun purgeAllTrashedExpenses()
}
