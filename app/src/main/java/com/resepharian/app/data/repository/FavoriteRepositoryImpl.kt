package com.resepharian.app.data.repository

import com.resepharian.app.core.common.AppError
import com.resepharian.app.core.common.AppResult
import com.resepharian.app.core.common.DispatcherProvider
import com.resepharian.app.data.local.dao.FavoriteDao
import com.resepharian.app.data.local.entity.FavoriteEntity
import com.resepharian.app.data.local.mapper.toDomain
import com.resepharian.app.data.sync.SyncScheduler
import com.resepharian.app.domain.model.Recipe
import com.resepharian.app.domain.repository.FavoriteRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Implementasi offline-first [FavoriteRepository] di atas [FavoriteDao] dengan filter `uid`
 * dan mekanisme soft delete + tombstone revival.
 */
class FavoriteRepositoryImpl internal constructor(
    private val favoriteDao: FavoriteDao,
    private val dispatcherProvider: DispatcherProvider,
    private val nowMillisProvider: () -> Long,
    private val scheduleSyncPush: () -> Unit = {}
) : FavoriteRepository {

    @Inject
    constructor(
        favoriteDao: FavoriteDao,
        dispatcherProvider: DispatcherProvider,
        syncScheduler: SyncScheduler
    ) : this(
        favoriteDao = favoriteDao,
        dispatcherProvider = dispatcherProvider,
        nowMillisProvider = System::currentTimeMillis,
        scheduleSyncPush = { syncScheduler.scheduleImmediatePush() }
    )

    override fun observeFavoriteRecipes(uid: String): Flow<List<Recipe>> {
        val cleanUid = uid.trim()
        if (cleanUid.isEmpty()) return flowOf(emptyList())
        return favoriteDao.observeFavoriteRecipes(cleanUid)
            .map { entities -> entities.map { it.toDomain() } }
            .flowOn(dispatcherProvider.io)
    }

    override fun observeIsFavorite(uid: String, recipeKey: String): Flow<Boolean> {
        val cleanUid = uid.trim()
        val cleanKey = recipeKey.trim()
        if (cleanUid.isEmpty() || cleanKey.isEmpty()) return flowOf(false)
        return favoriteDao.observeIsFavorite(cleanUid, cleanKey)
            .flowOn(dispatcherProvider.io)
    }

    override suspend fun toggleFavorite(uid: String, recipeKey: String): AppResult<Boolean> =
        executeFavoriteOp(uid, recipeKey) { cleanUid, cleanKey ->
            val now = nowMillisProvider()
            val existing = favoriteDao.getByKeyIncludingDeleted(cleanUid, cleanKey)
            when {
                existing == null -> {
                    favoriteDao.upsert(
                        FavoriteEntity(
                            uid = cleanUid,
                            recipeKey = cleanKey,
                            createdAt = now,
                            updatedAt = now,
                            isDeleted = 0,
                            syncState = 1
                        )
                    )
                    true
                }

                existing.isDeleted == 1 -> {
                    favoriteDao.upsert(
                        existing.copy(
                            isDeleted = 0,
                            syncState = 1,
                            updatedAt = now
                        )
                    )
                    true
                }

                else -> {
                    favoriteDao.softDelete(
                        uid = cleanUid,
                        recipeKey = cleanKey,
                        updatedAt = now
                    )
                    false
                }
            }
        }

    override suspend fun addFavorite(uid: String, recipeKey: String): AppResult<Unit> =
        executeFavoriteOp(uid, recipeKey) { cleanUid, cleanKey ->
            val now = nowMillisProvider()
            val existing = favoriteDao.getByKeyIncludingDeleted(cleanUid, cleanKey)
            when {
                existing == null -> {
                    favoriteDao.upsert(
                        FavoriteEntity(
                            uid = cleanUid,
                            recipeKey = cleanKey,
                            createdAt = now,
                            updatedAt = now,
                            isDeleted = 0,
                            syncState = 1
                        )
                    )
                }

                existing.isDeleted == 1 -> {
                    favoriteDao.upsert(
                        existing.copy(
                            isDeleted = 0,
                            syncState = 1,
                            updatedAt = now
                        )
                    )
                }
            }
        }

    override suspend fun removeFavorite(uid: String, recipeKey: String): AppResult<Unit> =
        executeFavoriteOp(uid, recipeKey) { cleanUid, cleanKey ->
            val existing = favoriteDao.getByKeyIncludingDeleted(cleanUid, cleanKey)
            if (existing != null && existing.isDeleted == 0) {
                favoriteDao.softDelete(
                    uid = cleanUid,
                    recipeKey = cleanKey,
                    updatedAt = nowMillisProvider()
                )
            }
        }

    private suspend fun <T> executeFavoriteOp(
        uid: String,
        recipeKey: String,
        block: suspend (cleanUid: String, cleanKey: String) -> T
    ): AppResult<T> = withContext(dispatcherProvider.io) {
        val cleanUid = uid.trim()
        if (cleanUid.isEmpty()) {
            return@withContext AppResult.Error(AppError.Auth(ERROR_USER_NOT_FOUND))
        }
        val cleanKey = recipeKey.trim()
        if (cleanKey.isEmpty()) {
            return@withContext AppResult.Error(AppError.Validation("Kunci resep kosong"))
        }
        try {
            val result = block(cleanUid, cleanKey)
            scheduleSyncPush()
            AppResult.Success(result)
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            AppResult.Error(AppError.Unknown(t))
        }
    }

    private companion object {
        const val ERROR_USER_NOT_FOUND = "ERROR_USER_NOT_FOUND"
    }
}
