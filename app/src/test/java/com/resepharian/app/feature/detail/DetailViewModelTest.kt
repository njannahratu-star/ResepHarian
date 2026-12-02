package com.resepharian.app.feature.detail

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.resepharian.app.R
import com.resepharian.app.core.common.AppError
import com.resepharian.app.core.common.AppResult
import com.resepharian.app.core.common.DispatcherProvider
import com.resepharian.app.core.util.ConnectivityObserver
import com.resepharian.app.domain.model.Ingredient
import com.resepharian.app.domain.model.Recipe
import com.resepharian.app.domain.model.RecipeSource
import com.resepharian.app.domain.model.RecipeSummary
import com.resepharian.app.domain.model.ShoppingItem
import com.resepharian.app.domain.model.ShoppingRecipe
import com.resepharian.app.domain.model.UserProfile
import com.resepharian.app.domain.repository.AuthRepository
import com.resepharian.app.domain.repository.FavoriteRepository
import com.resepharian.app.domain.repository.RecipeRepository
import com.resepharian.app.domain.repository.ShoppingRepository
import com.resepharian.app.domain.usecase.AddRecipeToShopping
import com.resepharian.app.domain.usecase.ToggleFavorite
import com.resepharian.app.navigation.Routes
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DetailViewModelTest {

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `resep yang sudah ada di repository langsung tampil tanpa memanggil refreshRecipe`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val cachedRecipe = sampleRecipe(recipeKey = "api:52772")
            val fakeRepo = FakeDetailRepository(
                initialObserved = cachedRecipe
            )
            val viewModel = createViewModel("api:52772", fakeRepo, dispatcher = dispatcher)

            viewModel.uiState.test {
                assertEquals(DetailContentState.Loading, awaitItem().contentState)
                advanceUntilIdle()
                val next = expectMostRecentItem()
                assertTrue(next.contentState is DetailContentState.Success)
                assertEquals(0, fakeRepo.refreshCalls.size)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `resep yang belum ada memanggil refreshRecipe lalu state berubah menjadi Success`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val fetchedRecipe = sampleRecipe(recipeKey = "api:52800")
            val fakeRepo = FakeDetailRepository(
                initialObserved = null,
                refreshResults = ArrayDeque(listOf(AppResult.Success(fetchedRecipe)))
            )
            val viewModel = createViewModel("api:52800", fakeRepo, dispatcher = dispatcher)

            advanceUntilIdle()

            assertEquals(listOf("api:52800"), fakeRepo.refreshCalls)
            val content = viewModel.uiState.value.contentState
            assertTrue(content is DetailContentState.Success)
            assertEquals("api:52800", (content as DetailContentState.Success).recipe.recipeKey)
        }

    @Test
    fun `langkah dipisah per baris dan baris kosong dibuang`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val recipe = sampleRecipe(
            recipeKey = "api:1",
            instructions = listOf("Panaskan minyak.\r\n\r\n   \nTumis bawang.\n\nSajikan.")
        )
        val fakeRepo = FakeDetailRepository(initialObserved = recipe)
        val viewModel = createViewModel("api:1", fakeRepo, dispatcher = dispatcher)

        advanceUntilIdle()

        val ui = (viewModel.uiState.value.contentState as DetailContentState.Success).recipe
        assertEquals(
            listOf("Panaskan minyak.", "Tumis bawang.", "Sajikan."),
            ui.steps
        )
    }

    @Test
    fun `tautan video null tidak menghasilkan aksi video dan resep API menyertakan kredit TheMealDB`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val apiRecipe = sampleRecipe(
                recipeKey = "api:2",
                source = RecipeSource.API,
                youtubeUrl = "   ",
                ingredients = listOf(
                    Ingredient(
                        recipeKey = "api:2",
                        position = 1,
                        name = "Salt",
                        nameKey = "salt",
                        measure = ""
                    )
                )
            )
            val apiRepo = FakeDetailRepository(initialObserved = apiRecipe)
            val apiViewModel = createViewModel("api:2", apiRepo, dispatcher = dispatcher)
            advanceUntilIdle()

            val apiUi = (apiViewModel.uiState.value.contentState as DetailContentState.Success).recipe
            assertNull(apiUi.youtubeUrl)
            assertTrue(apiUi.showTheMealDbCredit)
            assertEquals("", apiUi.ingredients.first().measure)

            val userRecipe = sampleRecipe(
                recipeKey = "user:abc",
                source = RecipeSource.USER,
                ownerUid = "uid-default",
                youtubeUrl = "https://youtube.com/watch?v=123"
            )
            val userRepo = FakeDetailRepository(initialObserved = userRecipe)
            val userViewModel = createViewModel("user:abc", userRepo, dispatcher = dispatcher)
            advanceUntilIdle()

            val userUi = (userViewModel.uiState.value.contentState as DetailContentState.Success).recipe
            assertEquals("https://youtube.com/watch?v=123", userUi.youtubeUrl)
            assertFalse(userUi.showTheMealDbCredit)
        }

    @Test
    fun `kegagalan refresh menghasilkan Error dan retry berhasil memuat serta status offline tercatat`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val onlineFlow = MutableStateFlow(false)
            val recipe = sampleRecipe(recipeKey = "api:77")
            val fakeRepo = FakeDetailRepository(
                initialObserved = null,
                refreshResults = ArrayDeque(
                    listOf(
                        AppResult.Error(AppError.Network),
                        AppResult.Success(recipe)
                    )
                )
            )
            val viewModel = createViewModel(
                recipeKey = "api:77",
                fakeRepo = fakeRepo,
                onlineFlow = onlineFlow,
                dispatcher = dispatcher
            )

            advanceUntilIdle()
            assertFalse(viewModel.uiState.value.isOnline)
            assertEquals(
                DetailContentState.Error(AppError.Network),
                viewModel.uiState.value.contentState
            )

            onlineFlow.value = true
            viewModel.retry()
            advanceUntilIdle()

            assertTrue(viewModel.uiState.value.isOnline)
            assertTrue(viewModel.uiState.value.contentState is DetailContentState.Success)
            assertEquals(listOf("api:77", "api:77"), fakeRepo.refreshCalls)
        }

    @Test
    fun `resep USER milik uid lain tidak terbaca dan resep USER milik uid sendiri terbaca`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val userRecipe = sampleRecipe(
                recipeKey = "user:resep-1",
                source = RecipeSource.USER,
                ownerUid = "uid-pemilik"
            )
            val fakeRepo = FakeDetailRepository(initialObserved = userRecipe)

            val otherUserViewModel = createViewModel(
                recipeKey = "user:resep-1",
                fakeRepo = fakeRepo,
                currentUid = "uid-lain",
                dispatcher = dispatcher
            )
            advanceUntilIdle()

            assertEquals(
                DetailContentState.Error(AppError.NotFound),
                otherUserViewModel.uiState.value.contentState
            )

            val ownerViewModel = createViewModel(
                recipeKey = "user:resep-1",
                fakeRepo = fakeRepo,
                currentUid = "uid-pemilik",
                dispatcher = dispatcher
            )
            advanceUntilIdle()

            val ownerContent = ownerViewModel.uiState.value.contentState
            assertTrue(ownerContent is DetailContentState.Success)
            assertEquals("user:resep-1", (ownerContent as DetailContentState.Success).recipe.recipeKey)
        }

    @Test
    fun `jika uid null tetap bisa membaca resep API namun tidak membaca resep USER`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val apiRecipe = sampleRecipe(recipeKey = "api:101", source = RecipeSource.API)
        val apiRepo = FakeDetailRepository(initialObserved = apiRecipe)
        val apiViewModel = createViewModel(
            recipeKey = "api:101",
            fakeRepo = apiRepo,
            currentUid = null,
            dispatcher = dispatcher
        )
        advanceUntilIdle()
        assertTrue(apiViewModel.uiState.value.contentState is DetailContentState.Success)
        assertEquals(0, apiRepo.refreshCalls.size)

        val emptyUidUserRecipe = sampleRecipe(
            recipeKey = "user:anon",
            source = RecipeSource.USER,
            ownerUid = ""
        )
        val userRepo = FakeDetailRepository(initialObserved = emptyUidUserRecipe)
        val userViewModel = createViewModel(
            recipeKey = "user:anon",
            fakeRepo = userRepo,
            currentUid = null,
            dispatcher = dispatcher
        )
        advanceUntilIdle()
        assertEquals(
            DetailContentState.Error(AppError.NotFound),
            userViewModel.uiState.value.contentState
        )
    }

    @Test
    fun `saat uid null toggle favorit tidak mengubah data dan menghasilkan pesan`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val apiRecipe = sampleRecipe(recipeKey = "api:101", source = RecipeSource.API)
        val fakeRepo = FakeDetailRepository(initialObserved = apiRecipe)
        val fakeFavRepo = FakeDetailFavoriteRepository()
        val viewModel = createViewModel(
            recipeKey = "api:101",
            fakeRepo = fakeRepo,
            fakeFavoriteRepo = fakeFavRepo,
            currentUid = null,
            dispatcher = dispatcher
        )

        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isFavoriteEnabled)

        viewModel.onToggleFavoriteClick()
        advanceUntilIdle()

        assertTrue(fakeFavRepo.toggleCalls.isEmpty())
        assertFalse(viewModel.uiState.value.isFavorite)
        assertEquals(
            DetailUiMessage.Resource(R.string.favorite_login_required),
            viewModel.uiState.value.message
        )

        viewModel.onMessageShown()
        assertNull(viewModel.uiState.value.message)
    }

    @Test
    fun `tambah ke belanja memanggil AddRecipeToShopping dan resep kedua menampilkan info sudah ada`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val apiRecipe = sampleRecipe(recipeKey = "api:52772", source = RecipeSource.API)
            val fakeRepo = FakeDetailRepository(initialObserved = apiRecipe)
            val fakeShoppingRepo = FakeDetailShoppingRepository()
            val viewModel = createViewModel(
                recipeKey = "api:52772",
                fakeRepo = fakeRepo,
                fakeShoppingRepo = fakeShoppingRepo,
                dispatcher = dispatcher
            )

            advanceUntilIdle()
            viewModel.onAddToShoppingClick()
            advanceUntilIdle()

            assertEquals(listOf(Triple("uid-default", "api:52772", 1.0)), fakeShoppingRepo.addCalls)
            assertEquals(
                DetailUiMessage.Resource(
                    resId = R.string.detail_add_shopping_success,
                    showGoToShoppingAction = true
                ),
                viewModel.uiState.value.message
            )

            viewModel.onMessageShown()
            viewModel.onAddToShoppingClick()
            advanceUntilIdle()

            assertEquals(2, fakeShoppingRepo.addCalls.size)
            assertEquals(
                DetailUiMessage.Resource(
                    resId = R.string.detail_add_shopping_already_added,
                    showGoToShoppingAction = true
                ),
                viewModel.uiState.value.message
            )
        }

    @Test
    fun `tambah ke belanja saat uid null tidak crash dan menampilkan pesan login`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val apiRecipe = sampleRecipe(recipeKey = "api:52772", source = RecipeSource.API)
        val fakeRepo = FakeDetailRepository(initialObserved = apiRecipe)
        val fakeShoppingRepo = FakeDetailShoppingRepository()
        val viewModel = createViewModel(
            recipeKey = "api:52772",
            fakeRepo = fakeRepo,
            fakeShoppingRepo = fakeShoppingRepo,
            currentUid = null,
            dispatcher = dispatcher
        )

        advanceUntilIdle()
        viewModel.onAddToShoppingClick()
        advanceUntilIdle()

        assertTrue(fakeShoppingRepo.addCalls.isEmpty())
        assertEquals(
            DetailUiMessage.Resource(R.string.detail_add_shopping_login_required),
            viewModel.uiState.value.message
        )
    }

    private fun createViewModel(
        recipeKey: String,
        fakeRepo: FakeDetailRepository,
        fakeFavoriteRepo: FakeDetailFavoriteRepository = FakeDetailFavoriteRepository(),
        fakeShoppingRepo: FakeDetailShoppingRepository = FakeDetailShoppingRepository(),
        currentUid: String? = "uid-default",
        onlineFlow: MutableStateFlow<Boolean> = MutableStateFlow(true),
        dispatcher: CoroutineDispatcher
    ): DetailViewModel {
        val dispatcherProvider = object : DispatcherProvider {
            override val io: CoroutineDispatcher = dispatcher
            override val default: CoroutineDispatcher = dispatcher
            override val main: CoroutineDispatcher = dispatcher
        }
        val connectivity = object : ConnectivityObserver {
            override val isOnline: Flow<Boolean> = onlineFlow
        }
        val authRepository = FakeDetailAuthRepository(currentUid)
        return DetailViewModel(
            savedStateHandle = SavedStateHandle(mapOf(Routes.ARG_RECIPE_KEY to recipeKey)),
            recipeRepository = fakeRepo,
            authRepository = authRepository,
            toggleFavorite = ToggleFavorite(fakeFavoriteRepo, authRepository),
            addRecipeToShopping = AddRecipeToShopping(fakeShoppingRepo, authRepository),
            connectivityObserver = connectivity,
            dispatcherProvider = dispatcherProvider
        )
    }

    private fun sampleRecipe(
        recipeKey: String,
        source: RecipeSource = RecipeSource.API,
        ownerUid: String? = null,
        instructions: List<String> = listOf("Step 1", "Step 2"),
        youtubeUrl: String? = "https://www.youtube.com/watch?v=demo",
        ingredients: List<Ingredient> = listOf(
            Ingredient(
                recipeKey = recipeKey,
                position = 1,
                name = "Chicken",
                nameKey = "chicken",
                measure = "500 g"
            )
        )
    ): Recipe = Recipe(
        recipeKey = recipeKey,
        source = source,
        externalId = recipeKey.removePrefix("api:"),
        ownerUid = ownerUid,
        title = "Soto Ayam",
        originalLang = "en",
        category = "Chicken",
        area = "Indonesian",
        instructions = instructions,
        youtubeUrl = youtubeUrl,
        ingredients = ingredients
    )

    private class FakeDetailRepository(
        initialObserved: Recipe?,
        private val refreshResults: ArrayDeque<AppResult<Recipe>> =
            ArrayDeque(listOf(AppResult.Error(AppError.NotFound)))
    ) : RecipeRepository {
        private val observedFlow = MutableStateFlow(initialObserved)
        val refreshCalls = mutableListOf<String>()

        override fun observeRecipeDetail(recipeKey: String, uid: String): Flow<Recipe?> =
            observedFlow.map { recipe ->
                recipe?.takeIf {
                    it.recipeKey == recipeKey &&
                        (it.source == RecipeSource.API ||
                            (it.source == RecipeSource.USER && uid.isNotEmpty() && it.ownerUid == uid))
                }
            }

        override suspend fun refreshRecipeDetail(recipeKey: String): AppResult<Recipe> {
            refreshCalls.add(recipeKey)
            val result = if (refreshResults.size > 1) {
                refreshResults.removeFirst()
            } else {
                refreshResults.first()
            }
            if (result is AppResult.Success) {
                observedFlow.value = result.data
            }
            return result
        }

        override suspend fun searchMeals(query: String): AppResult<List<RecipeSummary>> =
            AppResult.Success(emptyList())

        override fun observeLocalSearch(query: String, uid: String): Flow<List<RecipeSummary>> =
            flowOf(emptyList())

        override suspend fun getRandomMeal(): AppResult<Recipe> = AppResult.Error(AppError.NotFound)

        override suspend fun getCategories(): AppResult<List<String>> = AppResult.Success(emptyList())

        override suspend fun getAreas(): AppResult<List<String>> = AppResult.Success(emptyList())

        override suspend fun filterByCategory(category: String): AppResult<List<RecipeSummary>> =
            AppResult.Success(emptyList())

        override suspend fun filterByArea(area: String): AppResult<List<RecipeSummary>> =
            AppResult.Success(emptyList())

        override suspend fun clearExpiredCache(nowMillis: Long): AppResult<Int> = AppResult.Success(0)
    }

    private class FakeDetailAuthRepository(initialUid: String?) : AuthRepository {
        override val currentUid: Flow<String?> = MutableStateFlow(initialUid)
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

    private class FakeDetailFavoriteRepository : FavoriteRepository {
        val toggleCalls = mutableListOf<Pair<String, String>>()
        private val favoriteState = MutableStateFlow(false)

        override fun observeFavoriteRecipes(uid: String): Flow<List<Recipe>> = flowOf(emptyList())

        override fun observeIsFavorite(uid: String, recipeKey: String): Flow<Boolean> = favoriteState

        override suspend fun toggleFavorite(uid: String, recipeKey: String): AppResult<Boolean> {
            toggleCalls.add(uid to recipeKey)
            val next = !favoriteState.value
            favoriteState.value = next
            return AppResult.Success(next)
        }

        override suspend fun addFavorite(uid: String, recipeKey: String): AppResult<Unit> =
            AppResult.Success(Unit)

        override suspend fun removeFavorite(uid: String, recipeKey: String): AppResult<Unit> =
            AppResult.Success(Unit)
    }

    private class FakeDetailShoppingRepository : ShoppingRepository {
        val addCalls = mutableListOf<Triple<String, String, Double>>()
        private val addedKeys = mutableSetOf<Pair<String, String>>()

        override fun observeShoppingItems(uid: String): Flow<List<ShoppingItem>> = flowOf(emptyList())
        override fun observeShoppingRecipes(uid: String): Flow<List<ShoppingRecipe>> =
            flowOf(emptyList())

        override suspend fun addRecipeToShopping(
            uid: String,
            recipeKey: String,
            multiplier: Double
        ): AppResult<Unit> {
            addCalls.add(Triple(uid, recipeKey, multiplier))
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
}
