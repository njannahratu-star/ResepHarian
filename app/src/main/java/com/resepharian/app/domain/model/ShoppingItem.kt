package com.resepharian.app.domain.model

/**
 * Model domain sumber takaran pembentuk suatu [ShoppingItem].
 * Jika [shoppingRecipeId] bernilai `null`, sumber berasal dari item manual pengguna.
 */
data class ShoppingItemSource(
    val id: String,
    val itemId: String,
    val shoppingRecipeId: String? = null,
    val measureText: String = "",
    val addedAt: Long
) {
    val isManual: Boolean
        get() = shoppingRecipeId == null
}

/**
 * Model domain item gabungan pada daftar belanja pengguna.
 */
data class ShoppingItem(
    val id: String,
    val uid: String,
    val nameKey: String,
    val displayName: String,
    val isChecked: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long,
    val sources: List<ShoppingItemSource> = emptyList()
)
