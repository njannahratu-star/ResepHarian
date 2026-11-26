package com.resepharian.app.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class AppResultTest {

    @Test
    fun `map pada Success mengubah nilai data dengan transformasi`() {
        val initial: AppResult<Int> = AppResult.Success(10)

        val mapped = initial.map { it * 2 }

        assertTrue(mapped is AppResult.Success)
        assertEquals(20, (mapped as AppResult.Success).data)
    }

    @Test
    fun `map pada Error meneruskan error tanpa memanggil lambda transformasi`() {
        val expectedError = AppError.Network
        val initial: AppResult<Int> = AppResult.Error(expectedError)
        var transformCalled = false

        val mapped = initial.map {
            transformCalled = true
            it.toString()
        }

        assertFalse(transformCalled)
        assertTrue(mapped is AppResult.Error)
        assertSame(expectedError, (mapped as AppResult.Error).error)
    }

    @Test
    fun `onSuccess dan onError dapat dirantai sesuai hasil`() {
        var successValue: String? = null
        var errorSeen: AppError? = null

        val successResult: AppResult<String> = AppResult.Success("resep")
        val chainedSuccess = successResult
            .onSuccess { successValue = it }
            .onError { errorSeen = it }

        assertEquals("resep", successValue)
        assertEquals(null, errorSeen)
        assertSame(successResult, chainedSuccess)

        successValue = null
        val errorResult: AppResult<String> = AppResult.Error(AppError.NotFound)
        val chainedError = errorResult
            .onSuccess { successValue = it }
            .onError { errorSeen = it }

        assertEquals(null, successValue)
        assertEquals(AppError.NotFound, errorSeen)
        assertSame(errorResult, chainedError)
    }
}
