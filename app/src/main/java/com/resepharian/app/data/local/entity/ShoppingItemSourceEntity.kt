package com.resepharian.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Entity Room untuk tabel `shopping_item_source` yang menyimpan rincian sumber takaran tiap item belanja.
 */
@Entity(
    tableName = "shopping_item_source",
    foreignKeys = [
        ForeignKey(
            entity = ShoppingItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["itemId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ShoppingRecipeEntity::class,
            parentColumns = ["id"],
            childColumns = ["shoppingRecipeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["itemId"]),
        Index(value = ["shoppingRecipeId"])
    ]
)
data class ShoppingItemSourceEntity(
    @PrimaryKey
    val id: String,
    val itemId: String,
    val shoppingRecipeId: String? = null,
    @ColumnInfo(defaultValue = "")
    val measureText: String = "",
    val addedAt: Long
)
