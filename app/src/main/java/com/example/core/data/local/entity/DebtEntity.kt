package com.example.core.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room Entity representing a Debt (money owed by the user) or Loan (money owed to the user).
 *
 * 1. Input Data:
 *    Accepts counterparty details ([counterpartyName]), direction ([type]), [principalAmountE4],
 *    [remainingAmountE4], [currencyIso], [dueDateEpochMillis], and settlement state ([isSettled]).
 * 2. Processing & Transformation:
 *    Stored in `debts`. Whenever an installment is recorded in [DebtInstallmentEntity], a Room
 *    `@Transaction` updates [remainingAmountE4] (`max(0, remaining - payment)`) and flips
 *    [isSettled] when remaining reaches zero.
 * 3. Output & Flow Destination:
 *    Joined via Room `@Relation` with [DebtInstallmentEntity] inside [DebtWithInstallments] and
 *    emitted as reactive `Flow` to [DebtsViewModel] and [DashboardViewModel].
 * 4. End-to-End Data Flow:
 *    UI Action (Create Debt / Record Payment) -> DebtsViewModel -> FinanceRepository -> DebtDao
 *    -> Room (`debts` + `debt_installments`) -> Flow -> StateFlow -> Neumorphic Payoff Progress UI.
 */
@Entity(
    tableName = "debts",
    indices = [
        Index(value = ["type", "is_settled"]),
        Index(value = ["due_date_epoch_millis"])
    ]
)
data class DebtEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    @ColumnInfo(name = "counterparty_name")
    val counterpartyName: String,

    @ColumnInfo(name = "type")
    val type: DebtType,

    /** Principal in internal units (1/10,000 of the currency unit); see [com.example.core.money.Money]. */
    @ColumnInfo(name = "principal_amount_e4")
    val principalAmountE4: Long,

    /** Remaining balance in internal units (1/10,000 of the currency unit); see [com.example.core.money.Money]. */
    @ColumnInfo(name = "remaining_amount_e4")
    val remainingAmountE4: Long,

    @ColumnInfo(name = "currency_iso")
    val currencyIso: String = "SAR",

    @ColumnInfo(name = "due_date_epoch_millis")
    val dueDateEpochMillis: Long,

    @ColumnInfo(name = "notes")
    val notes: String = "",

    @ColumnInfo(name = "is_settled")
    val isSettled: Boolean = false,

    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis()
)
