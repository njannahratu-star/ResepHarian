package com.resepharian.app.feature.search

import app.cash.turbine.test
import com.resepharian.app.core.common.AppError
import com.resepharian.app.core.common.AppResult
import com.resepharian.app.core.common.DispatcherProvider
import com.resepharian.app.core.util.ConnectivityObserver
import com.resepharian.app.domain.QueryTranslator
import com.resepharian.app.domain.model.Recipe
import com.resepharian.app.domain.model.RecipeSource
import com.resepharian.app.domain.model.RecipeSummary
import com.resepharian.app.domain.repository.RecipeRepository
import com.resepharian.app.domain.usecase.FilterByArea
import com.resepharian.app.domain.usecase.FilterByCategory
import com.resepharian.app.domain.usecase.SearchRecipes
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `input satu karakter tidak memanggil API pencarian`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        val fakeRepo = FakeRecipeRepository()
        val viewModel = createViewModel(fakeRepo, dispatcher = dispatcher)

        viewModel.uiState.test {
            val initial = awaitItem()
            assertEquals(SearchResultState.Idle, initial.resultState)

            viewModel.onQueryChange("a")
            val updated = awaitItem()
            assertEquals("a", updated.query)
            assertEquals(SearchResultState.Idle, updated.resultState)

            advanceTimeBy(600L)
            advanceUntilIdle()
            expectNoEvents()
            assertTrue(fakeRepo.searchQueries.isEmpty())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `ketikan cepat hanya memicu satu panggilan API setelah debounce 400 ms`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        val fakeRepo = FakeRecipeRepository(
            searchResult = AppResult.Success(
                listOf(
                    RecipeSummary(
                        recipeKey = "api:1",
                        externalId = "1",
                        title = "Chicken Curry"
                    )
                )
            )
        )
        val viewModel = createViewModel(fakeRepo, dispatcher = dispatcher)

        viewModel.onQueryChange("c")
        advanceTimeBy(100L)
        viewModel.onQueryChange("ch")
        advanceTimeBy(100L)
        viewModel.onQueryChange("chi")
        advanceTimeBy(100L)
        viewModel.onQueryChange("chicken")

        assertTrue(fakeRepo.searchQueries.isEmpty())

        advanceTimeBy(450L)
        advanceUntilIdle()

        assertEquals(listOf("chicken"), fakeRepo.searchQueries)
        val state = viewModel.uiState.value.resultState
        assertTrue(state is SearchResultState.Success)
        assertEquals(1, (state as SearchResultState.Success).recipes.size)
    }

    @Test
    fun `hasil pencarian kosong menghasilkan state Empty bukan Error`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        val fakeRepo = FakeRecipeRepository(
            searchResult = AppResult.Success(emptyList())
        )
        val viewModel = createViewModel(fakeRepo, dispatcher = dispatcher)

        viewModel.uiState.test {
            assertEquals(SearchResultState.Idle, awaitItem().resultState)

            viewModel.onQueryChange("kosong")
            assertEquals("kosong", awaitItem().query)

            advanceTimeBy(450L)
            advanceUntilIdle()

            assertEquals(SearchResultState.Loading, awaitItem().resultState)
            assertEquals(SearchResultState.Empty, awaitItem().resultState)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `kata kunci melewati QueryTranslator sebelum memanggil repository`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        val fakeRepo = FakeRecipeRepository(searchResult = AppResult.Success(emptyList()))
        val translator = object : QueryTranslator {
            override suspend fun translateToEnglish(query: String): String =
                if (query == "ayam") "chicken" else query
        }
        val viewModel = createViewModel(
            fakeRepo = fakeRepo,
            queryTranslator = translator,
            dispatcher = dispatcher
        )

        viewModel.onQueryChange("  ayam  ")
        advanceTimeBy(450L)
        advanceUntilIdle()

        assertEquals(listOf("chicken"), fakeRepo.searchQueries)
    }

    @Test
    fun `kegagalan jaringan menghasilkan state Error beserta hasil lokal dan onMessageShown mengosongkan pesan`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            Dispatchers.setMain(dispatcher)
            val cached = listOf(
                RecipeSummary(
                    recipeKey = "api:99",
                    externalId = "99",
                    title = "Soto Ayam"
                )
            )
            val fakeRepo = FakeRecipeRepository(
                searchResult = AppResult.Error(AppError.Network),
                localSearchResults = cached
            )
            val viewModel = createViewModel(fakeRepo, dispatcher = dispatcher)

            viewModel.onQueryChange("Soto")
            advanceTimeBy(450L)
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertTrue(state.resultState is SearchResultState.Error)
            val errorState = state.resultState as SearchResultState.Error
            assertEquals(AppError.Network, errorState.error)
            assertEquals(cached, errorState.localRecipes)
            assertEquals(UiMessage.Error(AppError.Network), state.message)

            viewModel.onMessageShown()
            assertNull(viewModel.uiState.value.message)
        }

    private fun createViewModel(
        fakeRepo: FakeRecipeRepository,
        queryTranslator: QueryTranslator = object : QueryTranslator {
            override suspend fun translateToEnglish(query: String): String = query
        },
        dispatcher: CoroutineDispatcher
    ): SearchViewModel {
        val dispatcherProvider = object : DispatcherProvider {
            override val io: CoroutineDispatcher = dispatcher
            override val default: CoroutineDispatcher = dispatcher
            override val main: CoroutineDispatcher = dispatcher
        }
        val connectivity = object : ConnectivityObserver {
            override val isOnline: Flow<Boolean> = MutableStateFlow(true)
        }
        return SearchViewModel(
            searchRecipes = SearchRecipes(fakeRepo, queryTranslator),
            filterByCategory = FilterByCategory(fakeRepo),
            filterByArea = FilterByArea(fakeRepo),
            connectivityObserver = connectivity,
            dispatcherProvider = dispatcherProvider
        )
    }

    private class FakeRecipeRepository(
        private val searchResult: AppResult<List<RecipeSummary>> = AppResult.Success(emptyList()),
        private val localSearchResults: List<RecipeSummary> = emptyList()
    ) : RecipeRepository {
        val searchQueries = mutableListOf<String>()

        override suspend fun searchMeals(query: String): AppResult<List<RecipeSummary>> {
            searchQueries.add(query)
            return searchResult
        }

        override fun observeLocalSearch(query: String, uid: String): Flow<List<RecipeSummary>> =
            flowOf(localSearchResults)

        override fun observeRecipeDetail(recipeKey: String, uid: String): Flow<Recipe?> =
            flowOf(null)

        override suspend fun refreshRecipeDetail(recipeKey: String): AppResult<Recipe> =
            AppResult.Error(AppError.NotFound)

        override suspend fun getRandomMeal(): AppResult<Recipe> =
            AppResult.Success(
                Recipe(
                    recipeKey = "api:1",
                    source = RecipeSource.API,
                    title = "Sample",
                    originalLang = "en"
                )
            )

        override suspend fun getCategories(): AppResult<List<String>> =
            AppResult.Success(emptyList())

        override suspend fun getAreas(): AppResult<List<String>> =
            AppResult.Success(emptyList())

        override suspend fun filterByCategory(category: String): AppResult<List<RecipeSummary>> =
            AppResult.Success(emptyList())

        override suspend fun filterByArea(area: String): AppResult<List<RecipeSummary>> =
            AppResult.Success(emptyList())

        override suspend fun clearExpiredCache(nowMillis: Long): AppResult<Int> =
            AppResult.Success(0)
    }
}
