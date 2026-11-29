package com.resepharian.app.domain.model

/**
 * Model domain resep yang telah dimasukkan ke daftar belanja beserta pengali takarannya.
 */
data class ShoppingRecipe(
    val id: String,
    val uid: String,
    val recipeKey: String,
    val multiplier: Double = 1.0,
    val addedAt: Long,
    val updatedAt: Long
)
