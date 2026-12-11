package com.example.core.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.core.data.local.dao.CategoryDao
import com.example.core.data.local.dao.DebtDao
import com.example.core.data.local.dao.ExpenseDao
import com.example.core.data.local.dao.IncomeDao
import com.example.core.data.local.dao.SubcategoryDao
import com.example.core.data.local.dao.WalletDao
import com.example.core.data.local.db.FinanceDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Dagger Hilt Module provisioning singleton Room Database, DAOs, and DataStore Preferences.
 */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    private val MIGRATION_5_6 = object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE wallet_transfers ADD COLUMN target_currency_iso TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE wallet_transfers ADD COLUMN target_amount REAL NOT NULL DEFAULT 0.0")
            db.execSQL("ALTER TABLE wallet_transfers ADD COLUMN exchange_rate REAL NOT NULL DEFAULT 0.0")
        }
    }

    @Provides
    @Singleton
    fun provideFinanceDatabase(
        @ApplicationContext context: Context
    ): FinanceDatabase {
        return Room.databaseBuilder(
            context,
            FinanceDatabase::class.java,
            "shouny_finance.db"
        ).addMigrations(MIGRATION_5_6)
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()
    }

    @Provides
    fun provideIncomeDao(database: FinanceDatabase): IncomeDao = database.incomeDao()

    @Provides
    fun provideExpenseDao(database: FinanceDatabase): ExpenseDao = database.expenseDao()

    @Provides
    fun provideDebtDao(database: FinanceDatabase): DebtDao = database.debtDao()

    @Provides
    fun provideCategoryDao(database: FinanceDatabase): CategoryDao = database.categoryDao()

    @Provides
    fun provideSubcategoryDao(database: FinanceDatabase): SubcategoryDao = database.subcategoryDao()

    @Provides
    fun provideWalletDao(database: FinanceDatabase): WalletDao = database.walletDao()

    @Provides
    @Singleton
    fun providePreferencesDataStore(
        @ApplicationContext context: Context
    ): DataStore<Preferences> {
        return PreferenceDataStoreFactory.create(
            produceFile = { context.preferencesDataStoreFile("user_preferences") }
        )
    }
}
