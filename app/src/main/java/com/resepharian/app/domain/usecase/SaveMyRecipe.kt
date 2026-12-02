package com.resepharian.app.domain.usecase

import com.resepharian.app.core.common.AppError
import com.resepharian.app.core.common.AppResult
import com.resepharian.app.domain.model.Recipe
import com.resepharian.app.domain.repository.AuthRepository
import com.resepharian.app.domain.repository.MyRecipeRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * Use case untuk menyimpan atau memperbarui resep buatan pengguna aktif secara lokal (BR-22, BR-23).
 */
class SaveMyRecipe @Inject constructor(
    private val myRecipeRepository: MyRecipeRepository,
    private val authRepository: AuthRepository
) {

    suspend operator fun invoke(recipe: Recipe): AppResult<Recipe> {
        val uid = authRepository.currentUid.first()?.trim().orEmpty()
        if (uid.isEmpty()) {
            return AppResult.Error(AppError.Auth(ERROR_USER_NOT_FOUND))
        }
        return myRecipeRepository.saveMyRecipe(uid, recipe)
    }

    private companion object {
        const val ERROR_USER_NOT_FOUND = "ERROR_USER_NOT_FOUND"
    }
}
