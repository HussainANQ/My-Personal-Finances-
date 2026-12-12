package com.example.core.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room Entity representing a logged money movement for a wallet: receiving money,
 * sending money through a platform (e.g., PayPal, Bank Transfer, Cash), or moving funds
 * between two user wallets.
 */
@Entity(
    tableName = "wallet_transfers",
    indices = [
        Index(value = ["wallet_id"]),
        Index(value = ["destination_wallet_id"]),
        Index(value = ["date_epoch_millis"])
    ]
)
data class WalletTransferEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    @ColumnInfo(name = "wallet_id")
    val walletId: Long,

    @ColumnInfo(name = "destination_wallet_id")
    val destinationWalletId: Long? = null,

    @ColumnInfo(name = "movement_type")
    val movementType: WalletMovementType,

    /** Amount sent/received in internal units (1/10,000 of the currency unit); see [com.example.core.money.Money]. */
    @ColumnInfo(name = "amount_e4")
    val amountE4: Long,

    @ColumnInfo(name = "currency_iso")
    val currencyIso: String = "SAR",

    @ColumnInfo(name = "target_currency_iso")
    val targetCurrencyIso: String = "",

    /** Amount received in the target currency in internal units (1/10,000 of the currency unit); see [com.example.core.money.Money]. */
    @ColumnInfo(name = "target_amount_e4")
    val targetAmountE4: Long = 0L,

    /** Exchange rate is a ratio, not money, so it stays a Double. */
    @ColumnInfo(name = "exchange_rate")
    val exchangeRate: Double = 0.0,

    @ColumnInfo(name = "platform_name")
    val platformName: String = "",

    @ColumnInfo(name = "counterparty_name")
    val counterpartyName: String = "",

    @ColumnInfo(name = "transaction_id")
    val transactionReferenceId: String = "",

    @ColumnInfo(name = "date_epoch_millis")
    val dateEpochMillis: Long,

    @ColumnInfo(name = "notes")
    val notes: String = "",

    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis()
)
