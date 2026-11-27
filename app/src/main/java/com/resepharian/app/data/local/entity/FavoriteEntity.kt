package com.resepharian.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * Entity Room untuk tabel `favorite` yang menyimpan resep favorit milik pengguna per `uid`.
 */
@Entity(
    tableName = "favorite",
    primaryKeys = ["uid", "recipeKey"],
    foreignKeys = [
        ForeignKey(
            entity = RecipeEntity::class,
            parentColumns = ["recipeKey"],
            childColumns = ["recipeKey"]
        )
    ],
    indices = [
        Index(value = ["recipeKey"])
    ]
)
data class FavoriteEntity(
    val uid: String,
    val recipeKey: String,
    val createdAt: Long,
    val updatedAt: Long,
    @ColumnInfo(defaultValue = "0")
    val isDeleted: Int = 0,
    @ColumnInfo(defaultValue = "0")
    val syncState: Int = 0
)
