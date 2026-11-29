package com.resepharian.app.domain.repository

import com.resepharian.app.core.common.AppResult
import com.resepharian.app.domain.model.Recipe
import kotlinx.coroutines.flow.Flow

/**
 * Kontrak repository untuk manajemen resep favorit pengguna.
 */
interface FavoriteRepository {

    fun observeFavoriteRecipes(uid: String): Flow<List<Recipe>>

    fun observeIsFavorite(uid: String, recipeKey: String): Flow<Boolean>

    suspend fun toggleFavorite(uid: String, recipeKey: String): AppResult<Boolean>

    suspend fun addFavorite(uid: String, recipeKey: String): AppResult<Unit>

    suspend fun removeFavorite(uid: String, recipeKey: String): AppResult<Unit>
}
