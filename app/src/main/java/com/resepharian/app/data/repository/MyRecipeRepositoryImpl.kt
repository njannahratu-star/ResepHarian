package com.resepharian.app.data.repository

import com.resepharian.app.core.common.AppError
import com.resepharian.app.core.common.AppResult
import com.resepharian.app.core.common.DispatcherProvider
import com.resepharian.app.core.util.NameNormalizer
import com.resepharian.app.core.util.RecipeValidator
import com.resepharian.app.data.local.dao.RecipeDao
import com.resepharian.app.data.local.mapper.toDomain
import com.resepharian.app.data.local.mapper.toEntity
import com.resepharian.app.data.sync.SyncScheduler
import com.resepharian.app.domain.model.Ingredient
import com.resepharian.app.domain.model.Recipe
import com.resepharian.app.domain.model.RecipeSource
import com.resepharian.app.domain.repository.MyRecipeRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject

/**
 * Implementasi offline-first [MyRecipeRepository] untuk CRUD resep buatan pengguna (BR-22, BR-23).
 */
class MyRecipeRepositoryImpl internal constructor(
    private val recipeDao: RecipeDao,
    private val dispatcherProvider: DispatcherProvider,
    private val nowMillisProvider: () -> Long,
    private val idGenerator: () -> String,
    private val scheduleSyncPush: () -> Unit = {}
) : MyRecipeRepository {

    @Inject
    constructor(
        recipeDao: RecipeDao,
        dispatcherProvider: DispatcherProvider,
        syncScheduler: SyncScheduler
    ) : this(
        recipeDao = recipeDao,
        dispatcherProvider = dispatcherProvider,
        nowMillisProvider = System::currentTimeMillis,
        idGenerator = { UUID.randomUUID().toString() },
        scheduleSyncPush = { syncScheduler.scheduleImmediatePush() }
    )

    override fun observeMyRecipes(uid: String): Flow<List<Recipe>> {
        val cleanUid = uid.trim()
        if (cleanUid.isEmpty()) return flowOf(emptyList())
        return recipeDao.observeUserRecipes(cleanUid)
            .map { entities ->
                entities.map { entity ->
                    val ingredients = recipeDao.getIngredientsByRecipeKey(entity.recipeKey)
                    entity.toDomain(ingredients)
                }
            }
            .flowOn(dispatcherProvider.io)
    }

    override fun observeMyRecipeByKey(uid: String, recipeKey: String): Flow<Recipe?> {
        val cleanUid = uid.trim()
        val cleanKey = recipeKey.trim()
        if (cleanUid.isEmpty() || cleanKey.isEmpty()) return flowOf(null)
        return recipeDao.observeRecipeWithIngredients(cleanKey, cleanUid)
            .map { relation ->
                relation?.takeIf {
                    it.recipe.source == RecipeSource.USER.name && it.recipe.uid == cleanUid
                }?.toDomain()
            }
            .flowOn(dispatcherProvider.io)
    }

    override suspend fun saveMyRecipe(uid: String, recipe: Recipe): AppResult<Recipe> {
        val cleanUid = uid.trim()
        if (cleanUid.isEmpty()) {
            return AppResult.Error(AppError.Auth(ERROR_USER_NOT_FOUND))
        }

        val validationError = RecipeValidator.validate(recipe)
        if (validationError != null) {
            return AppResult.Error(AppError.Validation(validationError.message))
        }

        return withContext(dispatcherProvider.io) {
            try {
                val targetKey = resolveTargetRecipeKey(cleanUid, recipe.recipeKey)
                    ?: return@withContext AppResult.Error(AppError.NotFound)

                val now = nowMillisProvider()
                val cleanTitle = recipe.title.trim()
                val cleanSteps = recipe.instructions.map { step ->
                    step.replace("\r\n", " ").replace("\n", " ").trim()
                }
                val cleanIngredients = recipe.ingredients.mapIndexed { index, item ->
                    val cleanName = item.name.trim()
                    val cleanMeasure = item.measure.trim()
                    Ingredient(
                        id = 0L,
                        recipeKey = targetKey,
                        position = index + 1,
                        name = cleanName,
                        nameKey = NameNormalizer.normalize(cleanName),
                        nameId = cleanName,
                        measure = cleanMeasure,
                        measureId = cleanMeasure
                    )
                }

                val savedRecipe = Recipe(
                    recipeKey = targetKey,
                    source = RecipeSource.USER,
                    externalId = null,
                    ownerUid = cleanUid,
                    title = cleanTitle,
                    originalLang = ORIGINAL_LANG_ID,
                    titleId = cleanTitle,
                    category = recipe.category?.trim()?.takeIf { it.isNotEmpty() },
                    area = recipe.area?.trim()?.takeIf { it.isNotEmpty() },
                    tags = recipe.tags.map { it.trim() }.filter { it.isNotEmpty() },
                    instructions = cleanSteps,
                    instructionsId = emptyList(),
                    thumbUrl = recipe.thumbUrl?.trim()?.takeIf { it.isNotEmpty() },
                    youtubeUrl = recipe.youtubeUrl?.trim()?.takeIf { it.isNotEmpty() },
                    sourceUrl = recipe.sourceUrl?.trim()?.takeIf { it.isNotEmpty() },
                    fetchedAt = null,
                    updatedAt = now,
                    ingredients = cleanIngredients
                )

                recipeDao.upsertRecipeWithIngredients(
                    recipe = savedRecipe.toEntity(
                        uid = cleanUid,
                        isDeleted = 0,
                        syncState = 1
                    ),
                    ingredients = cleanIngredients.map { it.toEntity() }
                )

                val persistedIngredients = recipeDao.getIngredientsByRecipeKey(targetKey)
                    .map { it.toDomain() }
                scheduleSyncPush()
                AppResult.Success(
                    savedRecipe.copy(
                        ingredients = persistedIngredients.ifEmpty { cleanIngredients }
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                AppResult.Error(AppError.Unknown(t))
            }
        }
    }

    override suspend fun deleteMyRecipe(uid: String, recipeKey: String): AppResult<Unit> {
        val cleanUid = uid.trim()
        if (cleanUid.isEmpty()) {
            return AppResult.Error(AppError.Auth(ERROR_USER_NOT_FOUND))
        }
        val cleanKey = recipeKey.trim()
        if (cleanKey.isEmpty()) {
            return AppResult.Error(AppError.NotFound)
        }

        return withContext(dispatcherProvider.io) {
            try {
                val affected = recipeDao.softDeleteUserRecipe(
                    recipeKey = cleanKey,
                    uid = cleanUid,
                    updatedAt = nowMillisProvider()
                )
                if (affected > 0) {
                    scheduleSyncPush()
                    AppResult.Success(Unit)
                } else {
                    AppResult.Error(AppError.NotFound)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                AppResult.Error(AppError.Unknown(t))
            }
        }
    }

    private suspend fun resolveTargetRecipeKey(cleanUid: String, rawRecipeKey: String): String? {
        val trimmedKey = rawRecipeKey.trim()
        if (trimmedKey.isEmpty()) {
            return "$USER_KEY_PREFIX${idGenerator()}"
        }
        if (!trimmedKey.startsWith(USER_KEY_PREFIX)) {
            return null
        }
        val existing = recipeDao.getRecipeByKey(trimmedKey, cleanUid) ?: return null
        return if (existing.source == RecipeSource.USER.name && existing.uid == cleanUid) {
            trimmedKey
        } else {
            null
        }
    }

    private companion object {
        const val USER_KEY_PREFIX = "user:"
        const val ORIGINAL_LANG_ID = "id"
        const val ERROR_USER_NOT_FOUND = "ERROR_USER_NOT_FOUND"
    }
}
