package com.resepharian.app.data.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.ListenableWorker
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.Operation
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkManager
import androidx.work.WorkRequest
import androidx.work.WorkerParameters
import com.resepharian.app.core.common.AppError
import com.resepharian.app.core.common.AppResult
import com.resepharian.app.core.common.DispatcherProvider
import com.resepharian.app.data.local.dao.FavoriteDao
import com.resepharian.app.data.local.dao.RecipeDao
import com.resepharian.app.data.local.dao.ShoppingDao
import com.resepharian.app.data.local.entity.FavoriteEntity
import com.resepharian.app.data.remote.firebase.FavoriteRemotePayload
import com.resepharian.app.data.remote.firebase.FirestoreDataSource
import com.resepharian.app.data.remote.firebase.RecipeRemotePayload
import com.resepharian.app.data.remote.firebase.ShoppingItemRemotePayload
import com.resepharian.app.data.remote.firebase.ShoppingRecipeRemotePayload
import com.resepharian.app.domain.model.UserProfile
import com.resepharian.app.domain.repository.AuthRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit
import javax.inject.Provider

@OptIn(ExperimentalCoroutinesApi::class)
class SyncWorkerAndSchedulerTest {

    @Test
    fun `scheduleImmediatePush memakai constraint jaringan terhubung backoff eksponensial dan unique work`() {
        val workManager = mockk<WorkManager>()
        val requestSlot = slot<OneTimeWorkRequest>()
        every {
            workManager.enqueueUniqueWork(
                SyncWorker.ONE_TIME_WORK_NAME,
                ExistingWorkPolicy.APPEND_OR_REPLACE,
                capture(requestSlot)
            )
        } returns mockk<Operation>(relaxed = true)

        val scheduler = WorkManagerSyncScheduler(Provider { workManager })
        scheduler.scheduleImmediatePush()

        verify(exactly = 1) {
            workManager.enqueueUniqueWork(
                SyncWorker.ONE_TIME_WORK_NAME,
                ExistingWorkPolicy.APPEND_OR_REPLACE,
                any<OneTimeWorkRequest>()
            )
        }
        val spec = requestSlot.captured.workSpec
        assertEquals(NetworkType.CONNECTED, spec.constraints.requiredNetworkType)
        assertEquals(BackoffPolicy.EXPONENTIAL, spec.backoffPolicy)
        assertEquals(WorkRequest.MIN_BACKOFF_MILLIS, spec.backoffDelayDuration)
    }

    @Test
    fun `schedulePeriodicSync memakai interval 6 jam constraint jaringan terhubung dan backoff eksponensial`() {
        val workManager = mockk<WorkManager>()
        val requestSlot = slot<PeriodicWorkRequest>()
        every {
            workManager.enqueueUniquePeriodicWork(
                SyncWorker.PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                capture(requestSlot)
            )
        } returns mockk<Operation>(relaxed = true)

        val scheduler = WorkManagerSyncScheduler(Provider { workManager })
        scheduler.schedulePeriodicSync()

        verify(exactly = 1) {
            workManager.enqueueUniquePeriodicWork(
                SyncWorker.PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                any<PeriodicWorkRequest>()
            )
        }
        val spec = requestSlot.captured.workSpec
        assertEquals(TimeUnit.HOURS.toMillis(6L), spec.intervalDuration)
        assertEquals(NetworkType.CONNECTED, spec.constraints.requiredNetworkType)
        assertEquals(BackoffPolicy.EXPONENTIAL, spec.backoffPolicy)
        assertEquals(WorkRequest.MIN_BACKOFF_MILLIS, spec.backoffDelayDuration)
    }

    @Test
    fun `SyncWorker memetakan hasil error sementara ke retry dan error permanen ke failure`() {
        val worker = SyncWorker(
            appContext = mockk<Context>(relaxed = true),
            workerParams = mockk<WorkerParameters>(relaxed = true),
            syncManager = object : SyncManager {
                override suspend fun pushPendingChanges(): AppResult<SyncPushResult> =
                    AppResult.Success(SyncPushResult())
            }
        )

        assertEquals(
            ListenableWorker.Result.success(),
            worker.mapResultToWorkResult(AppResult.Success(SyncPushResult()))
        )
        assertEquals(
            ListenableWorker.Result.retry(),
            worker.mapResultToWorkResult(AppResult.Error(AppError.Network))
        )
        assertEquals(
            ListenableWorker.Result.retry(),
            worker.mapResultToWorkResult(AppResult.Error(AppError.Timeout))
        )
        assertEquals(
            ListenableWorker.Result.retry(),
            worker.mapResultToWorkResult(AppResult.Error(AppError.Server(503)))
        )
        assertEquals(
            ListenableWorker.Result.retry(),
            worker.mapResultToWorkResult(AppResult.Error(AppError.Unknown(RuntimeException("err"))))
        )
        assertEquals(
            ListenableWorker.Result.failure(),
            worker.mapResultToWorkResult(AppResult.Error(AppError.Auth("PERMISSION_DENIED")))
        )
        assertEquals(
            ListenableWorker.Result.failure(),
            worker.mapResultToWorkResult(AppResult.Error(AppError.Validation("invalid")))
        )
        assertEquals(
            ListenableWorker.Result.failure(),
            worker.mapResultToWorkResult(AppResult.Error(AppError.NotFound))
        )
    }

