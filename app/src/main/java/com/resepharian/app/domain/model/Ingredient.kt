package com.resepharian.app.domain.model

/**
 * Model domain satu bahan resep beserta takaran asli dan terjemahannya.
 */
data class Ingredient(
    val id: Long = 0L,
    val recipeKey: String,
    val position: Int,
    val name: String,
    val nameKey: String,
    val nameId: String? = null,
    val measure: String = "",
    val measureId: String? = null
)
