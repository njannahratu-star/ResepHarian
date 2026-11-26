package com.resepharian.app.core.common

/**
 * Pembungkus hasil operasi yang dapat berhasil dengan [Success] atau gagal dengan [Error].
 */
sealed class AppResult<out T> {

    data class Success<out T>(val data: T) : AppResult<T>()

    data class Error(val error: AppError) : AppResult<Nothing>()

    /**
     * Mengubah nilai di dalam [Success] menggunakan [transform], atau meneruskan [Error] tanpa memanggil [transform].
     */
    inline fun <R> map(transform: (T) -> R): AppResult<R> = when (this) {
        is Success -> Success(transform(data))
        is Error -> this
    }

    /**
     * Menjalankan [action] jika hasil adalah [Success], lalu mengembalikan [AppResult] ini agar dapat dirantai.
     */
    inline fun onSuccess(action: (T) -> Unit): AppResult<T> {
        if (this is Success) {
            action(data)
        }
        return this
    }

    /**
     * Menjalankan [action] jika hasil adalah [Error], lalu mengembalikan [AppResult] ini agar dapat dirantai.
     */
    inline fun onError(action: (AppError) -> Unit): AppResult<T> {
        if (this is Error) {
            action(error)
        }
        return this
    }
}
