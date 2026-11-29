package com.resepharian.app.data.remote.mealdb.dto

import com.squareup.moshi.JsonClass

/**
 * DTO item kategori resep dari endpoint `categories.php` TheMealDB.
 */
@JsonClass(generateAdapter = true)
data class CategoryDto(
    val idCategory: String,
    val strCategory: String,
    val strCategoryThumb: String? = null,
    val strCategoryDescription: String? = null
)

/**
 * Pembungkus respons daftar kategori TheMealDB.
 */
@JsonClass(generateAdapter = true)
data class CategoriesResponse(
    val categories: List<CategoryDto>? = null
)
