package com.resepharian.app.feature.shopping

import com.resepharian.app.R
import com.resepharian.app.core.common.AppError
import com.resepharian.app.core.common.AppResult
import com.resepharian.app.core.common.DispatcherProvider
import com.resepharian.app.core.util.ConnectivityObserver
import com.resepharian.app.domain.model.Recipe
import com.resepharian.app.domain.model.RecipeSource
import com.resepharian.app.domain.model.RecipeSummary
import com.resepharian.app.domain.model.ShoppingItem
import com.resepharian.app.domain.model.ShoppingItemSource
import com.resepharian.app.domain.model.ShoppingRecipe
import com.resepharian.app.domain.model.UserProfile
import com.resepharian.app.domain.repository.AuthRepository
import com.resepharian.app.domain.repository.RecipeRepository
import com.resepharian.app.domain.repository.ShoppingRepository
import com.resepharian.app.domain.usecase.AddManualShoppingItem
import com.resepharian.app.domain.usecase.DeleteShoppingItem
import com.resepharian.app.domain.usecase.ObserveShoppingList
import com.resepharian.app.domain.usecase.RemoveRecipeFromShopping
import com.resepharian.app.domain.usecase.ToggleShoppingItem
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class ShoppingViewModelTest {

    @Test
    fun `viewmodel menampilkan item belum dicentang di atas dan mengubah centang lewat ToggleShoppingItem`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val env = TestEnv(dispatcher)
            env.itemsFlow.value = listOf(
                ShoppingItem(
                    id = "item-checked",
                    uid = "uid-a",
                    nameKey = "salt",
                    displayName = "Garam",
                    isChecked = true,
                    createdAt = 100L,
                    updatedAt = 100L,
                    sources = listOf(
                        ShoppingItemSource("s1", "item-checked", null, "1 sdt", 100L)
                    )
                ),
                ShoppingItem(
                    id = "item-unchecked",
                    uid = "uid-a",
                    nameKey = "garlic",
                    displayName = "Bawang putih",
                    isChecked = false,
                    createdAt = 200L,
                    updatedAt = 200L,
                    sources = listOf(
                        ShoppingItemSource("s2", "item-unchecked", "sr-1", "2 siung", 200L)
                    )
                )
            )

            val viewModel = env.createViewModel()
            advanceUntilIdle()

            val success = viewModel.uiState.value.contentState as ShoppingContentState.Success
            assertEquals(listOf("item-unchecked", "item-checked"), success.items.map { it.id })
            assertEquals("2 siung", success.items.first().formattedMeasures)

            viewModel.onToggleItem("item-unchecked", true)
            advanceUntilIdle()

            assertEquals(listOf(Triple("uid-a", "item-unchecked", true)), env.shoppingRepo.toggleCalls)
            val updated = viewModel.uiState.value.contentState as ShoppingContentState.Success
            assertTrue(updated.items.all { it.isChecked })
        }

    @Test
    fun `tambah manual dengan nama kosong menampilkan pesan validasi dan tidak memanggil repository`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val env = TestEnv(dispatcher)
            val viewModel = env.createViewModel()
            advanceUntilIdle()

            viewModel.onOpenAddDialog()
            viewModel.onManualNameChanged("   ")
            viewModel.onManualMeasureChanged("1 kg")
            viewModel.onSubmitManualItem()
            advanceUntilIdle()

            val dialog = viewModel.uiState.value.addDialog
            assertTrue(dialog.isOpen)
            assertEquals(R.string.shopping_error_name_empty, dialog.nameErrorRes)
            assertNull(dialog.measureErrorRes)
            assertTrue(env.shoppingRepo.manualAddCalls.isEmpty())

            viewModel.onManualNameChanged("Gula pasir")
            viewModel.onSubmitManualItem()
            advanceUntilIdle()

            assertFalse(viewModel.uiState.value.addDialog.isOpen)
            assertEquals(
                listOf(Triple("uid-a", "Gula pasir", "1 kg")),
                env.shoppingRepo.manualAddCalls
            )
        }

    @Test
    fun `hapus resep dari daftar memanggil RemoveRecipeFromShopping dan menghapus item lewat DeleteShoppingItem`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val env = TestEnv(dispatcher)
            env.recipesFlow.value = listOf(
                ShoppingRecipe(
                    id = "sr-1",
                    uid = "uid-a",
                    recipeKey = "api:52772",
                    multiplier = 1.0,
                    addedAt = 100L,
                    updatedAt = 100L
                )
            )
            env.itemsFlow.value = listOf(
                ShoppingItem(
                    id = "item-1",
                    uid = "uid-a",
                    nameKey = "chicken",
                    displayName = "Ayam",
                    isChecked = false,
                    createdAt = 100L,
                    updatedAt = 100L
                )
            )
            env.isOnlineFlow.value = false

            val viewModel = env.createViewModel()
            advanceUntilIdle()

            assertFalse(viewModel.uiState.value.isOnline)
            val initialSuccess = viewModel.uiState.value.contentState as ShoppingContentState.Success
            assertEquals("Ayam Teriyaki", initialSuccess.recipes.first().title)

            viewModel.onRemoveRecipe("sr-1")
            viewModel.onDeleteItem("item-1")
            advanceUntilIdle()

            assertEquals(listOf("uid-a" to "sr-1"), env.shoppingRepo.removeRecipeCalls)
            assertEquals(listOf("uid-a" to "item-1"), env.shoppingRepo.deleteItemCalls)
            assertEquals(ShoppingContentState.Empty, viewModel.uiState.value.contentState)
        }

    @Test
    fun `bagikan saat daftar kosong atau semua item tercentang menampilkan info dan tidak membuka chooser`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val env = TestEnv(dispatcher)
            val viewModel = env.createViewModel()
            advanceUntilIdle()

            viewModel.onShareClick(LocalDate.of(2026, 11, 4))
            assertNull(viewModel.uiState.value.pendingShareText)
            assertEquals(
                ShoppingUiMessage.Resource(R.string.shopping_share_empty),
                viewModel.uiState.value.message
            )

            viewModel.onMessageShown()
            env.itemsFlow.value = listOf(
                ShoppingItem(
                    id = "item-checked",
                    uid = "uid-a",
                    nameKey = "salt",
                    displayName = "Garam",
                    isChecked = true,
                    createdAt = 100L,
                    updatedAt = 100L,
                    sources = listOf(ShoppingItemSource("s1", "item-checked", null, "1 sdt", 100L))
                )
            )
            advanceUntilIdle()

            viewModel.onShareClick(LocalDate.of(2026, 11, 4))
            assertNull(viewModel.uiState.value.pendingShareText)
            assertEquals(
                ShoppingUiMessage.Resource(R.string.shopping_share_empty),
                viewModel.uiState.value.message
            )
        }

    @Test
    fun `bagikan saat ada item belum dicentang menyiapkan teks share dan dapat dibersihkan`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val env = TestEnv(dispatcher)
            env.itemsFlow.value = listOf(
                ShoppingItem(
                    id = "item-unchecked",
                    uid = "uid-a",
                    nameKey = "garlic",
                    displayName = "Bawang putih",
                    isChecked = false,
                    createdAt = 100L,
                    updatedAt = 100L,
                    sources = listOf(
                        ShoppingItemSource("s1", "item-unchecked", "sr-1", "2 siung", 100L),
                        ShoppingItemSource("s2", "item-unchecked", "sr-2", "1 sdt", 200L)
                    )
                ),
                ShoppingItem(
                    id = "item-checked",
                    uid = "uid-a",
                    nameKey = "salt",
                    displayName = "Garam",
                    isChecked = true,
                    createdAt = 300L,
                    updatedAt = 300L
                )
            )

            val viewModel = env.createViewModel()
            advanceUntilIdle()

            viewModel.onShareClick(LocalDate.of(2026, 11, 4))
            val expected = """
                Daftar Belanja ResepHarian
                4 November 2026
                - Bawang putih: 2 siung + 1 sdt
            """.trimIndent()
            assertEquals(expected, viewModel.uiState.value.pendingShareText)
            assertNull(viewModel.uiState.value.message)

            viewModel.onShareHandled()
            assertNull(viewModel.uiState.value.pendingShareText)
        }

    private class TestEnv(dispatcher: CoroutineDispatcher) {
        val uidFlow = MutableStateFlow<String?>("uid-a")
        val itemsFlow = MutableStateFlow<List<ShoppingItem>>(emptyList())
        val recipesFlow = MutableStateFlow<List<ShoppingRecipe>>(emptyList())
        val isOnlineFlow = MutableStateFlow(true)
        val shoppingRepo = FakeShoppingRepo(itemsFlow, recipesFlow)
        private val recipeRepo = FakeRecipeRepo()
        private val authRepo = FakeAuthRepo(uidFlow)
        private val dispatcherProvider = object : DispatcherProvider {
            override val io: CoroutineDispatcher = dispatcher
            override val default: CoroutineDispatcher = dispatcher
            override val main: CoroutineDispatcher = dispatcher
        }
        private val connectivityObserver = object : ConnectivityObserver {
            override val isOnline: Flow<Boolean> = isOnlineFlow
        }

        fun createViewModel(): ShoppingViewModel = ShoppingViewModel(
            observeShoppingList = ObserveShoppingList(shoppingRepo, recipeRepo, authRepo),
            toggleShoppingItem = ToggleShoppingItem(shoppingRepo, authRepo),
            deleteShoppingItem = DeleteShoppingItem(shoppingRepo, authRepo),
            addManualShoppingItem = AddManualShoppingItem(shoppingRepo, authRepo),
            removeRecipeFromShopping = RemoveRecipeFromShopping(shoppingRepo, authRepo),
            connectivityObserver = connectivityObserver,
            dispatcherProvider = dispatcherProvider
        )
    }

    private class FakeShoppingRepo(
        private val itemsFlow: MutableStateFlow<List<ShoppingItem>>,
        private val recipesFlow: MutableStateFlow<List<ShoppingRecipe>>
    ) : ShoppingRepository {
        val toggleCalls = mutableListOf<Triple<String, String, Boolean>>()
        val deleteItemCalls = mutableListOf<Pair<String, String>>()
        val removeRecipeCalls = mutableListOf<Pair<String, String>>()
        val manualAddCalls = mutableListOf<Triple<String, String, String>>()

        override fun observeShoppingItems(uid: String): Flow<List<ShoppingItem>> =
            itemsFlow.map { list -> list.filter { it.uid == uid } }

        override fun observeShoppingRecipes(uid: String): Flow<List<ShoppingRecipe>> =
            recipesFlow.map { list -> list.filter { it.uid == uid } }

        override suspend fun addRecipeToShopping(
            uid: String,
            recipeKey: String,
            multiplier: Double
        ): AppResult<Unit> = AppResult.Success(Unit)

        override suspend fun removeRecipeFromShopping(
            uid: String,
            shoppingRecipeId: String
        ): AppResult<Unit> {
            removeRecipeCalls += uid to shoppingRecipeId
            recipesFlow.value = recipesFlow.value.filterNot { it.id == shoppingRecipeId }
            return AppResult.Success(Unit)
        }

        override suspend fun addManualItem(
            uid: String,
            name: String,
            measure: String
        ): AppResult<Unit> {
            manualAddCalls += Triple(uid, name, measure)
            return AppResult.Success(Unit)
        }

        override suspend fun toggleItemChecked(
            uid: String,
            itemId: String,
            isChecked: Boolean
        ): AppResult<Unit> {
            toggleCalls += Triple(uid, itemId, isChecked)
            itemsFlow.value = itemsFlow.value.map {
                if (it.id == itemId) it.copy(isChecked = isChecked) else it
            }
            return AppResult.Success(Unit)
        }

        override suspend fun deleteItem(uid: String, itemId: String): AppResult<Unit> {
            deleteItemCalls += uid to itemId
            itemsFlow.value = itemsFlow.value.filterNot { it.id == itemId }
            return AppResult.Success(Unit)
        }
    }

    private class FakeRecipeRepo : RecipeRepository {
        override suspend fun searchMeals(query: String): AppResult<List<RecipeSummary>> =
            AppResult.Success(emptyList())

        override fun observeLocalSearch(query: String, uid: String): Flow<List<RecipeSummary>> =
            flowOf(emptyList())

        override fun observeRecipeDetail(recipeKey: String, uid: String): Flow<Recipe?> =
            flowOf(
                Recipe(
                    recipeKey = recipeKey,
                    source = RecipeSource.API,
                    externalId = recipeKey.removePrefix("api:"),
                    title = "Teriyaki Chicken",
                    titleId = "Ayam Teriyaki",
                    originalLang = "en"
                )
            )

        override suspend fun refreshRecipeDetail(recipeKey: String): AppResult<Recipe> =
            AppResult.Error(AppError.NotFound)

        override suspend fun getRandomMeal(): AppResult<Recipe> = AppResult.Error(AppError.NotFound)
        override suspend fun getCategories(): AppResult<List<String>> = AppResult.Success(emptyList())
        override suspend fun getAreas(): AppResult<List<String>> = AppResult.Success(emptyList())
        override suspend fun filterByCategory(category: String): AppResult<List<RecipeSummary>> =
            AppResult.Success(emptyList())

        override suspend fun filterByArea(area: String): AppResult<List<RecipeSummary>> =
            AppResult.Success(emptyList())

        override suspend fun clearExpiredCache(nowMillis: Long): AppResult<Int> = AppResult.Success(0)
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
