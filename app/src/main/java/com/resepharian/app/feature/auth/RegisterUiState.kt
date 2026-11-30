package com.resepharian.app.feature.auth

import com.resepharian.app.core.util.ValidationError

/**
 * State lengkap layar Daftar Akun S03.
 */
data class RegisterUiState(
    val displayName: String = "",
    val email: String = "",
    val password: String = "",
    val displayNameError: ValidationError? = null,
    val emailError: ValidationError? = null,
    val passwordError: ValidationError? = null,
    val isPasswordVisible: Boolean = false,
    val isLoading: Boolean = false,
    val isOnline: Boolean = true,
    val isRegisterSuccess: Boolean = false,
    val message: UiMessage? = null
)
