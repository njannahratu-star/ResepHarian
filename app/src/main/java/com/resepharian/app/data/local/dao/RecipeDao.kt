package com.resepharian.app.data.local.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Upsert
import com.resepharian.app.data.local.entity.RecipeEntity
import com.resepharian.app.data.local.entity.RecipeIngredientEntity
import kotlinx.coroutines.flow.Flow

/**
 * Proyeksi relasi antara [RecipeEntity] dan daftar [RecipeIngredientEntity] miliknya.
 */
data class RecipeWithIngredients(
    @Embedded
    val recipe: RecipeEntity,
    @Relation(
        parentColumn = "recipeKey",
        entityColumn = "recipeKey"
    )
    val ingredients: List<RecipeIngredientEntity>
)

/**
 * DAO untuk akses tabel `recipe` dan `recipe_ingredient`.
 */
@Dao
interface RecipeDao {

    @Upsert
    suspend fun upsertRecipe(recipe: RecipeEntity)

    @Query("DELETE FROM recipe_ingredient WHERE recipeKey = :recipeKey")
    suspend fun deleteIngredientsByRecipeKey(recipeKey: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIngredients(ingredients: List<RecipeIngredientEntity>)

    /**
     * Menyimpan atau memperbarui resep beserta seluruh bahannya secara atomik dalam satu transaksi.
     */
    @Transaction
    suspend fun upsertRecipeWithIngredients(
        recipe: RecipeEntity,
        ingredients: List<RecipeIngredientEntity>
    ) {
        upsertRecipe(recipe)
        deleteIngredientsByRecipeKey(recipe.recipeKey)
        if (ingredients.isNotEmpty()) {
            insertIngredients(ingredients)
        }
    }

    @Transaction
    @Query(
        """
        SELECT * FROM recipe
        WHERE recipeKey = :recipeKey
          AND isDeleted = 0
          AND (source = 'API' OR (source = 'USER' AND uid = :uid AND :uid != ''))
        LIMIT 1
        """
    )
    fun observeRecipeWithIngredients(
        recipeKey: String,
        uid: String
    ): Flow<RecipeWithIngredients?>

    @Query(
        """
        SELECT * FROM recipe
        WHERE recipeKey = :recipeKey
          AND isDeleted = 0
          AND (source = 'API' OR (source = 'USER' AND uid = :uid AND :uid != ''))
        LIMIT 1
        """
    )
    suspend fun getRecipeByKey(recipeKey: String, uid: String): RecipeEntity?

    @Query(
        """
        SELECT * FROM recipe_ingredient
        WHERE recipeKey = :recipeKey
        ORDER BY position ASC
        """
    )
    suspend fun getIngredientsByRecipeKey(recipeKey: String): List<RecipeIngredientEntity>

    @Query(
        """
        SELECT * FROM recipe
        WHERE isDeleted = 0
          AND (source = 'API' OR uid = :uid)
          AND (title LIKE '%' || :query || '%' OR titleId LIKE '%' || :query || '%')
        ORDER BY updatedAt DESC
        """
    )
    fun searchLocalByTitle(query: String, uid: String): Flow<List<RecipeEntity>>

    @Query(
        """
        SELECT * FROM recipe
        WHERE uid = :uid
          AND source = 'USER'
          AND isDeleted = 0
        ORDER BY updatedAt DESC
        """
    )
    fun observeUserRecipes(uid: String): Flow<List<RecipeEntity>>

    @Query(
        """
        UPDATE recipe
        SET isDeleted = 1, syncState = 1, updatedAt = :updatedAt
        WHERE recipeKey = :recipeKey AND uid = :uid AND source = 'USER'
        """
    )
    suspend fun softDeleteUserRecipe(
        recipeKey: String,
        uid: String,
        updatedAt: Long
    ): Int

    /**
     * Menghapus cache resep API yang bukan favorit dan belum dipakai di daftar belanja
     * apabila [RecipeEntity.fetchedAt] lebih lama dari [expireBeforeMillis] (BR-10).
     */
    @Query(
        """
        DELETE FROM recipe
        WHERE source = 'API'
          AND fetchedAt IS NOT NULL
          AND fetchedAt < :expireBeforeMillis
          AND recipeKey NOT IN (
              SELECT recipeKey FROM favorite
          )
          AND recipeKey NOT IN (
              SELECT recipeKey FROM shopping_recipe
          )
        """
    )
    suspend fun deleteExpiredApiCache(expireBeforeMillis: Long): Int

    @Query("DELETE FROM recipe WHERE recipeKey = :recipeKey")
    suspend fun deleteRecipeByKey(recipeKey: String): Int

    @Query(
        """
        SELECT * FROM recipe
        WHERE uid = :uid AND syncState = 1
        """
    )
    suspend fun getPendingSync(uid: String): List<RecipeEntity>

    @Query(
        """
        UPDATE recipe
        SET syncState = 0
        WHERE uid = :uid AND recipeKey = :recipeKey AND updatedAt = :updatedAt
        """
    )
    suspend fun markSynced(
        uid: String,
        recipeKey: String,
        updatedAt: Long
    ): Int

    @Query(
        """
        UPDATE recipe
        SET syncState = 0, updatedAt = :serverUpdatedAt
        WHERE uid = :uid AND recipeKey = :recipeKey AND updatedAt = :expectedUpdatedAt AND syncState = 1
        """
    )
    suspend fun markSyncedWithTimestamp(
        uid: String,
        recipeKey: String,
        expectedUpdatedAt: Long,
        serverUpdatedAt: Long
    ): Int

    @Query(
        """
        DELETE FROM recipe
        WHERE uid = :uid
          AND isDeleted = 1
          AND syncState = 0
          AND recipeKey NOT IN (SELECT recipeKey FROM favorite)
          AND recipeKey NOT IN (SELECT recipeKey FROM shopping_recipe)
        """
    )
    suspend fun purgeTombstones(uid: String): Int

    @Query("DELETE FROM recipe WHERE uid = :uid AND source = 'USER'")
    suspend fun deleteAllUserRecipesByUid(uid: String): Int
}
