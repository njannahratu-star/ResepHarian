package com.resepharian.app.domain.usecase

import com.resepharian.app.domain.model.Recipe
import com.resepharian.app.domain.repository.AuthRepository
import com.resepharian.app.domain.repository.MyRecipeRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * Use case untuk mengamati daftar atau detail resep buatan pengguna aktif dari Room.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ObserveMyRecipes @Inject constructor(
    private val myRecipeRepository: MyRecipeRepository,
    private val authRepository: AuthRepository
) {

    fun observeIsLoggedIn(): Flow<Boolean> =
        authRepository.currentUid
            .map { !it.isNullOrBlank() }
            .distinctUntilChanged()

    operator fun invoke(): Flow<List<Recipe>> =
        authRepository.currentUid
            .map { it?.trim().orEmpty() }
            .distinctUntilChanged()
            .flatMapLatest { uid ->
                if (uid.isEmpty()) {
                    flowOf(emptyList())
                } else {
                    myRecipeRepository.observeMyRecipes(uid)
                }
            }

    fun observeByKey(recipeKey: String): Flow<Recipe?> =
        authRepository.currentUid
            .map { it?.trim().orEmpty() }
            .distinctUntilChanged()
            .flatMapLatest { uid ->
                if (uid.isEmpty()) {
                    flowOf(null)
                } else {
                    myRecipeRepository.observeMyRecipeByKey(uid, recipeKey)
                }
            }
}
