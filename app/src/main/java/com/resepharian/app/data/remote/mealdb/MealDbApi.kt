package com.resepharian.app.data.remote.mealdb

import com.resepharian.app.data.remote.mealdb.dto.AreasResponse
import com.resepharian.app.data.remote.mealdb.dto.CategoriesResponse
import com.resepharian.app.data.remote.mealdb.dto.MealFilterResponse
import com.resepharian.app.data.remote.mealdb.dto.MealsResponse
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Kontrak Retrofit untuk endpoint API TheMealDB.
 */
interface MealDbApi {

    @GET("search.php")
    suspend fun searchMeals(@Query("s") query: String): MealsResponse

    @GET("lookup.php")
    suspend fun lookupMealById(@Query("i") idMeal: String): MealsResponse

    @GET("random.php")
    suspend fun getRandomMeal(): MealsResponse

    @GET("categories.php")
    suspend fun getCategories(): CategoriesResponse

    @GET("list.php?a=list")
    suspend fun getAreas(): AreasResponse

    @GET("filter.php")
    suspend fun filterByCategory(@Query("c") category: String): MealFilterResponse

    @GET("filter.php")
    suspend fun filterByArea(@Query("a") area: String): MealFilterResponse
}
