package com.resepharian.app.core.di

import com.resepharian.app.data.translation.IdentityQueryTranslator
import com.resepharian.app.domain.QueryTranslator
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Modul Hilt untuk menyediakan binding komponen terjemahan.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class TranslationModule {

    @Binds
    @Singleton
    abstract fun bindQueryTranslator(
        impl: IdentityQueryTranslator
    ): QueryTranslator
}
