package com.example.core.di

import com.example.core.data.repository.FinanceRepository
import com.example.core.data.repository.OfflineFirstFinanceRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Dagger Hilt Module binding domain repository interfaces to offline-first implementations.
 *
 * 1. Input Data: Concrete [OfflineFirstFinanceRepository] provided via constructor injection.
 * 2. Processing & Transformation: Binds [FinanceRepository] interface cleanly for testability & decoupling.
 * 3. Output & Flow Destination: Injects [FinanceRepository] into Dashboard, Income, Expenses, and Debts ViewModels.
 * 4. End-to-End Data Flow: Hilt SingletonComponent -> RepositoryModule -> @HiltViewModel constructors.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindFinanceRepository(
        impl: OfflineFirstFinanceRepository
    ): FinanceRepository
}
