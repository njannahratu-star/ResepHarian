package com.resepharian.app.data.sync

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.firestore.FirebaseFirestoreException
import com.resepharian.app.core.common.AppError
import com.resepharian.app.core.common.AppResult
import com.resepharian.app.core.common.DispatcherProvider
import com.resepharian.app.data.local.dao.FavoriteDao
import com.resepharian.app.data.local.dao.RecipeDao
import com.resepharian.app.data.local.dao.ShoppingDao
import com.resepharian.app.data.local.entity.FavoriteEntity
import com.resepharian.app.data.local.entity.RecipeEntity
import com.resepharian.app.data.local.entity.ShoppingItemEntity
import com.resepharian.app.data.local.entity.ShoppingRecipeEntity
import com.resepharian.app.data.remote.firebase.FavoriteRemotePayload
import com.resepharian.app.data.remote.firebase.FirestoreDataSource
import com.resepharian.app.data.remote.firebase.RecipeIngredientRemotePayload
import com.resepharian.app.data.remote.firebase.RecipeRemotePayload
import com.resepharian.app.data.remote.firebase.ShoppingItemRemotePayload
import com.resepharian.app.data.remote.firebase.ShoppingItemSourceRemotePayload
import com.resepharian.app.data.remote.firebase.ShoppingRecipeRemotePayload
import com.resepharian.app.domain.model.RecipeSource
import com.resepharian.app.domain.repository.AuthRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Ringkasan jumlah data yang berhasil didorong dan tombstone yang dibersihkan dalam satu siklus push.
 */
data class SyncPushResult(
    val favoritesSynced: Int = 0,
    val recipesSynced: Int = 0,
    val shoppingRecipesSynced: Int = 0,
    val shoppingItemsSynced: Int = 0,
    val tombstonesPurged: Int = 0
)

/**
 * Pengelola sinkronisasi satu arah (push) dari penyimpanan lokal Room ke Cloud Firestore.
 */
interface SyncManager {
    suspend fun pushPendingChanges(): AppResult<SyncPushResult>
}

/**
 * Implementasi [SyncManager] yang mendorong baris `syncState = 1` milik pengguna aktif per `uid`
 * dengan timeout dan percobaan ulang sesuai BR-29 serta membersihkan tombstone yang sudah tersinkron.
 */
