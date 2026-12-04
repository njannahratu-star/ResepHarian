package com.resepharian.app

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.resepharian.app.core.common.DispatcherProvider
import com.resepharian.app.core.util.ConnectivityObserver
import com.resepharian.app.data.sync.SyncScheduler
import com.resepharian.app.domain.repository.RecipeRepository
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Kelas [Application] utama untuk inisialisasi Hilt, WorkManager, penjadwalan sinkronisasi,
 * dan pembersihan cache awal.
 */
@HiltAndroidApp
class ResepHarianApp : Application(), Configuration.Provider {

    @Inject
    lateinit var recipeRepository: RecipeRepository

    @Inject
    lateinit var dispatcherProvider: DispatcherProvider

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var syncScheduler: SyncScheduler

    @Inject
    lateinit var connectivityObserver: ConnectivityObserver

    private var applicationScope: CoroutineScope? = null

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        syncScheduler.schedulePeriodicSync()
        syncScheduler.scheduleImmediatePush()
        val scope = CoroutineScope(SupervisorJob() + dispatcherProvider.io)
        applicationScope = scope
        scope.launch {
            recipeRepository.clearExpiredCache(System.currentTimeMillis())
        }
        scope.launch {
            connectivityObserver.isOnline
                .filter { it }
                .collect {
                    syncScheduler.scheduleImmediatePush()
                }
        }
    }
}