    @Test
    fun `pushPendingChanges mengembalikan hasil kosong tanpa memanggil DAO saat uid kosong`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val favoriteDao = mockk<FavoriteDao>(relaxed = true)
        val recipeDao = mockk<RecipeDao>(relaxed = true)
        val shoppingDao = mockk<ShoppingDao>(relaxed = true)
        val firestoreDataSource = mockk<FirestoreDataSource>(relaxed = true)

        val syncManager = SyncManagerImpl(
            authRepository = stubAuthRepository(flowOf("   ")),
            favoriteDao = favoriteDao,
            recipeDao = recipeDao,
            shoppingDao = shoppingDao,
            firestoreDataSource = firestoreDataSource,
            dispatcherProvider = testDispatcherProvider(dispatcher),
            timeoutMillis = 5_000L,
            maxRetries = 2,
            retryDelayMillis = 0L
        )

        val result = syncManager.pushPendingChanges()

        assertEquals(AppResult.Success(SyncPushResult()), result)
        coVerify(exactly = 0) { favoriteDao.getPendingSync(any()) }
        coVerify(exactly = 0) { recipeDao.getPendingSync(any()) }
        coVerify(exactly = 0) { shoppingDao.getPendingSyncShoppingRecipes(any()) }
        coVerify(exactly = 0) { shoppingDao.getPendingSyncShoppingItems(any()) }
        coVerify(exactly = 0) { firestoreDataSource.pushFavorite(any(), any()) }
    }

    @Test
    fun `error non-retryable tidak diulang dan dipetakan ke AppError Unknown`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val favoriteDao = mockk<FavoriteDao>(relaxed = true)
        val recipeDao = mockk<RecipeDao>(relaxed = true)
        val shoppingDao = mockk<ShoppingDao>(relaxed = true)

        coEvery { recipeDao.getPendingSync("uid-a") } returns emptyList()
        coEvery { favoriteDao.getPendingSync("uid-a") } returns listOf(
            FavoriteEntity(
                uid = "uid-a",
                recipeKey = "api:1",
                createdAt = 100L,
                updatedAt = 200L,
                isDeleted = 0,
                syncState = 1
            )
        )
        coEvery { recipeDao.getRecipeByKey("api:1", "uid-a") } returns null

        val nonRetryable = IllegalStateException("Field updatedAt server tidak tersedia")

        var callCount = 0
        val firestore = object : FirestoreDataSource {
            override suspend fun pushFavorite(uid: String, payload: FavoriteRemotePayload): Long {
                callCount++
                throw nonRetryable
            }

            override suspend fun pushRecipe(uid: String, payload: RecipeRemotePayload): Long = 0L
            override suspend fun pushShoppingRecipe(
                uid: String,
                payload: ShoppingRecipeRemotePayload
            ): Long = 0L

            override suspend fun pushShoppingItem(
                uid: String,
                payload: ShoppingItemRemotePayload
            ): Long = 0L
        }

        val syncManager = SyncManagerImpl(
            authRepository = stubAuthRepository(flowOf("uid-a")),
            favoriteDao = favoriteDao,
            recipeDao = recipeDao,
            shoppingDao = shoppingDao,
            firestoreDataSource = firestore,
            dispatcherProvider = testDispatcherProvider(dispatcher),
            timeoutMillis = 5_000L,
            maxRetries = 2,
            retryDelayMillis = 0L
        )

        val result = syncManager.pushPendingChanges()

        assertEquals(1, callCount)
        assertTrue(result is AppResult.Error)
        val error = (result as AppResult.Error).error
        assertTrue(error is AppError.Unknown)
        assertEquals(
            "Field updatedAt server tidak tersedia",
            (error as AppError.Unknown).cause?.message
        )
    }

    private fun testDispatcherProvider(dispatcher: CoroutineDispatcher): DispatcherProvider =
        object : DispatcherProvider {
            override val io: CoroutineDispatcher = dispatcher
            override val default: CoroutineDispatcher = dispatcher
            override val main: CoroutineDispatcher = dispatcher
        }

    private fun stubAuthRepository(uidFlow: Flow<String?>): AuthRepository =
        object : AuthRepository {
            override val currentUid: Flow<String?> = uidFlow
            override val currentUser: Flow<UserProfile?> = flowOf(null)
            override suspend fun signInWithEmail(email: String, password: String): AppResult<UserProfile> =
                AppResult.Error(AppError.NotFound)

            override suspend fun registerWithEmail(
                displayName: String,
                email: String,
                password: String
            ): AppResult<UserProfile> = AppResult.Error(AppError.NotFound)

            override suspend fun signInWithGoogle(idToken: String): AppResult<UserProfile> =
                AppResult.Error(AppError.NotFound)

            override suspend fun sendPasswordReset(email: String): AppResult<Unit> =
                AppResult.Success(Unit)

            override suspend fun signOut(): AppResult<Unit> = AppResult.Success(Unit)

            override suspend fun reauthenticateWithEmail(
                email: String,
                password: String
            ): AppResult<Unit> = AppResult.Success(Unit)

            override suspend fun reauthenticateWithGoogle(idToken: String): AppResult<Unit> =
                AppResult.Success(Unit)

            override suspend fun deleteRemoteUserData(uid: String): AppResult<Unit> =
                AppResult.Success(Unit)

            override suspend fun clearLocalUserData(uid: String): AppResult<Unit> =
                AppResult.Success(Unit)

            override suspend fun deleteAccount(): AppResult<Unit> = AppResult.Success(Unit)

            override suspend fun getSignInProviders(): Set<String> = emptySet()
        }
}
