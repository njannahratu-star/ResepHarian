package com.resepharian.app.domain

/**
 * Hasil penerjemahan teks beserta penanda apakah model terjemahan offline belum tersedia (BR-25).
 */
data class TranslationResult(
    val text: String,
    val modelUnavailable: Boolean = false
)

/**
 * Kontrak penerjemah dua arah bahasa Inggris ↔ Indonesia (BR-07, BR-24, BR-25, BR-26).
 */
interface Translator {

    suspend fun toEnglish(text: String): TranslationResult

    suspend fun toIndonesian(text: String): TranslationResult
}
