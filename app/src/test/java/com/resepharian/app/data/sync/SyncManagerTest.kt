package com.resepharian.app.data.sync

import android.content.Context
import androidx.work.ListenableWorker
import androidx.work.WorkerParameters
import com.resepharian.app.core.common.AppError
import com.resepharian.app.core.common.AppResult
import com.resepharian.app.core.common.DispatcherProvider
import com.resepharian.app.data.local.dao.FavoriteDao
import com.resepharian.app.data.local.dao.RecipeDao
import com.resepharian.app.data.local.dao.RecipeWithIngredients
import com.resepharian.app.data.local.dao.ShoppingDao
import com.resepharian.app.data.local.entity.FavoriteEntity
import com.resepharian.app.data.local.entity.RecipeEntity
import com.resepharian.app.data.local.entity.RecipeIngredientEntity
import com.resepharian.app.data.local.entity.ShoppingItemEntity
import com.resepharian.app.data.local.entity.ShoppingItemSourceEntity
import com.resepharian.app.data.local.entity.ShoppingRecipeEntity
import com.resepharian.app.data.remote.firebase.FavoriteRemotePayload
import com.resepharian.app.data.remote.firebase.FirestoreDataSource
import com.resepharian.app.data.remote.firebase.RecipeRemotePayload
import com.resepharian.app.data.remote.firebase.ShoppingItemRemotePayload
import com.resepharian.app.data.remote.firebase.ShoppingRecipeRemotePayload
import com.resepharian.app.domain.model.UserProfile
import com.resepharian.app.domain.repository.AuthRepository
import io.mockk.mockk
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class SyncManagerTest {

    @Test
    fun `baris syncState 1 terdorong lalu syncState menjadi 0 dengan updatedAt final`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val favoriteDao = FakeSyncFavoriteDao(
            initial = listOf(
                FavoriteEntity(
                    uid = "uid-a",
                    recipeKey = "api:52772",
                    createdAt = 1_000L,
                    updatedAt = 1_500L,
                    isDeleted = 0,
                    syncState = 1
                )
            )
        )
        val recipeDao = FakeSyncRecipeDao(
            initialRecipes = listOf(
                RecipeEntity(
                    recipeKey = "api:52772",
                    source = "API",
                    externalId = "52772",
                    title = "Teriyaki Chicken",
                    originalLang = "en",
                    instructions = "Masak ayam",
                    thumbUrl = "https://img.example/52772.jpg",
                    uid = null,
                    updatedAt = 500L,
                    isDeleted = 0,
                    syncState = 0
                ),
                RecipeEntity(
                    recipeKey = "user:r-1",
                    source = "USER",
                    ownerUid = "uid-a",
                    title = "Nasi Goreng Kampung",
                    originalLang = "id",
                    instructions = "Tumis bumbu\nMasukkan nasi",
                    tags = "pedas,cepat",
                    uid = "uid-a",
                    updatedAt = 2_000L,
                    isDeleted = 0,
                    syncState = 1
                )
            ),
            initialIngredients = mapOf(
                "user:r-1" to listOf(
                    RecipeIngredientEntity(
                        id = 1L,
                        recipeKey = "user:r-1",
                        position = 1,
                        name = "Bawang merah",
                        nameKey = "bawang merah",
                        measure = "3 siung"
                    )
                )
            )
        )
        val shoppingDao = FakeSyncShoppingDao(
            initialRecipes = listOf(
                ShoppingRecipeEntity(
                    id = "sr-1",
                    uid = "uid-a",
                    recipeKey = "user:r-1",
                    multiplier = 2.0,
                    addedAt = 3_000L,
                    updatedAt = 3_100L,
                    isDeleted = 0,
                    syncState = 1
                )
            ),
            initialItems = listOf(
                ShoppingItemEntity(
                    id = "si-1",
                    uid = "uid-a",
                    nameKey = "bawang merah",
                    displayName = "Bawang merah",
                    isChecked = 1,
                    createdAt = 3_000L,
                    updatedAt = 3_200L,
                    isDeleted = 0,
                    syncState = 1
                )
            ),
            initialSources = listOf(
                ShoppingItemSourceEntity(
                    id = "src-1",
                    itemId = "si-1",
                    shoppingRecipeId = "sr-1",
                    measureText = "6 siung",
                    addedAt = 3_001L
                ),
                ShoppingItemSourceEntity(
                    id = "src-2",
                    itemId = "si-1",
                    shoppingRecipeId = null,
                    measureText = "2 siung",
                    addedAt = 3_002L
                )
            )
        )
        val firestore = FakeFirestoreDataSource(
            favoriteServerTimestamp = 9_100L,
            recipeServerTimestamp = 9_200L,
            shoppingRecipeServerTimestamp = 9_300L,
            shoppingItemServerTimestamp = 9_400L
        )
        val syncManager = createSyncManager(
            uid = "uid-a",
            favoriteDao = favoriteDao,
            recipeDao = recipeDao,
            shoppingDao = shoppingDao,
            firestoreDataSource = firestore,
            dispatcher = dispatcher
        )

        val result = syncManager.pushPendingChanges()

        assertEquals(
            AppResult.Success(
                SyncPushResult(
                    favoritesSynced = 1,
                    recipesSynced = 1,
                    shoppingRecipesSynced = 1,
                    shoppingItemsSynced = 1,
                    tombstonesPurged = 0
                )
            ),
            result
        )

        val syncedFav = favoriteDao.getByKeyIncludingDeleted("uid-a", "api:52772")
        assertEquals(0, syncedFav?.syncState)
        assertEquals(9_100L, syncedFav?.updatedAt)
        assertEquals("Teriyaki Chicken", firestore.pushedFavorites.single().second.title)
        assertEquals("https://img.example/52772.jpg", firestore.pushedFavorites.single().second.thumbUrl)

        val syncedRecipe = recipeDao.rawRecipes["user:r-1"]
        assertEquals(0, syncedRecipe?.syncState)
        assertEquals(9_200L, syncedRecipe?.updatedAt)
        val pushedRecipe = firestore.pushedRecipes.single().second
        assertEquals(listOf("Tumis bumbu", "Masukkan nasi"), pushedRecipe.instructions)
        assertEquals(1, pushedRecipe.ingredients.size)
        assertEquals("Bawang merah", pushedRecipe.ingredients.first().name)

        val syncedShoppingRecipe = shoppingDao.shoppingRecipes["sr-1"]
        assertEquals(0, syncedShoppingRecipe?.syncState)
        assertEquals(9_300L, syncedShoppingRecipe?.updatedAt)

        val syncedShoppingItem = shoppingDao.shoppingItems["si-1"]
        assertEquals(0, syncedShoppingItem?.syncState)
        assertEquals(9_400L, syncedShoppingItem?.updatedAt)
        val pushedItem = firestore.pushedShoppingItems.single().second
        assertTrue(pushedItem.isChecked)
        assertEquals(2, pushedItem.sources.size)
        assertEquals("sr-1", pushedItem.sources[0].shoppingRecipeId)
        assertNull(pushedItem.sources[1].shoppingRecipeId)
    }

    @Test
    fun `tombstone terhapus permanen hanya setelah berhasil terdorong`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val favoriteDao = FakeSyncFavoriteDao(
            initial = listOf(
                FavoriteEntity(
                    uid = "uid-a",
                    recipeKey = "api:1",
                    createdAt = 100L,
                    updatedAt = 200L,
                    isDeleted = 1,
                    syncState = 1
                )
            )
        )
        val recipeDao = FakeSyncRecipeDao(
            initialRecipes = listOf(
                RecipeEntity(
                    recipeKey = "user:del-1",
                    source = "USER",
                    ownerUid = "uid-a",
                    title = "Resep Dihapus",
                    originalLang = "id",
                    instructions = "Langkah",
                    uid = "uid-a",
                    updatedAt = 300L,
                    isDeleted = 1,
                    syncState = 1
                )
            )
        )
        val shoppingDao = FakeSyncShoppingDao(
            initialRecipes = listOf(
                ShoppingRecipeEntity(
                    id = "sr-del",
                    uid = "uid-a",
                    recipeKey = "api:1",
                    multiplier = 1.0,
                    addedAt = 100L,
                    updatedAt = 400L,
                    isDeleted = 1,
                    syncState = 1
                )
            ),
            initialItems = listOf(
                ShoppingItemEntity(
                    id = "si-del",
                    uid = "uid-a",
                    nameKey = "garam",
                    displayName = "Garam",
                    isChecked = 0,
                    createdAt = 100L,
                    updatedAt = 500L,
                    isDeleted = 1,
                    syncState = 1
                )
            )
        )

        val failingFirestore = FakeFirestoreDataSource(
            nextError = IOException("Tidak ada koneksi")
        )
        val failingSyncManager = createSyncManager(
            uid = "uid-a",
            favoriteDao = favoriteDao,
            recipeDao = recipeDao,
            shoppingDao = shoppingDao,
            firestoreDataSource = failingFirestore,
            dispatcher = dispatcher,
            maxRetries = 0
        )

        val failedResult = failingSyncManager.pushPendingChanges()
        assertEquals(AppResult.Error(AppError.Network), failedResult)
        assertNotNull(favoriteDao.getByKeyIncludingDeleted("uid-a", "api:1"))
        assertNotNull(recipeDao.rawRecipes["user:del-1"])
        assertNotNull(shoppingDao.shoppingRecipes["sr-del"])
        assertNotNull(shoppingDao.shoppingItems["si-del"])

        val workingFirestore = FakeFirestoreDataSource()
        val workingSyncManager = createSyncManager(
            uid = "uid-a",
            favoriteDao = favoriteDao,
            recipeDao = recipeDao,
            shoppingDao = shoppingDao,
            firestoreDataSource = workingFirestore,
            dispatcher = dispatcher
        )

        val successResult = workingSyncManager.pushPendingChanges()
        assertEquals(
            AppResult.Success(
                SyncPushResult(
                    favoritesSynced = 1,
                    recipesSynced = 1,
                    shoppingRecipesSynced = 1,
                    shoppingItemsSynced = 1,
                    tombstonesPurged = 4
                )
            ),
            successResult
        )
        assertTrue(workingFirestore.pushedFavorites.single().second.isDeleted)
        assertTrue(workingFirestore.pushedRecipes.single().second.isDeleted)
        assertTrue(workingFirestore.pushedShoppingRecipes.single().second.isDeleted)
        assertTrue(workingFirestore.pushedShoppingItems.single().second.isDeleted)
        assertNull(favoriteDao.getByKeyIncludingDeleted("uid-a", "api:1"))
        assertNull(recipeDao.rawRecipes["user:del-1"])
        assertNull(shoppingDao.shoppingRecipes["sr-del"])
        assertNull(shoppingDao.shoppingItems["si-del"])
    }

    @Test
    fun `gagal jaringan tidak menghapus data lokal dan tidak mengubah syncState`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val favoriteDao = FakeSyncFavoriteDao(
            initial = listOf(
                FavoriteEntity(
                    uid = "uid-a",
                    recipeKey = "api:10",
                    createdAt = 1_000L,
                    updatedAt = 2_000L,
                    isDeleted = 0,
                    syncState = 1
                )
            )
        )
        val shoppingDao = FakeSyncShoppingDao(
            initialItems = listOf(
                ShoppingItemEntity(
                    id = "si-10",
                    uid = "uid-a",
                    nameKey = "gula",
                    displayName = "Gula",
                    isChecked = 0,
                    createdAt = 1_000L,
                    updatedAt = 2_500L,
                    isDeleted = 1,
                    syncState = 1
                )
            )
        )
        val firestore = FakeFirestoreDataSource(
            nextError = IOException("Timeout jaringan")
        )
        val syncManager = createSyncManager(
            uid = "uid-a",
            favoriteDao = favoriteDao,
            recipeDao = FakeSyncRecipeDao(),
            shoppingDao = shoppingDao,
            firestoreDataSource = firestore,
            dispatcher = dispatcher,
            maxRetries = 2
        )

        val result = syncManager.pushPendingChanges()

        assertEquals(AppResult.Error(AppError.Network), result)
        assertEquals(3, firestore.attemptCount)

        val favAfterFailure = favoriteDao.getByKeyIncludingDeleted("uid-a", "api:10")
        assertNotNull(favAfterFailure)
        assertEquals(1, favAfterFailure?.syncState)
        assertEquals(2_000L, favAfterFailure?.updatedAt)

        val itemAfterFailure = shoppingDao.shoppingItems["si-10"]
        assertNotNull(itemAfterFailure)
        assertEquals(1, itemAfterFailure?.syncState)
        assertEquals(1, itemAfterFailure?.isDeleted)
        assertEquals(2_500L, itemAfterFailure?.updatedAt)
    }

    @Test
    fun `hanya baris uid yang sedang login yang didorong`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val favoriteDao = FakeSyncFavoriteDao(
            initial = listOf(
                FavoriteEntity(
                    uid = "uid-a",
                    recipeKey = "api:100",
                    createdAt = 100L,
                    updatedAt = 200L,
                    isDeleted = 0,
                    syncState = 1
                ),
                FavoriteEntity(
                    uid = "uid-b",
                    recipeKey = "api:200",
                    createdAt = 100L,
                    updatedAt = 200L,
                    isDeleted = 0,
                    syncState = 1
                )
            )
        )
        val recipeDao = FakeSyncRecipeDao(
            initialRecipes = listOf(
                RecipeEntity(
                    recipeKey = "user:a1",
                    source = "USER",
                    ownerUid = "uid-a",
                    title = "Resep A",
                    originalLang = "id",
                    instructions = "Langkah A",
                    uid = "uid-a",
                    updatedAt = 300L,
                    isDeleted = 0,
                    syncState = 1
                ),
                RecipeEntity(
                    recipeKey = "user:b1",
                    source = "USER",
                    ownerUid = "uid-b",
                    title = "Resep B",
                    originalLang = "id",
                    instructions = "Langkah B",
                    uid = "uid-b",
                    updatedAt = 300L,
                    isDeleted = 0,
                    syncState = 1
                ),
                RecipeEntity(
                    recipeKey = "api:999",
                    source = "API",
                    externalId = "999",
                    title = "Resep API",
                    originalLang = "en",
                    instructions = "Step",
                    uid = "uid-a",
                    updatedAt = 300L,
                    isDeleted = 0,
                    syncState = 1
                )
            )
        )
        val shoppingDao = FakeSyncShoppingDao(
            initialRecipes = listOf(
                ShoppingRecipeEntity(
                    id = "sr-a",
                    uid = "uid-a",
                    recipeKey = "user:a1",
                    multiplier = 1.0,
                    addedAt = 100L,
                    updatedAt = 200L,
                    isDeleted = 0,
                    syncState = 1
                ),
                ShoppingRecipeEntity(
                    id = "sr-b",
                    uid = "uid-b",
                    recipeKey = "user:b1",
                    multiplier = 1.0,
                    addedAt = 100L,
                    updatedAt = 200L,
                    isDeleted = 0,
                    syncState = 1
                )
            ),
            initialItems = listOf(
                ShoppingItemEntity(
                    id = "si-a",
                    uid = "uid-a",
                    nameKey = "garam",
                    displayName = "Garam",
                    isChecked = 0,
                    createdAt = 100L,
                    updatedAt = 200L,
                    isDeleted = 0,
                    syncState = 1
                ),
                ShoppingItemEntity(
                    id = "si-b",
                    uid = "uid-b",
                    nameKey = "merica",
                    displayName = "Merica",
                    isChecked = 0,
                    createdAt = 100L,
                    updatedAt = 200L,
                    isDeleted = 0,
                    syncState = 1
                )
            )
        )
        val firestore = FakeFirestoreDataSource()
        val syncManager = createSyncManager(
            uid = "uid-a",
            favoriteDao = favoriteDao,
            recipeDao = recipeDao,
            shoppingDao = shoppingDao,
            firestoreDataSource = firestore,
            dispatcher = dispatcher
        )

        val result = syncManager.pushPendingChanges()

        assertEquals(
            AppResult.Success(
                SyncPushResult(
                    favoritesSynced = 1,
                    recipesSynced = 1,
                    shoppingRecipesSynced = 1,
                    shoppingItemsSynced = 1,
                    tombstonesPurged = 0
                )
            ),
            result
        )

        assertEquals(listOf("uid-a"), firestore.pushedFavorites.map { it.first })
        assertEquals(listOf("user:a1"), firestore.pushedRecipes.map { it.second.recipeKey })
        assertEquals(listOf("sr-a"), firestore.pushedShoppingRecipes.map { it.second.id })
        assertEquals(listOf("si-a"), firestore.pushedShoppingItems.map { it.second.id })

        assertEquals(1, favoriteDao.getByKeyIncludingDeleted("uid-b", "api:200")?.syncState)
        assertEquals(1, recipeDao.rawRecipes["user:b1"]?.syncState)
        assertEquals(1, shoppingDao.shoppingRecipes["sr-b"]?.syncState)
        assertEquals(1, shoppingDao.shoppingItems["si-b"]?.syncState)
    }

    @Test
    fun `perubahan lokal saat push berlangsung tidak ditimpa menjadi syncState 0`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val favoriteDao = FakeSyncFavoriteDao(
            initial = listOf(
                FavoriteEntity(
                    uid = "uid-a",
                    recipeKey = "api:77",
                    createdAt = 1_000L,
                    updatedAt = 2_000L,
                    isDeleted = 0,
                    syncState = 1
                )
            )
        )
        val firestore = FakeFirestoreDataSource(
            favoriteServerTimestamp = 5_000L,
            onBeforeReturnFavorite = {
                favoriteDao.upsert(
                    FavoriteEntity(
                        uid = "uid-a",
                        recipeKey = "api:77",
                        createdAt = 1_000L,
                        updatedAt = 3_500L,
                        isDeleted = 1,
                        syncState = 1
                    )
                )
            }
        )
        val syncManager = createSyncManager(
            uid = "uid-a",
            favoriteDao = favoriteDao,
            recipeDao = FakeSyncRecipeDao(),
            shoppingDao = FakeSyncShoppingDao(),
            firestoreDataSource = firestore,
            dispatcher = dispatcher
        )

        syncManager.pushPendingChanges()

        val row = favoriteDao.getByKeyIncludingDeleted("uid-a", "api:77")
        assertEquals(1, row?.syncState)
        assertEquals(3_500L, row?.updatedAt)
        assertEquals(1, row?.isDeleted)
    }

    @Test
    fun `SyncWorker mengembalikan success saat berhasil dan retry saat gagal jaringan`() = runTest {
        val context = mockk<Context>(relaxed = true)
        val params = mockk<WorkerParameters>(relaxed = true)

        val successWorker = SyncWorker(
            appContext = context,
            workerParams = params,
            syncManager = object : SyncManager {
                override suspend fun pushPendingChanges(): AppResult<SyncPushResult> =
                    AppResult.Success(SyncPushResult(favoritesSynced = 1))
            }
        )
        assertEquals(ListenableWorker.Result.success(), successWorker.doWork())

        val retryWorker = SyncWorker(
            appContext = context,
            workerParams = params,
            syncManager = object : SyncManager {
                override suspend fun pushPendingChanges(): AppResult<SyncPushResult> =
                    AppResult.Error(AppError.Network)
            }
        )
        assertEquals(ListenableWorker.Result.retry(), retryWorker.doWork())
    }

    private fun createSyncManager(
        uid: String?,
        favoriteDao: FavoriteDao,
        recipeDao: RecipeDao,
        shoppingDao: ShoppingDao,
        firestoreDataSource: FirestoreDataSource,
        dispatcher: CoroutineDispatcher,
        maxRetries: Int = 2
    ): SyncManagerImpl = SyncManagerImpl(
        authRepository = FakeSyncAuthRepository(flowOf(uid)),
        favoriteDao = favoriteDao,
        recipeDao = recipeDao,
        shoppingDao = shoppingDao,
        firestoreDataSource = firestoreDataSource,
        dispatcherProvider = object : DispatcherProvider {
            override val io: CoroutineDispatcher = dispatcher
            override val default: CoroutineDispatcher = dispatcher
            override val main: CoroutineDispatcher = dispatcher
        },
        timeoutMillis = 5_000L,
        maxRetries = maxRetries,
        retryDelayMillis = 0L
    )

    private class FakeFirestoreDataSource(
        private val favoriteServerTimestamp: Long = 10_000L,
        private val recipeServerTimestamp: Long = 10_000L,
        private val shoppingRecipeServerTimestamp: Long = 10_000L,
        private val shoppingItemServerTimestamp: Long = 10_000L,
        private val nextError: Throwable? = null,
        private val onBeforeReturnFavorite: suspend () -> Unit = {}
    ) : FirestoreDataSource {

        val pushedFavorites = mutableListOf<Pair<String, FavoriteRemotePayload>>()
        val pushedRecipes = mutableListOf<Pair<String, RecipeRemotePayload>>()
        val pushedShoppingRecipes = mutableListOf<Pair<String, ShoppingRecipeRemotePayload>>()
        val pushedShoppingItems = mutableListOf<Pair<String, ShoppingItemRemotePayload>>()
        var attemptCount = 0
            private set

        override suspend fun pushFavorite(uid: String, payload: FavoriteRemotePayload): Long {
            attemptCount++
            nextError?.let { throw it }
            onBeforeReturnFavorite()
            pushedFavorites.add(uid to payload)
            return favoriteServerTimestamp
        }

        override suspend fun pushRecipe(uid: String, payload: RecipeRemotePayload): Long {
            attemptCount++
            nextError?.let { throw it }
            pushedRecipes.add(uid to payload)
            return recipeServerTimestamp
        }

        override suspend fun pushShoppingRecipe(
            uid: String,
            payload: ShoppingRecipeRemotePayload
        ): Long {
            attemptCount++
            nextError?.let { throw it }
            pushedShoppingRecipes.add(uid to payload)
            return shoppingRecipeServerTimestamp
        }

        override suspend fun pushShoppingItem(
            uid: String,
            payload: ShoppingItemRemotePayload
        ): Long {
            attemptCount++
            nextError?.let { throw it }
            pushedShoppingItems.add(uid to payload)
            return shoppingItemServerTimestamp
        }
    }

    private class FakeSyncFavoriteDao(
        initial: List<FavoriteEntity> = emptyList()
    ) : FavoriteDao {
        private val favorites = LinkedHashMap<Pair<String, String>, FavoriteEntity>().apply {
            initial.forEach { put(it.uid to it.recipeKey, it) }
        }
        private val stateFlow = MutableStateFlow(favorites.values.toList())

        override fun observeFavorites(uid: String): Flow<List<FavoriteEntity>> =
            flowOf(favorites.values.filter { it.uid == uid && it.isDeleted == 0 })

        override fun observeFavoriteRecipes(uid: String): Flow<List<RecipeEntity>> = flowOf(emptyList())

        override fun observeIsFavorite(uid: String, recipeKey: String): Flow<Boolean> = flowOf(false)

        override suspend fun getByKey(uid: String, recipeKey: String): FavoriteEntity? =
            favorites[uid to recipeKey]?.takeIf { it.isDeleted == 0 }

        override suspend fun getByKeyIncludingDeleted(
            uid: String,
            recipeKey: String
        ): FavoriteEntity? = favorites[uid to recipeKey]

        override suspend fun upsert(favorite: FavoriteEntity) {
            favorites[favorite.uid to favorite.recipeKey] = favorite
            stateFlow.value = favorites.values.toList()
        }

        override suspend fun softDelete(uid: String, recipeKey: String, updatedAt: Long): Int = 0

        override suspend fun getPendingSync(uid: String): List<FavoriteEntity> =
            favorites.values.filter { it.uid == uid && it.syncState == 1 }

        override suspend fun markSynced(uid: String, recipeKey: String, updatedAt: Long): Int = 0

        override suspend fun markSyncedWithTimestamp(
            uid: String,
            recipeKey: String,
            expectedUpdatedAt: Long,
            serverUpdatedAt: Long
        ): Int {
            val existing = favorites[uid to recipeKey] ?: return 0
            if (existing.updatedAt != expectedUpdatedAt || existing.syncState != 1) return 0
            favorites[uid to recipeKey] = existing.copy(
                syncState = 0,
                updatedAt = serverUpdatedAt
            )
            return 1
        }

        override suspend fun purgeTombstones(uid: String): Int {
            val keysToDelete = favorites.entries
                .filter { (_, entity) ->
                    entity.uid == uid && entity.isDeleted == 1 && entity.syncState == 0
                }
                .map { it.key }
            keysToDelete.forEach { favorites.remove(it) }
            return keysToDelete.size
        }

        override suspend fun deleteAllByUid(uid: String): Int = 0
    }

    private class FakeSyncRecipeDao(
        initialRecipes: List<RecipeEntity> = emptyList(),
        initialIngredients: Map<String, List<RecipeIngredientEntity>> = emptyMap()
    ) : RecipeDao {
        val rawRecipes = LinkedHashMap<String, RecipeEntity>().apply {
            initialRecipes.forEach { put(it.recipeKey, it) }
        }
        private val rawIngredients = LinkedHashMap<String, List<RecipeIngredientEntity>>().apply {
            putAll(initialIngredients)
        }

        override suspend fun upsertRecipe(recipe: RecipeEntity) {
            rawRecipes[recipe.recipeKey] = recipe
        }

        override suspend fun deleteIngredientsByRecipeKey(recipeKey: String) {
            rawIngredients.remove(recipeKey)
        }

        override suspend fun insertIngredients(ingredients: List<RecipeIngredientEntity>) {}

        override fun observeRecipeWithIngredients(
            recipeKey: String,
            uid: String
        ): Flow<RecipeWithIngredients?> = flowOf(null)

        override suspend fun getRecipeByKey(recipeKey: String, uid: String): RecipeEntity? =
            rawRecipes[recipeKey]?.takeIf {
                it.isDeleted == 0 &&
                    (it.source == "API" || (it.source == "USER" && it.uid == uid && uid.isNotEmpty()))
            }

        override suspend fun getIngredientsByRecipeKey(
            recipeKey: String
        ): List<RecipeIngredientEntity> =
            rawIngredients[recipeKey].orEmpty().sortedBy { it.position }

        override fun searchLocalByTitle(query: String, uid: String): Flow<List<RecipeEntity>> =
            flowOf(emptyList())

        override fun observeUserRecipes(uid: String): Flow<List<RecipeEntity>> = flowOf(emptyList())

        override suspend fun softDeleteUserRecipe(
            recipeKey: String,
            uid: String,
            updatedAt: Long
        ): Int = 0

        override suspend fun deleteExpiredApiCache(expireBeforeMillis: Long): Int = 0

        override suspend fun deleteRecipeByKey(recipeKey: String): Int = 0

        override suspend fun getPendingSync(uid: String): List<RecipeEntity> =
            rawRecipes.values.filter { it.uid == uid && it.syncState == 1 }

        override suspend fun markSynced(uid: String, recipeKey: String, updatedAt: Long): Int = 0

        override suspend fun markSyncedWithTimestamp(
            uid: String,
            recipeKey: String,
            expectedUpdatedAt: Long,
            serverUpdatedAt: Long
        ): Int {
            val existing = rawRecipes[recipeKey] ?: return 0
            if (existing.uid != uid || existing.updatedAt != expectedUpdatedAt || existing.syncState != 1) {
                return 0
            }
            rawRecipes[recipeKey] = existing.copy(
                syncState = 0,
                updatedAt = serverUpdatedAt
            )
            return 1
        }

        override suspend fun purgeTombstones(uid: String): Int {
            val keysToDelete = rawRecipes.values
                .filter { it.uid == uid && it.isDeleted == 1 && it.syncState == 0 }
                .map { it.recipeKey }
            keysToDelete.forEach { rawRecipes.remove(it) }
            return keysToDelete.size
        }

        override suspend fun deleteAllUserRecipesByUid(uid: String): Int = 0
    }

    private class FakeSyncShoppingDao(
        initialRecipes: List<ShoppingRecipeEntity> = emptyList(),
        initialItems: List<ShoppingItemEntity> = emptyList(),
        initialSources: List<ShoppingItemSourceEntity> = emptyList()
    ) : ShoppingDao {
        val shoppingRecipes = LinkedHashMap<String, ShoppingRecipeEntity>().apply {
            initialRecipes.forEach { put(it.id, it) }
        }
        val shoppingItems = LinkedHashMap<String, ShoppingItemEntity>().apply {
            initialItems.forEach { put(it.id, it) }
        }
        private val sources = LinkedHashMap<String, ShoppingItemSourceEntity>().apply {
            initialSources.forEach { put(it.id, it) }
        }

        override fun observeShoppingRecipes(uid: String): Flow<List<ShoppingRecipeEntity>> =
            flowOf(emptyList())

        override suspend fun getShoppingRecipeByRecipeKey(
            uid: String,
            recipeKey: String
        ): ShoppingRecipeEntity? = null

        override suspend fun getShoppingRecipeIncludingDeleted(
            uid: String,
            recipeKey: String
        ): ShoppingRecipeEntity? = null

        override suspend fun insertShoppingRecipe(recipe: ShoppingRecipeEntity) {}

        override suspend fun upsertShoppingRecipe(recipe: ShoppingRecipeEntity) {}

        override suspend fun softDeleteShoppingRecipe(
            uid: String,
            id: String,
            updatedAt: Long
        ): Int = 0

        override suspend fun deleteShoppingRecipeById(uid: String, id: String): Int = 0

        override suspend fun getPendingSyncShoppingRecipes(
            uid: String
        ): List<ShoppingRecipeEntity> =
            shoppingRecipes.values.filter { it.uid == uid && it.syncState == 1 }

        override suspend fun markShoppingRecipeSynced(
            uid: String,
            id: String,
            updatedAt: Long
        ): Int = 0

        override suspend fun markShoppingRecipeSyncedWithTimestamp(
            uid: String,
            id: String,
            expectedUpdatedAt: Long,
            serverUpdatedAt: Long
        ): Int {
            val existing = shoppingRecipes[id] ?: return 0
            if (existing.uid != uid || existing.updatedAt != expectedUpdatedAt || existing.syncState != 1) {
                return 0
            }
            shoppingRecipes[id] = existing.copy(
                syncState = 0,
                updatedAt = serverUpdatedAt
            )
            return 1
        }

        override suspend fun purgeShoppingRecipeTombstones(uid: String): Int {
            val ids = shoppingRecipes.values
                .filter { it.uid == uid && it.isDeleted == 1 && it.syncState == 0 }
                .map { it.id }
            ids.forEach { shoppingRecipes.remove(it) }
            return ids.size
        }

        override fun observeShoppingItems(uid: String): Flow<List<ShoppingItemEntity>> =
            flowOf(emptyList())

        override suspend fun getShoppingItemByNameKey(
            uid: String,
            nameKey: String
        ): ShoppingItemEntity? = null

        override suspend fun getShoppingItemIncludingDeleted(
            uid: String,
            nameKey: String
        ): ShoppingItemEntity? = null

        override suspend fun insertShoppingItem(item: ShoppingItemEntity) {}

        override suspend fun upsertShoppingItem(item: ShoppingItemEntity) {}

        override suspend fun updateItemChecked(
            uid: String,
            id: String,
            isChecked: Int,
            updatedAt: Long
        ): Int = 0

        override suspend fun softDeleteShoppingItem(
            uid: String,
            id: String,
            updatedAt: Long
        ): Int = 0

        override suspend fun getPendingSyncShoppingItems(uid: String): List<ShoppingItemEntity> =
            shoppingItems.values.filter { it.uid == uid && it.syncState == 1 }

        override suspend fun markShoppingItemSynced(
            uid: String,
            id: String,
            updatedAt: Long
        ): Int = 0

        override suspend fun markShoppingItemSyncedWithTimestamp(
            uid: String,
            id: String,
            expectedUpdatedAt: Long,
            serverUpdatedAt: Long
        ): Int {
            val existing = shoppingItems[id] ?: return 0
            if (existing.uid != uid || existing.updatedAt != expectedUpdatedAt || existing.syncState != 1) {
                return 0
            }
            shoppingItems[id] = existing.copy(
                syncState = 0,
                updatedAt = serverUpdatedAt
            )
            return 1
        }

        override suspend fun purgeShoppingItemTombstones(uid: String): Int {
            val ids = shoppingItems.values
                .filter { it.uid == uid && it.isDeleted == 1 && it.syncState == 0 }
                .map { it.id }
            ids.forEach { shoppingItems.remove(it) }
            return ids.size
        }

        override fun observeSourcesForUser(uid: String): Flow<List<ShoppingItemSourceEntity>> =
            flowOf(emptyList())

        override suspend fun getSourcesByItemId(
            uid: String,
            itemId: String
        ): List<ShoppingItemSourceEntity> = sources.values.filter {
            it.itemId == itemId &&
                shoppingItems[itemId]?.uid == uid &&
                shoppingItems[itemId]?.isDeleted == 0
        }.sortedBy { it.addedAt }

        override suspend fun getSourcesByShoppingRecipeId(
            uid: String,
            shoppingRecipeId: String
        ): List<ShoppingItemSourceEntity> = emptyList()

        override suspend fun insertShoppingItemSource(source: ShoppingItemSourceEntity) {}

        override suspend fun deleteSourcesByShoppingRecipeId(
            uid: String,
            shoppingRecipeId: String
        ): Int = 0

        override suspend fun deleteSourceById(uid: String, sourceId: String): Int = 0

        override suspend fun deleteAllSourcesByUid(uid: String): Int = 0

        override suspend fun deleteAllShoppingItemsByUid(uid: String): Int = 0

        override suspend fun deleteAllShoppingRecipesByUid(uid: String): Int = 0
    }

    private class FakeSyncAuthRepository(
        override val currentUid: Flow<String?>
    ) : AuthRepository {
        override val currentUser: Flow<UserProfile?> = flowOf(null)
        override suspend fun signInWithEmail(email: String, password: String): AppResult<UserProfile> =
            AppResult.Error(AppError.NotFound)

        override suspend fun registerWithEmail(
            displayName: String,
            email: String,
            password: String
        ): AppResult<UserProfile> = AppResult.Error(AppError.NotFound)

        override suspend fun signInWithGoogle(idToken: String): AppResult<UserProfile> =
            AppResult.Error(AppError.NotFound)

        override suspend fun sendPasswordReset(email: String): AppResult<Unit> =
            AppResult.Success(Unit)

        override suspend fun signOut(): AppResult<Unit> = AppResult.Success(Unit)

        override suspend fun reauthenticateWithEmail(
            email: String,
            password: String
        ): AppResult<Unit> = AppResult.Success(Unit)

        override suspend fun reauthenticateWithGoogle(idToken: String): AppResult<Unit> =
            AppResult.Success(Unit)

        override suspend fun deleteRemoteUserData(uid: String): AppResult<Unit> =
            AppResult.Success(Unit)

        override suspend fun clearLocalUserData(uid: String): AppResult<Unit> =
            AppResult.Success(Unit)

        override suspend fun deleteAccount(): AppResult<Unit> = AppResult.Success(Unit)

        override suspend fun getSignInProviders(): Set<String> = emptySet()
    }
}
