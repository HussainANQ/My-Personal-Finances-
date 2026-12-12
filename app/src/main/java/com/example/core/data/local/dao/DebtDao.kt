package com.example.core.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.core.data.local.entity.DebtEntity
import com.example.core.data.local.entity.DebtInstallmentEntity
import com.example.core.data.local.entity.DebtWithInstallments
import kotlinx.coroutines.flow.Flow
import kotlin.math.max

/**
 * Room Data Access Object (DAO) for [DebtEntity] and [DebtInstallmentEntity] with ACID transactions.
 *
 * 1. Input Data:
 *    Receives [DebtEntity] records, [DebtInstallmentEntity] payment entries, and `debtId` identifiers.
 * 2. Processing & Transformation:
 *    Executes `@Transaction` queries to join debts with their installment history and performs
 *    atomic payment logging in [recordInstallmentTransaction]: inserts the installment log,
 *    recalculates `remainingAmountE4 = max(0, current.remainingAmountE4 - paymentAmountE4)`, and
 *    updates `isSettled` if remaining reaches zero.
 * 3. Output & Flow Destination:
 *    Emits reactive `Flow<List<DebtWithInstallments>>` to [FinanceRepository], ensuring DebtsScreen
 *    and DashboardViewModel Net Worth / Debt-to-Income Ratio update atomically in lockstep.
 * 4. End-to-End Data Flow:
 *    Record Installment Sheet -> DebtsViewModel -> FinanceRepository -> DebtDao.@Transaction
 *    -> Room (`debts` & `debt_installments`) -> Flow -> StateFlow -> Progress Bar & Net Worth UI.
 */
@Dao
interface DebtDao {

    @Transaction
    @Query("SELECT * FROM debts ORDER BY is_settled ASC, due_date_epoch_millis ASC")
    fun observeAllDebtsWithInstallments(): Flow<List<DebtWithInstallments>>

    @Query("SELECT * FROM debts WHERE id = :debtId LIMIT 1")
    suspend fun getDebtById(debtId: Long): DebtEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDebt(debt: DebtEntity): Long

    @Update
    suspend fun updateDebt(debt: DebtEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInstallment(installment: DebtInstallmentEntity): Long

    @Query("DELETE FROM debts WHERE id = :debtId")
    suspend fun deleteDebtById(debtId: Long)

    /**
     * Atomically logs an installment payment and decrements the parent debt's remaining balance.
     *
     * Runs inside a single SQLite transaction so a partial failure cannot desynchronize the
     * installment history from the parent remaining balance.
     */
    @Transaction
    suspend fun recordInstallmentTransaction(
        debtId: Long,
        paymentAmountE4: Long,
        paidAtEpochMillis: Long,
        note: String
    ) {
        val current = getDebtById(debtId) ?: return
        if (paymentAmountE4 <= 0L) return

        val clampedPayment = minOf(paymentAmountE4, current.remainingAmountE4)
        val newRemaining = max(0L, current.remainingAmountE4 - clampedPayment)
        val settled = newRemaining == 0L

        insertInstallment(
            DebtInstallmentEntity(
                debtId = debtId,
                paymentAmountE4 = clampedPayment,
                paidAtEpochMillis = paidAtEpochMillis,
                note = note
            )
        )
        updateDebt(
            current.copy(
                remainingAmountE4 = newRemaining,
                isSettled = settled
            )
        )
    }
}
