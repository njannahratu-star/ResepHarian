package com.resepharian.app.domain.model

/**
 * Sumber asal resep dalam aplikasi.
 */
enum class RecipeSource {
    API,
    USER
}

/**
 * Model domain resep lengkap beserta daftar bahannya.
 */
data class Recipe(
    val recipeKey: String,
    val source: RecipeSource,
    val externalId: String? = null,
    val ownerUid: String? = null,
    val title: String,
    val originalLang: String,
    val titleId: String? = null,
    val category: String? = null,
    val area: String? = null,
    val tags: List<String> = emptyList(),
    val instructions: List<String> = emptyList(),
    val instructionsId: List<String> = emptyList(),
    val thumbUrl: String? = null,
    val youtubeUrl: String? = null,
    val sourceUrl: String? = null,
    val fetchedAt: Long? = null,
    val updatedAt: Long = 0L,
    val ingredients: List<Ingredient> = emptyList()
)
