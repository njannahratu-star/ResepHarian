package com.resepharian.app.core.di

import android.content.Context
import androidx.work.WorkManager
import com.resepharian.app.data.remote.firebase.FirebaseFirestoreDataSource
import com.resepharian.app.data.remote.firebase.FirestoreDataSource
import com.resepharian.app.data.sync.SyncManager
import com.resepharian.app.data.sync.SyncManagerImpl
import com.resepharian.app.data.sync.SyncScheduler
import com.resepharian.app.data.sync.WorkManagerSyncScheduler
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Modul Hilt untuk binding [FirestoreDataSource], [SyncManager], [SyncScheduler], dan [WorkManager].
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class SyncModule {

    @Binds
    @Singleton
    abstract fun bindFirestoreDataSource(impl: FirebaseFirestoreDataSource): FirestoreDataSource

    @Binds
    @Singleton
    abstract fun bindSyncManager(impl: SyncManagerImpl): SyncManager

    @Binds
    @Singleton
    abstract fun bindSyncScheduler(impl: WorkManagerSyncScheduler): SyncScheduler

    companion object {

        @Provides
        @Singleton
        fun provideWorkManager(
            @ApplicationContext context: Context
        ): WorkManager = WorkManager.getInstance(context)
    }
}
