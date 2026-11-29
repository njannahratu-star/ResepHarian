package com.resepharian.app.domain.repository

import com.resepharian.app.core.common.AppResult
import com.resepharian.app.domain.model.ShoppingItem
import com.resepharian.app.domain.model.ShoppingRecipe
import kotlinx.coroutines.flow.Flow

/**
 * Kontrak repository untuk manajemen daftar belanja pengguna beserta sumber takarannya.
 */
interface ShoppingRepository {

    fun observeShoppingItems(uid: String): Flow<List<ShoppingItem>>

    fun observeShoppingRecipes(uid: String): Flow<List<ShoppingRecipe>>

    suspend fun addRecipeToShopping(
        uid: String,
        recipeKey: String,
        multiplier: Double = 1.0
    ): AppResult<Unit>

    suspend fun removeRecipeFromShopping(
        uid: String,
        shoppingRecipeId: String
    ): AppResult<Unit>

    suspend fun addManualItem(
        uid: String,
        name: String,
        measure: String
    ): AppResult<Unit>

    suspend fun toggleItemChecked(
        uid: String,
        itemId: String,
        isChecked: Boolean
    ): AppResult<Unit>

    suspend fun deleteItem(uid: String, itemId: String): AppResult<Unit>
}
