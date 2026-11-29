package com.resepharian.app.data.repository

import com.resepharian.app.core.common.AppError
import com.resepharian.app.core.common.AppResult
import com.resepharian.app.core.common.DispatcherProvider
import com.resepharian.app.data.local.dao.RecipeDao
import com.resepharian.app.data.local.mapper.toDomain
import com.resepharian.app.data.local.mapper.toSummary
import com.resepharian.app.data.remote.mealdb.MealDbApi
import com.resepharian.app.data.remote.mealdb.MealMapper
import com.resepharian.app.data.remote.mealdb.toAppError
import com.resepharian.app.domain.model.Recipe
import com.resepharian.app.domain.model.RecipeSummary
import com.resepharian.app.domain.repository.RecipeRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Implementasi [RecipeRepository] dengan pola offline-first: jaringan mengisi Room dan UI mengamati Room,
 * sedangkan hasil ringkas (`random`, `categories`, `areas`, `filter`) tidak disimpan ke Room.
 */
class RecipeRepositoryImpl internal constructor(
    private val mealDbApi: MealDbApi,
    private val recipeDao: RecipeDao,
    private val dispatcherProvider: DispatcherProvider,
    private val nowMillisProvider: () -> Long
) : RecipeRepository {

    @Inject
    constructor(
        mealDbApi: MealDbApi,
        recipeDao: RecipeDao,
        dispatcherProvider: DispatcherProvider
    ) : this(
        mealDbApi = mealDbApi,
        recipeDao = recipeDao,
        dispatcherProvider = dispatcherProvider,
        nowMillisProvider = System::currentTimeMillis
    )

    override suspend fun searchMeals(query: String): AppResult<List<RecipeSummary>> =
        withContext(dispatcherProvider.io) {
            try {
                val trimmedQuery = query.trim()
                val response = mealDbApi.searchMeals(trimmedQuery)
                val meals = response.meals ?: return@withContext AppResult.Success(emptyList())

                val fetchedAt = nowMillisProvider()
                val summaries = meals.map { dto ->
                    val mapped = MealMapper.toRecipeWithIngredients(dto, fetchedAt)
                    recipeDao.upsertRecipeWithIngredients(mapped.recipe, mapped.ingredients)
                    mapped.recipe.toSummary()
                }
                AppResult.Success(summaries)
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                AppResult.Error(t.toAppError())
            }
        }

    override fun observeLocalSearch(query: String, uid: String): Flow<List<RecipeSummary>> =
        recipeDao.searchLocalByTitle(query.trim(), uid)
            .map { entities -> entities.map { it.toSummary() } }
            .flowOn(dispatcherProvider.io)

    override fun observeRecipeDetail(recipeKey: String, uid: String): Flow<Recipe?> =
        recipeDao.observeRecipeWithIngredients(recipeKey, uid)
            .map { relation -> relation?.toDomain() }
            .flowOn(dispatcherProvider.io)

    override suspend fun refreshRecipeDetail(recipeKey: String): AppResult<Recipe> =
        withContext(dispatcherProvider.io) {
            try {
                val now = nowMillisProvider()
                val existing = recipeDao.getRecipeByKey(recipeKey, uid = "")
                if (existing != null) {
                    val fetchedAt = existing.fetchedAt
                    if (fetchedAt != null && now - fetchedAt <= CACHE_MAX_AGE_MILLIS) {
                        val ingredients = recipeDao.getIngredientsByRecipeKey(recipeKey)
                        return@withContext AppResult.Success(existing.toDomain(ingredients))
                    }
                }

                if (!recipeKey.startsWith(API_KEY_PREFIX)) {
                    return@withContext if (existing != null) {
                        val ingredients = recipeDao.getIngredientsByRecipeKey(recipeKey)
                        AppResult.Success(existing.toDomain(ingredients))
                    } else {
                        AppResult.Error(AppError.NotFound)
                    }
                }

                val idMeal = recipeKey.removePrefix(API_KEY_PREFIX)
                val dto = mealDbApi.lookupMealById(idMeal).meals?.firstOrNull()
                    ?: return@withContext AppResult.Error(AppError.NotFound)

                val mapped = MealMapper.toRecipeWithIngredients(dto, now)
                recipeDao.upsertRecipeWithIngredients(mapped.recipe, mapped.ingredients)
                AppResult.Success(mapped.recipe.toDomain(mapped.ingredients))
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                AppResult.Error(t.toAppError())
            }
        }

    override suspend fun getRandomMeal(): AppResult<Recipe> =
        withContext(dispatcherProvider.io) {
            try {
                val dto = mealDbApi.getRandomMeal().meals?.firstOrNull()
                    ?: return@withContext AppResult.Error(AppError.NotFound)
                val mapped = MealMapper.toRecipeWithIngredients(dto, nowMillisProvider())
                AppResult.Success(mapped.recipe.toDomain(mapped.ingredients))
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                AppResult.Error(t.toAppError())
            }
        }

    override suspend fun getCategories(): AppResult<List<String>> =
        withContext(dispatcherProvider.io) {
            try {
                val categories = mealDbApi.getCategories()
                    .categories
                    .orEmpty()
                    .map { it.strCategory.trim() }
                    .filter { it.isNotEmpty() }
                AppResult.Success(categories)
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                AppResult.Error(t.toAppError())
            }
        }

    override suspend fun getAreas(): AppResult<List<String>> =
        withContext(dispatcherProvider.io) {
            try {
                val areas = mealDbApi.getAreas()
                    .meals
                    .orEmpty()
                    .map { it.strArea.trim() }
                    .filter { it.isNotEmpty() }
                AppResult.Success(areas)
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                AppResult.Error(t.toAppError())
            }
        }

    override suspend fun filterByCategory(category: String): AppResult<List<RecipeSummary>> =
        withContext(dispatcherProvider.io) {
            try {
                val response = mealDbApi.filterByCategory(category.trim())
                AppResult.Success(MealMapper.toSummaryList(response))
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                AppResult.Error(t.toAppError())
            }
        }

    override suspend fun filterByArea(area: String): AppResult<List<RecipeSummary>> =
        withContext(dispatcherProvider.io) {
            try {
                val response = mealDbApi.filterByArea(area.trim())
                AppResult.Success(MealMapper.toSummaryList(response))
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                AppResult.Error(t.toAppError())
            }
        }

    override suspend fun clearExpiredCache(nowMillis: Long): AppResult<Int> =
        withContext(dispatcherProvider.io) {
            try {
                val expireBefore = nowMillis - CACHE_MAX_AGE_MILLIS
                val deleted = recipeDao.deleteExpiredApiCache(expireBefore)
                AppResult.Success(deleted)
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                AppResult.Error(AppError.Unknown(t))
            }
        }

    companion object {
        private const val API_KEY_PREFIX = "api:"
        const val CACHE_MAX_AGE_MILLIS = 7L * 24L * 60L * 60L * 1000L
    }
}
