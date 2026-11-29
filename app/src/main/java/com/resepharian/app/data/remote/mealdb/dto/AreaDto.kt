package com.resepharian.app.data.remote.mealdb.dto

import com.squareup.moshi.JsonClass

/**
 * DTO item area/asal masakan dari endpoint `list.php?a=list` TheMealDB.
 */
@JsonClass(generateAdapter = true)
data class AreaDto(
    val strArea: String
)

/**
 * Pembungkus respons daftar area TheMealDB.
 */
@JsonClass(generateAdapter = true)
data class AreasResponse(
    val meals: List<AreaDto>? = null
)
