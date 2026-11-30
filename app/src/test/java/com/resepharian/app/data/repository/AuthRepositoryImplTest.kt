package com.resepharian.app.data.repository

import app.cash.turbine.test
import com.google.android.gms.tasks.Tasks
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.AuthResult
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.resepharian.app.core.common.AppError
import com.resepharian.app.core.common.AppResult
import com.resepharian.app.core.common.DispatcherProvider
import com.resepharian.app.data.remote.firebase.AuthDataSource
import com.resepharian.app.data.remote.firebase.AuthErrorCode
import com.resepharian.app.data.remote.firebase.AuthReauthCredential
import com.resepharian.app.data.remote.firebase.FirebaseAuthDataSource
import com.resepharian.app.domain.model.UserProfile
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthRepositoryImplTest {

    @Test
    fun `setiap jenis exception Firebase terpetakan ke AppError Auth atau AppError Network yang benar`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val fakeDataSource = FakeAuthDataSource()
            val repository = createRepository(fakeDataSource, dispatcher)

            val collisionException = mockk<FirebaseAuthUserCollisionException>(relaxed = true).apply {
                every { errorCode } returns AuthErrorCode.EMAIL_ALREADY_IN_USE
            }
            fakeDataSource.nextError = collisionException
            val emailUsedResult = repository.registerWithEmail("Budi", "budi@mail.com", "secret123")
            assertEquals(
                AppResult.Error(AppError.Auth(AuthErrorCode.EMAIL_ALREADY_IN_USE)),
                emailUsedResult
            )

            val weakPasswordException = mockk<FirebaseAuthWeakPasswordException>(relaxed = true).apply {
                every { errorCode } returns AuthErrorCode.WEAK_PASSWORD
            }
            fakeDataSource.nextError = weakPasswordException
            val weakPassResult = repository.registerWithEmail("Budi", "budi@mail.com", "123")
            assertEquals(
                AppResult.Error(AppError.Auth(AuthErrorCode.WEAK_PASSWORD)),
                weakPassResult
            )

            val invalidCredException = mockk<FirebaseAuthInvalidCredentialsException>(relaxed = true).apply {
                every { errorCode } returns "ERROR_WRONG_PASSWORD"
            }
            fakeDataSource.nextError = invalidCredException
            val wrongCredResult = repository.signInWithEmail("budi@mail.com", "salah")
            assertEquals(
                AppResult.Error(AppError.Auth(AuthErrorCode.INVALID_CREDENTIALS)),
                wrongCredResult
            )

            val invalidUserException = mockk<FirebaseAuthInvalidUserException>(relaxed = true).apply {
                every { errorCode } returns AuthErrorCode.USER_NOT_FOUND
            }
            fakeDataSource.nextError = invalidUserException
            val missingUserResult = repository.sendPasswordReset("tiada@mail.com")
            assertEquals(
                AppResult.Error(AppError.Auth(AuthErrorCode.INVALID_CREDENTIALS)),
                missingUserResult
            )

            val networkException = mockk<FirebaseNetworkException>(relaxed = true)
            fakeDataSource.nextError = networkException
            val networkResult = repository.signInWithEmail("budi@mail.com", "secret123")
            assertEquals(AppResult.Error(AppError.Network), networkResult)
        }

    @Test
    fun `akun dengan provider lain menghasilkan kode error berbeda dari kredensial salah`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val fakeDataSource = FakeAuthDataSource()
        val repository = createRepository(fakeDataSource, dispatcher)

        val wrongCredException = mockk<FirebaseAuthInvalidCredentialsException>(relaxed = true).apply {
            every { errorCode } returns AuthErrorCode.INVALID_CREDENTIALS
        }
        fakeDataSource.nextError = wrongCredException
        val wrongCredError = (repository.signInWithEmail("a@mail.com", "x") as AppResult.Error).error
            as AppError.Auth

        val diffProviderException = mockk<FirebaseAuthUserCollisionException>(relaxed = true).apply {
            every { errorCode } returns AuthErrorCode.ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL
        }
        fakeDataSource.nextError = diffProviderException
        val diffProviderError = (repository.signInWithGoogle("token") as AppResult.Error).error
            as AppError.Auth

        assertEquals(AuthErrorCode.ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL, diffProviderError.code)
        assertNotEquals(wrongCredError.code, diffProviderError.code)
    }

    @Test
    fun `currentUid memancarkan perubahan sesi dari authState`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val fakeDataSource = FakeAuthDataSource()
        val repository = createRepository(fakeDataSource, dispatcher)

        repository.currentUid.test {
            assertNull(awaitItem())

            val result = repository.signInWithEmail("ani@mail.com", "secret123")
            assertTrue(result is AppResult.Success)
            assertEquals("uid-123", awaitItem())

            repository.signOut()
            assertNull(awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `signUp menyetel displayName dan memanggil pembuatan dokumen users uid dengan data benar`() =
        runTest {
            val mockUser = mockk<FirebaseUser>(relaxed = true).apply {
                every { uid } returns "uid-999"
                every { email } returns "sari@mail.com"
            }
            val mockAuthResult = mockk<AuthResult>().apply {
                every { user } returns mockUser
            }
            val mockAuth = mockk<FirebaseAuth>(relaxed = true).apply {
                every { createUserWithEmailAndPassword("sari@mail.com", "pass1234") } returns
                    Tasks.forResult(mockAuthResult)
            }

            var updatedName: String? = null
            var writtenUid: String? = null
            var writtenDocument: Map<String, Any>? = null

            val dataSource = FirebaseAuthDataSource(
                firebaseAuth = mockAuth,
                updateDisplayName = { _, displayName -> updatedName = displayName },
                writeUserDocument = { uid, data ->
                    writtenUid = uid
                    writtenDocument = data
                },
                nowMillisProvider = { 1_700_000_000_000L }
            )

            val profile = dataSource.signUp("  Sari Dewi  ", " sari@mail.com ", "pass1234")

            assertEquals("Sari Dewi", updatedName)
            assertEquals("uid-999", writtenUid)
            assertEquals(
                mapOf<String, Any>(
                    "displayName" to "Sari Dewi",
                    "email" to "sari@mail.com",
                    "createdAt" to 1_700_000_000_000L
                ),
                writtenDocument
            )
            assertEquals(
                UserProfile(
                    uid = "uid-999",
                    displayName = "Sari Dewi",
                    email = "sari@mail.com",
                    createdAt = 1_700_000_000_000L
                ),
                profile
            )
        }

    @Test
    fun `signUp gagal membuat dokumen menghapus akun Auth dan melaporkannya lewat AppResult Error`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val mockUser = mockk<FirebaseUser>(relaxed = true).apply {
                every { uid } returns "uid-half"
                every { email } returns "gagal@mail.com"
                every { delete() } returns Tasks.forResult(null)
            }
            val mockAuthResult = mockk<AuthResult>().apply {
                every { user } returns mockUser
            }
            val mockAuth = mockk<FirebaseAuth>(relaxed = true).apply {
                every { createUserWithEmailAndPassword("gagal@mail.com", "pass1234") } returns
                    Tasks.forResult(mockAuthResult)
            }

            val dataSource = FirebaseAuthDataSource(
                firebaseAuth = mockAuth,
                updateDisplayName = { _, _ -> },
                writeUserDocument = { _, _ -> throw mockk<FirebaseNetworkException>(relaxed = true) },
                nowMillisProvider = { 1_700_000_000_000L }
            )
            val repository = createRepository(dataSource, dispatcher)

            val result = repository.registerWithEmail("Gagal", "gagal@mail.com", "pass1234")

            assertEquals(AppResult.Error(AppError.Network), result)
            verify(exactly = 1) { mockUser.delete() }
            verify(exactly = 1) { mockAuth.signOut() }
        }

    private fun createRepository(
        authDataSource: AuthDataSource,
        dispatcher: CoroutineDispatcher
    ): AuthRepositoryImpl {
        val dispatcherProvider = object : DispatcherProvider {
            override val io: CoroutineDispatcher = dispatcher
            override val default: CoroutineDispatcher = dispatcher
            override val main: CoroutineDispatcher = dispatcher
        }
        return AuthRepositoryImpl(
            authDataSource = authDataSource,
            dispatcherProvider = dispatcherProvider
        )
    }

    private class FakeAuthDataSource : AuthDataSource {
        private val stateFlow = MutableStateFlow<UserProfile?>(null)
        var nextError: Throwable? = null

        override val authState: Flow<UserProfile?> = stateFlow

        override suspend fun signUp(name: String, email: String, password: String): UserProfile {
            throwIfPending()
            val profile = UserProfile(
                uid = "uid-123",
                displayName = name,
                email = email,
                createdAt = 1_700_000_000_000L
            )
            stateFlow.value = profile
            return profile
        }

        override suspend fun signIn(email: String, password: String): UserProfile {
            throwIfPending()
            val profile = UserProfile(uid = "uid-123", displayName = "User", email = email)
            stateFlow.value = profile
            return profile
        }

        override suspend fun signInWithGoogleToken(idToken: String): UserProfile {
            throwIfPending()
            val profile = UserProfile(uid = "uid-google", displayName = "Google User")
            stateFlow.value = profile
            return profile
        }

        override suspend fun sendPasswordReset(email: String) {
            throwIfPending()
        }

        override suspend fun signOut() {
            throwIfPending()
            stateFlow.value = null
        }

        override suspend fun reauthenticate(credential: AuthReauthCredential) {
            throwIfPending()
        }

        override suspend fun deleteAccount() {
            throwIfPending()
            stateFlow.value = null
        }

        override suspend fun deleteUserDocumentTree(uid: String) {
            throwIfPending()
        }

        override suspend fun getSignInProviders(): Set<String> = setOf("password")

        private fun throwIfPending() {
            val error = nextError ?: return
            nextError = null
            throw error
        }
    }
}
