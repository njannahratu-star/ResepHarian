package com.resepharian.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Entity Room untuk tabel `translation_cache` yang menyimpan cache hasil terjemahan lokal.
 */
@Entity(tableName = "translation_cache")
data class TranslationCacheEntity(
    @PrimaryKey
    val key: String,
    val sourceText: String,
    val translatedText: String,
    val createdAt: Long
)
