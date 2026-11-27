package com.resepharian.app.data.local.dao

import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.resepharian.app.data.local.AppDatabase
import com.resepharian.app.data.local.entity.FavoriteEntity
import com.resepharian.app.data.local.entity.RecipeEntity
import com.resepharian.app.data.local.entity.RecipeIngredientEntity
import com.resepharian.app.data.local.entity.ShoppingItemEntity
import com.resepharian.app.data.local.entity.ShoppingItemSourceEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DaoIntegrationTest {

    private lateinit var database: AppDatabase
    private lateinit var recipeDao: RecipeDao
    private lateinit var favoriteDao: FavoriteDao
    private lateinit var shoppingDao: ShoppingDao

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java
        )
            .allowMainThreadQueries()
            .build()
        recipeDao = database.recipeDao()
        favoriteDao = database.favoriteDao()
        shoppingDao = database.shoppingDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test(expected = SQLiteConstraintException::class)
    fun `insert_shopping_item_dengan_uid_dan_nameKey_sama_gagal_karena_UNIQUE`(): Unit = runBlocking {
        val first = ShoppingItemEntity(
            id = "item-1",
            uid = "user-1",
            nameKey = "garlic",
            displayName = "Bawang Putih",
            isChecked = 0,
            createdAt = 1000L,
            updatedAt = 1000L,
            isDeleted = 0,
            syncState = 0
        )
        val duplicate = ShoppingItemEntity(
            id = "item-2",
            uid = "user-1",
            nameKey = "garlic",
            displayName = "Bawang Putih Duplikat",
            isChecked = 0,
            createdAt = 2000L,
            updatedAt = 2000L,
            isDeleted = 0,
            syncState = 0
        )

        shoppingDao.insertShoppingItem(first)
        shoppingDao.insertShoppingItem(duplicate)
    }

    @Test
    fun `menghapus_recipe_menghapus_recipe_ingredient_secara_CASCADE`() = runBlocking {
        val recipe = RecipeEntity(
            recipeKey = "api:52772",
            source = "API",
            externalId = "52772",
            title = "Teriyaki Chicken",
            originalLang = "en",
            instructions = "Cook chicken",
            fetchedAt = 1000L,
            updatedAt = 1000L
        )
        val ingredients = listOf(
            RecipeIngredientEntity(
                recipeKey = "api:52772",
                position = 1,
                name = "Chicken",
                nameKey = "chicken",
                measure = "500g"
            ),
            RecipeIngredientEntity(
                recipeKey = "api:52772",
                position = 2,
                name = "Soy Sauce",
                nameKey = "soy sauce",
                measure = "2 tbsp"
            )
        )

        recipeDao.upsertRecipeWithIngredients(recipe, ingredients)
        assertEquals(2, recipeDao.getIngredientsByRecipeKey("api:52772").size)

        val deletedCount = recipeDao.deleteRecipeByKey("api:52772")
        assertEquals(1, deletedCount)
        assertTrue(recipeDao.getIngredientsByRecipeKey("api:52772").isEmpty())
    }

    @Test
    fun `query_data_pengguna_tidak_mengembalikan_baris_isDeleted_satu_dan_uid_lain`() = runBlocking {
        val apiRecipe = RecipeEntity(
            recipeKey = "api:1",
            source = "API",
            externalId = "1",
            title = "Soto Ayam",
            originalLang = "en",
            instructions = "Rebus ayam",
            fetchedAt = 1000L,
            updatedAt = 1000L
        )
        val userAVisibleRecipe = RecipeEntity(
            recipeKey = "user:a-1",
            source = "USER",
            ownerUid = "user-a",
            uid = "user-a",
            title = "Nasi Goreng A",
            originalLang = "id",
            instructions = "Goreng nasi",
            updatedAt = 1000L,
            isDeleted = 0
        )
        val userADeletedRecipe = RecipeEntity(
            recipeKey = "user:a-2",
            source = "USER",
            ownerUid = "user-a",
            uid = "user-a",
            title = "Nasi Goreng Terhapus",
            originalLang = "id",
            instructions = "Goreng nasi",
            updatedAt = 1000L,
            isDeleted = 1
        )
        val userBRecipe = RecipeEntity(
            recipeKey = "user:b-1",
            source = "USER",
            ownerUid = "user-b",
            uid = "user-b",
            title = "Bakso B",
            originalLang = "id",
            instructions = "Rebus bakso",
            updatedAt = 1000L,
            isDeleted = 0
        )

        recipeDao.upsertRecipe(apiRecipe)
        recipeDao.upsertRecipe(userAVisibleRecipe)
        recipeDao.upsertRecipe(userADeletedRecipe)
        recipeDao.upsertRecipe(userBRecipe)

        val userARecipes = recipeDao.observeUserRecipes("user-a").first()
        assertEquals(listOf("user:a-1"), userARecipes.map { it.recipeKey })
        assertNull(recipeDao.getRecipeByKey("user:a-2", "user-a"))
        assertNull(recipeDao.getRecipeByKey("user:b-1", "user-a"))
        assertNotNull(recipeDao.getRecipeByKey("api:1", "user-a"))

        favoriteDao.upsert(
            FavoriteEntity(
                uid = "user-a",
                recipeKey = "api:1",
                createdAt = 1000L,
                updatedAt = 1000L,
                isDeleted = 0
            )
        )
        favoriteDao.upsert(
            FavoriteEntity(
                uid = "user-a",
                recipeKey = "user:a-1",
                createdAt = 2000L,
                updatedAt = 2000L,
                isDeleted = 1
            )
        )
        favoriteDao.upsert(
            FavoriteEntity(
                uid = "user-b",
                recipeKey = "user:b-1",
                createdAt = 3000L,
                updatedAt = 3000L,
                isDeleted = 0
            )
        )

        val userAFavorites = favoriteDao.observeFavorites("user-a").first()
        assertEquals(listOf("api:1"), userAFavorites.map { it.recipeKey })

        val itemAVisible = ShoppingItemEntity(
            id = "item-a-1",
            uid = "user-a",
            nameKey = "onion",
            displayName = "Bawang Merah",
            createdAt = 1000L,
            updatedAt = 1000L,
            isDeleted = 0
        )
        val itemADeleted = ShoppingItemEntity(
            id = "item-a-2",
            uid = "user-a",
            nameKey = "salt",
            displayName = "Garam",
            createdAt = 1000L,
            updatedAt = 1000L,
            isDeleted = 1
        )
        val itemB = ShoppingItemEntity(
            id = "item-b-1",
            uid = "user-b",
            nameKey = "onion",
            displayName = "Bawang Merah B",
            createdAt = 1000L,
            updatedAt = 1000L,
            isDeleted = 0
        )
        shoppingDao.insertShoppingItem(itemAVisible)
        shoppingDao.insertShoppingItem(itemADeleted)
        shoppingDao.insertShoppingItem(itemB)

        shoppingDao.insertShoppingItemSource(
            ShoppingItemSourceEntity(
                id = "src-a-1",
                itemId = "item-a-1",
                shoppingRecipeId = null,
                measureText = "2 siung",
                addedAt = 1000L
            )
        )
        shoppingDao.insertShoppingItemSource(
            ShoppingItemSourceEntity(
                id = "src-a-2",
                itemId = "item-a-2",
                shoppingRecipeId = null,
                measureText = "1 sdt",
                addedAt = 1000L
            )
        )
        shoppingDao.insertShoppingItemSource(
            ShoppingItemSourceEntity(
                id = "src-b-1",
                itemId = "item-b-1",
                shoppingRecipeId = null,
                measureText = "5 siung",
                addedAt = 1000L
            )
        )

        val userAItems = shoppingDao.observeShoppingItems("user-a").first()
        assertEquals(listOf("item-a-1"), userAItems.map { it.id })

        val userASources = shoppingDao.observeSourcesForUser("user-a").first()
        assertEquals(listOf("src-a-1"), userASources.map { it.id })
    }

    @Test
    fun `hapus_cache_API_kedaluwarsa_tidak_menghapus_resep_favorit`() = runBlocking {
        val expiredNonFav = RecipeEntity(
            recipeKey = "api:old-non-fav",
            source = "API",
            externalId = "old-non-fav",
            title = "Old Non Fav",
            originalLang = "en",
            instructions = "Step 1",
            fetchedAt = 1000L,
            updatedAt = 1000L
        )
        val expiredFav = RecipeEntity(
            recipeKey = "api:old-fav",
            source = "API",
            externalId = "old-fav",
            title = "Old Fav",
            originalLang = "en",
            instructions = "Step 1",
            fetchedAt = 1000L,
            updatedAt = 1000L
        )
        val freshNonFav = RecipeEntity(
            recipeKey = "api:fresh",
            source = "API",
            externalId = "fresh",
            title = "Fresh",
            originalLang = "en",
            instructions = "Step 1",
            fetchedAt = 9000L,
            updatedAt = 9000L
        )

        recipeDao.upsertRecipe(expiredNonFav)
        recipeDao.upsertRecipe(expiredFav)
        recipeDao.upsertRecipe(freshNonFav)
        favoriteDao.upsert(
            FavoriteEntity(
                uid = "user-a",
                recipeKey = "api:old-fav",
                createdAt = 1000L,
                updatedAt = 1000L
            )
        )

        val deletedCount = recipeDao.deleteExpiredApiCache(expireBeforeMillis = 5000L)
        assertEquals(1, deletedCount)
        assertNull(recipeDao.getRecipeByKey("api:old-non-fav", "user-a"))
        assertNotNull(recipeDao.getRecipeByKey("api:old-fav", "user-a"))
        assertNotNull(recipeDao.getRecipeByKey("api:fresh", "user-a"))
    }
}
