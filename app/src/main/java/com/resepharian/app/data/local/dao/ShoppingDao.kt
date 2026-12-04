package com.resepharian.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.resepharian.app.data.local.entity.ShoppingItemEntity
import com.resepharian.app.data.local.entity.ShoppingItemSourceEntity
import com.resepharian.app.data.local.entity.ShoppingRecipeEntity
import kotlinx.coroutines.flow.Flow

/**
 * DAO untuk akses tabel `shopping_recipe`, `shopping_item`, dan `shopping_item_source`.
 */
@Dao
interface ShoppingDao {

    // --- shopping_recipe ---

    @Query(
        """
        SELECT * FROM shopping_recipe
        WHERE uid = :uid AND isDeleted = 0
        ORDER BY addedAt DESC
        """
    )
    fun observeShoppingRecipes(uid: String): Flow<List<ShoppingRecipeEntity>>

    @Query(
        """
        SELECT * FROM shopping_recipe
        WHERE uid = :uid AND recipeKey = :recipeKey AND isDeleted = 0
        LIMIT 1
        """
    )
    suspend fun getShoppingRecipeByRecipeKey(
        uid: String,
        recipeKey: String
    ): ShoppingRecipeEntity?

    @Query(
        """
        SELECT * FROM shopping_recipe
        WHERE uid = :uid AND recipeKey = :recipeKey
        LIMIT 1
        """
    )
    suspend fun getShoppingRecipeIncludingDeleted(
        uid: String,
        recipeKey: String
    ): ShoppingRecipeEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertShoppingRecipe(recipe: ShoppingRecipeEntity)

    @Upsert
    suspend fun upsertShoppingRecipe(recipe: ShoppingRecipeEntity)

    @Query(
        """
        UPDATE shopping_recipe
        SET isDeleted = 1, syncState = 1, updatedAt = :updatedAt
        WHERE uid = :uid AND id = :id
        """
    )
    suspend fun softDeleteShoppingRecipe(
        uid: String,
        id: String,
        updatedAt: Long
    ): Int

    @Query("DELETE FROM shopping_recipe WHERE uid = :uid AND id = :id")
    suspend fun deleteShoppingRecipeById(uid: String, id: String): Int

    @Query(
        """
        SELECT * FROM shopping_recipe
        WHERE uid = :uid AND syncState = 1
        """
    )
    suspend fun getPendingSyncShoppingRecipes(uid: String): List<ShoppingRecipeEntity>

    @Query(
        """
        UPDATE shopping_recipe
        SET syncState = 0
        WHERE uid = :uid AND id = :id AND updatedAt = :updatedAt
        """
    )
    suspend fun markShoppingRecipeSynced(
        uid: String,
        id: String,
        updatedAt: Long
    ): Int

    @Query(
        """
        UPDATE shopping_recipe
        SET syncState = 0, updatedAt = :serverUpdatedAt
        WHERE uid = :uid AND id = :id AND updatedAt = :expectedUpdatedAt AND syncState = 1
        """
    )
    suspend fun markShoppingRecipeSyncedWithTimestamp(
        uid: String,
        id: String,
        expectedUpdatedAt: Long,
        serverUpdatedAt: Long
    ): Int

    @Query(
        """
        DELETE FROM shopping_recipe
        WHERE uid = :uid AND isDeleted = 1 AND syncState = 0
        """
    )
    suspend fun purgeShoppingRecipeTombstones(uid: String): Int

    // --- shopping_item ---

    @Query(
        """
        SELECT * FROM shopping_item
        WHERE uid = :uid AND isDeleted = 0
        ORDER BY createdAt ASC
        """
    )
    fun observeShoppingItems(uid: String): Flow<List<ShoppingItemEntity>>

    @Query(
        """
        SELECT * FROM shopping_item
        WHERE uid = :uid AND nameKey = :nameKey AND isDeleted = 0
        LIMIT 1
        """
    )
    suspend fun getShoppingItemByNameKey(
        uid: String,
        nameKey: String
    ): ShoppingItemEntity?

    @Query(
        """
        SELECT * FROM shopping_item
        WHERE uid = :uid AND nameKey = :nameKey
        LIMIT 1
        """
    )
    suspend fun getShoppingItemIncludingDeleted(
        uid: String,
        nameKey: String
    ): ShoppingItemEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertShoppingItem(item: ShoppingItemEntity)

    @Upsert
    suspend fun upsertShoppingItem(item: ShoppingItemEntity)

