package com.resepharian.app.core.util

/**
 * Jenis kesalahan validasi input sesuai tabel aturan bisnis di 04-ATURAN-BISNIS.md.
 */
enum class ValidationError {
    INVALID_EMAIL,
    PASSWORD_TOO_SHORT,
    INVALID_DISPLAY_NAME
}

/**
 * Validator murni untuk input autentikasi pengguna.
 */
object Validators {

    const val MIN_PASSWORD_LENGTH = 8
    const val MIN_DISPLAY_NAME_LENGTH = 2
    const val MAX_DISPLAY_NAME_LENGTH = 50

    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun validateEmail(email: String): ValidationError? {
        val trimmed = email.trim()
        return if (trimmed.isNotEmpty() && EMAIL_REGEX.matches(trimmed)) {
            null
        } else {
            ValidationError.INVALID_EMAIL
        }
    }

    fun validatePassword(password: String): ValidationError? =
        if (password.length >= MIN_PASSWORD_LENGTH) {
            null
        } else {
            ValidationError.PASSWORD_TOO_SHORT
        }

    fun validateDisplayName(name: String): ValidationError? {
        val trimmedLength = name.trim().length
        return if (trimmedLength in MIN_DISPLAY_NAME_LENGTH..MAX_DISPLAY_NAME_LENGTH) {
            null
        } else {
            ValidationError.INVALID_DISPLAY_NAME
        }
    }
}
