package com.resepharian.app.feature.auth

import com.resepharian.app.core.util.ValidationError

/**
 * State lengkap layar Lupa Kata Sandi S04.
 */
data class ForgotPasswordUiState(
    val email: String = "",
    val emailError: ValidationError? = null,
    val isLoading: Boolean = false,
    val isOnline: Boolean = true,
    val isEmailSent: Boolean = false,
    val message: UiMessage? = null
)
