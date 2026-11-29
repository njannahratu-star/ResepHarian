package com.resepharian.app.domain.repository

import com.resepharian.app.core.common.AppResult
import com.resepharian.app.domain.model.Recipe
import kotlinx.coroutines.flow.Flow

/**
 * Kontrak repository untuk CRUD resep buatan pengguna sendiri.
 */
interface MyRecipeRepository {

    fun observeMyRecipes(uid: String): Flow<List<Recipe>>

    fun observeMyRecipeByKey(uid: String, recipeKey: String): Flow<Recipe?>

    suspend fun saveMyRecipe(uid: String, recipe: Recipe): AppResult<Recipe>

    suspend fun deleteMyRecipe(uid: String, recipeKey: String): AppResult<Unit>
}
