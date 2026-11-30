package com.resepharian.app.domain.usecase

import com.resepharian.app.core.common.AppError
import com.resepharian.app.core.common.AppResult
import com.resepharian.app.domain.repository.AuthRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * Provider autentikasi aktif milik pengguna untuk menentukan metode re-autentikasi.
 */
enum class AuthProviderType {
    EMAIL_PASSWORD,
    GOOGLE,
    BOTH
}

/**
 * Kredensial re-autentikasi murni domain sebelum penghapusan akun permanen.
 */
sealed interface DeleteAccountCredential {
    data class EmailPassword(val email: String, val password: String) : DeleteAccountCredential
    data class Google(val idToken: String) : DeleteAccountCredential
}

/**
 * Use case hapus akun permanen secara berurutan (BR-04):
 * re-auth → hapus dokumen Firestore `users/{uid}` beserta subkoleksi → hapus user Auth → hapus data lokal.
 */
class DeleteAccountUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {

    suspend fun getAuthProviderType(): AuthProviderType {
        val providers = authRepository.getSignInProviders()
        val hasPassword = PROVIDER_PASSWORD in providers
        val hasGoogle = PROVIDER_GOOGLE in providers
        return when {
            hasPassword && hasGoogle -> AuthProviderType.BOTH
            hasGoogle -> AuthProviderType.GOOGLE
            else -> AuthProviderType.EMAIL_PASSWORD
        }
    }

    suspend operator fun invoke(credential: DeleteAccountCredential): AppResult<Unit> {
        val uid = authRepository.currentUid.first()?.trim().orEmpty()
        if (uid.isEmpty()) {
            return AppResult.Error(AppError.Auth(ERROR_USER_NOT_FOUND))
        }

        val reauthResult = when (credential) {
            is DeleteAccountCredential.EmailPassword ->
                authRepository.reauthenticateWithEmail(credential.email, credential.password)

            is DeleteAccountCredential.Google ->
                authRepository.reauthenticateWithGoogle(credential.idToken)
        }
        if (reauthResult is AppResult.Error) {
            return reauthResult
        }

        val remoteDeleteResult = authRepository.deleteRemoteUserData(uid)
        if (remoteDeleteResult is AppResult.Error) {
            return remoteDeleteResult
        }

        val authDeleteResult = authRepository.deleteAccount()
        if (authDeleteResult is AppResult.Error) {
            return authDeleteResult
        }

        return authRepository.clearLocalUserData(uid)
    }

    private companion object {
        const val PROVIDER_PASSWORD = "password"
        const val PROVIDER_GOOGLE = "google.com"
        const val ERROR_USER_NOT_FOUND = "ERROR_USER_NOT_FOUND"
    }
}
