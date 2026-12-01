package com.resepharian.app.domain.usecase

import com.resepharian.app.core.common.AppError
import com.resepharian.app.core.common.AppResult
import com.resepharian.app.domain.repository.AuthRepository
import com.resepharian.app.domain.repository.ShoppingRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * Hasil penambahan resep ke daftar belanja.
 */
sealed interface AddRecipeToShoppingResult {
    data object Added : AddRecipeToShoppingResult
    data object AlreadyAdded : AddRecipeToShoppingResult
    data class Failure(val error: AppError) : AddRecipeToShoppingResult
}

/**
 * Use case untuk menambahkan seluruh bahan resep ke daftar belanja milik `uid` yang sedang aktif
 * dalam satu transaksi (BR-12 s.d. BR-19).
 */
class AddRecipeToShopping @Inject constructor(
    private val shoppingRepository: ShoppingRepository,
    private val authRepository: AuthRepository
) {

    suspend operator fun invoke(
        recipeKey: String,
        multiplier: Double = 1.0
    ): AddRecipeToShoppingResult {
        val uid = authRepository.currentUid.first()?.trim().orEmpty()
        if (uid.isEmpty()) {
            return AddRecipeToShoppingResult.Failure(AppError.Auth(ERROR_USER_NOT_FOUND))
        }

        return when (
            val result = shoppingRepository.addRecipeToShopping(
                uid = uid,
                recipeKey = recipeKey,
                multiplier = multiplier
            )
        ) {
            is AppResult.Success -> AddRecipeToShoppingResult.Added
            is AppResult.Error -> {
                val error = result.error
                if (error is AppError.Validation && error.message == ALREADY_ADDED_CODE) {
                    AddRecipeToShoppingResult.AlreadyAdded
                } else {
                    AddRecipeToShoppingResult.Failure(error)
                }
            }
        }
    }

    private companion object {
        const val ALREADY_ADDED_CODE = "ALREADY_ADDED"
        const val ERROR_USER_NOT_FOUND = "ERROR_USER_NOT_FOUND"
    }
}
