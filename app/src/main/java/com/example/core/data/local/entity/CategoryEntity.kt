package com.example.core.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room Entity representing a user-manageable Expense Category (add, edit, delete).
 *
 * 1. Input Data:
 *    Category attributes ([nameEn], [nameAr], [iconKey], [colorHex], [isDefault]) created via
 *    database seeding or user CRUD actions in Settings.
 * 2. Processing & Transformation:
 *    Stored in SQLite `categories` table. Supports full renaming, icon/color customization, and
 *    deletion (expenses referencing a deleted category gracefully reassign to a fallback category).
 * 3. Output & Flow Destination:
 *    Streamed reactively from [CategoryDao] to [FinanceRepository], powering category pills in
 *    Expenses, Dashboard analytics breakdown, and Category Manager UI.
 * 4. End-to-End Data Flow:
 *    Settings Category Sheet -> SettingsViewModel -> FinanceRepository -> CategoryDao -> Room
 *    -> Reactive Flow -> ExpensesScreen & DashboardScreen.
 */
@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    @ColumnInfo(name = "name_en")
    val nameEn: String,

    @ColumnInfo(name = "name_ar")
    val nameAr: String,

    @ColumnInfo(name = "icon_key")
    val iconKey: String = "category",

    @ColumnInfo(name = "color_hex")
    val colorHex: Long = 0xFFF43F5E,

    @ColumnInfo(name = "type")
    val type: CategoryType = CategoryType.EXPENSE,

    @ColumnInfo(name = "is_default")
    val isDefault: Boolean = false,

    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis()
) {
    fun localizedName(language: AppLanguage): String =
        if (language == AppLanguage.ARABIC) nameAr.ifBlank { nameEn } else nameEn.ifBlank { nameAr }
}
