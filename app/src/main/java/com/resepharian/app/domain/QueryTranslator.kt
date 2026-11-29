package com.resepharian.app.domain

/**
 * Kontrak penerjemah kata kunci pencarian ke bahasa Inggris sebelum dikirim ke API TheMealDB (BR-07).
 */
interface QueryTranslator {
    suspend fun translateToEnglish(query: String): String
}
