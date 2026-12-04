package com.resepharian.app.data.repository

import com.resepharian.app.core.common.AppError
import com.resepharian.app.core.common.AppResult
import com.resepharian.app.core.common.DispatcherProvider
import com.resepharian.app.data.local.dao.RecipeDao
import com.resepharian.app.data.local.dao.RecipeWithIngredients
import com.resepharian.app.data.local.entity.RecipeEntity
import com.resepharian.app.data.local.entity.RecipeIngredientEntity
import com.resepharian.app.data.remote.mealdb.MealDbApi
import com.resepharian.app.data.remote.mealdb.dto.AreaDto
import com.resepharian.app.data.remote.mealdb.dto.AreasResponse
import com.resepharian.app.data.remote.mealdb.dto.CategoriesResponse
import com.resepharian.app.data.remote.mealdb.dto.CategoryDto
import com.resepharian.app.data.remote.mealdb.dto.MealDto
import com.resepharian.app.data.remote.mealdb.dto.MealFilterResponse
import com.resepharian.app.data.remote.mealdb.dto.MealSummaryDto
import com.resepharian.app.data.remote.mealdb.dto.MealsResponse
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class RecipeRepositoryImplTest {

    @Test
    fun `searchMeals dengan meals null menghasilkan daftar kosong sukses bukan error`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val fakeDao = FakeRecipeDao()
        val fakeApi = FakeMealDbApi(
            searchResult = MealsResponse(meals = null)
        )
        val repository = RecipeRepositoryImpl(
            mealDbApi = fakeApi,
            recipeDao = fakeDao,
            dispatcherProvider = TestDispatcherProvider(dispatcher),
            nowMillisProvider = { 10_000L }
        )

        val result = repository.searchMeals("tidak_ada")

        assertTrue(result is AppResult.Success)
        assertTrue((result as AppResult.Success).data.isEmpty())
    }

    @Test
    fun `jaringan gagal menghasilkan AppResult Error dan hasil lokal tetap tersedia dari Room`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val fakeDao = FakeRecipeDao()
        fakeDao.seed(
            RecipeEntity(
                recipeKey = "api:52771",
                source = "API",
                externalId = "52771",
                title = "Spicy Arrabiata Penne",
                originalLang = "en",
                instructions = "Cook",
                fetchedAt = 1_000L,
                updatedAt = 1_000L
            ),
            emptyList()
        )
        val fakeApi = FakeMealDbApi(searchException = IOException("offline"))
        val repository = RecipeRepositoryImpl(
            mealDbApi = fakeApi,
            recipeDao = fakeDao,
            dispatcherProvider = TestDispatcherProvider(dispatcher),
            nowMillisProvider = { 2_000L }
        )

        val networkResult = repository.searchMeals("Arrabiata")
        val localResults = repository.observeLocalSearch("Arrabiata", uid = "uid-1").first()

        assertEquals(AppResult.Error(AppError.Network), networkResult)
        assertEquals(1, localResults.size)
        assertEquals("api:52771", localResults.first().recipeKey)
    }

    @Test
    fun `pembersihan cache menghapus resep API kedaluwarsa tetapi tidak menghapus resep favorit`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val fakeDao = FakeRecipeDao(favoriteKeys = setOf("api:fav-old"))
        fakeDao.seed(
            RecipeEntity(
                recipeKey = "api:non-fav-old",
                source = "API",
                externalId = "non-fav-old",
                title = "Old Non Fav",
                originalLang = "en",
                instructions = "Step",
                fetchedAt = 1_000L,
                updatedAt = 1_000L
            ),
            emptyList()
        )
        fakeDao.seed(
            RecipeEntity(
                recipeKey = "api:fav-old",
                source = "API",
                externalId = "fav-old",
                title = "Old Fav",
                originalLang = "en",
                instructions = "Step",
                fetchedAt = 1_000L,
                updatedAt = 1_000L
            ),
            emptyList()
        )
        val now = 1_000L + RecipeRepositoryImpl.CACHE_MAX_AGE_MILLIS + 100L
        val repository = RecipeRepositoryImpl(
            mealDbApi = FakeMealDbApi(),
            recipeDao = fakeDao,
            dispatcherProvider = TestDispatcherProvider(dispatcher),
            nowMillisProvider = { now }
        )

        val result = repository.clearExpiredCache(now)

        assertEquals(AppResult.Success(1), result)
        assertEquals(null, fakeDao.getRecipeByKey("api:non-fav-old", ""))
        assertEquals("api:fav-old", fakeDao.getRecipeByKey("api:fav-old", "")?.recipeKey)
    }

    @Test
    fun `refreshRecipeDetail tidak memanggil API jika resep masih segar`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val fakeDao = FakeRecipeDao()
        fakeDao.seed(
            RecipeEntity(
                recipeKey = "api:52772",
                source = "API",
                externalId = "52772",
                title = "Teriyaki Chicken",
                originalLang = "en",
                instructions = "Cook",
                fetchedAt = 10_000L,
                updatedAt = 10_000L
            ),
            listOf(
                RecipeIngredientEntity(
                    recipeKey = "api:52772",
                    position = 1,
                    name = "Chicken",
                    nameKey = "chicken",
                    measure = "500g"
                )
            )
        )
        val fakeApi = FakeMealDbApi()
        val repository = RecipeRepositoryImpl(
            mealDbApi = fakeApi,
            recipeDao = fakeDao,
            dispatcherProvider = TestDispatcherProvider(dispatcher),
            nowMillisProvider = { 10_000L + 60_000L }
        )

        val result = repository.refreshRecipeDetail("api:52772")

        assertTrue(result is AppResult.Success)
        assertEquals("Teriyaki Chicken", (result as AppResult.Success).data.title)
        assertEquals(0, fakeApi.lookupCallCount)
    }

    @Test
    fun `random kategori area dan filter tidak menyimpan resep ke Room`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val fakeDao = FakeRecipeDao()
        val fakeApi = FakeMealDbApi(
            randomResult = MealsResponse(
                meals = listOf(MealDto(idMeal = "52800", strMeal = "Random Dish", strInstructions = "Boil"))
            ),
            categoriesResult = CategoriesResponse(
                categories = listOf(CategoryDto(idCategory = "1", strCategory = "Beef"))
            ),
            areasResult = AreasResponse(
                meals = listOf(AreaDto(strArea = "Indonesian"))
            ),
            filterResult = MealFilterResponse(
                meals = listOf(MealSummaryDto(idMeal = "52801", strMeal = "Rendang"))
            )
        )
        val repository = RecipeRepositoryImpl(
            mealDbApi = fakeApi,
            recipeDao = fakeDao,
            dispatcherProvider = TestDispatcherProvider(dispatcher),
            nowMillisProvider = { 5_000L }
        )

        val random = repository.getRandomMeal()
        val categories = repository.getCategories()
        val areas = repository.getAreas()
        val byCat = repository.filterByCategory("Beef")
        val byArea = repository.filterByArea("Indonesian")

        assertTrue(random is AppResult.Success)
        assertEquals(AppResult.Success(listOf("Beef")), categories)
        assertEquals(AppResult.Success(listOf("Indonesian")), areas)
        assertEquals(1, (byCat as AppResult.Success).data.size)
        assertEquals(1, (byArea as AppResult.Success).data.size)
        assertEquals(0, fakeDao.upsertCount)
    }

    private class TestDispatcherProvider(
        private val dispatcher: CoroutineDispatcher
    ) : DispatcherProvider {
        override val io: CoroutineDispatcher = dispatcher
        override val default: CoroutineDispatcher = dispatcher
        override val main: CoroutineDispatcher = dispatcher
    }

    private class FakeMealDbApi(
        private val searchResult: MealsResponse = MealsResponse(meals = emptyList()),
        private val searchException: Throwable? = null,
        private val lookupResult: MealsResponse = MealsResponse(meals = emptyList()),
        private val randomResult: MealsResponse = MealsResponse(meals = emptyList()),
        private val categoriesResult: CategoriesResponse = CategoriesResponse(categories = emptyList()),
        private val areasResult: AreasResponse = AreasResponse(meals = emptyList()),
        private val filterResult: MealFilterResponse = MealFilterResponse(meals = emptyList())
    ) : MealDbApi {
        var lookupCallCount = 0
            private set

        override suspend fun searchMeals(query: String): MealsResponse {
            searchException?.let { throw it }
            return searchResult
        }

        override suspend fun lookupMealById(idMeal: String): MealsResponse {
            lookupCallCount++
            return lookupResult
        }

        override suspend fun getRandomMeal(): MealsResponse = randomResult

        override suspend fun getCategories(): CategoriesResponse = categoriesResult

        override suspend fun getAreas(): AreasResponse = areasResult

        override suspend fun filterByCategory(category: String): MealFilterResponse = filterResult

        override suspend fun filterByArea(area: String): MealFilterResponse = filterResult
    }

    private class FakeRecipeDao(
        private val favoriteKeys: Set<String> = emptySet()
    ) : RecipeDao {
        private val recipes = linkedMapOf<String, RecipeEntity>()
        private val ingredientsByKey = linkedMapOf<String, List<RecipeIngredientEntity>>()
        private val stateFlow = MutableStateFlow<Map<String, RecipeEntity>>(emptyMap())

        var upsertCount = 0
            private set

        fun seed(recipe: RecipeEntity, ingredients: List<RecipeIngredientEntity>) {
            recipes[recipe.recipeKey] = recipe
            ingredientsByKey[recipe.recipeKey] = ingredients
            stateFlow.value = recipes.toMap()
        }

        override suspend fun upsertRecipe(recipe: RecipeEntity) {
            upsertCount++
            recipes[recipe.recipeKey] = recipe
            stateFlow.value = recipes.toMap()
        }

        override suspend fun deleteIngredientsByRecipeKey(recipeKey: String) {
            ingredientsByKey.remove(recipeKey)
        }

        override suspend fun insertIngredients(ingredients: List<RecipeIngredientEntity>) {
            ingredients.groupBy { it.recipeKey }.forEach { (key, list) ->
                ingredientsByKey[key] = list
            }
        }

        override suspend fun upsertRecipeWithIngredients(
            recipe: RecipeEntity,
            ingredients: List<RecipeIngredientEntity>
        ) {
            upsertCount++
            recipes[recipe.recipeKey] = recipe
            ingredientsByKey[recipe.recipeKey] = ingredients
            stateFlow.value = recipes.toMap()
        }

        override fun observeRecipeWithIngredients(
            recipeKey: String,
            uid: String
        ): Flow<RecipeWithIngredients?> = stateFlow.map { map ->
            val recipe = map[recipeKey]?.takeIf {
                it.isDeleted == 0 && (it.source == "API" || it.uid == uid)
            } ?: return@map null
            RecipeWithIngredients(recipe, ingredientsByKey[recipeKey].orEmpty())
        }

        override suspend fun getRecipeByKey(recipeKey: String, uid: String): RecipeEntity? =
            recipes[recipeKey]?.takeIf {
                it.isDeleted == 0 && (it.source == "API" || it.uid == uid)
            }

        override suspend fun getIngredientsByRecipeKey(recipeKey: String): List<RecipeIngredientEntity> =
            ingredientsByKey[recipeKey].orEmpty().sortedBy { it.position }

        override fun searchLocalByTitle(query: String, uid: String): Flow<List<RecipeEntity>> =
            stateFlow.map { map ->
                map.values.filter { recipe ->
                    recipe.isDeleted == 0 &&
                        (recipe.source == "API" || recipe.uid == uid) &&
                        (recipe.title.contains(query, ignoreCase = true) ||
                            recipe.titleId?.contains(query, ignoreCase = true) == true)
                }
            }

        override fun observeUserRecipes(uid: String): Flow<List<RecipeEntity>> =
            stateFlow.map { map ->
                map.values.filter { it.uid == uid && it.source == "USER" && it.isDeleted == 0 }
            }

        override suspend fun softDeleteUserRecipe(
            recipeKey: String,
            uid: String,
            updatedAt: Long
        ): Int = 0

        override suspend fun deleteExpiredApiCache(expireBeforeMillis: Long): Int {
            val toRemove = recipes.values.filter { recipe ->
                recipe.source == "API" &&
                    recipe.fetchedAt != null &&
                    recipe.fetchedAt < expireBeforeMillis &&
                    recipe.recipeKey !in favoriteKeys
            }.map { it.recipeKey }

            toRemove.forEach { key ->
                recipes.remove(key)
                ingredientsByKey.remove(key)
            }
            if (toRemove.isNotEmpty()) {
                stateFlow.value = recipes.toMap()
            }
            return toRemove.size
        }

        override suspend fun deleteRecipeByKey(recipeKey: String): Int = 0

        override suspend fun getPendingSync(uid: String): List<RecipeEntity> = emptyList()

        override suspend fun markSynced(uid: String, recipeKey: String, updatedAt: Long): Int = 0

        override suspend fun markSyncedWithTimestamp(
            uid: String,
            recipeKey: String,
            expectedUpdatedAt: Long,
            serverUpdatedAt: Long
        ): Int = 0

        override suspend fun purgeTombstones(uid: String): Int = 0

        override suspend fun deleteAllUserRecipesByUid(uid: String): Int = 0
    }
}
