package com.example.core.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room Entity representing a single user-authored Income entry (recurring or one-time).
 *
 * 1. Input Data:
 *    Receives user-entered income attributes from the Add/Edit Income form via [IncomeViewModel]
 *    and [FinanceRepository]: [title], [amountE4], [currencyIso], [sourceName], [isRecurring],
 *    [frequency], [dateEpochMillis], and optional [notes].
 * 2. Processing & Transformation:
 *    Room maps each Kotlin property to typed columns in the `incomes` SQLite table, indexing
 *    [dateEpochMillis] and [isRecurring] for fast date-range and recurrence queries.
 * 3. Output & Flow Destination:
 *    Persisted locally in SQLite and emitted reactively as `Flow<List<IncomeEntity>>` through
 *    [IncomeDao] to [FinanceRepository], then aggregated into Dashboard cash flow and Income lists.
 * 4. End-to-End Data Flow:
 *    Compose Form -> IncomeUiEvent.SaveIncome -> IncomeViewModel -> FinanceRepository -> IncomeDao
 *    -> Room (`incomes`) -> Flow emission -> DashboardViewModel & IncomeViewModel -> Compose UI.
 */
@Entity(
    tableName = "incomes",
    indices = [
        Index(value = ["date_epoch_millis"]),
        Index(value = ["is_recurring"]),
        Index(value = ["category_id"]),
        Index(value = ["subcategory_id"]),
        Index(value = ["wallet_id"])
    ]
)
data class IncomeEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    @ColumnInfo(name = "title")
    val title: String,

    /** Amount in internal units (1/10,000 of the currency unit); see [com.example.core.money.Money]. */
    @ColumnInfo(name = "amount_e4")
    val amountE4: Long,

    @ColumnInfo(name = "currency_iso")
    val currencyIso: String = "SAR",

    @ColumnInfo(name = "source_name")
    val sourceName: String = "",

    @ColumnInfo(name = "category_id")
    val categoryId: Long? = null,

    @ColumnInfo(name = "subcategory_id")
    val subcategoryId: Long? = null,

    @ColumnInfo(name = "wallet_id")
    val walletId: Long? = null,

    @ColumnInfo(name = "transaction_id")
    val transactionReferenceId: String = "",

    @ColumnInfo(name = "is_recurring")
    val isRecurring: Boolean,

    @ColumnInfo(name = "frequency")
    val frequency: IncomeFrequency,

    @ColumnInfo(name = "date_epoch_millis")
    val dateEpochMillis: Long,

    @ColumnInfo(name = "notes")
    val notes: String = "",

    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis()
)
