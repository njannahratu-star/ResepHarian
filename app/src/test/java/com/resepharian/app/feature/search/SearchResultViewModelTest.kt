package com.resepharian.app.feature.search

import androidx.lifecycle.SavedStateHandle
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
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SearchResultViewModelTest {

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `mode kata kunci memanggil SearchRecipes dan mode kategori memanggil FilterByCategory`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val chickenRecipe = RecipeSummary(
                recipeKey = "api:1",
                externalId = "1",
                title = "Ayam Bakar"
            )
            val queryRepo = FakeSearchResultRepository(
                searchResults = ArrayDeque(listOf(AppResult.Success(listOf(chickenRecipe))))
            )
            val queryViewModel = createViewModel(
                savedStateHandle = SavedStateHandle(mapOf(Routes.ARG_QUERY to "ayam")),
                fakeRepo = queryRepo,
                dispatcher = dispatcher
            )

            advanceUntilIdle()

            assertEquals(listOf("ayam"), queryRepo.searchQueries)
            assertTrue(queryRepo.categoryQueries.isEmpty())
            val queryState = queryViewModel.uiState.value
            assertEquals(SearchResultMode.QUERY, queryState.mode)
            assertEquals(
                SearchResultContentState.Success(listOf(chickenRecipe)),
                queryState.contentState
            )

            val seafoodRecipe = RecipeSummary(
                recipeKey = "api:2",
                externalId = "2",
                title = "Salmon Grill"
            )
            val categoryRepo = FakeSearchResultRepository(
                categoryResults = ArrayDeque(listOf(AppResult.Success(listOf(seafoodRecipe))))
            )
            val categoryViewModel = createViewModel(
                savedStateHandle = SavedStateHandle(mapOf(Routes.ARG_CATEGORY to "Seafood")),
                fakeRepo = categoryRepo,
                dispatcher = dispatcher
            )

            advanceUntilIdle()

            assertEquals(listOf("Seafood"), categoryRepo.categoryQueries)
            assertTrue(categoryRepo.searchQueries.isEmpty())
            val categoryState = categoryViewModel.uiState.value
            assertEquals(SearchResultMode.CATEGORY, categoryState.mode)
            assertEquals(
                SearchResultContentState.Success(listOf(seafoodRecipe)),
                categoryState.contentState
            )
        }

    @Test
    fun `mode area memanggil FilterByArea dan status offline memperbarui isOnline`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val onlineFlow = MutableStateFlow(true)
        val areaRecipe = RecipeSummary(
            recipeKey = "api:3",
            externalId = "3",
            title = "Rendang"
        )
        val fakeRepo = FakeSearchResultRepository(
            areaResults = ArrayDeque(listOf(AppResult.Success(listOf(areaRecipe))))
        )
        val viewModel = createViewModel(
            savedStateHandle = SavedStateHandle(mapOf(Routes.ARG_AREA to "Indonesian")),
            fakeRepo = fakeRepo,
            onlineFlow = onlineFlow,
            dispatcher = dispatcher
        )

        advanceUntilIdle()

        assertEquals(listOf("Indonesian"), fakeRepo.areaQueries)
        assertEquals(SearchResultMode.AREA, viewModel.uiState.value.mode)
        assertEquals(
            SearchResultContentState.Success(listOf(areaRecipe)),
            viewModel.uiState.value.contentState
        )
        assertTrue(viewModel.uiState.value.isOnline)

        onlineFlow.value = false
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isOnline)
    }

    @Test
    fun `hasil pencarian kosong menghasilkan state Empty bukan Error`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val fakeRepo = FakeSearchResultRepository(
            searchResults = ArrayDeque(listOf(AppResult.Success(emptyList())))
        )
        val viewModel = createViewModel(
            savedStateHandle = SavedStateHandle(mapOf(Routes.ARG_QUERY to "kosong")),
            fakeRepo = fakeRepo,
            dispatcher = dispatcher
        )

        viewModel.uiState.test {
            assertEquals(SearchResultContentState.Loading, awaitItem().contentState)
            advanceUntilIdle()
            assertEquals(SearchResultContentState.Empty, awaitItem().contentState)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `kegagalan jaringan menghasilkan state Error dan retry memuat ulang`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val recovered = listOf(
            RecipeSummary(
                recipeKey = "api:10",
                externalId = "10",
                title = "Soto Ayam"
            )
        )
        val fakeRepo = FakeSearchResultRepository(
            searchResults = ArrayDeque(
                listOf(
                    AppResult.Error(AppError.Network),
                    AppResult.Success(recovered)
                )
            )
        )
        val viewModel = createViewModel(
            savedStateHandle = SavedStateHandle(mapOf(Routes.ARG_QUERY to "Soto")),
            fakeRepo = fakeRepo,
            dispatcher = dispatcher
        )

        advanceUntilIdle()
        assertEquals(
            SearchResultContentState.Error(AppError.Network),
            viewModel.uiState.value.contentState
        )

        viewModel.retry()
        advanceUntilIdle()
        assertEquals(
            SearchResultContentState.Success(recovered),
            viewModel.uiState.value.contentState
        )
        assertEquals(listOf("Soto", "Soto"), fakeRepo.searchQueries)
    }

    private fun createViewModel(
        savedStateHandle: SavedStateHandle,
        fakeRepo: FakeSearchResultRepository,
        onlineFlow: MutableStateFlow<Boolean> = MutableStateFlow(true),
        dispatcher: CoroutineDispatcher
    ): SearchResultViewModel {
        val dispatcherProvider = object : DispatcherProvider {
            override val io: CoroutineDispatcher = dispatcher
            override val default: CoroutineDispatcher = dispatcher
            override val main: CoroutineDispatcher = dispatcher
        }
        val connectivity = object : ConnectivityObserver {
            override val isOnline: Flow<Boolean> = onlineFlow
        }
        val translator = object : QueryTranslator {
            override suspend fun translateToEnglish(query: String): String = query
        }
        return SearchResultViewModel(
            savedStateHandle = savedStateHandle,
            searchRecipes = SearchRecipes(fakeRepo, translator),
            filterByCategory = FilterByCategory(fakeRepo),
            filterByArea = FilterByArea(fakeRepo),
            connectivityObserver = connectivity,
            dispatcherProvider = dispatcherProvider
        )
    }

    private class FakeSearchResultRepository(
        private val searchResults: ArrayDeque<AppResult<List<RecipeSummary>>> =
            ArrayDeque(listOf(AppResult.Success(emptyList()))),
        private val categoryResults: ArrayDeque<AppResult<List<RecipeSummary>>> =
            ArrayDeque(listOf(AppResult.Success(emptyList()))),
        private val areaResults: ArrayDeque<AppResult<List<RecipeSummary>>> =
            ArrayDeque(listOf(AppResult.Success(emptyList())))
    ) : RecipeRepository {
        val searchQueries = mutableListOf<String>()
        val categoryQueries = mutableListOf<String>()
        val areaQueries = mutableListOf<String>()

        override suspend fun searchMeals(query: String): AppResult<List<RecipeSummary>> {
            searchQueries.add(query)
            return if (searchResults.size > 1) searchResults.removeFirst() else searchResults.first()
        }

        override suspend fun filterByCategory(category: String): AppResult<List<RecipeSummary>> {
            categoryQueries.add(category)
            return if (categoryResults.size > 1) categoryResults.removeFirst() else categoryResults.first()
        }

        override suspend fun filterByArea(area: String): AppResult<List<RecipeSummary>> {
            areaQueries.add(area)
            return if (areaResults.size > 1) areaResults.removeFirst() else areaResults.first()
        }

        override fun observeLocalSearch(query: String, uid: String): Flow<List<RecipeSummary>> =
            flowOf(emptyList())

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

        override suspend fun getCategories(): AppResult<List<String>> = AppResult.Success(emptyList())

        override suspend fun getAreas(): AppResult<List<String>> = AppResult.Success(emptyList())

        override suspend fun clearExpiredCache(nowMillis: Long): AppResult<Int> = AppResult.Success(0)
    }
}
