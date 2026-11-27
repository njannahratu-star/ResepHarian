package com.resepharian.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Entity Room untuk tabel `recipe_ingredient` yang menyimpan daftar bahan milik suatu [RecipeEntity].
 */
@Entity(
    tableName = "recipe_ingredient",
    foreignKeys = [
        ForeignKey(
            entity = RecipeEntity::class,
            parentColumns = ["recipeKey"],
            childColumns = ["recipeKey"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["recipeKey"]),
        Index(value = ["nameKey"])
    ]
)
data class RecipeIngredientEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val recipeKey: String,
    val position: Int,
    val name: String,
    val nameKey: String,
    val nameId: String? = null,
    @ColumnInfo(defaultValue = "")
    val measure: String = "",
    val measureId: String? = null
)
