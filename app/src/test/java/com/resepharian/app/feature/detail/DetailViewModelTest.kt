package com.resepharian.app.feature.detail

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.resepharian.app.core.common.AppError
import com.resepharian.app.core.common.AppResult
import com.resepharian.app.core.common.DispatcherProvider
import com.resepharian.app.core.util.ConnectivityObserver
import com.resepharian.app.domain.model.Ingredient
import com.resepharian.app.domain.model.Recipe
import com.resepharian.app.domain.model.RecipeSource
import com.resepharian.app.domain.model.RecipeSummary
import com.resepharian.app.domain.repository.RecipeRepository
import com.resepharian.app.navigation.Routes
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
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
                val next = awaitItem()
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

    private fun createViewModel(
        recipeKey: String,
        fakeRepo: FakeDetailRepository,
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
        return DetailViewModel(
            savedStateHandle = SavedStateHandle(mapOf(Routes.ARG_RECIPE_KEY to recipeKey)),
            recipeRepository = fakeRepo,
            connectivityObserver = connectivity,
            dispatcherProvider = dispatcherProvider
        )
    }

    private fun sampleRecipe(
        recipeKey: String,
        source: RecipeSource = RecipeSource.API,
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
            observedFlow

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
}
