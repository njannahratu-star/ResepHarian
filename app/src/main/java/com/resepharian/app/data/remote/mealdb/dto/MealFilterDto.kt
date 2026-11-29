package com.resepharian.app.data.remote.mealdb.dto

import com.squareup.moshi.JsonClass

/**
 * DTO ringkasan resep dari endpoint `filter.php?c=` dan `filter.php?a=` TheMealDB.
 */
@JsonClass(generateAdapter = true)
data class MealSummaryDto(
    val idMeal: String,
    val strMeal: String,
    val strMealThumb: String? = null
)

/**
 * Pembungkus respons hasil filter ringkas TheMealDB; [meals] dapat bernilai `null` saat kosong.
 */
@JsonClass(generateAdapter = true)
data class MealFilterResponse(
    val meals: List<MealSummaryDto>? = null
)
