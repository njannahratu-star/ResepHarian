package com.resepharian.app.core.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ValidatorsTest {

    @Test
    fun `email tidak valid mengembalikan INVALID_EMAIL dan email valid lulus`() {
        assertEquals(ValidationError.INVALID_EMAIL, Validators.validateEmail(""))
        assertEquals(ValidationError.INVALID_EMAIL, Validators.validateEmail("   "))
        assertEquals(ValidationError.INVALID_EMAIL, Validators.validateEmail("budi"))
        assertEquals(ValidationError.INVALID_EMAIL, Validators.validateEmail("budi@"))
        assertEquals(ValidationError.INVALID_EMAIL, Validators.validateEmail("budi@domain"))
        assertEquals(ValidationError.INVALID_EMAIL, Validators.validateEmail("@domain.com"))
        assertEquals(ValidationError.INVALID_EMAIL, Validators.validateEmail("budi santoso@mail.com"))

        assertNull(Validators.validateEmail("budi@example.com"))
        assertNull(Validators.validateEmail("  budi.santoso+1@sub.domain.co.id  "))
    }

    @Test
    fun `password 7 karakter ditolak dan 8 karakter diterima`() {
        assertEquals(ValidationError.PASSWORD_TOO_SHORT, Validators.validatePassword(""))
        assertEquals(ValidationError.PASSWORD_TOO_SHORT, Validators.validatePassword("1234567"))
        assertNull(Validators.validatePassword("12345678"))
        assertNull(Validators.validatePassword("rahasia123"))
    }

    @Test
    fun `nama tampilan 1 atau 51 karakter ditolak sedangkan 2 dan 50 karakter diterima`() {
        assertEquals(ValidationError.INVALID_DISPLAY_NAME, Validators.validateDisplayName(""))
        assertEquals(ValidationError.INVALID_DISPLAY_NAME, Validators.validateDisplayName("a"))
        assertEquals(ValidationError.INVALID_DISPLAY_NAME, Validators.validateDisplayName("   a   "))
        assertEquals(
            ValidationError.INVALID_DISPLAY_NAME,
            Validators.validateDisplayName("a".repeat(51))
        )

        assertNull(Validators.validateDisplayName("ab"))
        assertNull(Validators.validateDisplayName("  ab  "))
        assertNull(Validators.validateDisplayName("a".repeat(50)))
    }
}