@Singleton
class SyncManagerImpl internal constructor(
    private val authRepository: AuthRepository,
    private val favoriteDao: FavoriteDao,
    private val recipeDao: RecipeDao,
    private val shoppingDao: ShoppingDao,
    private val firestoreDataSource: FirestoreDataSource,
    private val dispatcherProvider: DispatcherProvider,
    private val timeoutMillis: Long = DEFAULT_TIMEOUT_MS,
    private val maxRetries: Int = DEFAULT_MAX_RETRIES,
    private val retryDelayMillis: Long = DEFAULT_RETRY_DELAY_MS
) : SyncManager {

    @Inject
    constructor(
        authRepository: AuthRepository,
        favoriteDao: FavoriteDao,
        recipeDao: RecipeDao,
        shoppingDao: ShoppingDao,
        firestoreDataSource: FirestoreDataSource,
        dispatcherProvider: DispatcherProvider
    ) : this(
        authRepository = authRepository,
        favoriteDao = favoriteDao,
        recipeDao = recipeDao,
        shoppingDao = shoppingDao,
        firestoreDataSource = firestoreDataSource,
        dispatcherProvider = dispatcherProvider,
        timeoutMillis = DEFAULT_TIMEOUT_MS,
        maxRetries = DEFAULT_MAX_RETRIES,
        retryDelayMillis = DEFAULT_RETRY_DELAY_MS
    )

    override suspend fun pushPendingChanges(): AppResult<SyncPushResult> =
        withContext(dispatcherProvider.io) {
            val uid = authRepository.currentUid.firstOrNull()?.trim().orEmpty()
            if (uid.isEmpty()) {
                return@withContext AppResult.Success(SyncPushResult())
            }

            try {
                val recipesSynced = pushPendingRecipes(uid)
                val favoritesSynced = pushPendingFavorites(uid)
                val shoppingRecipesSynced = pushPendingShoppingRecipes(uid)
                val shoppingItemsSynced = pushPendingShoppingItems(uid)
                val tombstonesPurged = purgeSyncedTombstones(uid)

                AppResult.Success(
                    SyncPushResult(
                        favoritesSynced = favoritesSynced,
                        recipesSynced = recipesSynced,
                        shoppingRecipesSynced = shoppingRecipesSynced,
                        shoppingItemsSynced = shoppingItemsSynced,
                        tombstonesPurged = tombstonesPurged
                    )
                )
            } catch (timeout: TimeoutCancellationException) {
                purgeSyncedTombstones(uid)
                AppResult.Error(AppError.Timeout)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (t: Throwable) {
                purgeSyncedTombstones(uid)
                AppResult.Error(mapSyncError(t))
            }
        }

    private suspend fun pushPendingRecipes(uid: String): Int {
        val pendingRecipes = recipeDao.getPendingSync(uid)
            .filter { it.uid == uid && it.source == RecipeSource.USER.name }
        var count = 0
        for (recipe in pendingRecipes) {
            val payload = buildRecipePayload(uid, recipe)
            val serverUpdatedAt = executeWithRetry {
                firestoreDataSource.pushRecipe(uid, payload)
            }
            recipeDao.markSyncedWithTimestamp(
                uid = uid,
                recipeKey = recipe.recipeKey,
                expectedUpdatedAt = recipe.updatedAt,
                serverUpdatedAt = serverUpdatedAt
            )
            count++
        }
        return count
    }

    private suspend fun buildRecipePayload(uid: String, recipe: RecipeEntity): RecipeRemotePayload {
        val ingredients = if (recipe.isDeleted == 0) {
            recipeDao.getIngredientsByRecipeKey(recipe.recipeKey)
                .sortedBy { it.position }
                .map { ingredient ->
                    RecipeIngredientRemotePayload(
                        position = ingredient.position,
                        name = ingredient.name,
                        nameKey = ingredient.nameKey,
                        measure = ingredient.measure
                    )
                }
        } else {
            emptyList()
        }
        return RecipeRemotePayload(
            recipeKey = recipe.recipeKey,
            source = recipe.source,
            ownerUid = recipe.ownerUid ?: uid,
            title = recipe.title,
            originalLang = recipe.originalLang,
            category = recipe.category,
            area = recipe.area,
            tags = recipe.tags.toCleanList(","),
            instructions = recipe.instructions.toCleanList("\n"),
            thumbUrl = recipe.thumbUrl,
            youtubeUrl = recipe.youtubeUrl,
            sourceUrl = recipe.sourceUrl,
            ingredients = ingredients,
            isDeleted = recipe.isDeleted != 0
        )
    }

    private suspend fun pushPendingFavorites(uid: String): Int {
        val pendingFavorites = favoriteDao.getPendingSync(uid)
            .filter { it.uid == uid }
        var count = 0
        for (favorite in pendingFavorites) {
            val payload = buildFavoritePayload(uid, favorite)
            val serverUpdatedAt = executeWithRetry {
                firestoreDataSource.pushFavorite(uid, payload)
            }
            favoriteDao.markSyncedWithTimestamp(
                uid = uid,
                recipeKey = favorite.recipeKey,
                expectedUpdatedAt = favorite.updatedAt,
                serverUpdatedAt = serverUpdatedAt
            )
            count++
        }
        return count
    }

    private suspend fun buildFavoritePayload(
        uid: String,
        favorite: FavoriteEntity
    ): FavoriteRemotePayload {
        val recipe = recipeDao.getRecipeByKey(favorite.recipeKey, uid)
        return FavoriteRemotePayload(
            recipeKey = favorite.recipeKey,
            createdAt = favorite.createdAt,
            isDeleted = favorite.isDeleted != 0,
            title = recipe?.title,
            thumbUrl = recipe?.thumbUrl
        )
    }

    private suspend fun pushPendingShoppingRecipes(uid: String): Int {
        val pendingShoppingRecipes = shoppingDao.getPendingSyncShoppingRecipes(uid)
            .filter { it.uid == uid }
        var count = 0
        for (shoppingRecipe in pendingShoppingRecipes) {
            val payload = buildShoppingRecipePayload(shoppingRecipe)
            val serverUpdatedAt = executeWithRetry {
                firestoreDataSource.pushShoppingRecipe(uid, payload)
            }
            shoppingDao.markShoppingRecipeSyncedWithTimestamp(
                uid = uid,
                id = shoppingRecipe.id,
                expectedUpdatedAt = shoppingRecipe.updatedAt,
                serverUpdatedAt = serverUpdatedAt
            )
            count++
        }
        return count
    }

    private fun buildShoppingRecipePayload(
        shoppingRecipe: ShoppingRecipeEntity
    ): ShoppingRecipeRemotePayload = ShoppingRecipeRemotePayload(
        id = shoppingRecipe.id,
        recipeKey = shoppingRecipe.recipeKey,
        multiplier = shoppingRecipe.multiplier,
        addedAt = shoppingRecipe.addedAt,
        isDeleted = shoppingRecipe.isDeleted != 0
    )

    private suspend fun pushPendingShoppingItems(uid: String): Int {
        val pendingItems = shoppingDao.getPendingSyncShoppingItems(uid)
            .filter { it.uid == uid }
        var count = 0
        for (item in pendingItems) {
            val payload = buildShoppingItemPayload(uid, item)
            val serverUpdatedAt = executeWithRetry {
                firestoreDataSource.pushShoppingItem(uid, payload)
            }
            shoppingDao.markShoppingItemSyncedWithTimestamp(
                uid = uid,
                id = item.id,
                expectedUpdatedAt = item.updatedAt,
                serverUpdatedAt = serverUpdatedAt
            )
            count++
        }
        return count
    }

    private suspend fun buildShoppingItemPayload(
        uid: String,
        item: ShoppingItemEntity
    ): ShoppingItemRemotePayload {
        val sources = if (item.isDeleted == 0) {
            shoppingDao.getSourcesByItemId(uid, item.id)
                .map { source ->
                    ShoppingItemSourceRemotePayload(
                        id = source.id,
                        shoppingRecipeId = source.shoppingRecipeId,
                        measureText = source.measureText,
                        addedAt = source.addedAt
                    )
                }
        } else {
            emptyList()
        }
        return ShoppingItemRemotePayload(
            id = item.id,
            nameKey = item.nameKey,
            displayName = item.displayName,
            isChecked = item.isChecked != 0,
            createdAt = item.createdAt,
            sources = sources,
            isDeleted = item.isDeleted != 0
        )
    }

    private suspend fun purgeSyncedTombstones(uid: String): Int {
        var total = 0
        total += shoppingDao.purgeShoppingItemTombstones(uid)
        total += shoppingDao.purgeShoppingRecipeTombstones(uid)
        total += favoriteDao.purgeTombstones(uid)
        total += recipeDao.purgeTombstones(uid)
        return total
    }

    private suspend fun <T> executeWithRetry(block: suspend () -> T): T {
        var attempt = 0
        while (true) {
            try {
                return withTimeout(timeoutMillis) {
                    block()
                }
            } catch (timeout: TimeoutCancellationException) {
                if (attempt >= maxRetries) throw timeout
                attempt++
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (t: Throwable) {
                if (!isRetryable(t) || attempt >= maxRetries) throw t
                attempt++
            }
            if (retryDelayMillis > 0L) {
                delay(retryDelayMillis * attempt)
            }
        }
    }

    private fun isRetryable(throwable: Throwable): Boolean = when (throwable) {
        is IOException,
        is FirebaseNetworkException -> true

        is FirebaseFirestoreException -> throwable.code.name in RETRYABLE_FIRESTORE_CODE_NAMES
        else -> false
    }

    private fun mapSyncError(throwable: Throwable): AppError = when (throwable) {
        is TimeoutCancellationException -> AppError.Timeout
        is IOException,
        is FirebaseNetworkException -> AppError.Network

        is FirebaseFirestoreException -> when (throwable.code.name) {
            CODE_DEADLINE_EXCEEDED -> AppError.Timeout
            CODE_UNAVAILABLE -> AppError.Network
            CODE_PERMISSION_DENIED,
            CODE_UNAUTHENTICATED -> AppError.Auth(throwable.code.name)

            CODE_NOT_FOUND -> AppError.NotFound
            else -> AppError.Server(throwable.code.value())
        }

        else -> AppError.Unknown(throwable)
    }

    private fun String?.toCleanList(delimiter: String): List<String> = this
        ?.split(delimiter)
        ?.map { it.trim() }
        ?.filter { it.isNotEmpty() }
        .orEmpty()

    private companion object {
        const val DEFAULT_TIMEOUT_MS = 15_000L
        const val DEFAULT_MAX_RETRIES = 2
        const val DEFAULT_RETRY_DELAY_MS = 500L

        const val CODE_UNAVAILABLE = "UNAVAILABLE"
        const val CODE_DEADLINE_EXCEEDED = "DEADLINE_EXCEEDED"
        const val CODE_PERMISSION_DENIED = "PERMISSION_DENIED"
        const val CODE_UNAUTHENTICATED = "UNAUTHENTICATED"
        const val CODE_NOT_FOUND = "NOT_FOUND"

        val RETRYABLE_FIRESTORE_CODE_NAMES = setOf(
            CODE_UNAVAILABLE,
            CODE_DEADLINE_EXCEEDED,
            "ABORTED",
            "INTERNAL",
            "UNKNOWN",
            "RESOURCE_EXHAUSTED"
        )
    }
}
