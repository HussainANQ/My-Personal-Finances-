package com.example.core.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.core.data.local.entity.SubcategoryEntity
import kotlinx.coroutines.flow.Flow

/**
 * Room DAO for CRUD operations on [SubcategoryEntity], safely clearing references from
 * expenses and incomes before deleting a subcategory.
 */
@Dao
interface SubcategoryDao {

    @Query("SELECT * FROM subcategories ORDER BY category_id ASC, created_at ASC, id ASC")
    fun observeAllSubcategories(): Flow<List<SubcategoryEntity>>

    @Query("SELECT * FROM subcategories WHERE category_id = :categoryId ORDER BY created_at ASC, id ASC")
    fun observeSubcategoriesForCategory(categoryId: Long): Flow<List<SubcategoryEntity>>

    @Query("SELECT * FROM subcategories WHERE category_id = :categoryId ORDER BY created_at ASC, id ASC")
    suspend fun getSubcategoriesForCategoryOnce(categoryId: Long): List<SubcategoryEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSubcategory(subcategory: SubcategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(subcategories: List<SubcategoryEntity>)

    @Update
    suspend fun updateSubcategory(subcategory: SubcategoryEntity)

    @Transaction
    suspend fun upsertSubcategory(subcategory: SubcategoryEntity): Long {
        return if (subcategory.id == 0L) {
            insertSubcategory(subcategory)
        } else {
            updateSubcategory(subcategory)
            subcategory.id
        }
    }

    @Query("UPDATE expenses SET subcategory_id = NULL WHERE subcategory_id = :subcategoryId")
    suspend fun clearExpensesSubcategory(subcategoryId: Long)

    @Query("UPDATE incomes SET subcategory_id = NULL WHERE subcategory_id = :subcategoryId")
    suspend fun clearIncomesSubcategory(subcategoryId: Long)

    @Query("DELETE FROM subcategories WHERE id = :subcategoryId")
    suspend fun deleteSubcategoryById(subcategoryId: Long)

    @Transaction
    suspend fun deleteSubcategorySafely(subcategoryId: Long) {
        clearExpensesSubcategory(subcategoryId)
        clearIncomesSubcategory(subcategoryId)
        deleteSubcategoryById(subcategoryId)
    }
}
