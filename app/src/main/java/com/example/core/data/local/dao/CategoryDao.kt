package com.example.core.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.core.data.local.entity.CategoryEntity
import com.example.core.data.local.entity.CategoryType
import com.example.core.data.local.entity.CategoryWithSubcategories
import kotlinx.coroutines.flow.Flow

/**
 * Room Data Access Object (DAO) for full Create, Read, Update, Delete (CRUD) on [CategoryEntity]
 * and relational queries with [SubcategoryEntity].
 */
@Dao
interface CategoryDao {

    @Query("SELECT * FROM categories ORDER BY type ASC, is_default DESC, created_at ASC, id ASC")
    fun observeAllCategories(): Flow<List<CategoryEntity>>

    @Transaction
    @Query("SELECT * FROM categories ORDER BY type ASC, is_default DESC, created_at ASC, id ASC")
    fun observeCategoriesWithSubcategories(): Flow<List<CategoryWithSubcategories>>

    @Query("SELECT * FROM categories ORDER BY id ASC")
    suspend fun getAllCategoriesOnce(): List<CategoryEntity>

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun getCategoryCount(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCategory(category: CategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(categories: List<CategoryEntity>): List<Long>

    @Update
    suspend fun updateCategory(category: CategoryEntity)

    @Transaction
    suspend fun upsertCategory(category: CategoryEntity): Long {
        return if (category.id == 0L) {
            insertCategory(category)
        } else {
            updateCategory(category)
            category.id
        }
    }

    @Query("UPDATE expenses SET category_id = :fallbackCategoryId, subcategory_id = NULL WHERE category_id = :deletedCategoryId")
    suspend fun reassignExpensesCategory(deletedCategoryId: Long, fallbackCategoryId: Long)

    @Query("UPDATE incomes SET category_id = :fallbackCategoryId, subcategory_id = NULL WHERE category_id = :deletedCategoryId")
    suspend fun reassignIncomesCategory(deletedCategoryId: Long, fallbackCategoryId: Long)

    @Query("DELETE FROM categories WHERE id = :categoryId")
    suspend fun deleteCategoryById(categoryId: Long)

    @Transaction
    suspend fun deleteCategorySafely(categoryId: Long) {
        val all = getAllCategoriesOnce()
        val target = all.firstOrNull { it.id == categoryId } ?: return
        val sameType = all.filter { it.type == target.type }
        if (sameType.size <= 1) return

        val fallback = sameType.firstOrNull { it.id != categoryId && it.iconKey == "more_horiz" }
            ?: sameType.firstOrNull { it.id != categoryId }
            ?: return

        when (target.type) {
            CategoryType.EXPENSE -> reassignExpensesCategory(
                deletedCategoryId = categoryId,
                fallbackCategoryId = fallback.id
            )
            CategoryType.INCOME -> reassignIncomesCategory(
                deletedCategoryId = categoryId,
                fallbackCategoryId = fallback.id
            )
        }
        deleteCategoryById(categoryId)
    }
}
