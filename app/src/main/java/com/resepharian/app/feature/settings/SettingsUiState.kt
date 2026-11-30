package com.resepharian.app.feature.settings

import androidx.annotation.StringRes
import com.resepharian.app.R
import com.resepharian.app.core.common.AppError
import com.resepharian.app.domain.model.UserProfile
import com.resepharian.app.domain.usecase.AuthProviderType

/**
 * Pesan satu kali tampil untuk snackbar pada layar Profil S13.
 */
sealed interface SettingsUiMessage {
    data class Error(val error: AppError) : SettingsUiMessage
    data class Resource(@param:StringRes val resId: Int) : SettingsUiMessage
}

/**
 * State lengkap untuk layar Profil & Pengaturan S13 versi minimal.
 */
data class SettingsUiState(
    val user: UserProfile? = null,
    val authProvider: AuthProviderType = AuthProviderType.EMAIL_PASSWORD,
    val isProcessing: Boolean = false,
    val showLogoutDialog: Boolean = false,
    val showDeleteDialog: Boolean = false,
    val reauthPassword: String = "",
    val reauthPasswordError: Boolean = false,
    val isPasswordVisible: Boolean = false,
    val shouldNavigateToLogin: Boolean = false,
    val message: SettingsUiMessage? = null
)

@StringRes
internal fun AppError.toSettingsStringRes(): Int = when (this) {
    AppError.Network -> R.string.settings_error_network
    AppError.Timeout -> R.string.settings_error_timeout
    is AppError.Auth -> when (code) {
        "ERROR_INVALID_CREDENTIAL",
        "ERROR_WRONG_PASSWORD",
        "ERROR_INVALID_EMAIL",
        "ERROR_USER_NOT_FOUND" -> R.string.settings_error_reauth_wrong_credentials

        "ERROR_REQUIRES_RECENT_LOGIN" -> R.string.settings_error_requires_recent_login
        else -> R.string.settings_error_unknown
    }

    is AppError.Server,
    AppError.NotFound,
    is AppError.Validation,
    is AppError.Unknown -> R.string.settings_error_unknown
}
