package com.resepharian.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.resepharian.app.data.local.entity.FavoriteEntity
import com.resepharian.app.data.local.entity.RecipeEntity
import kotlinx.coroutines.flow.Flow

/**
 * DAO untuk akses tabel `favorite` milik pengguna per `uid`.
 */
@Dao
interface FavoriteDao {

    @Query(
        """
        SELECT * FROM favorite
        WHERE uid = :uid AND isDeleted = 0
        ORDER BY createdAt DESC
        """
    )
    fun observeFavorites(uid: String): Flow<List<FavoriteEntity>>

    @Query(
        """
        SELECT r.* FROM recipe r
        INNER JOIN favorite f ON r.recipeKey = f.recipeKey
        WHERE f.uid = :uid
          AND f.isDeleted = 0
          AND r.isDeleted = 0
        ORDER BY f.createdAt DESC
        """
    )
    fun observeFavoriteRecipes(uid: String): Flow<List<RecipeEntity>>

    @Query(
        """
        SELECT EXISTS(
            SELECT 1 FROM favorite
            WHERE uid = :uid AND recipeKey = :recipeKey AND isDeleted = 0
        )
        """
    )
    fun observeIsFavorite(uid: String, recipeKey: String): Flow<Boolean>

    @Query(
        """
        SELECT * FROM favorite
        WHERE uid = :uid AND recipeKey = :recipeKey AND isDeleted = 0
        LIMIT 1
        """
    )
    suspend fun getByKey(uid: String, recipeKey: String): FavoriteEntity?

    @Query(
        """
        SELECT * FROM favorite
        WHERE uid = :uid AND recipeKey = :recipeKey
        LIMIT 1
        """
    )
    suspend fun getByKeyIncludingDeleted(uid: String, recipeKey: String): FavoriteEntity?

    @Upsert
    suspend fun upsert(favorite: FavoriteEntity)

    @Query(
        """
        UPDATE favorite
        SET isDeleted = 1, syncState = 1, updatedAt = :updatedAt
        WHERE uid = :uid AND recipeKey = :recipeKey
        """
    )
    suspend fun softDelete(
        uid: String,
        recipeKey: String,
        updatedAt: Long
    ): Int

    @Query(
        """
        SELECT * FROM favorite
        WHERE uid = :uid AND syncState = 1
        """
    )
    suspend fun getPendingSync(uid: String): List<FavoriteEntity>

    @Query(
        """
        UPDATE favorite
        SET syncState = 0
        WHERE uid = :uid AND recipeKey = :recipeKey AND updatedAt = :updatedAt
        """
    )
    suspend fun markSynced(
        uid: String,
        recipeKey: String,
        updatedAt: Long
    ): Int

    @Query(
        """
        UPDATE favorite
        SET syncState = 0, updatedAt = :serverUpdatedAt
        WHERE uid = :uid AND recipeKey = :recipeKey AND updatedAt = :expectedUpdatedAt AND syncState = 1
        """
    )
    suspend fun markSyncedWithTimestamp(
        uid: String,
        recipeKey: String,
        expectedUpdatedAt: Long,
        serverUpdatedAt: Long
    ): Int

    @Query(
        """
        DELETE FROM favorite
        WHERE uid = :uid AND isDeleted = 1 AND syncState = 0
        """
    )
    suspend fun purgeTombstones(uid: String): Int

    @Query("DELETE FROM favorite WHERE uid = :uid")
    suspend fun deleteAllByUid(uid: String): Int
}
