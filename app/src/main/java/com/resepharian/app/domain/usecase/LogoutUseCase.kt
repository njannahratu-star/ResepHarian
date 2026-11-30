package com.resepharian.app.domain.usecase

import com.resepharian.app.core.common.AppResult
import com.resepharian.app.domain.model.UserProfile
import com.resepharian.app.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * Use case untuk keluar dari akun: memanggil `signOut` terlebih dahulu lalu membersihkan
 * seluruh data lokal milik `uid` aktif (BR-02, BR-03).
 */
class LogoutUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {

    fun observeCurrentUser(): Flow<UserProfile?> = authRepository.currentUser

    suspend operator fun invoke(): AppResult<Unit> {
        val activeUid = authRepository.currentUid.first()?.trim().orEmpty()
        val signOutResult = authRepository.signOut()
        if (signOutResult is AppResult.Error) {
            return signOutResult
        }

        if (activeUid.isNotEmpty()) {
            val clearResult = authRepository.clearLocalUserData(activeUid)
            if (clearResult is AppResult.Error) {
                return clearResult
            }
        }

        return AppResult.Success(Unit)
    }
}
