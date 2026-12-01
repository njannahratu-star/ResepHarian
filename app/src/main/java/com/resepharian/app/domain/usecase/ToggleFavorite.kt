package com.resepharian.app.domain.usecase

import com.resepharian.app.core.common.AppError
import com.resepharian.app.core.common.AppResult
import com.resepharian.app.domain.repository.AuthRepository
import com.resepharian.app.domain.repository.FavoriteRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * Use case untuk mengamati status favorit dan melakukan toggle favorit milik `uid` aktif.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ToggleFavorite @Inject constructor(
    private val favoriteRepository: FavoriteRepository,
    private val authRepository: AuthRepository
) {

    fun observeIsFavorite(recipeKey: String): Flow<Boolean> {
        val cleanKey = recipeKey.trim()
        if (cleanKey.isEmpty()) return flowOf(false)
        return authRepository.currentUid
            .map { it?.trim().orEmpty() }
            .distinctUntilChanged()
            .flatMapLatest { uid ->
                if (uid.isEmpty()) {
                    flowOf(false)
                } else {
                    favoriteRepository.observeIsFavorite(uid, cleanKey)
                }
            }
    }

    suspend operator fun invoke(recipeKey: String): AppResult<Boolean> {
        val uid = authRepository.currentUid.first()?.trim().orEmpty()
        if (uid.isEmpty()) {
            return AppResult.Error(AppError.Auth(ERROR_USER_NOT_FOUND))
        }
        return favoriteRepository.toggleFavorite(uid, recipeKey)
    }

    private companion object {
        const val ERROR_USER_NOT_FOUND = "ERROR_USER_NOT_FOUND"
    }
}
