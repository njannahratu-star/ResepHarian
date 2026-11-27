package com.resepharian.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Entity Room untuk tabel `shopping_item` yang menyimpan item gabungan pada daftar belanja pengguna.
 */
@Entity(
    tableName = "shopping_item",
    indices = [
        Index(value = ["uid", "nameKey"], unique = true)
    ]
)
data class ShoppingItemEntity(
    @PrimaryKey
    val id: String,
    val uid: String,
    val nameKey: String,
    val displayName: String,
    @ColumnInfo(defaultValue = "0")
    val isChecked: Int = 0,
    val createdAt: Long,
    val updatedAt: Long,
    @ColumnInfo(defaultValue = "0")
    val isDeleted: Int = 0,
    @ColumnInfo(defaultValue = "0")
    val syncState: Int = 0
)