    @Query(
        """
        UPDATE shopping_item
        SET isChecked = :isChecked, syncState = 1, updatedAt = :updatedAt
        WHERE uid = :uid AND id = :id AND isDeleted = 0
        """
    )
    suspend fun updateItemChecked(
        uid: String,
        id: String,
        isChecked: Int,
        updatedAt: Long
    ): Int

    @Query(
        """
        UPDATE shopping_item
        SET isDeleted = 1, syncState = 1, updatedAt = :updatedAt
        WHERE uid = :uid AND id = :id
        """
    )
    suspend fun softDeleteShoppingItem(
        uid: String,
        id: String,
        updatedAt: Long
    ): Int

    @Query(
        """
        SELECT * FROM shopping_item
        WHERE uid = :uid AND syncState = 1
        """
    )
    suspend fun getPendingSyncShoppingItems(uid: String): List<ShoppingItemEntity>

    @Query(
        """
        UPDATE shopping_item
        SET syncState = 0
        WHERE uid = :uid AND id = :id AND updatedAt = :updatedAt
        """
    )
    suspend fun markShoppingItemSynced(
        uid: String,
        id: String,
        updatedAt: Long
    ): Int

    @Query(
        """
        UPDATE shopping_item
        SET syncState = 0, updatedAt = :serverUpdatedAt
        WHERE uid = :uid AND id = :id AND updatedAt = :expectedUpdatedAt AND syncState = 1
        """
    )
    suspend fun markShoppingItemSyncedWithTimestamp(
        uid: String,
        id: String,
        expectedUpdatedAt: Long,
        serverUpdatedAt: Long
    ): Int

    @Query(
        """
        DELETE FROM shopping_item
        WHERE uid = :uid AND isDeleted = 1 AND syncState = 0
        """
    )
    suspend fun purgeShoppingItemTombstones(uid: String): Int

    // --- shopping_item_source (difilter lewat shopping_item.uid) ---

    @Query(
        """
        SELECT s.* FROM shopping_item_source s
        INNER JOIN shopping_item i ON s.itemId = i.id
        WHERE i.uid = :uid AND i.isDeleted = 0
        ORDER BY s.addedAt ASC
        """
    )
    fun observeSourcesForUser(uid: String): Flow<List<ShoppingItemSourceEntity>>

    @Query(
        """
        SELECT s.* FROM shopping_item_source s
        INNER JOIN shopping_item i ON s.itemId = i.id
        WHERE s.itemId = :itemId AND i.uid = :uid AND i.isDeleted = 0
        ORDER BY s.addedAt ASC
        """
    )
    suspend fun getSourcesByItemId(
        uid: String,
        itemId: String
    ): List<ShoppingItemSourceEntity>

    @Query(
        """
        SELECT s.* FROM shopping_item_source s
        INNER JOIN shopping_item i ON s.itemId = i.id
        WHERE s.shoppingRecipeId = :shoppingRecipeId AND i.uid = :uid AND i.isDeleted = 0
        ORDER BY s.addedAt ASC
        """
    )
    suspend fun getSourcesByShoppingRecipeId(
        uid: String,
        shoppingRecipeId: String
    ): List<ShoppingItemSourceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShoppingItemSource(source: ShoppingItemSourceEntity)

    @Query(
        """
        DELETE FROM shopping_item_source
        WHERE shoppingRecipeId = :shoppingRecipeId
          AND itemId IN (SELECT id FROM shopping_item WHERE uid = :uid)
        """
    )
    suspend fun deleteSourcesByShoppingRecipeId(
        uid: String,
        shoppingRecipeId: String
    ): Int

    @Query(
        """
        DELETE FROM shopping_item_source
        WHERE id = :sourceId
          AND itemId IN (SELECT id FROM shopping_item WHERE uid = :uid)
        """
    )
    suspend fun deleteSourceById(uid: String, sourceId: String): Int

    @Query(
        """
        DELETE FROM shopping_item_source
        WHERE itemId IN (SELECT id FROM shopping_item WHERE uid = :uid)
        """
    )
    suspend fun deleteAllSourcesByUid(uid: String): Int

    @Query("DELETE FROM shopping_item WHERE uid = :uid")
    suspend fun deleteAllShoppingItemsByUid(uid: String): Int

    @Query("DELETE FROM shopping_recipe WHERE uid = :uid")
    suspend fun deleteAllShoppingRecipesByUid(uid: String): Int
}
