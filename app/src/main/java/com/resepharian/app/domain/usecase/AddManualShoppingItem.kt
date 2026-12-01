package com.resepharian.app.domain.usecase

import com.resepharian.app.core.common.AppError
import com.resepharian.app.core.common.AppResult
import com.resepharian.app.domain.repository.AuthRepository
import com.resepharian.app.domain.repository.ShoppingRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * Use case untuk menambahkan item manual ke daftar belanja dengan validasi panjang nama 1–60
 * dan takaran maksimal 30 karakter (BR-18).
 */
class AddManualShoppingItem @Inject constructor(
    private val shoppingRepository: ShoppingRepository,
    private val authRepository: AuthRepository
) {

    suspend operator fun invoke(name: String, measure: String = ""): AppResult<Unit> {
        val uid = authRepository.currentUid.first()?.trim().orEmpty()
        if (uid.isEmpty()) {
            return AppResult.Error(AppError.Auth(ERROR_USER_NOT_FOUND))
        }

        val trimmedName = name.trim()
        if (trimmedName.length !in MIN_NAME_LENGTH..MAX_NAME_LENGTH) {
            return AppResult.Error(AppError.Validation("Nama bahan wajib diisi (1–60 karakter)"))
        }

        val trimmedMeasure = measure.trim()
        if (trimmedMeasure.length > MAX_MEASURE_LENGTH) {
            return AppResult.Error(AppError.Validation("Takaran terlalu panjang (maks 30 karakter)"))
        }

        return shoppingRepository.addManualItem(uid, trimmedName, trimmedMeasure)
    }

    companion object {
        const val MIN_NAME_LENGTH = 1
        const val MAX_NAME_LENGTH = 60
        const val MAX_MEASURE_LENGTH = 30
        private const val ERROR_USER_NOT_FOUND = "ERROR_USER_NOT_FOUND"
    }
}
