package com.resepharian.app.feature.auth

import app.cash.turbine.test
import com.resepharian.app.R
import com.resepharian.app.core.common.AppError
import com.resepharian.app.core.common.AppResult
import com.resepharian.app.core.common.DispatcherProvider
import com.resepharian.app.core.util.ConnectivityObserver
import com.resepharian.app.core.util.ValidationError
import com.resepharian.app.domain.model.UserProfile
import com.resepharian.app.domain.repository.AuthRepository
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
class AuthViewModelsTest {

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `splash mengarahkan ke Beranda jika sudah ada sesi dan ke Login jika belum`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val loggedInRepo = FakeAuthRepository(initialUid = "uid-aktif")
        val loggedInSplash = SplashViewModel(loggedInRepo, dispatcherProvider(dispatcher))

        advanceUntilIdle()
        assertEquals(SplashDestination.HOME, loggedInSplash.destination.value)

        val loggedOutRepo = FakeAuthRepository(initialUid = null)
        val loggedOutSplash = SplashViewModel(loggedOutRepo, dispatcherProvider(dispatcher))

        advanceUntilIdle()
        assertEquals(SplashDestination.LOGIN, loggedOutSplash.destination.value)
    }

    @Test
    fun `daftar dengan email valid menghasilkan navigasi ke Beranda`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val fakeRepo = FakeAuthRepository(
            registerResult = AppResult.Success(
                UserProfile(uid = "uid-1", displayName = "Sari", email = "sari@mail.com")
            )
        )
        val viewModel = RegisterViewModel(
            authRepository = fakeRepo,
            connectivityObserver = FakeConnectivityObserver(),
            dispatcherProvider = dispatcherProvider(dispatcher)
        )

        viewModel.uiState.test {
            assertFalse(awaitItem().isRegisterSuccess)

            viewModel.onDisplayNameChange("Sari")
            assertEquals("Sari", awaitItem().displayName)

            viewModel.onEmailChange("sari@mail.com")
            assertEquals("sari@mail.com", awaitItem().email)

            viewModel.onPasswordChange("rahasia123")
            assertEquals("rahasia123", awaitItem().password)

            viewModel.submit()
            advanceUntilIdle()

            val loadingItem = awaitItem()
            assertTrue(loadingItem.isLoading)

            val successItem = awaitItem()
            assertFalse(successItem.isLoading)
            assertTrue(successItem.isRegisterSuccess)
            assertEquals("sari@mail.com", fakeRepo.lastRegisteredEmail)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `email yang sudah dipakai menghasilkan pesan error yang jelas dan onMessageShown mengosongkannya`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val fakeRepo = FakeAuthRepository(
                registerResult = AppResult.Error(AppError.Auth("ERROR_EMAIL_ALREADY_IN_USE"))
            )
            val viewModel = RegisterViewModel(
                authRepository = fakeRepo,
                connectivityObserver = FakeConnectivityObserver(),
                dispatcherProvider = dispatcherProvider(dispatcher)
            )

            viewModel.onDisplayNameChange("Sari")
            viewModel.onEmailChange("terpakai@mail.com")
            viewModel.onPasswordChange("rahasia123")
            viewModel.submit()
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertFalse(state.isRegisterSuccess)
            assertFalse(state.isLoading)
            val msg = state.message as UiMessage.Error
            assertEquals(R.string.auth_error_email_already_in_use, msg.error.toAuthStringRes())

            viewModel.onMessageShown()
            assertNull(viewModel.uiState.value.message)
        }

    @Test
    fun `login menolak input tidak valid tanpa memanggil repository dan memetakan error provider lain`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val fakeRepo = FakeAuthRepository(
                signInResult = AppResult.Error(
                    AppError.Auth("ERROR_ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL")
                )
            )
            val viewModel = LoginViewModel(
                authRepository = fakeRepo,
                connectivityObserver = FakeConnectivityObserver(),
                dispatcherProvider = dispatcherProvider(dispatcher)
            )

            viewModel.onEmailChange("bukan-email")
            viewModel.onPasswordChange("123")
            viewModel.submit()
            advanceUntilIdle()

            assertEquals(ValidationError.INVALID_EMAIL, viewModel.uiState.value.emailError)
            assertEquals(ValidationError.PASSWORD_TOO_SHORT, viewModel.uiState.value.passwordError)
            assertNull(fakeRepo.lastSignedInEmail)

            viewModel.onEmailChange("budi@mail.com")
            viewModel.onPasswordChange("rahasia123")
            viewModel.submit()
            advanceUntilIdle()

            val msg = viewModel.uiState.value.message as UiMessage.Error
            assertEquals(R.string.auth_error_different_provider, msg.error.toAuthStringRes())
        }

    @Test
    fun `lupa password sukses menandai isEmailSent dan mengirim pesan email terkirim`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val fakeRepo = FakeAuthRepository(resetResult = AppResult.Success(Unit))
        val viewModel = ForgotPasswordViewModel(
            authRepository = fakeRepo,
            connectivityObserver = FakeConnectivityObserver(),
            dispatcherProvider = dispatcherProvider(dispatcher)
        )

        viewModel.onEmailChange("budi@mail.com")
        viewModel.submit()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isEmailSent)
        assertEquals("budi@mail.com", fakeRepo.lastResetEmail)
        assertEquals(
            UiMessage.Resource(R.string.auth_forgot_password_sent),
            viewModel.uiState.value.message
        )
    }

    @Test
    fun `token ID Google berhasil memanggil signInWithGoogleToken dan navigasi ke Beranda`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val fakeRepo = FakeAuthRepository(
                googleResult = AppResult.Success(
                    UserProfile(uid = "uid-g", displayName = "Google User", email = "g@mail.com")
                )
            )
            val viewModel = LoginViewModel(
                authRepository = fakeRepo,
                connectivityObserver = FakeConnectivityObserver(),
                dispatcherProvider = dispatcherProvider(dispatcher)
            )

            viewModel.uiState.test {
                assertFalse(awaitItem().isLoginSuccess)

                viewModel.signInWithGoogle { GoogleSignInResult.Success("google-id-token-123") }
                advanceUntilIdle()

                val loadingItem = awaitItem()
                assertTrue(loadingItem.isLoading)

                val successItem = awaitItem()
                assertFalse(successItem.isLoading)
                assertTrue(successItem.isLoginSuccess)
                assertEquals("google-id-token-123", fakeRepo.lastGoogleIdToken)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `pembatalan atau kegagalan Credential Manager menghasilkan pesan tanpa memanggil repository`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val fakeRepo = FakeAuthRepository()
            val viewModel = LoginViewModel(
                authRepository = fakeRepo,
                connectivityObserver = FakeConnectivityObserver(),
                dispatcherProvider = dispatcherProvider(dispatcher)
            )

            viewModel.signInWithGoogle { GoogleSignInResult.Cancelled }
            advanceUntilIdle()

            assertNull(fakeRepo.lastGoogleIdToken)
            assertFalse(viewModel.uiState.value.isLoginSuccess)
            assertFalse(viewModel.uiState.value.isLoading)
            assertEquals(
                UiMessage.Resource(R.string.auth_google_cancelled),
                viewModel.uiState.value.message
            )

            viewModel.onMessageShown()
            viewModel.signInWithGoogle { GoogleSignInResult.Failed(IllegalStateException("gagal")) }
            advanceUntilIdle()

            assertNull(fakeRepo.lastGoogleIdToken)
            assertFalse(viewModel.uiState.value.isLoginSuccess)
            assertEquals(
                UiMessage.Resource(R.string.auth_google_failed),
                viewModel.uiState.value.message
            )
        }

    @Test
    fun `error provider lain dari signInWithGoogleToken dipetakan ke pesan yang jelas`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val fakeRepo = FakeAuthRepository(
                googleResult = AppResult.Error(
                    AppError.Auth("ERROR_ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL")
                )
            )
            val viewModel = LoginViewModel(
                authRepository = fakeRepo,
                connectivityObserver = FakeConnectivityObserver(),
                dispatcherProvider = dispatcherProvider(dispatcher)
            )

            viewModel.signInWithGoogle { GoogleSignInResult.Success("token-abc") }
            advanceUntilIdle()

            assertEquals("token-abc", fakeRepo.lastGoogleIdToken)
            assertFalse(viewModel.uiState.value.isLoginSuccess)
            val msg = viewModel.uiState.value.message as UiMessage.Error
            assertEquals(R.string.auth_error_different_provider, msg.error.toAuthStringRes())
        }

    private fun dispatcherProvider(dispatcher: CoroutineDispatcher): DispatcherProvider =
        object : DispatcherProvider {
            override val io: CoroutineDispatcher = dispatcher
            override val default: CoroutineDispatcher = dispatcher
            override val main: CoroutineDispatcher = dispatcher
        }

    private class FakeConnectivityObserver : ConnectivityObserver {
        override val isOnline: Flow<Boolean> = MutableStateFlow(true)
    }

    private class FakeAuthRepository(
        initialUid: String? = null,
        private val signInResult: AppResult<UserProfile> = AppResult.Success(
            UserProfile(uid = "uid-1", displayName = "User", email = "user@mail.com")
        ),
        private val googleResult: AppResult<UserProfile> = signInResult,
        private val registerResult: AppResult<UserProfile> = AppResult.Success(
            UserProfile(uid = "uid-1", displayName = "User", email = "user@mail.com")
        ),
        private val resetResult: AppResult<Unit> = AppResult.Success(Unit)
    ) : AuthRepository {
        private val uidFlow = MutableStateFlow(initialUid)
        private val userFlow = MutableStateFlow<UserProfile?>(null)

        var lastSignedInEmail: String? = null
        var lastGoogleIdToken: String? = null
        var lastRegisteredEmail: String? = null
        var lastResetEmail: String? = null

        override val currentUid: Flow<String?> = uidFlow
        override val currentUser: Flow<UserProfile?> = userFlow

        override suspend fun signInWithEmail(email: String, password: String): AppResult<UserProfile> {
            lastSignedInEmail = email
            return signInResult
        }

        override suspend fun registerWithEmail(
            displayName: String,
            email: String,
            password: String
        ): AppResult<UserProfile> {
            lastRegisteredEmail = email
            return registerResult
        }

        override suspend fun signInWithGoogle(idToken: String): AppResult<UserProfile> {
            lastGoogleIdToken = idToken
            return googleResult
        }

        override suspend fun sendPasswordReset(email: String): AppResult<Unit> {
            lastResetEmail = email
            return resetResult
        }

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

        override suspend fun getSignInProviders(): Set<String> = setOf("password")
    }
}
