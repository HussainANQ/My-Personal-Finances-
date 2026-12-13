package com.example.core.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

/**
 * Room Entity logging an individual installment payment against a [DebtEntity].
 *
 * 1. Input Data:
 *    Receives parent [debtId], [paymentAmountE4], [paidAtEpochMillis], and optional [note].
 * 2. Processing & Transformation:
 *    Enforces referential integrity via `ForeignKey.CASCADE` so deleting a parent debt removes
 *    orphaned installment logs automatically.
 * 3. Output & Flow Destination:
 *    Emitted alongside its parent [DebtEntity] inside [DebtWithInstallments] for installment
 *    history inspection and payoff progress calculation.
 * 4. End-to-End Data Flow:
 *    Record Installment Sheet -> DebtsViewModel -> FinanceRepository.recordInstallment ->
 *    DebtDao transactional insert + balance decrement -> Room -> Flow -> DebtsScreen & Dashboard.
 */
@Entity(
    tableName = "debt_installments",
    foreignKeys = [
        ForeignKey(
            entity = DebtEntity::class,
            parentColumns = ["id"],
            childColumns = ["debt_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["debt_id"])]
)
data class DebtInstallmentEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    @ColumnInfo(name = "debt_id")
    val debtId: Long,

    /** Payment in internal units (1/10,000 of the currency unit); see [com.example.core.money.Money]. */
    @ColumnInfo(name = "payment_amount_e4")
    val paymentAmountE4: Long,

    @ColumnInfo(name = "paid_at_epoch_millis")
    val paidAtEpochMillis: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "note")
    val note: String = ""
)

/**
 * Relational projection combining a [DebtEntity] with all of its [DebtInstallmentEntity] logs.
 *
 * 1. Input Data: Two-table Room `@Transaction` query from `debts` and `debt_installments`.
 * 2. Processing & Transformation: Room groups child rows by `debt_id` without N+1 manual joins.
 * 3. Output & Flow Destination: Streamed to [FinanceRepository] -> [DebtsViewModel] -> UI cards.
 * 4. End-to-End Data Flow: SQLite JOIN/Relation -> DebtDao -> Repository -> StateFlow -> Compose.
 */
data class DebtWithInstallments(
    @Embedded
    val debt: DebtEntity,

    @Relation(
        parentColumn = "id",
        entityColumn = "debt_id"
    )
    val installments: List<DebtInstallmentEntity>
)
