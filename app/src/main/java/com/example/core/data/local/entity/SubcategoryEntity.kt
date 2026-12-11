package com.example.core.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

/**
 * Room Entity representing a Subcategory nested under a parent [CategoryEntity].
 * Automatically cascade-deleted when its parent category is deleted.
 */
@Entity(
    tableName = "subcategories",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["category_id"])]
)
data class SubcategoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    @ColumnInfo(name = "category_id")
    val categoryId: Long,

    @ColumnInfo(name = "name_en")
    val nameEn: String,

    @ColumnInfo(name = "name_ar")
    val nameAr: String,

    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis()
) {
    fun localizedName(language: AppLanguage): String =
        if (language == AppLanguage.ARABIC) nameAr.ifBlank { nameEn } else nameEn.ifBlank { nameAr }
}

/**
 * Room relational projection pairing a [CategoryEntity] with all of its [SubcategoryEntity] items.
 */
data class CategoryWithSubcategories(
    @Embedded
    val category: CategoryEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "category_id"
    )
    val subcategories: List<SubcategoryEntity> = emptyList()
)
