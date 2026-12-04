package com.resepharian.app.data.repository

import androidx.room.withTransaction
import com.resepharian.app.core.common.AppError
import com.resepharian.app.core.common.AppResult
import com.resepharian.app.core.common.DispatcherProvider
import com.resepharian.app.core.util.MeasureParser
import com.resepharian.app.core.util.NameNormalizer
import com.resepharian.app.data.local.AppDatabase
import com.resepharian.app.data.local.dao.RecipeDao
import com.resepharian.app.data.local.dao.ShoppingDao
import com.resepharian.app.data.local.entity.ShoppingItemEntity
import com.resepharian.app.data.local.entity.ShoppingItemSourceEntity
import com.resepharian.app.data.local.entity.ShoppingRecipeEntity
import com.resepharian.app.data.local.mapper.toDomain
import com.resepharian.app.data.local.mapper.toEntity
import com.resepharian.app.data.sync.SyncScheduler
import com.resepharian.app.domain.model.ShoppingItem
import com.resepharian.app.domain.model.ShoppingRecipe
import com.resepharian.app.domain.repository.ShoppingRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject

/**
 * Implementasi offline-first [ShoppingRepository] dengan penggabungan bahan opsi A (BR-12 s.d. BR-19).
 */
class ShoppingRepositoryImpl internal constructor(
    private val shoppingDao: ShoppingDao,
    private val recipeDao: RecipeDao,
    private val dispatcherProvider: DispatcherProvider,
    private val runInTransaction: suspend (suspend () -> AppResult<Unit>) -> AppResult<Unit>,
    private val nowMillisProvider: () -> Long,
    private val idGenerator: () -> String,
    private val scheduleSyncPush: () -> Unit = {}
) : ShoppingRepository {

    @Inject
    constructor(
        appDatabase: AppDatabase,
        shoppingDao: ShoppingDao,
        recipeDao: RecipeDao,
        dispatcherProvider: DispatcherProvider,
        syncScheduler: SyncScheduler
    ) : this(
        shoppingDao = shoppingDao,
        recipeDao = recipeDao,
        dispatcherProvider = dispatcherProvider,
        runInTransaction = { block -> appDatabase.withTransaction { block() } },
        nowMillisProvider = System::currentTimeMillis,
        idGenerator = { UUID.randomUUID().toString() },
        scheduleSyncPush = { syncScheduler.scheduleImmediatePush() }
    )

    override fun observeShoppingItems(uid: String): Flow<List<ShoppingItem>> {
        val cleanUid = uid.trim()
        if (cleanUid.isEmpty()) return flowOf(emptyList())
        return combine(
            shoppingDao.observeShoppingItems(cleanUid),
            shoppingDao.observeSourcesForUser(cleanUid)
        ) { items, sources ->
            val sourcesByItemId = sources.groupBy { it.itemId }
            items.map { item -> item.toDomain(sourcesByItemId[item.id].orEmpty()) }
        }.flowOn(dispatcherProvider.io)
    }

    override fun observeShoppingRecipes(uid: String): Flow<List<ShoppingRecipe>> {
        val cleanUid = uid.trim()
        if (cleanUid.isEmpty()) return flowOf(emptyList())
        return shoppingDao.observeShoppingRecipes(cleanUid)
            .map { recipes -> recipes.map { it.toDomain() } }
            .flowOn(dispatcherProvider.io)
    }

    override suspend fun addRecipeToShopping(
        uid: String,
        recipeKey: String,
        multiplier: Double
    ): AppResult<Unit> = executeWithUid(uid = uid, inTransaction = true) { cleanUid ->
        val cleanKey = recipeKey.trim()
        if (cleanKey.isEmpty()) {
            return@executeWithUid AppResult.Error(AppError.Validation("Kunci resep kosong"))
        }
        if (!multiplier.isFinite() || multiplier <= 0.0) {
            return@executeWithUid AppResult.Error(AppError.Validation("Pengali takaran tidak valid"))
        }
        executeAddRecipeTransaction(
            uid = cleanUid,
            recipeKey = cleanKey,
            multiplier = multiplier
        )
    }

    private suspend fun executeAddRecipeTransaction(
        uid: String,
        recipeKey: String,
        multiplier: Double
    ): AppResult<Unit> {
        val existingShoppingRecipe = shoppingDao.getShoppingRecipeIncludingDeleted(uid, recipeKey)
        if (existingShoppingRecipe != null && existingShoppingRecipe.isDeleted == 0) {
            return AppResult.Error(AppError.Validation(ALREADY_ADDED_CODE))
        }

        val recipe = recipeDao.getRecipeByKey(recipeKey, uid)
            ?: return AppResult.Error(AppError.NotFound)
        val ingredients = recipeDao.getIngredientsByRecipeKey(recipe.recipeKey)
        val now = nowMillisProvider()

        val shoppingRecipeId = if (existingShoppingRecipe == null) {
            idGenerator().also { newId ->
                shoppingDao.upsertShoppingRecipe(
                    ShoppingRecipeEntity(
                        id = newId,
                        uid = uid,
                        recipeKey = recipe.recipeKey,
                        multiplier = multiplier,
                        addedAt = now,
                        updatedAt = now,
                        isDeleted = 0,
                        syncState = 1
                    )
                )
            }
        } else {
            existingShoppingRecipe.id.also { existingId ->
                shoppingDao.upsertShoppingRecipe(
                    existingShoppingRecipe.copy(
                        id = existingId,
                        multiplier = multiplier,
                        addedAt = now,
                        updatedAt = now,
                        isDeleted = 0,
                        syncState = 1
                    )
                )
            }
        }

        ingredients.forEachIndexed { index, ingredient ->
            val nameKey = NameNormalizer.normalize(ingredient.name)
            if (nameKey.isEmpty()) return@forEachIndexed

            val displayName = ingredient.nameId?.trim()?.takeIf { it.isNotEmpty() }
                ?: ingredient.name.trim()
            val itemId = upsertOrReviveShoppingItem(
                uid = uid,
                nameKey = nameKey,
                displayName = displayName,
                now = now
            )

            val rawMeasure = (ingredient.measureId?.trim()?.takeIf { it.isNotEmpty() }
                ?: ingredient.measure).trim()
            val measureText = if (multiplier != 1.0) {
                MeasureParser.scale(rawMeasure, multiplier).trim()
            } else {
                rawMeasure
            }

            shoppingDao.insertShoppingItemSource(
                ShoppingItemSourceEntity(
                    id = idGenerator(),
                    itemId = itemId,
                    shoppingRecipeId = shoppingRecipeId,
                    measureText = measureText,
                    addedAt = now + index.toLong()
                )
            )
        }

        return AppResult.Success(Unit)
    }

    private suspend fun upsertOrReviveShoppingItem(
        uid: String,
        nameKey: String,
        displayName: String,
        now: Long
    ): String {
        val existingItem = shoppingDao.getShoppingItemIncludingDeleted(uid, nameKey)
        return if (existingItem == null) {
            val newItemId = idGenerator()
            shoppingDao.upsertShoppingItem(
                ShoppingItemEntity(
                    id = newItemId,
                    uid = uid,
                    nameKey = nameKey,
                    displayName = displayName,
                    isChecked = 0,
                    createdAt = now,
                    updatedAt = now,
                    isDeleted = 0,
                    syncState = 1
                )
            )
            newItemId
        } else {
            val resolvedDisplayName = if (existingItem.isDeleted == 1) {
                displayName
            } else {
                existingItem.displayName.ifBlank { displayName }
            }
            val resolvedChecked = if (existingItem.isDeleted == 1) 0 else existingItem.isChecked
            shoppingDao.upsertShoppingItem(
                existingItem.copy(
                    displayName = resolvedDisplayName,
                    isChecked = resolvedChecked,
                    updatedAt = now,
                    isDeleted = 0,
                    syncState = 1
                )
            )
            existingItem.id
        }
    }

    override suspend fun removeRecipeFromShopping(
        uid: String,
        shoppingRecipeId: String
    ): AppResult<Unit> = executeWithUid(uid = uid, inTransaction = true) { cleanUid ->
        val cleanRecipeId = shoppingRecipeId.trim()
        if (cleanRecipeId.isEmpty()) {
            return@executeWithUid AppResult.Error(AppError.Validation("ID resep belanja kosong"))
        }
        val now = nowMillisProvider()
        val affectedSources = shoppingDao.getSourcesByShoppingRecipeId(
            uid = cleanUid,
            shoppingRecipeId = cleanRecipeId
        )
        val affectedItemIds = affectedSources.map { it.itemId }.distinct()
        shoppingDao.deleteSourcesByShoppingRecipeId(cleanUid, cleanRecipeId)
        shoppingDao.softDeleteShoppingRecipe(cleanUid, cleanRecipeId, now)

        val activeItemsById = shoppingDao.observeShoppingItems(cleanUid)
            .first()
            .associateBy { it.id }

        for (itemId in affectedItemIds) {
            val remaining = shoppingDao.getSourcesByItemId(cleanUid, itemId)
            if (remaining.isEmpty()) {
                shoppingDao.softDeleteShoppingItem(cleanUid, itemId, now)
            } else {
                activeItemsById[itemId]?.let { parent ->
                    shoppingDao.upsertShoppingItem(
                        parent.copy(updatedAt = now, syncState = 1)
                    )
                }
            }
        }
        AppResult.Success(Unit)
    }

    override suspend fun addManualItem(
        uid: String,
        name: String,
        measure: String
    ): AppResult<Unit> = executeWithUid(uid = uid, inTransaction = true) { cleanUid ->
        val cleanName = name.trim()
        val nameKey = NameNormalizer.normalize(cleanName)
        if (cleanName.length !in 1..MAX_MANUAL_NAME_LENGTH || nameKey.isEmpty()) {
            return@executeWithUid AppResult.Error(AppError.Validation("Nama bahan wajib diisi (1–60 karakter)"))
        }
        val cleanMeasure = measure.trim()
        if (cleanMeasure.length > MAX_MANUAL_MEASURE_LENGTH) {
            return@executeWithUid AppResult.Error(AppError.Validation("Takaran terlalu panjang (maks 30 karakter)"))
        }
        val now = nowMillisProvider()
        val itemId = upsertOrReviveShoppingItem(
            uid = cleanUid,
            nameKey = nameKey,
            displayName = cleanName,
            now = now
        )
        shoppingDao.insertShoppingItemSource(
            ShoppingItemSourceEntity(
                id = idGenerator(),
                itemId = itemId,
                shoppingRecipeId = null,
                measureText = cleanMeasure,
                addedAt = now
            )
        )
        AppResult.Success(Unit)
    }

    override suspend fun toggleItemChecked(
        uid: String,
        itemId: String,
        isChecked: Boolean
    ): AppResult<Unit> = executeWithUid(uid = uid, inTransaction = false) { cleanUid ->
        val cleanItemId = itemId.trim()
        if (cleanItemId.isEmpty()) {
            return@executeWithUid AppResult.Error(AppError.Validation("ID item kosong"))
        }
        shoppingDao.updateItemChecked(
            uid = cleanUid,
            id = cleanItemId,
            isChecked = if (isChecked) 1 else 0,
            updatedAt = nowMillisProvider()
        )
        AppResult.Success(Unit)
    }

    override suspend fun deleteItem(uid: String, itemId: String): AppResult<Unit> =
        executeWithUid(uid = uid, inTransaction = true) { cleanUid ->
            val cleanItemId = itemId.trim()
            if (cleanItemId.isEmpty()) {
                return@executeWithUid AppResult.Error(AppError.Validation("ID item kosong"))
            }
            val now = nowMillisProvider()
            val sources = shoppingDao.getSourcesByItemId(cleanUid, cleanItemId)
            for (source in sources) {
                shoppingDao.deleteSourceById(cleanUid, source.id)
            }
            shoppingDao.softDeleteShoppingItem(cleanUid, cleanItemId, now)
            AppResult.Success(Unit)
        }

    private suspend fun executeWithUid(
        uid: String,
        inTransaction: Boolean,
        block: suspend (cleanUid: String) -> AppResult<Unit>
    ): AppResult<Unit> = withContext(dispatcherProvider.io) {
        val cleanUid = uid.trim()
        if (cleanUid.isEmpty()) {
            return@withContext AppResult.Error(AppError.Auth(ERROR_USER_NOT_FOUND))
        }
        try {
            val result = if (inTransaction) {
                runInTransaction { block(cleanUid) }
            } else {
                block(cleanUid)
            }
            if (result is AppResult.Success) {
                scheduleSyncPush()
            }
            result
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            AppResult.Error(AppError.Unknown(t))
        }
    }

    companion object {
        const val ALREADY_ADDED_CODE = "ALREADY_ADDED"
        private const val ERROR_USER_NOT_FOUND = "ERROR_USER_NOT_FOUND"
        private const val MAX_MANUAL_NAME_LENGTH = 60
        private const val MAX_MANUAL_MEASURE_LENGTH = 30
    }
}
