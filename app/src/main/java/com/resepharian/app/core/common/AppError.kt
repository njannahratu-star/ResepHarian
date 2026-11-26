package com.resepharian.app.core.common

/**
 * Representasi tipe kesalahan terstruktur di seluruh lapisan aplikasi.
 */
sealed interface AppError {
    data object Network : AppError
    data object Timeout : AppError
    data class Server(val code: Int) : AppError
    data object NotFound : AppError
    data class Validation(val message: String) : AppError
    data class Auth(val code: String) : AppError
    data class Unknown(val cause: Throwable? = null) : AppError
}
