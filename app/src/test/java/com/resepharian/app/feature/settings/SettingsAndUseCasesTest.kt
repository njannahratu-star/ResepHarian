package com.resepharian.app.feature.settings

import app.cash.turbine.test
import com.resepharian.app.R
import com.resepharian.app.core.common.AppError
import com.resepharian.app.core.common.AppResult
import com.resepharian.app.core.common.DispatcherProvider
import com.resepharian.app.domain.model.UserProfile
import com.resepharian.app.domain.repository.AuthRepository
import com.resepharian.app.domain.usecase.AuthProviderType
import com.resepharian.app.domain.usecase.DeleteAccountCredential
import com.resepharian.app.domain.usecase.DeleteAccountUseCase
import com.resepharian.app.domain.usecase.LogoutUseCase
import com.resepharian.app.feature.auth.GoogleSignInResult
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsAndUseCasesTest {

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `logout memanggil signOut lalu menghapus data lokal milik uid dengan urutan benar`() =
        runTest {
            val fakeRepo = FakeSettingsAuthRepository(
                initialUser = UserProfile(uid = "uid-42", displayName = "Sari", email = "sari@mail.com")
            )
            val logoutUseCase = LogoutUseCase(fakeRepo)

            val result = logoutUseCase()

            assertEquals(AppResult.Success(Unit), result)
            assertEquals(listOf("signOut", "clearLocal:uid-42"), fakeRepo.events)
        }

    @Test
    fun `reauth gagal menghasilkan error dan akun serta Firestore tidak dihapus`() = runTest {
        val fakeRepo = FakeSettingsAuthRepository(
            initialUser = UserProfile(uid = "uid-42", displayName = "Sari", email = "sari@mail.com"),
            reauthResult = AppResult.Error(AppError.Auth("ERROR_INVALID_CREDENTIAL"))
        )
        val deleteUseCase = DeleteAccountUseCase(fakeRepo)

        val result = deleteUseCase(
            DeleteAccountCredential.EmailPassword(email = "sari@mail.com", password = "salah")
        )

        assertEquals(AppResult.Error(AppError.Auth("ERROR_INVALID_CREDENTIAL")), result)
        assertEquals(listOf("reauthEmail"), fakeRepo.events)
        assertFalse(fakeRepo.events.contains("deleteAccount"))
        assertFalse(fakeRepo.events.any { it.startsWith("deleteRemote") })
        assertFalse(fakeRepo.events.any { it.startsWith("clearLocal") })
    }

    @Test
    fun `hapus akun berurutan Firestore lalu Auth lalu lokal dan berhenti jika Firestore gagal`() =
        runTest {
            val failingFirestoreRepo = FakeSettingsAuthRepository(
                initialUser = UserProfile(uid = "uid-77", displayName = "Budi", email = "budi@mail.com"),
                deleteRemoteResult = AppResult.Error(AppError.Network)
            )
            val failingDeleteUseCase = DeleteAccountUseCase(failingFirestoreRepo)

            val failResult = failingDeleteUseCase(
                DeleteAccountCredential.EmailPassword("budi@mail.com", "rahasia123")
            )
            assertEquals(AppResult.Error(AppError.Network), failResult)
            assertEquals(
                listOf("reauthEmail", "deleteRemote:uid-77"),
                failingFirestoreRepo.events
            )
            assertFalse(failingFirestoreRepo.events.contains("deleteAccount"))

            val successRepo = FakeSettingsAuthRepository(
                initialUser = UserProfile(uid = "uid-77", displayName = "Budi", email = "budi@mail.com")
            )
            val successDeleteUseCase = DeleteAccountUseCase(successRepo)

            val okResult = successDeleteUseCase(
                DeleteAccountCredential.Google(idToken = "google-token")
            )
            assertEquals(AppResult.Success(Unit), okResult)
            assertEquals(
                listOf(
                    "reauthGoogle",
                    "deleteRemote:uid-77",
                    "deleteAccount",
                    "clearLocal:uid-77"
                ),
                successRepo.events
            )
        }

    @Test
    fun `SettingsViewModel mengelola dialog logout, pesan error re-auth, dan navigasi ke Login`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val fakeRepo = FakeSettingsAuthRepository(
                initialUser = UserProfile(uid = "uid-1", displayName = "Ani", email = "ani@mail.com"),
                providers = setOf("google.com"),
                reauthResult = AppResult.Error(AppError.Auth("ERROR_INVALID_CREDENTIAL"))
            )
            val viewModel = SettingsViewModel(
                logoutUseCase = LogoutUseCase(fakeRepo),
                deleteAccountUseCase = DeleteAccountUseCase(fakeRepo),
                dispatcherProvider = dispatcherProvider(dispatcher)
            )

            viewModel.uiState.test {
                awaitItem()
                advanceUntilIdle()
                val loaded = awaitItem()
                assertEquals("Ani", loaded.user?.displayName)

                viewModel.onDeleteAccountClick()
                advanceUntilIdle()
                val dialogState = awaitItem()
                assertTrue(dialogState.showDeleteDialog)
                assertEquals(AuthProviderType.GOOGLE, dialogState.authProvider)

                viewModel.confirmDeleteWithGoogle { GoogleSignInResult.Cancelled }
                advanceUntilIdle()
                assertEquals(
                    SettingsUiMessage.Resource(R.string.settings_google_reauth_cancelled),
                    viewModel.uiState.value.message
                )
                assertFalse(viewModel.uiState.value.shouldNavigateToLogin)

                viewModel.onMessageShown()
                assertNull(viewModel.uiState.value.message)

                viewModel.onLogoutClick()
                viewModel.confirmLogout()
                advanceUntilIdle()
                assertTrue(viewModel.uiState.value.shouldNavigateToLogin)
                assertEquals(listOf("signOut", "clearLocal:uid-1"), fakeRepo.events)
                cancelAndIgnoreRemainingEvents()
            }
        }

    private fun dispatcherProvider(dispatcher: CoroutineDispatcher): DispatcherProvider =
        object : DispatcherProvider {
            override val io: CoroutineDispatcher = dispatcher
            override val default: CoroutineDispatcher = dispatcher
            override val main: CoroutineDispatcher = dispatcher
        }

    private class FakeSettingsAuthRepository(
        initialUser: UserProfile?,
        private val providers: Set<String> = setOf("password"),
        private val signOutResult: AppResult<Unit> = AppResult.Success(Unit),
        private val reauthResult: AppResult<Unit> = AppResult.Success(Unit),
        private val deleteRemoteResult: AppResult<Unit> = AppResult.Success(Unit),
        private val deleteAccountResult: AppResult<Unit> = AppResult.Success(Unit),
        private val clearLocalResult: AppResult<Unit> = AppResult.Success(Unit)
    ) : AuthRepository {
        private val userFlow = MutableStateFlow(initialUser)
        private val uidFlow = MutableStateFlow(initialUser?.uid)
        val events = mutableListOf<String>()

        override val currentUid: Flow<String?> = uidFlow
        override val currentUser: Flow<UserProfile?> = userFlow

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

        override suspend fun signOut(): AppResult<Unit> {
            events.add("signOut")
            if (signOutResult is AppResult.Success) {
                uidFlow.value = null
                userFlow.value = null
            }
            return signOutResult
        }

        override suspend fun reauthenticateWithEmail(email: String, password: String): AppResult<Unit> {
            events.add("reauthEmail")
            return reauthResult
        }

        override suspend fun reauthenticateWithGoogle(idToken: String): AppResult<Unit> {
            events.add("reauthGoogle")
            return reauthResult
        }

        override suspend fun deleteRemoteUserData(uid: String): AppResult<Unit> {
            events.add("deleteRemote:$uid")
            return deleteRemoteResult
        }

        override suspend fun clearLocalUserData(uid: String): AppResult<Unit> {
            events.add("clearLocal:$uid")
            return clearLocalResult
        }

        override suspend fun deleteAccount(): AppResult<Unit> {
            events.add("deleteAccount")
            if (deleteAccountResult is AppResult.Success) {
                uidFlow.value = null
                userFlow.value = null
            }
            return deleteAccountResult
        }

        override suspend fun getSignInProviders(): Set<String> = providers
    }
}
