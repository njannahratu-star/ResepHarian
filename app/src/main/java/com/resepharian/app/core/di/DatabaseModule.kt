package com.resepharian.app.core.di

import android.content.Context
import androidx.room.Room
import com.resepharian.app.data.local.AppDatabase
import com.resepharian.app.data.local.dao.FavoriteDao
import com.resepharian.app.data.local.dao.RecipeDao
import com.resepharian.app.data.local.dao.ShoppingDao
import com.resepharian.app.data.local.dao.TranslationCacheDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Modul Hilt untuk menyediakan instance [AppDatabase] dan seluruh DAO aplikasi.
 */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideAppDatabase(
        @ApplicationContext context: Context
    ): AppDatabase = Room.databaseBuilder(
        context,
        AppDatabase::class.java,
        AppDatabase.DATABASE_NAME
    ).build()

    @Provides
    fun provideRecipeDao(database: AppDatabase): RecipeDao = database.recipeDao()

    @Provides
    fun provideFavoriteDao(database: AppDatabase): FavoriteDao = database.favoriteDao()

    @Provides
    fun provideShoppingDao(database: AppDatabase): ShoppingDao = database.shoppingDao()

    @Provides
    fun provideTranslationCacheDao(
        database: AppDatabase
    ): TranslationCacheDao = database.translationCacheDao()
}
