package com.resepharian.app.feature.auth

import androidx.annotation.StringRes
import com.resepharian.app.R
import com.resepharian.app.core.common.AppError
import com.resepharian.app.core.util.ValidationError

/**
 * Pesan satu kali tampil untuk snackbar pada layar-layar autentikasi.
 */
sealed interface UiMessage {
    data class Error(val error: AppError) : UiMessage
    data class Resource(@param:StringRes val resId: Int) : UiMessage
}

/**
 * State lengkap layar Login S02.
 */
data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val emailError: ValidationError? = null,
    val passwordError: ValidationError? = null,
    val isPasswordVisible: Boolean = false,
    val isLoading: Boolean = false,
    val isOnline: Boolean = true,
    val isLoginSuccess: Boolean = false,
    val message: UiMessage? = null
)

@StringRes
internal fun ValidationError.toAuthStringRes(): Int = when (this) {
    ValidationError.INVALID_EMAIL -> R.string.auth_error_invalid_email
    ValidationError.PASSWORD_TOO_SHORT -> R.string.auth_error_password_min_length
    ValidationError.INVALID_DISPLAY_NAME -> R.string.auth_error_display_name_length
}

@StringRes
internal fun AppError.toAuthStringRes(): Int = when (this) {
    AppError.Network -> R.string.auth_error_network
    AppError.Timeout -> R.string.auth_error_timeout
    is AppError.Auth -> when (code) {
        "ERROR_EMAIL_ALREADY_IN_USE" -> R.string.auth_error_email_already_in_use
        "ERROR_WEAK_PASSWORD" -> R.string.auth_error_weak_password
        "ERROR_ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL" ->
            R.string.auth_error_different_provider

        "ERROR_USER_DISABLED" -> R.string.auth_error_user_disabled
        "ERROR_INVALID_CREDENTIAL",
        "ERROR_WRONG_PASSWORD",
        "ERROR_INVALID_EMAIL",
        "ERROR_USER_NOT_FOUND" -> R.string.auth_error_invalid_credentials

        else -> R.string.auth_error_unknown
    }

    is AppError.Server,
    AppError.NotFound,
    is AppError.Validation,
    is AppError.Unknown -> R.string.auth_error_unknown
}
