package com.resepharian.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Entity Room untuk tabel `recipe` yang menyimpan resep dari TheMealDB maupun resep buatan pengguna.
 */
@Entity(tableName = "recipe")
data class RecipeEntity(
    @PrimaryKey
    val recipeKey: String,
    val source: String,
    val externalId: String? = null,
    val ownerUid: String? = null,
    val title: String,
    val originalLang: String,
    val titleId: String? = null,
    val category: String? = null,
    val area: String? = null,
    val tags: String? = null,
    val instructions: String,
    val instructionsId: String? = null,
    val thumbUrl: String? = null,
    val youtubeUrl: String? = null,
    val sourceUrl: String? = null,
    val fetchedAt: Long? = null,
    val uid: String? = null,
    val updatedAt: Long = 0L,
    @ColumnInfo(defaultValue = "0")
    val isDeleted: Int = 0,
    @ColumnInfo(defaultValue = "0")
    val syncState: Int = 0
)
