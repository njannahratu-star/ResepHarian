package com.resepharian.app.feature.home

import com.resepharian.app.core.common.AppError
import com.resepharian.app.core.common.AppResult
import com.resepharian.app.core.common.DispatcherProvider
import com.resepharian.app.core.util.ConnectivityObserver
import com.resepharian.app.domain.model.Recipe
import com.resepharian.app.domain.model.RecipeSource
import com.resepharian.app.domain.model.RecipeSummary
import com.resepharian.app.domain.repository.RecipeRepository
import com.resepharian.app.domain.usecase.GetAreas
import com.resepharian.app.domain.usecase.GetCategories
import com.resepharian.app.domain.usecase.GetRandomRecipe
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
class HomeViewModelTest {

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `kategori dan area termuat saat inisialisasi`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val fakeRepo = FakeHomeRecipeRepository(
            categoriesResults = ArrayDeque(listOf(AppResult.Success(listOf("Beef", "Chicken")))),
            areasResults = ArrayDeque(listOf(AppResult.Success(listOf("Indonesian", "Japanese")))),
            randomResults = ArrayDeque(listOf(AppResult.Success(sampleRecipe("api:1", "Rendang"))))
        )

        val viewModel = createViewModel(fakeRepo, dispatcher = dispatcher)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(HomeSectionState.Success(listOf("Beef", "Chicken")), state.categoriesState)
        assertEquals(HomeSectionState.Success(listOf("Indonesian", "Japanese")), state.areasState)
        assertTrue(state.randomRecipeState is HomeSectionState.Success)
    }

    @Test
    fun `daftar kategori atau area kosong menghasilkan state Empty`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val fakeRepo = FakeHomeRecipeRepository(
            categoriesResults = ArrayDeque(listOf(AppResult.Success(emptyList()))),
            areasResults = ArrayDeque(listOf(AppResult.Success(emptyList()))),
            randomResults = ArrayDeque(listOf(AppResult.Error(AppError.NotFound)))
        )

        val viewModel = createViewModel(fakeRepo, dispatcher = dispatcher)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(HomeSectionState.Empty, state.categoriesState)
        assertEquals(HomeSectionState.Empty, state.areasState)
        assertEquals(HomeSectionState.Empty, state.randomRecipeState)
    }

    @Test
    fun `tombol resep acak memicu navigasi ke detail dan dibersihkan setelah navigasi`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val initialRecipe = sampleRecipe("api:10", "Soto Ayam")
        val pickedRecipe = sampleRecipe("api:99", "Nasi Goreng")
        val fakeRepo = FakeHomeRecipeRepository(
            categoriesResults = ArrayDeque(listOf(AppResult.Success(listOf("Chicken")))),
            areasResults = ArrayDeque(listOf(AppResult.Success(listOf("Indonesian")))),
            randomResults = ArrayDeque(
                listOf(
                    AppResult.Success(initialRecipe),
                    AppResult.Success(pickedRecipe)
                )
            )
        )

        val viewModel = createViewModel(fakeRepo, dispatcher = dispatcher)
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.randomRecipeNavigationKey)

        viewModel.pickRandomRecipe()
        advanceUntilIdle()

        assertEquals("api:99", viewModel.uiState.value.randomRecipeNavigationKey)
        assertEquals(
            HomeSectionState.Success(pickedRecipe),
            viewModel.uiState.value.randomRecipeState
        )

        viewModel.onRandomRecipeNavigated()
        assertNull(viewModel.uiState.value.randomRecipeNavigationKey)
    }

    @Test
    fun `error jaringan tiap bagian bisa dimuat ulang dengan coba lagi`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val recoveredRecipe = sampleRecipe("api:55", "Bakso")
        val fakeRepo = FakeHomeRecipeRepository(
            categoriesResults = ArrayDeque(
                listOf(
                    AppResult.Error(AppError.Network),
                    AppResult.Success(listOf("Beef"))
                )
            ),
            areasResults = ArrayDeque(
                listOf(
                    AppResult.Error(AppError.Timeout),
                    AppResult.Success(listOf("Indonesian"))
                )
            ),
            randomResults = ArrayDeque(
                listOf(
                    AppResult.Error(AppError.Network),
                    AppResult.Success(recoveredRecipe)
                )
            )
        )

        val viewModel = createViewModel(fakeRepo, dispatcher = dispatcher)
        advanceUntilIdle()

        assertEquals(HomeSectionState.Error(AppError.Network), viewModel.uiState.value.categoriesState)
        assertEquals(HomeSectionState.Error(AppError.Timeout), viewModel.uiState.value.areasState)
        assertEquals(HomeSectionState.Error(AppError.Network), viewModel.uiState.value.randomRecipeState)

        viewModel.retryCategories()
        viewModel.retryAreas()
        viewModel.retryRandomRecipe()
        advanceUntilIdle()

        assertEquals(HomeSectionState.Success(listOf("Beef")), viewModel.uiState.value.categoriesState)
        assertEquals(HomeSectionState.Success(listOf("Indonesian")), viewModel.uiState.value.areasState)
        assertEquals(HomeSectionState.Success(recoveredRecipe), viewModel.uiState.value.randomRecipeState)
    }

    @Test
    fun `status offline dari ConnectivityObserver memperbarui isOnline`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val onlineFlow = MutableStateFlow(true)
        val fakeRepo = FakeHomeRecipeRepository()
        val viewModel = createViewModel(fakeRepo, onlineFlow = onlineFlow, dispatcher = dispatcher)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isOnline)

        onlineFlow.value = false
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isOnline)
    }

    private fun createViewModel(
        fakeRepo: FakeHomeRecipeRepository,
        onlineFlow: MutableStateFlow<Boolean> = MutableStateFlow(true),
        dispatcher: CoroutineDispatcher
    ): HomeViewModel {
        val dispatcherProvider = object : DispatcherProvider {
            override val io: CoroutineDispatcher = dispatcher
            override val default: CoroutineDispatcher = dispatcher
            override val main: CoroutineDispatcher = dispatcher
        }
        val connectivity = object : ConnectivityObserver {
            override val isOnline: Flow<Boolean> = onlineFlow
        }
        return HomeViewModel(
            getCategories = GetCategories(fakeRepo),
            getAreas = GetAreas(fakeRepo),
            getRandomRecipe = GetRandomRecipe(fakeRepo),
            connectivityObserver = connectivity,
            dispatcherProvider = dispatcherProvider
        )
    }

    private fun sampleRecipe(recipeKey: String, title: String): Recipe = Recipe(
        recipeKey = recipeKey,
        source = RecipeSource.API,
        externalId = recipeKey.removePrefix("api:"),
        title = title,
        originalLang = "en",
        category = "Chicken",
        area = "Indonesian"
    )

    private class FakeHomeRecipeRepository(
        private val categoriesResults: ArrayDeque<AppResult<List<String>>> =
            ArrayDeque(listOf(AppResult.Success(emptyList()))),
        private val areasResults: ArrayDeque<AppResult<List<String>>> =
            ArrayDeque(listOf(AppResult.Success(emptyList()))),
        private val randomResults: ArrayDeque<AppResult<Recipe>> =
            ArrayDeque(listOf(AppResult.Error(AppError.NotFound)))
    ) : RecipeRepository {

        override suspend fun getCategories(): AppResult<List<String>> =
            if (categoriesResults.size > 1) categoriesResults.removeFirst() else categoriesResults.first()

        override suspend fun getAreas(): AppResult<List<String>> =
            if (areasResults.size > 1) areasResults.removeFirst() else areasResults.first()

        override suspend fun getRandomMeal(): AppResult<Recipe> =
            if (randomResults.size > 1) randomResults.removeFirst() else randomResults.first()

        override suspend fun searchMeals(query: String): AppResult<List<RecipeSummary>> =
            AppResult.Success(emptyList())

        override fun observeLocalSearch(query: String, uid: String): Flow<List<RecipeSummary>> =
            flowOf(emptyList())

        override fun observeRecipeDetail(recipeKey: String, uid: String): Flow<Recipe?> =
            flowOf(null)

        override suspend fun refreshRecipeDetail(recipeKey: String): AppResult<Recipe> =
            AppResult.Error(AppError.NotFound)

        override suspend fun filterByCategory(category: String): AppResult<List<RecipeSummary>> =
            AppResult.Success(emptyList())

        override suspend fun filterByArea(area: String): AppResult<List<RecipeSummary>> =
            AppResult.Success(emptyList())

        override suspend fun clearExpiredCache(nowMillis: Long): AppResult<Int> =
            AppResult.Success(0)
    }
}
