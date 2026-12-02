package com.resepharian.app.domain.usecase

import com.resepharian.app.core.common.AppError
import com.resepharian.app.core.common.AppResult
import com.resepharian.app.domain.repository.AuthRepository
import com.resepharian.app.domain.repository.MyRecipeRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * Use case untuk menghapus (soft delete) resep buatan pengguna aktif (BR-22).
 */
class DeleteMyRecipe @Inject constructor(
    private val myRecipeRepository: MyRecipeRepository,
    private val authRepository: AuthRepository
) {

    suspend operator fun invoke(recipeKey: String): AppResult<Unit> {
        val uid = authRepository.currentUid.first()?.trim().orEmpty()
        if (uid.isEmpty()) {
            return AppResult.Error(AppError.Auth(ERROR_USER_NOT_FOUND))
        }
        return myRecipeRepository.deleteMyRecipe(uid, recipeKey)
    }

    private companion object {
        const val ERROR_USER_NOT_FOUND = "ERROR_USER_NOT_FOUND"
    }
}
