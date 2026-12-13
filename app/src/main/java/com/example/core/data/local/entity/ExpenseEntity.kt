package com.example.core.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room Entity representing a categorized Expense entry with receipt attachment, currency ISO,
 * dynamic [categoryId] reference, and soft-delete metadata.
 *
 * 1. Input Data:
 *    Receives expense details from the Expense entry sheet ([title], [amountE4], [currencyIso],
 *    [categoryId], [dateEpochMillis], [receiptUri] from Android Photo Picker, [notes]) and
 *    deletion lifecycle flags ([isDeleted], [deletedAt]).
 * 2. Processing & Transformation:
 *    Stored in the `expenses` SQLite table with indices on `(is_deleted, date_epoch_millis)` and
 *    `category_id`. Soft-deleted rows remain in SQLite with `is_deleted = true` until restored
 *    or permanently purged via hard delete.
 * 3. Output & Flow Destination:
 *    Emitted via [ExpenseDao] reactive `Flow` queries to [FinanceRepository] (separating active
 *    expenses from Trash items and joining with [CategoryEntity]), feeding Dashboard & Expense UI.
 * 4. End-to-End Data Flow:
 *    UI Event -> ExpensesViewModel -> FinanceRepository -> ExpenseDao -> Room (`expenses`)
 *    -> Reactive Flow -> StateFlow<ExpensesUiState> -> Compose UI.
 */
@Entity(
    tableName = "expenses",
    indices = [
        Index(value = ["is_deleted", "date_epoch_millis"]),
        Index(value = ["category_id"]),
        Index(value = ["subcategory_id"]),
        Index(value = ["wallet_id"])
    ]
)
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    @ColumnInfo(name = "title")
    val title: String,

    /** Amount in internal units (1/10,000 of the currency unit); see [com.example.core.money.Money]. */
    @ColumnInfo(name = "amount_e4")
    val amountE4: Long,

    @ColumnInfo(name = "currency_iso")
    val currencyIso: String = "SAR",

    @ColumnInfo(name = "category_id")
    val categoryId: Long,

    @ColumnInfo(name = "subcategory_id")
    val subcategoryId: Long? = null,

    @ColumnInfo(name = "wallet_id")
    val walletId: Long? = null,

    @ColumnInfo(name = "transaction_id")
    val transactionReferenceId: String = "",

    @ColumnInfo(name = "date_epoch_millis")
    val dateEpochMillis: Long,

    /** Content URI string obtained via zero-permission Photo Picker (`PickVisualMedia`), nullable. */
    @ColumnInfo(name = "receipt_uri")
    val receiptUri: String? = null,

    @ColumnInfo(name = "notes")
    val notes: String = "",

    /** Soft-delete flag: false = active ledger item, true = moved to recoverable Trash. */
    @ColumnInfo(name = "is_deleted")
    val isDeleted: Boolean = false,

    @ColumnInfo(name = "deleted_at")
    val deletedAt: Long? = null,

    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis()
)
