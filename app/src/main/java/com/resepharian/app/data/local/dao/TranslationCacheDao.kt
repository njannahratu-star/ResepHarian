package com.resepharian.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.resepharian.app.data.local.entity.TranslationCacheEntity

/**
 * DAO untuk akses tabel `translation_cache`.
 */
@Dao
interface TranslationCacheDao {

    @Query("SELECT * FROM translation_cache WHERE key = :key LIMIT 1")
    suspend fun getByKey(key: String): TranslationCacheEntity?

    @Upsert
    suspend fun upsert(entry: TranslationCacheEntity)

    @Query("DELETE FROM translation_cache")
    suspend fun clearAll(): Int
}
