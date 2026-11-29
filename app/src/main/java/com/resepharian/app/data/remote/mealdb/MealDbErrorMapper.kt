package com.resepharian.app.data.remote.mealdb

import com.resepharian.app.core.common.AppError
import kotlinx.coroutines.TimeoutCancellationException
import retrofit2.HttpException
import java.io.IOException
import java.io.InterruptedIOException
import java.net.SocketTimeoutException

/**
 * Memetakan exception jaringan/HTTP dari klien TheMealDB menjadi [AppError] terstruktur.
 */
fun Throwable.toAppError(): AppError = when (this) {
    is SocketTimeoutException,
    is TimeoutCancellationException,
    is InterruptedIOException -> AppError.Timeout

    is HttpException -> {
        val statusCode = code()
        when {
            statusCode in 500..599 -> AppError.Server(statusCode)
            statusCode == 404 -> AppError.NotFound
            else -> AppError.Unknown(this)
        }
    }

    is IOException -> AppError.Network
    else -> AppError.Unknown(this)
}
