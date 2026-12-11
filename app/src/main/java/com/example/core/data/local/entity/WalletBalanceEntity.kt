package com.example.core.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Stores per-currency starting balances for a [WalletEntity] so every wallet supports the
 * user's primary currency and all secondary currencies simultaneously.
 */
@Entity(
    tableName = "wallet_balances",
    indices = [
        Index(value = ["wallet_id"]),
        Index(value = ["currency_iso"]),
        Index(value = ["wallet_id", "currency_iso"], unique = true)
    ]
)
data class WalletBalanceEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    @ColumnInfo(name = "wallet_id")
    val walletId: Long,

    @ColumnInfo(name = "currency_iso")
    val currencyIso: String,

    @ColumnInfo(name = "initial_balance")
    val initialBalance: Double = 0.0
)
