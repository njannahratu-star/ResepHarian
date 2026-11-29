package com.resepharian.app

import android.app.Application
import com.resepharian.app.core.common.DispatcherProvider
import com.resepharian.app.domain.repository.RecipeRepository
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Kelas [Application] utama untuk inisialisasi dependency injection Hilt dan pembersihan cache awal.
 */
@HiltAndroidApp
class ResepHarianApp : Application() {

    @Inject
    lateinit var recipeRepository: RecipeRepository

    @Inject
    lateinit var dispatcherProvider: DispatcherProvider

    private var applicationScope: CoroutineScope? = null

    override fun onCreate() {
        super.onCreate()
        val scope = CoroutineScope(SupervisorJob() + dispatcherProvider.io)
        applicationScope = scope
        scope.launch {
            recipeRepository.clearExpiredCache(System.currentTimeMillis())
        }
    }
}
