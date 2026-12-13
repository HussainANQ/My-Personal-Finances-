package com.example.core.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.core.data.local.entity.WalletBalanceEntity
import com.example.core.data.local.entity.WalletEntity
import com.example.core.data.local.entity.WalletTransferEntity
import kotlinx.coroutines.flow.Flow

/**
 * Room DAO managing offline Cash, Bank Account, Digital Wallet records, their multi-currency
 * starting balances ([WalletBalanceEntity]), and Receive / Send / Transfer movements.
 */
@Dao
interface WalletDao {

    @Query("SELECT * FROM wallets ORDER BY created_at DESC, id DESC")
    fun observeAllWallets(): Flow<List<WalletEntity>>

    @Query("SELECT * FROM wallet_balances")
    fun observeAllWalletBalances(): Flow<List<WalletBalanceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWallet(wallet: WalletEntity): Long

    @Update
    suspend fun updateWallet(wallet: WalletEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWalletBalances(balances: List<WalletBalanceEntity>)

    @Query("DELETE FROM wallet_balances WHERE wallet_id = :walletId")
    suspend fun deleteBalancesForWallet(walletId: Long)

    @Transaction
    suspend fun upsertWalletWithBalances(
        wallet: WalletEntity,
        initialBalancesE4ByCurrency: Map<String, Long>
    ): Long {
        val resolvedId = if (wallet.id == 0L) {
            insertWallet(wallet)
        } else {
            updateWallet(wallet)
            wallet.id
        }
        deleteBalancesForWallet(resolvedId)
        val entities = initialBalancesE4ByCurrency.entries
            .map { (iso, amt) ->
                WalletBalanceEntity(
                    walletId = resolvedId,
                    currencyIso = iso.trim().uppercase(),
                    initialBalanceE4 = amt.coerceAtLeast(0L)
                )
            }
            .filter { it.currencyIso.isNotBlank() }
        if (entities.isNotEmpty()) {
            insertWalletBalances(entities)
        }
        return resolvedId
    }

    @Query("SELECT * FROM wallet_transfers ORDER BY date_epoch_millis DESC, id DESC")
    fun observeAllTransfers(): Flow<List<WalletTransferEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransfer(transfer: WalletTransferEntity): Long

    @Update
    suspend fun updateTransfer(transfer: WalletTransferEntity)

    @Transaction
    suspend fun upsertTransfer(transfer: WalletTransferEntity): Long {
        return if (transfer.id == 0L) {
            insertTransfer(transfer)
        } else {
            updateTransfer(transfer)
            transfer.id
        }
    }

    @Query("DELETE FROM wallet_transfers WHERE id = :transferId")
    suspend fun deleteTransferById(transferId: Long)

    @Query("UPDATE incomes SET wallet_id = NULL WHERE wallet_id = :walletId")
    suspend fun unlinkIncomesFromWallet(walletId: Long)

    @Query("UPDATE expenses SET wallet_id = NULL WHERE wallet_id = :walletId")
    suspend fun unlinkExpensesFromWallet(walletId: Long)

    @Query("DELETE FROM wallet_transfers WHERE wallet_id = :walletId OR destination_wallet_id = :walletId")
    suspend fun deleteTransfersForWallet(walletId: Long)

    @Query("DELETE FROM wallets WHERE id = :walletId")
    suspend fun deleteWalletRow(walletId: Long)

    @Transaction
    suspend fun deleteWalletSafely(walletId: Long) {
        unlinkIncomesFromWallet(walletId)
        unlinkExpensesFromWallet(walletId)
        deleteBalancesForWallet(walletId)
        deleteTransfersForWallet(walletId)
        deleteWalletRow(walletId)
    }
}
