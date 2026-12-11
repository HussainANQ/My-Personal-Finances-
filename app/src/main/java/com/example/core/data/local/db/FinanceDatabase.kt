package com.example.core.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.example.core.data.local.dao.CategoryDao
import com.example.core.data.local.dao.DebtDao
import com.example.core.data.local.dao.ExpenseDao
import com.example.core.data.local.dao.IncomeDao
import com.example.core.data.local.dao.SubcategoryDao
import com.example.core.data.local.dao.WalletDao
import com.example.core.data.local.entity.CategoryEntity
import com.example.core.data.local.entity.CategoryType
import com.example.core.data.local.entity.DebtEntity
import com.example.core.data.local.entity.DebtInstallmentEntity
import com.example.core.data.local.entity.DebtType
import com.example.core.data.local.entity.ExpenseEntity
import com.example.core.data.local.entity.IncomeEntity
import com.example.core.data.local.entity.IncomeFrequency
import com.example.core.data.local.entity.SubcategoryEntity
import com.example.core.data.local.entity.WalletBalanceEntity
import com.example.core.data.local.entity.WalletEntity
import com.example.core.data.local.entity.WalletMovementType
import com.example.core.data.local.entity.WalletTransferEntity
import com.example.core.data.local.entity.WalletType

/**
 * Room TypeConverters serializing domain enums cleanly to/from SQLite TEXT columns.
 */
class FinanceTypeConverters {
    @TypeConverter
    fun fromIncomeFrequency(value: IncomeFrequency): String = value.name

    @TypeConverter
    fun toIncomeFrequency(value: String): IncomeFrequency =
        runCatching { IncomeFrequency.valueOf(value) }.getOrDefault(IncomeFrequency.ONE_TIME)

    @TypeConverter
    fun fromDebtType(value: DebtType): String = value.name

    @TypeConverter
    fun toDebtType(value: String): DebtType =
        runCatching { DebtType.valueOf(value) }.getOrDefault(DebtType.DEBT_OWED)

    @TypeConverter
    fun fromCategoryType(value: CategoryType): String = value.name

    @TypeConverter
    fun toCategoryType(value: String): CategoryType =
        runCatching { CategoryType.valueOf(value) }.getOrDefault(CategoryType.EXPENSE)

    @TypeConverter
    fun fromWalletType(value: WalletType): String = value.name

    @TypeConverter
    fun toWalletType(value: String): WalletType =
        runCatching { WalletType.valueOf(value) }.getOrDefault(WalletType.CASH)

    @TypeConverter
    fun fromWalletMovementType(value: WalletMovementType): String = value.name

    @TypeConverter
    fun toWalletMovementType(value: String): WalletMovementType =
        runCatching { WalletMovementType.valueOf(value) }.getOrDefault(WalletMovementType.RECEIVE)
}

/**
 * Central offline-first Room Database for My Personal Finances / شؤوني المالية.
 */
@Database(
    entities = [
        IncomeEntity::class,
        ExpenseEntity::class,
        DebtEntity::class,
        DebtInstallmentEntity::class,
        CategoryEntity::class,
        SubcategoryEntity::class,
        WalletEntity::class,
        WalletBalanceEntity::class,
        WalletTransferEntity::class
    ],
    version = 6,
    exportSchema = false
)
@TypeConverters(FinanceTypeConverters::class)
abstract class FinanceDatabase : RoomDatabase() {
    abstract fun incomeDao(): IncomeDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun debtDao(): DebtDao
    abstract fun categoryDao(): CategoryDao
    abstract fun subcategoryDao(): SubcategoryDao
    abstract fun walletDao(): WalletDao
}
