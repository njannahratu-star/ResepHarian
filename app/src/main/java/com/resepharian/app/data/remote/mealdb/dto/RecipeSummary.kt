package com.resepharian.app.data.remote.mealdb.dto

/**
 * Model sementara ringkasan resep hasil endpoint `filter.php` sebelum `domain/model/RecipeSummary` dibuat pada T-017.
 */
data class RecipeSummary(
    val recipeKey: String,
    val externalId: String,
    val title: String,
    val thumbUrl: String?
)
