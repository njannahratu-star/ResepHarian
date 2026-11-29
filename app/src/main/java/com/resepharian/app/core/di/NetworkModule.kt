package com.resepharian.app.core.di

import com.resepharian.app.BuildConfig
import com.resepharian.app.data.remote.mealdb.MealDbApi
import com.squareup.moshi.Moshi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.ConnectionSpec
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

/**
 * Modul Hilt untuk menyediakan konfigurasi jaringan OkHttp, Moshi, Retrofit, dan [MealDbApi].
 */
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    private const val TIMEOUT_MILLIS = 15_000L

    @Provides
    @Singleton
    fun provideMoshi(): Moshi = createMoshi()

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient = createOkHttpClient(
        isDebug = BuildConfig.DEBUG,
        timeoutMillis = TIMEOUT_MILLIS,
        httpsOnly = true
    )

    @Provides
    @Singleton
    fun provideRetrofit(
        okHttpClient: OkHttpClient,
        moshi: Moshi
    ): Retrofit = createRetrofit(
        baseUrl = "https://www.themealdb.com/api/json/v1/${BuildConfig.MEALDB_API_KEY}/",
        okHttpClient = okHttpClient,
        moshi = moshi
    )

    @Provides
    @Singleton
    fun provideMealDbApi(retrofit: Retrofit): MealDbApi = retrofit.create(MealDbApi::class.java)

    internal fun createMoshi(): Moshi = Moshi.Builder().build()

    internal fun createOkHttpClient(
        isDebug: Boolean,
        timeoutMillis: Long = TIMEOUT_MILLIS,
        httpsOnly: Boolean = true
    ): OkHttpClient = OkHttpClient.Builder().apply {
        connectTimeout(timeoutMillis, TimeUnit.MILLISECONDS)
        readTimeout(timeoutMillis, TimeUnit.MILLISECONDS)
        writeTimeout(timeoutMillis, TimeUnit.MILLISECONDS)
        if (httpsOnly) {
            connectionSpecs(listOf(ConnectionSpec.MODERN_TLS, ConnectionSpec.COMPATIBLE_TLS))
        }
        if (isDebug) {
            addInterceptor(
                HttpLoggingInterceptor().apply {
                    level = HttpLoggingInterceptor.Level.BODY
                }
            )
        }
    }.build()

    internal fun createRetrofit(
        baseUrl: String,
        okHttpClient: OkHttpClient,
        moshi: Moshi
    ): Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
}
