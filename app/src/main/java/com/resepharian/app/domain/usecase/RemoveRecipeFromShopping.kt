package com.resepharian.app.domain.usecase

import com.resepharian.app.core.common.AppError
import com.resepharian.app.core.common.AppResult
import com.resepharian.app.domain.repository.AuthRepository
import com.resepharian.app.domain.repository.ShoppingRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * Use case untuk menghapus resep dari daftar belanja milik `uid` aktif beserta kontribusi takarannya (BR-16).
 */
class RemoveRecipeFromShopping @Inject constructor(
    private val shoppingRepository: ShoppingRepository,
    private val authRepository: AuthRepository
) {

    suspend operator fun invoke(shoppingRecipeId: String): AppResult<Unit> {
        val uid = authRepository.currentUid.first()?.trim().orEmpty()
        if (uid.isEmpty()) {
            return AppResult.Error(AppError.Auth(ERROR_USER_NOT_FOUND))
        }
        return shoppingRepository.removeRecipeFromShopping(uid, shoppingRecipeId)
    }

    private companion object {
        const val ERROR_USER_NOT_FOUND = "ERROR_USER_NOT_FOUND"
    }
}
