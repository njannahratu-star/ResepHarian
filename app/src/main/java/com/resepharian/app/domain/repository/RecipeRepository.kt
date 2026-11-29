package com.resepharian.app.domain.repository

import com.resepharian.app.core.common.AppResult
import com.resepharian.app.domain.model.Recipe
import com.resepharian.app.domain.model.RecipeSummary
import kotlinx.coroutines.flow.Flow

/**
 * Kontrak repository untuk pencarian, penjelajahan, dan detail resep TheMealDB serta cache lokalnya.
 */
interface RecipeRepository {

    suspend fun searchMeals(query: String): AppResult<List<RecipeSummary>>

    fun observeLocalSearch(query: String, uid: String): Flow<List<RecipeSummary>>

    fun observeRecipeDetail(recipeKey: String, uid: String): Flow<Recipe?>

    suspend fun refreshRecipeDetail(recipeKey: String): AppResult<Recipe>

    suspend fun getRandomMeal(): AppResult<Recipe>

    suspend fun getCategories(): AppResult<List<String>>

    suspend fun getAreas(): AppResult<List<String>>

    suspend fun filterByCategory(category: String): AppResult<List<RecipeSummary>>

    suspend fun filterByArea(area: String): AppResult<List<RecipeSummary>>

    suspend fun clearExpiredCache(nowMillis: Long): AppResult<Int>
}
