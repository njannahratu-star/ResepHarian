package com.resepharian.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Entity Room untuk tabel `shopping_recipe` yang melacak resep yang dimasukkan ke daftar belanja.
 */
@Entity(
    tableName = "shopping_recipe",
    foreignKeys = [
        ForeignKey(
            entity = RecipeEntity::class,
            parentColumns = ["recipeKey"],
            childColumns = ["recipeKey"]
        )
    ],
    indices = [
        Index(value = ["recipeKey"]),
        Index(value = ["uid", "recipeKey"], unique = true)
    ]
)
data class ShoppingRecipeEntity(
    @PrimaryKey
    val id: String,
    val uid: String,
    val recipeKey: String,
    @ColumnInfo(defaultValue = "1.0")
    val multiplier: Double = 1.0,
    val addedAt: Long,
    val updatedAt: Long,
    @ColumnInfo(defaultValue = "0")
    val isDeleted: Int = 0,
    @ColumnInfo(defaultValue = "0")
    val syncState: Int = 0
)
