package com.resepharian.app.feature.settings

import app.cash.turbine.test
import com.resepharian.app.BuildConfig
import com.resepharian.app.R
import com.resepharian.app.core.common.AppError
import com.resepharian.app.core.common.AppResult
import com.resepharian.app.core.common.DispatcherProvider
import com.resepharian.app.domain.model.UserProfile
import com.resepharian.app.domain.repository.AuthRepository
import com.resepharian.app.domain.usecase.DeleteAccountUseCase
import com.resepharian.app.domain.usecase.LogoutUseCase
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AboutAndProfileUtilsTest {

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `url privasi kosong atau spasi saja dinormalkan menjadi null`() {
        assertNull(normalizePrivacyPolicyUrl(""))
        assertNull(normalizePrivacyPolicyUrl("   \n\t  "))
    }

    @Test
    fun `url privasi bukan http atau https ditolak menjadi null`() {
        assertNull(normalizePrivacyPolicyUrl("resepharian.app/privasi"))
        assertNull(normalizePrivacyPolicyUrl("javascript:alert(1)"))
        assertNull(normalizePrivacyPolicyUrl("ftp://example.com/privasi"))
    }

    @Test
    fun `url privasi http atau https valid dirapikan dan dipertahankan`() {
        assertEquals(
            "https://resepharian.example.com/privacy",
            normalizePrivacyPolicyUrl("  https://resepharian.example.com/privacy  ")
        )
        assertEquals(
            "http://resepharian.example.com/privacy",
            normalizePrivacyPolicyUrl("http://resepharian.example.com/privacy")
        )
    }

    @Test
    fun `BuildConfig menyediakan nama dan kode versi untuk layar Tentang`() {
        assertTrue(BuildConfig.VERSION_NAME.isNotBlank())
        assertTrue(BuildConfig.VERSION_CODE > 0)
    }

    @Test
    fun `SettingsViewModel menampilkan dan membersihkan pesan saat tautan privasi gagal dibuka`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val fakeRepo = MinimalAuthRepository()
            val viewModel = SettingsViewModel(
                logoutUseCase = LogoutUseCase(fakeRepo),
                deleteAccountUseCase = DeleteAccountUseCase(fakeRepo),
                dispatcherProvider = object : DispatcherProvider {
                    override val io: CoroutineDispatcher = dispatcher
                    override val default: CoroutineDispatcher = dispatcher
                    override val main: CoroutineDispatcher = dispatcher
                }
            )

            viewModel.uiState.test {
                awaitItem()
                advanceUntilIdle()

                viewModel.onPrivacyPolicyOpenFailed()
                val errorState = awaitItem()
                assertEquals(
                    SettingsUiMessage.Resource(R.string.settings_privacy_policy_open_failed),
                    errorState.message
                )

                viewModel.onMessageShown()
                val clearedState = awaitItem()
                assertNull(clearedState.message)
                cancelAndIgnoreRemainingEvents()
            }
        }

    private class MinimalAuthRepository : AuthRepository {
        private val user = MutableStateFlow<UserProfile?>(null)
        private val uid = MutableStateFlow<String?>(null)

        override val currentUid: Flow<String?> = uid
        override val currentUser: Flow<UserProfile?> = user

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

        override suspend fun reauthenticateWithEmail(email: String, password: String): AppResult<Unit> =
            AppResult.Success(Unit)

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
