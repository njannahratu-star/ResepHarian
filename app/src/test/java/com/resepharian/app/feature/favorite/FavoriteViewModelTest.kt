package com.resepharian.app.feature.favorite

import com.resepharian.app.R
import com.resepharian.app.core.common.AppError
import com.resepharian.app.core.common.AppResult
import com.resepharian.app.core.common.DispatcherProvider
import com.resepharian.app.core.util.ConnectivityObserver
import com.resepharian.app.domain.model.Recipe
import com.resepharian.app.domain.model.RecipeSource
import com.resepharian.app.domain.model.ShoppingItem
import com.resepharian.app.domain.model.ShoppingRecipe
import com.resepharian.app.domain.model.UserProfile
import com.resepharian.app.domain.repository.AuthRepository
import com.resepharian.app.domain.repository.FavoriteRepository
import com.resepharian.app.domain.repository.ShoppingRepository
import com.resepharian.app.domain.usecase.AddRecipeToShopping
import com.resepharian.app.domain.usecase.ObserveFavorites
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FavoriteViewModelTest {

    @Test
    fun `multi pilih favorit lalu tambah sekaligus memanggil AddRecipeToShopping dan menghasilkan satu ringkasan`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val env = TestEnv(
                dispatcher = dispatcher,
                initialFavorites = listOf(
                    sampleRecipe("api:1", "Rendang"),
                    sampleRecipe("api:2", "Soto Ayam")
                ),
                alreadyAddedKeys = setOf("uid-a" to "api:2")
            )
            val viewModel = env.createViewModel()
            advanceUntilIdle()

            viewModel.onEnterSelectionMode()
            assertTrue(viewModel.uiState.value.isSelectionMode)

            viewModel.onToggleSelectRecipe("api:1")
            viewModel.onToggleSelectRecipe("api:2")
            assertEquals(setOf("api:1", "api:2"), viewModel.uiState.value.selectedRecipeKeys)

            viewModel.onAddSelectedToShopping()
            advanceUntilIdle()

            assertEquals(
                listOf("api:1", "api:2"),
                env.shoppingRepo.addedCalls.map { it.second }
            )
            assertFalse(viewModel.uiState.value.isSelectionMode)
            assertTrue(viewModel.uiState.value.selectedRecipeKeys.isEmpty())
            assertEquals(
                FavoriteUiMessage.BatchAddSummary(
                    addedCount = 1,
                    alreadyAddedCount = 1,
                    failedCount = 0
                ),
                viewModel.uiState.value.message
            )

            viewModel.onMessageShown()
            assertNull(viewModel.uiState.value.message)
        }

    @Test
    fun `multi pilih beberapa resep baru menghasilkan ringkasan seluruhnya ditambahkan`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val env = TestEnv(
                dispatcher = dispatcher,
                initialFavorites = listOf(
                    sampleRecipe("api:10", "Gulai"),
                    sampleRecipe("api:11", "Sate")
                )
            )
            val viewModel = env.createViewModel()
            advanceUntilIdle()

            viewModel.onToggleSelectRecipe("api:10")
            viewModel.onToggleSelectRecipe("api:11")
            viewModel.onAddSelectedToShopping()
            advanceUntilIdle()

            assertEquals(
                FavoriteUiMessage.BatchAddSummary(
                    addedCount = 2,
                    alreadyAddedCount = 0,
                    failedCount = 0
                ),
                viewModel.uiState.value.message
            )
        }

    @Test
    fun `tambah ke belanja tanpa resep terpilih menampilkan info dan tidak memanggil repository`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val env = TestEnv(
                dispatcher = dispatcher,
                initialFavorites = listOf(sampleRecipe("api:1", "Rendang"))
            )
            val viewModel = env.createViewModel()
            advanceUntilIdle()

            viewModel.onEnterSelectionMode()
            viewModel.onAddSelectedToShopping()
            advanceUntilIdle()

            assertTrue(env.shoppingRepo.addedCalls.isEmpty())
            assertEquals(
                FavoriteUiMessage.Resource(R.string.favorite_select_empty_selection),
                viewModel.uiState.value.message
            )

            viewModel.onExitSelectionMode()
            assertFalse(viewModel.uiState.value.isSelectionMode)
        }

    private fun sampleRecipe(recipeKey: String, title: String): Recipe = Recipe(
        recipeKey = recipeKey,
        source = RecipeSource.API,
        externalId = recipeKey.removePrefix("api:"),
        title = title,
        originalLang = "en"
    )

    private class TestEnv(
        dispatcher: CoroutineDispatcher,
        initialFavorites: List<Recipe>,
        alreadyAddedKeys: Set<Pair<String, String>> = emptySet()
    ) {
        private val uidFlow = MutableStateFlow<String?>("uid-a")
        private val favoritesFlow = MutableStateFlow(initialFavorites)
        private val authRepo = FakeAuthRepo(uidFlow)
        private val favoriteRepo = FakeFavRepo(favoritesFlow)
        val shoppingRepo = FakeShoppingRepo(alreadyAddedKeys)
        private val dispatcherProvider = object : DispatcherProvider {
            override val io: CoroutineDispatcher = dispatcher
            override val default: CoroutineDispatcher = dispatcher
            override val main: CoroutineDispatcher = dispatcher
        }
        private val connectivityObserver = object : ConnectivityObserver {
            override val isOnline: Flow<Boolean> = MutableStateFlow(true)
        }

        fun createViewModel(): FavoriteViewModel = FavoriteViewModel(
            observeFavorites = ObserveFavorites(favoriteRepo, authRepo),
            addRecipeToShopping = AddRecipeToShopping(shoppingRepo, authRepo),
            connectivityObserver = connectivityObserver,
            dispatcherProvider = dispatcherProvider
        )
    }

    private class FakeFavRepo(
        private val favoritesFlow: Flow<List<Recipe>>
    ) : FavoriteRepository {
        override fun observeFavoriteRecipes(uid: String): Flow<List<Recipe>> = favoritesFlow
        override fun observeIsFavorite(uid: String, recipeKey: String): Flow<Boolean> = flowOf(true)
        override suspend fun toggleFavorite(uid: String, recipeKey: String): AppResult<Boolean> =
            AppResult.Success(true)

        override suspend fun addFavorite(uid: String, recipeKey: String): AppResult<Unit> =
            AppResult.Success(Unit)

        override suspend fun removeFavorite(uid: String, recipeKey: String): AppResult<Unit> =
            AppResult.Success(Unit)
    }

    private class FakeShoppingRepo(
        initialAdded: Set<Pair<String, String>>
    ) : ShoppingRepository {
        val addedCalls = mutableListOf<Triple<String, String, Double>>()
        private val addedKeys = initialAdded.toMutableSet()

        override fun observeShoppingItems(uid: String): Flow<List<ShoppingItem>> = flowOf(emptyList())
        override fun observeShoppingRecipes(uid: String): Flow<List<ShoppingRecipe>> =
            flowOf(emptyList())

        override suspend fun addRecipeToShopping(
            uid: String,
            recipeKey: String,
            multiplier: Double
        ): AppResult<Unit> {
            addedCalls.add(Triple(uid, recipeKey, multiplier))
            return if (addedKeys.add(uid to recipeKey)) {
                AppResult.Success(Unit)
            } else {
                AppResult.Error(AppError.Validation("ALREADY_ADDED"))
            }
        }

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

    private class FakeAuthRepo(override val currentUid: Flow<String?>) : AuthRepository {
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

        override suspend fun deleteRemoteUserData(uid: String): AppResult<Unit> = AppResult.Success(Unit)
        override suspend fun clearLocalUserData(uid: String): AppResult<Unit> = AppResult.Success(Unit)
        override suspend fun deleteAccount(): AppResult<Unit> = AppResult.Success(Unit)
        override suspend fun getSignInProviders(): Set<String> = emptySet()
    }
}
