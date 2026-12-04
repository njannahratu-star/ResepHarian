package com.resepharian.app.data.repository

import app.cash.turbine.test
import com.resepharian.app.core.common.AppError
import com.resepharian.app.core.common.AppResult
import com.resepharian.app.core.common.DispatcherProvider
import com.resepharian.app.core.util.ConnectivityObserver
import com.resepharian.app.data.local.dao.FavoriteDao
import com.resepharian.app.data.local.entity.FavoriteEntity
import com.resepharian.app.data.local.entity.RecipeEntity
import com.resepharian.app.domain.model.ShoppingItem
import com.resepharian.app.domain.model.ShoppingRecipe
import com.resepharian.app.domain.model.UserProfile
import com.resepharian.app.domain.repository.AuthRepository
import com.resepharian.app.domain.repository.ShoppingRepository
import com.resepharian.app.domain.usecase.AddRecipeToShopping
import com.resepharian.app.domain.usecase.ObserveFavorites
import com.resepharian.app.domain.usecase.ToggleFavorite
import com.resepharian.app.feature.favorite.FavoriteContentState
import com.resepharian.app.feature.favorite.FavoriteViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FavoriteRepositoryImplTest {

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `toggle pada resep baru membuat favorit aktif dan toggle kedua menghapus secara soft delete`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            var now = 1_000L
            val fakeDao = FakeFavoriteDao(
                recipes = mapOf("api:52772" to sampleRecipeEntity("api:52772", "Teriyaki Chicken"))
            )
            val repository = FavoriteRepositoryImpl(
                favoriteDao = fakeDao,
                dispatcherProvider = dispatcherProvider(dispatcher),
                nowMillisProvider = { now }
            )

            val firstToggle = repository.toggleFavorite(uid = "uid-a", recipeKey = "api:52772")
            assertEquals(AppResult.Success(true), firstToggle)

            val activeRow = fakeDao.getByKeyIncludingDeleted("uid-a", "api:52772")
            assertNotNull(activeRow)
            assertEquals(0, activeRow?.isDeleted)
            assertEquals(1, activeRow?.syncState)
            assertEquals(1_000L, activeRow?.createdAt)
            assertEquals(1_000L, activeRow?.updatedAt)

            now = 2_000L
            val secondToggle = repository.toggleFavorite(uid = "uid-a", recipeKey = "api:52772")
            assertEquals(AppResult.Success(false), secondToggle)

            val softDeletedRow = fakeDao.getByKeyIncludingDeleted("uid-a", "api:52772")
            assertNotNull(softDeletedRow)
            assertEquals(1, fakeDao.rowCount())
            assertEquals(1, softDeletedRow?.isDeleted)
            assertEquals(1, softDeletedRow?.syncState)
            assertEquals(2_000L, softDeletedRow?.updatedAt)
        }

    @Test
    fun `toggle pada tombstone menghidupkannya kembali tanpa membuat baris baru`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        var now = 5_000L
        val fakeDao = FakeFavoriteDao(
            recipes = mapOf("api:10" to sampleRecipeEntity("api:10", "Soto Ayam")),
            initialFavorites = listOf(
                FavoriteEntity(
                    uid = "uid-a",
                    recipeKey = "api:10",
                    createdAt = 1_000L,
                    updatedAt = 2_000L,
                    isDeleted = 1,
                    syncState = 0
                )
            )
        )
        val repository = FavoriteRepositoryImpl(
            favoriteDao = fakeDao,
            dispatcherProvider = dispatcherProvider(dispatcher),
            nowMillisProvider = { now }
        )

        val result = repository.toggleFavorite(uid = "uid-a", recipeKey = "api:10")
        assertEquals(AppResult.Success(true), result)

        assertEquals(1, fakeDao.rowCount())
        val revived = fakeDao.getByKeyIncludingDeleted("uid-a", "api:10")
        assertEquals(0, revived?.isDeleted)
        assertEquals(1, revived?.syncState)
        assertEquals(1_000L, revived?.createdAt)
        assertEquals(5_000L, revived?.updatedAt)
    }

    @Test
    fun `daftar favorit hanya berisi milik uid yang aktif dan uid lain tidak terlihat`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val fakeDao = FakeFavoriteDao(
                recipes = mapOf(
                    "api:1" to sampleRecipeEntity("api:1", "Rendang"),
                    "api:2" to sampleRecipeEntity("api:2", "Nasi Goreng")
                )
            )
            val repository = FavoriteRepositoryImpl(
                favoriteDao = fakeDao,
                dispatcherProvider = dispatcherProvider(dispatcher),
                nowMillisProvider = { 1_000L }
            )

            repository.toggleFavorite(uid = "uid-a", recipeKey = "api:1")
            repository.toggleFavorite(uid = "uid-b", recipeKey = "api:2")

            val uidFlow = MutableStateFlow<String?>("uid-a")
            val authRepo = FakeFavoriteAuthRepository(uidFlow)
            val observeFavorites = ObserveFavorites(repository, authRepo)
            val addRecipeToShopping = AddRecipeToShopping(FakeNoOpShoppingRepository(), authRepo)
            val viewModel = FavoriteViewModel(
                observeFavorites = observeFavorites,
                addRecipeToShopping = addRecipeToShopping,
                connectivityObserver = object : ConnectivityObserver {
                    override val isOnline: Flow<Boolean> = MutableStateFlow(false)
                },
                dispatcherProvider = dispatcherProvider(dispatcher)
            )

            viewModel.uiState.test {
                awaitItem()
                advanceUntilIdle()
                val stateA = expectMostRecentItem()
                assertFalse(stateA.isOnline)
                val recipesA = (stateA.contentState as FavoriteContentState.Success).recipes
                assertEquals(listOf("api:1"), recipesA.map { it.recipeKey })

                uidFlow.value = "uid-b"
                advanceUntilIdle()
                val stateB = expectMostRecentItem()
                val recipesB = (stateB.contentState as FavoriteContentState.Success).recipes
                assertEquals(listOf("api:2"), recipesB.map { it.recipeKey })

                uidFlow.value = null
                advanceUntilIdle()
                val stateLoggedOut = expectMostRecentItem()
                assertEquals(FavoriteContentState.Empty, stateLoggedOut.contentState)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `saat uid null toggle tidak mengubah data dan menghasilkan pesan error auth`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val fakeDao = FakeFavoriteDao(
            recipes = mapOf("api:1" to sampleRecipeEntity("api:1", "Rendang"))
        )
        val repository = FavoriteRepositoryImpl(
            favoriteDao = fakeDao,
            dispatcherProvider = dispatcherProvider(dispatcher),
            nowMillisProvider = { 1_000L }
        )
        val authRepo = FakeFavoriteAuthRepository(MutableStateFlow(null))
        val toggleFavorite = ToggleFavorite(repository, authRepo)

        val result = toggleFavorite("api:1")

        assertEquals(AppResult.Error(AppError.Auth("ERROR_USER_NOT_FOUND")), result)
        assertEquals(0, fakeDao.rowCount())
    }

    private fun dispatcherProvider(dispatcher: CoroutineDispatcher): DispatcherProvider =
        object : DispatcherProvider {
            override val io: CoroutineDispatcher = dispatcher
            override val default: CoroutineDispatcher = dispatcher
            override val main: CoroutineDispatcher = dispatcher
        }

    private fun sampleRecipeEntity(recipeKey: String, title: String): RecipeEntity = RecipeEntity(
        recipeKey = recipeKey,
        source = "API",
        externalId = recipeKey.removePrefix("api:"),
        ownerUid = null,
        title = title,
        originalLang = "en",
        instructions = "Cook",
        uid = null,
        updatedAt = 1_000L
    )

    private class FakeFavoriteDao(
        private val recipes: Map<String, RecipeEntity>,
        initialFavorites: List<FavoriteEntity> = emptyList()
    ) : FavoriteDao {
        private val favorites = LinkedHashMap<Pair<String, String>, FavoriteEntity>().apply {
            initialFavorites.forEach { put(it.uid to it.recipeKey, it) }
        }
        private val stateFlow = MutableStateFlow(favorites.values.toList())

        fun rowCount(): Int = favorites.size

        override fun observeFavorites(uid: String): Flow<List<FavoriteEntity>> =
            stateFlow.map { list ->
                list.filter { it.uid == uid && it.isDeleted == 0 }.sortedByDescending { it.createdAt }
            }

        override fun observeFavoriteRecipes(uid: String): Flow<List<RecipeEntity>> =
            stateFlow.map { list ->
                list.filter { it.uid == uid && it.isDeleted == 0 }
                    .sortedByDescending { it.createdAt }
                    .mapNotNull { fav -> recipes[fav.recipeKey]?.takeIf { it.isDeleted == 0 } }
            }

        override fun observeIsFavorite(uid: String, recipeKey: String): Flow<Boolean> =
            stateFlow.map { list ->
                list.any { it.uid == uid && it.recipeKey == recipeKey && it.isDeleted == 0 }
            }

        override suspend fun getByKey(uid: String, recipeKey: String): FavoriteEntity? =
            favorites[uid to recipeKey]?.takeIf { it.isDeleted == 0 }

        override suspend fun getByKeyIncludingDeleted(uid: String, recipeKey: String): FavoriteEntity? =
            favorites[uid to recipeKey]

        override suspend fun upsert(favorite: FavoriteEntity) {
            favorites[favorite.uid to favorite.recipeKey] = favorite
            stateFlow.value = favorites.values.toList()
        }

        override suspend fun softDelete(uid: String, recipeKey: String, updatedAt: Long): Int {
            val existing = favorites[uid to recipeKey] ?: return 0
            favorites[uid to recipeKey] = existing.copy(
                isDeleted = 1,
                syncState = 1,
                updatedAt = updatedAt
            )
            stateFlow.value = favorites.values.toList()
            return 1
        }

        override suspend fun getPendingSync(uid: String): List<FavoriteEntity> =
            favorites.values.filter { it.uid == uid && it.syncState == 1 }

        override suspend fun markSynced(uid: String, recipeKey: String, updatedAt: Long): Int = 0

        override suspend fun markSyncedWithTimestamp(
            uid: String,
            recipeKey: String,
            expectedUpdatedAt: Long,
            serverUpdatedAt: Long
        ): Int = 0

        override suspend fun purgeTombstones(uid: String): Int = 0

        override suspend fun deleteAllByUid(uid: String): Int = 0
    }

    private class FakeFavoriteAuthRepository(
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

        override suspend fun sendPasswordReset(email: String): AppResult<Unit> = AppResult.Success(Unit)
        override suspend fun signOut(): AppResult<Unit> = AppResult.Success(Unit)
        override suspend fun reauthenticateWithEmail(email: String, password: String): AppResult<Unit> =
            AppResult.Success(Unit)

        override suspend fun reauthenticateWithGoogle(idToken: String): AppResult<Unit> =
            AppResult.Success(Unit)

        override suspend fun deleteRemoteUserData(uid: String): AppResult<Unit> =
            AppResult.Success(Unit)

        override suspend fun clearLocalUserData(uid: String): AppResult<Unit> =
            AppResult.Success(Unit)

        override suspend fun deleteAccount(): AppResult<Unit> = AppResult.Success(Unit)
        override suspend fun getSignInProviders(): Set<String> = emptySet()
    }

    private class FakeNoOpShoppingRepository : ShoppingRepository {
        override fun observeShoppingItems(uid: String): Flow<List<ShoppingItem>> = flowOf(emptyList())
        override fun observeShoppingRecipes(uid: String): Flow<List<ShoppingRecipe>> =
            flowOf(emptyList())

        override suspend fun addRecipeToShopping(
            uid: String,
            recipeKey: String,
            multiplier: Double
        ): AppResult<Unit> = AppResult.Success(Unit)

        override suspend fun removeRecipeFromShopping(
            uid: String,
            shoppingRecipeId: String
        ): AppResult<Unit> = AppResult.Success(Unit)

        override suspend fun addManualItem(
            uid: String,
            name: String,
            measure: String
        ): AppResult<Unit> = AppResult.Success(Unit)

        override suspend fun toggleItemChecked(
            uid: String,
            itemId: String,
            isChecked: Boolean
        ): AppResult<Unit> = AppResult.Success(Unit)

        override suspend fun deleteItem(uid: String, itemId: String): AppResult<Unit> =
            AppResult.Success(Unit)
    }
}
