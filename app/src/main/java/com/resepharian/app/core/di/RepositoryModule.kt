package com.resepharian.app.core.di

import com.resepharian.app.data.repository.FavoriteRepositoryImpl
import com.resepharian.app.data.repository.MyRecipeRepositoryImpl
import com.resepharian.app.data.repository.RecipeRepositoryImpl
import com.resepharian.app.data.repository.ShoppingRepositoryImpl
import com.resepharian.app.domain.repository.FavoriteRepository
import com.resepharian.app.domain.repository.MyRecipeRepository
import com.resepharian.app.domain.repository.RecipeRepository
import com.resepharian.app.domain.repository.ShoppingRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Modul Hilt untuk mengikat implementasi repository ke kontrak pada lapisan domain.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindRecipeRepository(impl: RecipeRepositoryImpl): RecipeRepository

    @Binds
    @Singleton
    abstract fun bindFavoriteRepository(impl: FavoriteRepositoryImpl): FavoriteRepository

    @Binds
    @Singleton
    abstract fun bindShoppingRepository(impl: ShoppingRepositoryImpl): ShoppingRepository

    @Binds
    @Singleton
    abstract fun bindMyRecipeRepository(impl: MyRecipeRepositoryImpl): MyRecipeRepository
}
