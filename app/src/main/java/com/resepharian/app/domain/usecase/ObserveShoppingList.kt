package com.resepharian.app.domain.usecase

import com.resepharian.app.domain.model.ShoppingItem
import com.resepharian.app.domain.model.ShoppingRecipe
import com.resepharian.app.domain.repository.AuthRepository
import com.resepharian.app.domain.repository.RecipeRepository
import com.resepharian.app.domain.repository.ShoppingRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * Informasi resep pada daftar belanja beserta judul tampilan yang tersedia secara lokal.
 */
data class ShoppingRecipeInfo(
    val recipe: ShoppingRecipe,
    val title: String
)

/**
 * Use case untuk mengamati item daftar belanja dan resep terkait milik pengguna aktif secara offline-first.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ObserveShoppingList @Inject constructor(
    private val shoppingRepository: ShoppingRepository,
    private val recipeRepository: RecipeRepository,
    private val authRepository: AuthRepository
) {

    fun observeIsLoggedIn(): Flow<Boolean> =
        authRepository.currentUid
            .map { !it.isNullOrBlank() }
            .distinctUntilChanged()

    fun observeItems(): Flow<List<ShoppingItem>> =
        authRepository.currentUid
            .map { it?.trim().orEmpty() }
            .distinctUntilChanged()
            .flatMapLatest { uid ->
                if (uid.isEmpty()) {
                    flowOf(emptyList())
                } else {
                    shoppingRepository.observeShoppingItems(uid)
                }
            }

    fun observeRecipes(): Flow<List<ShoppingRecipeInfo>> =
        authRepository.currentUid
            .map { it?.trim().orEmpty() }
            .distinctUntilChanged()
            .flatMapLatest { uid ->
                if (uid.isEmpty()) {
                    flowOf(emptyList())
                } else {
                    shoppingRepository.observeShoppingRecipes(uid).flatMapLatest { recipes ->
                        if (recipes.isEmpty()) {
                            flowOf(emptyList())
                        } else {
                            combine(
                                recipes.map { shoppingRecipe ->
                                    recipeRepository.observeRecipeDetail(shoppingRecipe.recipeKey, uid)
                                        .map { detail ->
                                            val displayTitle = detail?.titleId?.takeIf { it.isNotBlank() }
                                                ?: detail?.title?.takeIf { it.isNotBlank() }
                                                ?: shoppingRecipe.recipeKey
                                            ShoppingRecipeInfo(
                                                recipe = shoppingRecipe,
                                                title = displayTitle
                                            )
                                        }
                                }
                            ) { it.toList() }
                        }
                    }
                }
            }
}
