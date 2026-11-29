package com.resepharian.app.domain.model

/**
 * Model domain ringkasan resep untuk daftar hasil pencarian, filter, dan beranda.
 */
data class RecipeSummary(
    val recipeKey: String,
    val externalId: String? = null,
    val title: String,
    val titleId: String? = null,
    val thumbUrl: String? = null,
    val category: String? = null,
    val area: String? = null
)
