package com.example.core.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room Entity representing a user-managed offline financial wallet (Cash, Bank Account,
 * or Digital Wallet) supporting all configured currencies via [WalletBalanceEntity],
 * unique name, unique accent color, and unique user-selected image icon.
 */
@Entity(
    tableName = "wallets",
    indices = [
        Index(value = ["wallet_type"])
    ]
)
data class WalletEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    @ColumnInfo(name = "name")
    val name: String,

    @ColumnInfo(name = "wallet_type")
    val walletType: WalletType = WalletType.CASH,

    @ColumnInfo(name = "platform_name")
    val platformName: String = "",

    @ColumnInfo(name = "color_hex")
    val colorHex: Long = 0xFF0EA5E9,

    @ColumnInfo(name = "icon_key")
    val iconKey: String = "account_balance_wallet",

    /** Internal file URI string pointing to the user-chosen wallet icon image. */
    @ColumnInfo(name = "icon_uri")
    val iconUri: String = "",

    /** SHA-256 content hash of the chosen icon image for duplicate-icon detection across wallets. */
    @ColumnInfo(name = "icon_hash")
    val iconHash: String = "",

    @ColumnInfo(name = "notes")
    val notes: String = "",

    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis()
)
