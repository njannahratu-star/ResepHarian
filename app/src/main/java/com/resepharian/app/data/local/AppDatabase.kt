package com.resepharian.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.resepharian.app.data.local.dao.FavoriteDao
import com.resepharian.app.data.local.dao.RecipeDao
import com.resepharian.app.data.local.dao.ShoppingDao
import com.resepharian.app.data.local.dao.TranslationCacheDao
import com.resepharian.app.data.local.entity.FavoriteEntity
import com.resepharian.app.data.local.entity.RecipeEntity
import com.resepharian.app.data.local.entity.RecipeIngredientEntity
import com.resepharian.app.data.local.entity.ShoppingItemEntity
import com.resepharian.app.data.local.entity.ShoppingItemSourceEntity
import com.resepharian.app.data.local.entity.ShoppingRecipeEntity
import com.resepharian.app.data.local.entity.TranslationCacheEntity

/**
 * Database Room utama aplikasi ResepHarian.
 */
@Database(
    entities = [
        RecipeEntity::class,
        RecipeIngredientEntity::class,
        FavoriteEntity::class,
        ShoppingRecipeEntity::class,
        ShoppingItemEntity::class,
        ShoppingItemSourceEntity::class,
        TranslationCacheEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun recipeDao(): RecipeDao

    abstract fun favoriteDao(): FavoriteDao

    abstract fun shoppingDao(): ShoppingDao

    abstract fun translationCacheDao(): TranslationCacheDao

    companion object {
        const val DATABASE_NAME = "resepharian.db"
    }
}
