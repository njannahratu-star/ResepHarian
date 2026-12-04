package com.resepharian.app.data.repository

import com.resepharian.app.core.common.AppError
import com.resepharian.app.core.common.AppResult
import com.resepharian.app.core.common.DispatcherProvider
import com.resepharian.app.core.util.ShoppingTextFormatter
import com.resepharian.app.data.local.dao.RecipeDao
import com.resepharian.app.data.local.dao.RecipeWithIngredients
import com.resepharian.app.data.local.dao.ShoppingDao
import com.resepharian.app.data.local.entity.RecipeEntity
import com.resepharian.app.data.local.entity.RecipeIngredientEntity
import com.resepharian.app.data.local.entity.ShoppingItemEntity
import com.resepharian.app.data.local.entity.ShoppingItemSourceEntity
import com.resepharian.app.data.local.entity.ShoppingRecipeEntity
import com.resepharian.app.domain.model.UserProfile
import com.resepharian.app.domain.repository.AuthRepository
import com.resepharian.app.domain.usecase.AddManualShoppingItem
import com.resepharian.app.domain.usecase.AddRecipeToShopping
import com.resepharian.app.domain.usecase.AddRecipeToShoppingResult
import com.resepharian.app.domain.usecase.DeleteShoppingItem
import com.resepharian.app.domain.usecase.RemoveRecipeFromShopping
import com.resepharian.app.domain.usecase.ToggleShoppingItem
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ShoppingRepositoryImplTest {

    @Test
    fun `bawang putih 2 siung dan 1 tsp dari dua resep digabung menjadi satu item tanpa dijumlahkan`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val env = createEnvironment(dispatcher = dispatcher)
            env.seedRecipe(
                recipeKey = "api:1",
                ingredients = listOf(
                    RecipeIngredientEntity(
                        recipeKey = "api:1",
                        position = 1,
                        name = "Garlic",
                        nameKey = "garlic",
                        nameId = "Bawang putih",
                        measure = "2 siung"
                    )
                )
            )
            env.seedRecipe(
                recipeKey = "api:2",
                ingredients = listOf(
                    RecipeIngredientEntity(
                        recipeKey = "api:2",
                        position = 1,
                        name = "garlics",
                        nameKey = "garlic",
                        nameId = "Bawang putih",
                        measure = "1 tsp"
                    )
                )
            )

            assertEquals(AddRecipeToShoppingResult.Added, env.addRecipe("api:1"))
            env.now = 2_000L
            assertEquals(AddRecipeToShoppingResult.Added, env.addRecipe("api:2"))

            val items = env.repository.observeShoppingItems("uid-a").first()
            assertEquals(1, items.size)
            val garlic = items.first()
            assertEquals("garlic", garlic.nameKey)
            assertEquals("Bawang putih", garlic.displayName)
            assertEquals(2, garlic.sources.size)
            assertEquals("2 siung + 1 tsp", ShoppingTextFormatter.formatMeasures(garlic.sources))
            assertEquals("Bawang putih: 2 siung + 1 tsp", ShoppingTextFormatter.formatItemLine(garlic))
        }

    @Test
    fun `takaran kosong diformat menjadi secukupnya dan urutan mengikuti addedAt`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val env = createEnvironment(dispatcher = dispatcher)
        env.seedRecipe(
            recipeKey = "api:10",
            ingredients = listOf(
                RecipeIngredientEntity(
                    recipeKey = "api:10",
                    position = 1,
                    name = "Salt",
                    nameKey = "salt",
                    nameId = "Garam",
                    measure = "   "
                )
            )
        )

        assertEquals(AddRecipeToShoppingResult.Added, env.addRecipe("api:10"))

        val items = env.repository.observeShoppingItems("uid-a").first()
        assertEquals(1, items.size)
        assertEquals("secukupnya", ShoppingTextFormatter.formatMeasures(items.first().sources))

        val customSources = listOf(
            com.resepharian.app.domain.model.ShoppingItemSource(
                id = "s2",
                itemId = "i1",
                measureText = "1 cup",
                addedAt = 200L
            ),
            com.resepharian.app.domain.model.ShoppingItemSource(
                id = "s1",
                itemId = "i1",
                measureText = "1 cup",
                addedAt = 100L
            ),
            com.resepharian.app.domain.model.ShoppingItemSource(
                id = "s3",
                itemId = "i1",
                measureText = "",
                addedAt = 300L
            )
        )
        assertEquals(
            "1 cup + 1 cup + secukupnya",
            ShoppingTextFormatter.formatMeasures(customSources)
        )
    }

    @Test
    fun `resep yang sama ditambahkan dua kali mengembalikan AlreadyAdded tanpa duplikat`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val env = createEnvironment(dispatcher = dispatcher)
            env.seedRecipe(
                recipeKey = "api:99",
                ingredients = listOf(
                    RecipeIngredientEntity(
                        recipeKey = "api:99",
                        position = 1,
                        name = "Chicken",
                        nameKey = "chicken",
                        measure = "500 g"
                    )
                )
            )

            assertEquals(AddRecipeToShoppingResult.Added, env.addRecipe("api:99"))
            assertEquals(AddRecipeToShoppingResult.AlreadyAdded, env.addRecipe("api:99"))

            val recipes = env.repository.observeShoppingRecipes("uid-a").first()
            val items = env.repository.observeShoppingItems("uid-a").first()
            assertEquals(1, recipes.size)
            assertEquals(1, items.size)
            assertEquals(1, items.first().sources.size)
        }

    @Test
    fun `dua bahan bernama sama dalam satu resep menjadi satu item dengan dua takaran`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val env = createEnvironment(dispatcher = dispatcher)
        env.seedRecipe(
            recipeKey = "api:50",
            ingredients = listOf(
                RecipeIngredientEntity(
                    recipeKey = "api:50",
                    position = 1,
                    name = "Spring Onions",
                    nameKey = "spring onion",
                    nameId = "Daun bawang",
                    measure = "2 tbsp"
                ),
                RecipeIngredientEntity(
                    recipeKey = "api:50",
                    position = 2,
                    name = "Scallions",
                    nameKey = "spring onion",
                    nameId = "Daun bawang",
                    measure = "1 ikat"
                )
            )
        )

        assertEquals(AddRecipeToShoppingResult.Added, env.addRecipe("api:50"))

        val items = env.repository.observeShoppingItems("uid-a").first()
        assertEquals(1, items.size)
        val item = items.first()
        assertEquals("spring onion", item.nameKey)
        assertEquals(2, item.sources.size)
        assertEquals("2 tbsp + 1 ikat", ShoppingTextFormatter.formatMeasures(item.sources))
    }

    @Test
    fun `tombstone shopping_item dan shopping_recipe dihidupkan kembali dengan syncState 1 dan multiplier diskalakan`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val env = createEnvironment(dispatcher = dispatcher)
            env.seedRecipe(
                recipeKey = "api:77",
                ingredients = listOf(
                    RecipeIngredientEntity(
                        recipeKey = "api:77",
                        position = 1,
                        name = "Egg",
                        nameKey = "egg",
                        measure = "2"
                    )
                )
            )
            env.shoppingDao.upsertShoppingRecipe(
                ShoppingRecipeEntity(
                    id = "sr-old",
                    uid = "uid-a",
                    recipeKey = "api:77",
                    multiplier = 1.0,
                    addedAt = 100L,
                    updatedAt = 200L,
                    isDeleted = 1,
                    syncState = 0
                )
            )
            env.shoppingDao.upsertShoppingItem(
                ShoppingItemEntity(
                    id = "item-old",
                    uid = "uid-a",
                    nameKey = "egg",
                    displayName = "Telur",
                    isChecked = 1,
                    createdAt = 100L,
                    updatedAt = 200L,
                    isDeleted = 1,
                    syncState = 0
                )
            )

            env.now = 9_000L
            val result = env.addRecipe("api:77", multiplier = 1.5)
            assertEquals(AddRecipeToShoppingResult.Added, result)

            val revivedRecipe = env.shoppingDao.getShoppingRecipeIncludingDeleted("uid-a", "api:77")
            assertEquals("sr-old", revivedRecipe?.id)
            assertEquals(0, revivedRecipe?.isDeleted)
            assertEquals(1, revivedRecipe?.syncState)
            assertEquals(1.5, revivedRecipe?.multiplier ?: 0.0, 0.001)

            val revivedItem = env.shoppingDao.getShoppingItemIncludingDeleted("uid-a", "egg")
            assertEquals("item-old", revivedItem?.id)
            assertEquals(0, revivedItem?.isDeleted)
            assertEquals(0, revivedItem?.isChecked)
            assertEquals(1, revivedItem?.syncState)
            assertEquals(9_000L, revivedItem?.updatedAt)

            val items = env.repository.observeShoppingItems("uid-a").first()
            assertEquals("3", ShoppingTextFormatter.formatMeasures(items.first().sources))
        }

    @Test
    fun `saat uid null tidak melempar exception dan data uid lain terisolasi`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val env = createEnvironment(dispatcher = dispatcher, initialUid = null)
        env.seedRecipe(
            recipeKey = "api:1",
            ingredients = listOf(
                RecipeIngredientEntity(
                    recipeKey = "api:1",
                    position = 1,
                    name = "Sugar",
                    nameKey = "sugar",
                    measure = "1 tbsp"
                )
            )
        )

        val nullUidResult = env.addRecipe("api:1")
        assertTrue(nullUidResult is AddRecipeToShoppingResult.Failure)
        assertEquals(
            AppError.Auth("ERROR_USER_NOT_FOUND"),
            (nullUidResult as AddRecipeToShoppingResult.Failure).error
        )

        env.uidFlow.value = "uid-a"
        assertEquals(AddRecipeToShoppingResult.Added, env.addRecipe("api:1"))
        assertEquals(1, env.repository.observeShoppingItems("uid-a").first().size)
        assertTrue(env.repository.observeShoppingItems("uid-b").first().isEmpty())
    }

    @Test
    fun `hapus resep hanya menghapus takaran resep itu dan takaran resep lain tetap ada`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val env = createEnvironment(dispatcher = dispatcher)
        env.seedRecipe(
            recipeKey = "api:1",
            ingredients = listOf(
                RecipeIngredientEntity(
                    recipeKey = "api:1",
                    position = 1,
                    name = "Garlic",
                    nameKey = "garlic",
                    nameId = "Bawang putih",
                    measure = "2 siung"
                ),
                RecipeIngredientEntity(
                    recipeKey = "api:1",
                    position = 2,
                    name = "Chili",
                    nameKey = "chili",
                    nameId = "Cabai",
                    measure = "3 buah"
                )
            )
        )
        env.seedRecipe(
            recipeKey = "api:2",
            ingredients = listOf(
                RecipeIngredientEntity(
                    recipeKey = "api:2",
                    position = 1,
                    name = "Garlic",
                    nameKey = "garlic",
                    nameId = "Bawang putih",
                    measure = "1 tsp"
                )
            )
        )

        assertEquals(AddRecipeToShoppingResult.Added, env.addRecipe("api:1"))
        env.now = 2_000L
        assertEquals(AddRecipeToShoppingResult.Added, env.addRecipe("api:2"))

        val sr1 = env.repository.observeShoppingRecipes("uid-a").first()
            .first { it.recipeKey == "api:1" }
        env.now = 3_000L
        assertEquals(AppResult.Success(Unit), env.removeRecipe(sr1.id))

        val items = env.repository.observeShoppingItems("uid-a").first()
        assertEquals(1, items.size)
        val garlic = items.first()
        assertEquals("garlic", garlic.nameKey)
        assertEquals("1 tsp", ShoppingTextFormatter.formatMeasures(garlic.sources))

        val chiliTombstone = env.shoppingDao.getShoppingItemIncludingDeleted("uid-a", "chili")
        assertEquals(1, chiliTombstone?.isDeleted)
        assertEquals(1, chiliTombstone?.syncState)
        assertEquals(3_000L, chiliTombstone?.updatedAt)
    }

    @Test
    fun `item yang masih punya sumber manual tetap ada setelah resep dihapus`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val env = createEnvironment(dispatcher = dispatcher)
        env.seedRecipe(
            recipeKey = "api:1",
            ingredients = listOf(
                RecipeIngredientEntity(
                    recipeKey = "api:1",
                    position = 1,
                    name = "Salt",
                    nameKey = "salt",
                    nameId = "Garam",
                    measure = "1 sdt"
                )
            )
        )

        assertEquals(AddRecipeToShoppingResult.Added, env.addRecipe("api:1"))
        env.now = 2_000L
        assertEquals(AppResult.Success(Unit), env.addManual("Salt", "1 bungkus"))

        val sr1 = env.repository.observeShoppingRecipes("uid-a").first().first()
        env.now = 3_000L
        assertEquals(AppResult.Success(Unit), env.removeRecipe(sr1.id))

        val items = env.repository.observeShoppingItems("uid-a").first()
        assertEquals(1, items.size)
        val salt = items.first()
        assertEquals(1, salt.sources.size)
        assertTrue(salt.sources.first().isManual)
        assertEquals("1 bungkus", ShoppingTextFormatter.formatMeasures(salt.sources))
        val saltEntity = env.shoppingDao.getShoppingItemIncludingDeleted("uid-a", "salt")
        assertEquals(0, saltEntity?.isDeleted)
        assertEquals(1, saltEntity?.syncState)
        assertEquals(3_000L, saltEntity?.updatedAt)
    }

    @Test
    fun `item manual dengan nama sama dengan item resep digabung dan tidak membuat item baru`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val env = createEnvironment(dispatcher = dispatcher)
            env.seedRecipe(
                recipeKey = "api:1",
                ingredients = listOf(
                    RecipeIngredientEntity(
                        recipeKey = "api:1",
                        position = 1,
                        name = "Tomatoes",
                        nameKey = "tomato",
                        nameId = "Tomato",
                        measure = "2 buah"
                    )
                )
            )

            assertEquals(AddRecipeToShoppingResult.Added, env.addRecipe("api:1"))
            env.now = 2_000L
            assertEquals(AppResult.Success(Unit), env.addManual("  tomato ", "500 g"))

            val items = env.repository.observeShoppingItems("uid-a").first()
            assertEquals(1, items.size)
            val tomato = items.first()
            assertEquals(2, tomato.sources.size)
            assertEquals("2 buah + 500 g", ShoppingTextFormatter.formatMeasures(tomato.sources))
        }

    @Test
    fun `nama kosong atau lebih dari 60 karakter serta takaran di atas 30 karakter ditolak`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val env = createEnvironment(dispatcher = dispatcher)

            val emptyName = env.addManual("   ", "1 kg")
            assertTrue(emptyName is AppResult.Error)
            assertTrue((emptyName as AppResult.Error).error is AppError.Validation)

            val longName = env.addManual("a".repeat(61), "1 kg")
            assertTrue(longName is AppResult.Error)
            assertTrue((longName as AppResult.Error).error is AppError.Validation)

            val longMeasure = env.addManual("Gula", "b".repeat(31))
            assertTrue(longMeasure is AppResult.Error)
            assertTrue((longMeasure as AppResult.Error).error is AppError.Validation)

            assertTrue(env.repository.observeShoppingItems("uid-a").first().isEmpty())

            assertEquals(
                AppResult.Success(Unit),
                env.addManual("a".repeat(60), "b".repeat(30))
            )
            assertEquals(1, env.repository.observeShoppingItems("uid-a").first().size)
        }

    @Test
    fun `hapus item menghapus semua sumbernya dan menandai item sebagai tombstone serta toggle centang bekerja`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val env = createEnvironment(dispatcher = dispatcher)
            assertEquals(AppResult.Success(Unit), env.addManual("Minyak", "1 liter"))
            env.now = 2_000L
            assertEquals(AppResult.Success(Unit), env.addManual("Minyak", "500 ml"))

            val item = env.repository.observeShoppingItems("uid-a").first().first()
            assertEquals(2, item.sources.size)

            env.now = 3_000L
            assertEquals(AppResult.Success(Unit), env.toggleItem(item.id, true))
            assertTrue(env.repository.observeShoppingItems("uid-a").first().first().isChecked)

            env.now = 4_000L
            assertEquals(AppResult.Success(Unit), env.deleteItem(item.id))

            assertTrue(env.repository.observeShoppingItems("uid-a").first().isEmpty())
            assertTrue(env.shoppingDao.getSourcesByItemId("uid-a", item.id).isEmpty())
            val tombstone = env.shoppingDao.getShoppingItemIncludingDeleted("uid-a", item.nameKey)
            assertEquals(1, tombstone?.isDeleted)
            assertEquals(1, tombstone?.syncState)
            assertEquals(4_000L, tombstone?.updatedAt)
        }

    @Test
    fun `saat uid null seluruh use case kelola belanja gagal tanpa crash`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val env = createEnvironment(dispatcher = dispatcher, initialUid = null)

        val expected = AppResult.Error(AppError.Auth("ERROR_USER_NOT_FOUND"))
        assertEquals(expected, env.removeRecipe("sr-1"))
        assertEquals(expected, env.toggleItem("item-1", true))
        assertEquals(expected, env.deleteItem("item-1"))
        assertEquals(expected, env.addManual("Garam", "1 sdt"))
    }

    private fun createEnvironment(
        dispatcher: CoroutineDispatcher,
        initialUid: String? = "uid-a"
    ): TestEnvironment = TestEnvironment(dispatcher, initialUid)

    private class TestEnvironment(
        dispatcher: CoroutineDispatcher,
        initialUid: String?
    ) {
        var now = 1_000L
        private var idSeq = 0
        val uidFlow = MutableStateFlow(initialUid)
        val recipeDao = FakeRecipeDaoForShopping()
        val shoppingDao = FakeShoppingDao()
        private val dispatcherProvider = object : DispatcherProvider {
            override val io: CoroutineDispatcher = dispatcher
            override val default: CoroutineDispatcher = dispatcher
            override val main: CoroutineDispatcher = dispatcher
        }
        val repository = ShoppingRepositoryImpl(
            shoppingDao = shoppingDao,
            recipeDao = recipeDao,
            dispatcherProvider = dispatcherProvider,
            runInTransaction = { block -> block() },
            nowMillisProvider = { now },
            idGenerator = { "id-${++idSeq}" }
        )
        val authRepo = FakeAuthRepo(uidFlow)
        val addRecipe = AddRecipeToShopping(repository, authRepo)
        val removeRecipe = RemoveRecipeFromShopping(repository, authRepo)
        val toggleItem = ToggleShoppingItem(repository, authRepo)
        val deleteItem = DeleteShoppingItem(repository, authRepo)
        val addManual = AddManualShoppingItem(repository, authRepo)

        fun seedRecipe(recipeKey: String, ingredients: List<RecipeIngredientEntity>) {
            recipeDao.recipes[recipeKey] = RecipeEntity(
                recipeKey = recipeKey,
                source = "API",
                externalId = recipeKey.removePrefix("api:"),
                ownerUid = null,
                title = "Resep $recipeKey",
                originalLang = "en",
                instructions = "Cook",
                uid = null,
                updatedAt = now
            )
            recipeDao.ingredients[recipeKey] = ingredients
        }
    }

    private class FakeShoppingDao : ShoppingDao {
        private val shoppingRecipes = LinkedHashMap<String, ShoppingRecipeEntity>()
        private val shoppingItems = LinkedHashMap<String, ShoppingItemEntity>()
        private val sources = LinkedHashMap<String, ShoppingItemSourceEntity>()

        private val recipesFlow = MutableStateFlow<List<ShoppingRecipeEntity>>(emptyList())
        private val itemsFlow = MutableStateFlow<List<ShoppingItemEntity>>(emptyList())
        private val sourcesFlow = MutableStateFlow<List<ShoppingItemSourceEntity>>(emptyList())

        override fun observeShoppingRecipes(uid: String): Flow<List<ShoppingRecipeEntity>> =
            recipesFlow.map { list -> list.filter { it.uid == uid && it.isDeleted == 0 } }

        override suspend fun getShoppingRecipeByRecipeKey(
            uid: String,
            recipeKey: String
        ): ShoppingRecipeEntity? = shoppingRecipes.values.firstOrNull {
            it.uid == uid && it.recipeKey == recipeKey && it.isDeleted == 0
        }

        override suspend fun getShoppingRecipeIncludingDeleted(
            uid: String,
            recipeKey: String
        ): ShoppingRecipeEntity? = shoppingRecipes.values.firstOrNull {
            it.uid == uid && it.recipeKey == recipeKey
        }

        override suspend fun insertShoppingRecipe(recipe: ShoppingRecipeEntity) {
            upsertShoppingRecipe(recipe)
        }

        override suspend fun upsertShoppingRecipe(recipe: ShoppingRecipeEntity) {
            shoppingRecipes[recipe.id] = recipe
            recipesFlow.value = shoppingRecipes.values.toList()
        }

        override suspend fun softDeleteShoppingRecipe(uid: String, id: String, updatedAt: Long): Int {
            val existing = shoppingRecipes[id]?.takeIf { it.uid == uid } ?: return 0
            shoppingRecipes[id] = existing.copy(isDeleted = 1, syncState = 1, updatedAt = updatedAt)
            recipesFlow.value = shoppingRecipes.values.toList()
            return 1
        }

        override suspend fun deleteShoppingRecipeById(uid: String, id: String): Int = 0
        override suspend fun getPendingSyncShoppingRecipes(uid: String): List<ShoppingRecipeEntity> =
            emptyList()

        override suspend fun markShoppingRecipeSynced(uid: String, id: String, updatedAt: Long): Int = 0
        override suspend fun markShoppingRecipeSyncedWithTimestamp(
            uid: String,
            id: String,
            expectedUpdatedAt: Long,
            serverUpdatedAt: Long
        ): Int = 0
        override suspend fun purgeShoppingRecipeTombstones(uid: String): Int = 0

        override fun observeShoppingItems(uid: String): Flow<List<ShoppingItemEntity>> =
            itemsFlow.map { list -> list.filter { it.uid == uid && it.isDeleted == 0 } }

        override suspend fun getShoppingItemByNameKey(
            uid: String,
            nameKey: String
        ): ShoppingItemEntity? = shoppingItems.values.firstOrNull {
            it.uid == uid && it.nameKey == nameKey && it.isDeleted == 0
        }

        override suspend fun getShoppingItemIncludingDeleted(
            uid: String,
            nameKey: String
        ): ShoppingItemEntity? = shoppingItems.values.firstOrNull {
            it.uid == uid && it.nameKey == nameKey
        }

        override suspend fun insertShoppingItem(item: ShoppingItemEntity) {
            upsertShoppingItem(item)
        }

        override suspend fun upsertShoppingItem(item: ShoppingItemEntity) {
            shoppingItems[item.id] = item
            itemsFlow.value = shoppingItems.values.toList()
        }

        override suspend fun updateItemChecked(
            uid: String,
            id: String,
            isChecked: Int,
            updatedAt: Long
        ): Int {
            val existing = shoppingItems[id]?.takeIf { it.uid == uid && it.isDeleted == 0 }
                ?: return 0
            shoppingItems[id] = existing.copy(
                isChecked = isChecked,
                updatedAt = updatedAt,
                syncState = 1
            )
            itemsFlow.value = shoppingItems.values.toList()
            return 1
        }

        override suspend fun softDeleteShoppingItem(uid: String, id: String, updatedAt: Long): Int {
            val existing = shoppingItems[id]?.takeIf { it.uid == uid } ?: return 0
            shoppingItems[id] = existing.copy(
                isDeleted = 1,
                syncState = 1,
                updatedAt = updatedAt
            )
            itemsFlow.value = shoppingItems.values.toList()
            return 1
        }
        override suspend fun getPendingSyncShoppingItems(uid: String): List<ShoppingItemEntity> =
            emptyList()

        override suspend fun markShoppingItemSynced(uid: String, id: String, updatedAt: Long): Int = 0
        override suspend fun markShoppingItemSyncedWithTimestamp(
            uid: String,
            id: String,
            expectedUpdatedAt: Long,
            serverUpdatedAt: Long
        ): Int = 0
        override suspend fun purgeShoppingItemTombstones(uid: String): Int = 0

        override fun observeSourcesForUser(uid: String): Flow<List<ShoppingItemSourceEntity>> =
            sourcesFlow.map { list ->
                list.filter { src ->
                    val item = shoppingItems[src.itemId]
                    item != null && item.uid == uid && item.isDeleted == 0
                }.sortedBy { it.addedAt }
            }

        override suspend fun getSourcesByItemId(
            uid: String,
            itemId: String
        ): List<ShoppingItemSourceEntity> = sources.values.filter {
            it.itemId == itemId &&
                shoppingItems[itemId]?.uid == uid &&
                shoppingItems[itemId]?.isDeleted == 0
        }

        override suspend fun getSourcesByShoppingRecipeId(
            uid: String,
            shoppingRecipeId: String
        ): List<ShoppingItemSourceEntity> = sources.values.filter {
            it.shoppingRecipeId == shoppingRecipeId &&
                shoppingItems[it.itemId]?.uid == uid &&
                shoppingItems[it.itemId]?.isDeleted == 0
        }

        override suspend fun insertShoppingItemSource(source: ShoppingItemSourceEntity) {
            sources[source.id] = source
            sourcesFlow.value = sources.values.toList()
        }

        override suspend fun deleteSourcesByShoppingRecipeId(
            uid: String,
            shoppingRecipeId: String
        ): Int {
            val toRemove = sources.values.filter { src ->
                src.shoppingRecipeId == shoppingRecipeId && shoppingItems[src.itemId]?.uid == uid
            }.map { it.id }
            toRemove.forEach { sources.remove(it) }
            if (toRemove.isNotEmpty()) {
                sourcesFlow.value = sources.values.toList()
            }
            return toRemove.size
        }

        override suspend fun deleteSourceById(uid: String, sourceId: String): Int {
            val existing = sources[sourceId] ?: return 0
            if (shoppingItems[existing.itemId]?.uid != uid) return 0
            sources.remove(sourceId)
            sourcesFlow.value = sources.values.toList()
            return 1
        }
        override suspend fun deleteAllSourcesByUid(uid: String): Int = 0
        override suspend fun deleteAllShoppingItemsByUid(uid: String): Int = 0
        override suspend fun deleteAllShoppingRecipesByUid(uid: String): Int = 0
    }

    private class FakeRecipeDaoForShopping : RecipeDao {
        val recipes = mutableMapOf<String, RecipeEntity>()
        val ingredients = mutableMapOf<String, List<RecipeIngredientEntity>>()

        override suspend fun upsertRecipe(recipe: RecipeEntity) {
            recipes[recipe.recipeKey] = recipe
        }

        override suspend fun deleteIngredientsByRecipeKey(recipeKey: String) {}
        override suspend fun insertIngredients(ingredients: List<RecipeIngredientEntity>) {}
        override fun observeRecipeWithIngredients(
            recipeKey: String,
            uid: String
        ): Flow<RecipeWithIngredients?> = flowOf(null)

        override suspend fun getRecipeByKey(recipeKey: String, uid: String): RecipeEntity? =
            recipes[recipeKey]?.takeIf { it.isDeleted == 0 && (it.source == "API" || it.uid == uid) }

        override suspend fun getIngredientsByRecipeKey(recipeKey: String): List<RecipeIngredientEntity> =
            ingredients[recipeKey].orEmpty().sortedBy { it.position }

        override fun searchLocalByTitle(query: String, uid: String): Flow<List<RecipeEntity>> =
            flowOf(emptyList())

        override fun observeUserRecipes(uid: String): Flow<List<RecipeEntity>> = flowOf(emptyList())
        override suspend fun softDeleteUserRecipe(recipeKey: String, uid: String, updatedAt: Long): Int = 0
        override suspend fun deleteExpiredApiCache(expireBeforeMillis: Long): Int = 0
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

    private class FakeAuthRepo(override val currentUid: Flow<String?>) : AuthRepository {
        override val currentUser: Flow<UserProfile?> = flowOf(null)
        override suspend fun signInWithEmail(email: String, password: String): com.resepharian.app.core.common.AppResult<UserProfile> =
            com.resepharian.app.core.common.AppResult.Error(AppError.NotFound)

        override suspend fun registerWithEmail(
            displayName: String,
            email: String,
            password: String
        ): com.resepharian.app.core.common.AppResult<UserProfile> =
            com.resepharian.app.core.common.AppResult.Error(AppError.NotFound)

        override suspend fun signInWithGoogle(idToken: String): com.resepharian.app.core.common.AppResult<UserProfile> =
            com.resepharian.app.core.common.AppResult.Error(AppError.NotFound)

        override suspend fun sendPasswordReset(email: String) =
            com.resepharian.app.core.common.AppResult.Success(Unit)

        override suspend fun signOut() = com.resepharian.app.core.common.AppResult.Success(Unit)
        override suspend fun reauthenticateWithEmail(email: String, password: String) =
            com.resepharian.app.core.common.AppResult.Success(Unit)

        override suspend fun reauthenticateWithGoogle(idToken: String) =
            com.resepharian.app.core.common.AppResult.Success(Unit)

        override suspend fun deleteRemoteUserData(uid: String) =
            com.resepharian.app.core.common.AppResult.Success(Unit)

        override suspend fun clearLocalUserData(uid: String) =
            com.resepharian.app.core.common.AppResult.Success(Unit)

        override suspend fun deleteAccount() = com.resepharian.app.core.common.AppResult.Success(Unit)
        override suspend fun getSignInProviders(): Set<String> = emptySet()
    }
}
