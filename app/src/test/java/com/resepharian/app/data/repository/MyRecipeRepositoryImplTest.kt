package com.resepharian.app.data.repository

import com.resepharian.app.core.common.AppError
import com.resepharian.app.core.common.AppResult
import com.resepharian.app.core.common.DispatcherProvider
import com.resepharian.app.data.local.dao.RecipeDao
import com.resepharian.app.data.local.dao.RecipeWithIngredients
import com.resepharian.app.data.local.entity.RecipeEntity
import com.resepharian.app.data.local.entity.RecipeIngredientEntity
import com.resepharian.app.domain.model.Ingredient
import com.resepharian.app.domain.model.Recipe
import com.resepharian.app.domain.model.RecipeSource
import com.resepharian.app.domain.model.UserProfile
import com.resepharian.app.domain.repository.AuthRepository
import com.resepharian.app.domain.usecase.DeleteMyRecipe
import com.resepharian.app.domain.usecase.ObserveMyRecipes
import com.resepharian.app.domain.usecase.SaveMyRecipe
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MyRecipeRepositoryImplTest {

    @Test
    fun `simpan resep baru menghasilkan kunci user uuid dengan nameKey normalisasi dan langkah digabung`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val env = TestEnvironment(dispatcher)
            env.now = 5_000L

            val result = env.saveMyRecipe(
                sampleRecipe(
                    title = "  Nasi Goreng Spesial  ",
                    ingredients = listOf(
                        Ingredient(
                            recipeKey = "",
                            position = 1,
                            name = "  Spring Onions  ",
                            nameKey = "",
                            measure = "2 batang"
                        ),
                        Ingredient(
                            recipeKey = "",
                            position = 2,
                            name = "Telur",
                            nameKey = "",
                            measure = "2 butir"
                        )
                    ),
                    instructions = listOf("Panaskan minyak.", "Tumis bahan hingga harum.")
                )
            )

            assertTrue(result is AppResult.Success)
            val saved = (result as AppResult.Success).data
            assertEquals("user:uuid-1", saved.recipeKey)
            assertEquals(RecipeSource.USER, saved.source)
            assertEquals("uid-a", saved.ownerUid)
            assertEquals("id", saved.originalLang)
            assertEquals("Nasi Goreng Spesial", saved.title)
            assertEquals("Nasi Goreng Spesial", saved.titleId)
            assertEquals(listOf("spring onion", "telur"), saved.ingredients.map { it.nameKey })

            val entity = env.recipeDao.rawRecipes["user:uuid-1"]
            assertEquals("Panaskan minyak.\nTumis bahan hingga harum.", entity?.instructions)
            assertEquals(1, entity?.syncState)
            assertEquals(0, entity?.isDeleted)
            assertEquals(5_000L, entity?.updatedAt)
        }

    @Test
    fun `resep USER milik uid lain tidak terbaca dan milik uid sendiri terbaca`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val env = TestEnvironment(dispatcher, initialUid = "uid-a")
        val saved = (env.saveMyRecipe(sampleRecipe()) as AppResult.Success).data

        assertEquals(1, env.observeMyRecipes().first().size)
        assertEquals(saved.recipeKey, env.observeMyRecipes.observeByKey(saved.recipeKey).first()?.recipeKey)

        env.uidFlow.value = "uid-b"
        assertTrue(env.observeMyRecipes().first().isEmpty())
        assertNull(env.observeMyRecipes.observeByKey(saved.recipeKey).first())

        val foreignUpdate = env.saveMyRecipe(saved.copy(title = "Bajak Resep"))
        assertEquals(AppResult.Error(AppError.NotFound), foreignUpdate)

        val foreignDelete = env.deleteMyRecipe(saved.recipeKey)
        assertEquals(AppResult.Error(AppError.NotFound), foreignDelete)
        assertEquals(0, env.recipeDao.rawRecipes[saved.recipeKey]?.isDeleted)
    }

    @Test
    fun `hapus resep menghasilkan soft delete dengan isDeleted 1 dan syncState 1`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val env = TestEnvironment(dispatcher)
        val saved = (env.saveMyRecipe(sampleRecipe()) as AppResult.Success).data

        env.now = 9_000L
        val deleteResult = env.deleteMyRecipe(saved.recipeKey)
        assertEquals(AppResult.Success(Unit), deleteResult)

        assertTrue(env.observeMyRecipes().first().isEmpty())
        assertNull(env.observeMyRecipes.observeByKey(saved.recipeKey).first())

        val entity = env.recipeDao.rawRecipes[saved.recipeKey]
        assertEquals(1, entity?.isDeleted)
        assertEquals(1, entity?.syncState)
        assertEquals(9_000L, entity?.updatedAt)
    }

    @Test
    fun `ubah resep dan validasi sebelum simpan serta penanganan uid null berjalan benar`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val env = TestEnvironment(dispatcher)

        val invalidSave = env.saveMyRecipe(sampleRecipe(title = "ab"))
        assertTrue(invalidSave is AppResult.Error)
        assertTrue((invalidSave as AppResult.Error).error is AppError.Validation)
        assertTrue(env.recipeDao.rawRecipes.isEmpty())

        val created = (env.saveMyRecipe(sampleRecipe(title = "Sup Ayam")) as AppResult.Success).data
        env.now = 4_000L
        val updated = env.saveMyRecipe(
            created.copy(
                title = "Sup Ayam Kampung",
                instructions = listOf("Didihkan air.", "Masukkan ayam dan bumbu.")
            )
        )
        assertTrue(updated is AppResult.Success)
        assertEquals("Sup Ayam Kampung", (updated as AppResult.Success).data.title)
        assertEquals(1, env.recipeDao.rawRecipes.size)
        assertEquals(4_000L, env.recipeDao.rawRecipes[created.recipeKey]?.updatedAt)

        env.uidFlow.value = null
        val saveNoUid = env.saveMyRecipe(sampleRecipe())
        val deleteNoUid = env.deleteMyRecipe(created.recipeKey)
        assertEquals(AppResult.Error(AppError.Auth("ERROR_USER_NOT_FOUND")), saveNoUid)
        assertEquals(AppResult.Error(AppError.Auth("ERROR_USER_NOT_FOUND")), deleteNoUid)
        assertTrue(env.observeMyRecipes().first().isEmpty())
    }

    private fun sampleRecipe(
        title: String = "Soto Ayam",
        ingredients: List<Ingredient> = listOf(
            Ingredient(
                recipeKey = "",
                position = 1,
                name = "Ayam",
                nameKey = "ayam",
                measure = "500 g"
            )
        ),
        instructions: List<String> = listOf("Rebus ayam hingga empuk.")
    ): Recipe = Recipe(
        recipeKey = "",
        source = RecipeSource.USER,
        title = title,
        originalLang = "id",
        instructions = instructions,
        ingredients = ingredients
    )

    private class TestEnvironment(
        dispatcher: CoroutineDispatcher,
        initialUid: String? = "uid-a"
    ) {
        var now = 1_000L
        private var idSeq = 0
        val uidFlow = MutableStateFlow(initialUid)
        val recipeDao = FakeRecipeDao()
        private val dispatcherProvider = object : DispatcherProvider {
            override val io: CoroutineDispatcher = dispatcher
            override val default: CoroutineDispatcher = dispatcher
            override val main: CoroutineDispatcher = dispatcher
        }
        val repository = MyRecipeRepositoryImpl(
            recipeDao = recipeDao,
            dispatcherProvider = dispatcherProvider,
            nowMillisProvider = { now },
            idGenerator = { "uuid-${++idSeq}" }
        )
        private val authRepository = FakeAuthRepo(uidFlow)
        val saveMyRecipe = SaveMyRecipe(repository, authRepository)
        val deleteMyRecipe = DeleteMyRecipe(repository, authRepository)
        val observeMyRecipes = ObserveMyRecipes(repository, authRepository)
    }

    private class FakeRecipeDao : RecipeDao {
        val rawRecipes = LinkedHashMap<String, RecipeEntity>()
        private val rawIngredients = LinkedHashMap<String, List<RecipeIngredientEntity>>()
        private val recipesFlow = MutableStateFlow<List<RecipeEntity>>(emptyList())
        private var nextIngredientId = 1L

        override suspend fun upsertRecipe(recipe: RecipeEntity) {
            rawRecipes[recipe.recipeKey] = recipe
            recipesFlow.value = rawRecipes.values.toList()
        }

        override suspend fun deleteIngredientsByRecipeKey(recipeKey: String) {
            rawIngredients.remove(recipeKey)
        }

        override suspend fun insertIngredients(ingredients: List<RecipeIngredientEntity>) {
            if (ingredients.isEmpty()) return
            val recipeKey = ingredients.first().recipeKey
            rawIngredients[recipeKey] = ingredients.map { ingredient ->
                if (ingredient.id == 0L) ingredient.copy(id = nextIngredientId++) else ingredient
            }
            recipesFlow.value = rawRecipes.values.toList()
        }

        override fun observeRecipeWithIngredients(
            recipeKey: String,
            uid: String
        ): Flow<RecipeWithIngredients?> = recipesFlow.map { list ->
            val entity = list.firstOrNull {
                it.recipeKey == recipeKey &&
                    it.isDeleted == 0 &&
                    (it.source == "API" || (it.source == "USER" && it.uid == uid && uid.isNotEmpty()))
            } ?: return@map null
            RecipeWithIngredients(
                recipe = entity,
                ingredients = rawIngredients[recipeKey].orEmpty().sortedBy { it.position }
            )
        }

        override suspend fun getRecipeByKey(recipeKey: String, uid: String): RecipeEntity? =
            rawRecipes[recipeKey]?.takeIf {
                it.isDeleted == 0 &&
                    (it.source == "API" || (it.source == "USER" && it.uid == uid && uid.isNotEmpty()))
            }

        override suspend fun getIngredientsByRecipeKey(recipeKey: String): List<RecipeIngredientEntity> =
            rawIngredients[recipeKey].orEmpty().sortedBy { it.position }

        override fun searchLocalByTitle(query: String, uid: String): Flow<List<RecipeEntity>> =
            flowOf(emptyList())

        override fun observeUserRecipes(uid: String): Flow<List<RecipeEntity>> =
            recipesFlow.map { list ->
                list.filter {
                    it.uid == uid && it.source == "USER" && it.isDeleted == 0
                }.sortedByDescending { it.updatedAt }
            }

        override suspend fun softDeleteUserRecipe(
            recipeKey: String,
            uid: String,
            updatedAt: Long
        ): Int {
            val existing = rawRecipes[recipeKey]?.takeIf {
                it.uid == uid && it.source == "USER"
            } ?: return 0
            rawRecipes[recipeKey] = existing.copy(
                isDeleted = 1,
                syncState = 1,
                updatedAt = updatedAt
            )
            recipesFlow.value = rawRecipes.values.toList()
            return 1
        }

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
