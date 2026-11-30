package com.resepharian.app.data.repository

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestoreException
import com.resepharian.app.core.common.AppError
import com.resepharian.app.core.common.AppResult
import com.resepharian.app.core.common.DispatcherProvider
import com.resepharian.app.data.local.dao.FavoriteDao
import com.resepharian.app.data.local.dao.RecipeDao
import com.resepharian.app.data.local.dao.ShoppingDao
import com.resepharian.app.data.remote.firebase.AuthDataSource
import com.resepharian.app.data.remote.firebase.AuthErrorCode
import com.resepharian.app.data.remote.firebase.AuthReauthCredential
import com.resepharian.app.domain.model.UserProfile
import com.resepharian.app.domain.repository.AuthRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.inject.Inject

/**
 * Implementasi [AuthRepository] yang membungkus operasi [AuthDataSource] dengan [AppResult]
 * dan memetakan exception Firebase ke [AppError.Auth] atau [AppError.Network].
 */
class AuthRepositoryImpl internal constructor(
    private val authDataSource: AuthDataSource,
    private val dispatcherProvider: DispatcherProvider,
    private val clearLocalDataAction: suspend (uid: String) -> Unit
) : AuthRepository {

    internal constructor(
        authDataSource: AuthDataSource,
        dispatcherProvider: DispatcherProvider
    ) : this(
        authDataSource = authDataSource,
        dispatcherProvider = dispatcherProvider,
        clearLocalDataAction = {}
    )

    @Inject
    constructor(
        authDataSource: AuthDataSource,
        favoriteDao: FavoriteDao,
        shoppingDao: ShoppingDao,
        recipeDao: RecipeDao,
        dispatcherProvider: DispatcherProvider
    ) : this(
        authDataSource = authDataSource,
        dispatcherProvider = dispatcherProvider,
        clearLocalDataAction = { uid ->
            shoppingDao.deleteAllSourcesByUid(uid)
            shoppingDao.deleteAllShoppingItemsByUid(uid)
            shoppingDao.deleteAllShoppingRecipesByUid(uid)
            favoriteDao.deleteAllByUid(uid)
            recipeDao.deleteAllUserRecipesByUid(uid)
        }
    )

    override val currentUser: Flow<UserProfile?> = authDataSource.authState

    override val currentUid: Flow<String?> = authDataSource.authState
        .map { it?.uid }
        .distinctUntilChanged()

    override suspend fun signInWithEmail(email: String, password: String): AppResult<UserProfile> =
        executeAuth { authDataSource.signIn(email, password) }

    override suspend fun registerWithEmail(
        displayName: String,
        email: String,
        password: String
    ): AppResult<UserProfile> =
        executeAuth { authDataSource.signUp(displayName, email, password) }

    override suspend fun signInWithGoogle(idToken: String): AppResult<UserProfile> =
        executeAuth { authDataSource.signInWithGoogleToken(idToken) }

    override suspend fun sendPasswordReset(email: String): AppResult<Unit> =
        executeAuth { authDataSource.sendPasswordReset(email) }

    override suspend fun signOut(): AppResult<Unit> =
        executeAuth { authDataSource.signOut() }

    override suspend fun reauthenticateWithEmail(email: String, password: String): AppResult<Unit> =
        executeAuth {
            authDataSource.reauthenticate(
                AuthReauthCredential.EmailPassword(email = email, password = password)
            )
        }

    override suspend fun reauthenticateWithGoogle(idToken: String): AppResult<Unit> =
        executeAuth {
            authDataSource.reauthenticate(AuthReauthCredential.Google(idToken = idToken))
        }

    override suspend fun deleteRemoteUserData(uid: String): AppResult<Unit> =
        executeAuth {
            val cleanUid = uid.trim()
            if (cleanUid.isEmpty()) {
                throw IllegalArgumentException("UID tidak boleh kosong")
            }
            authDataSource.deleteUserDocumentTree(cleanUid)
        }

    override suspend fun clearLocalUserData(uid: String): AppResult<Unit> =
        executeAuth {
            val cleanUid = uid.trim()
            if (cleanUid.isEmpty()) {
                throw IllegalArgumentException("UID tidak boleh kosong")
            }
            clearLocalDataAction(cleanUid)
        }

    override suspend fun deleteAccount(): AppResult<Unit> =
        executeAuth { authDataSource.deleteAccount() }

    override suspend fun getSignInProviders(): Set<String> =
        authDataSource.getSignInProviders()

    private suspend fun <T> executeAuth(block: suspend () -> T): AppResult<T> =
        withContext(dispatcherProvider.io) {
            try {
                AppResult.Success(block())
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                AppResult.Error(t.toAuthAppError())
            }
        }
}

/**
 * Memetakan [Throwable] dari Firebase Auth / jaringan menjadi [AppError] terstruktur.
 */
internal fun Throwable.toAuthAppError(): AppError = when (this) {
    is FirebaseNetworkException -> AppError.Network
    is SocketTimeoutException -> AppError.Timeout
    is UnknownHostException, is ConnectException -> AppError.Network
    is FirebaseAuthException -> mapFirebaseAuthException(this)
    is FirebaseFirestoreException -> mapFirestoreException(this)
    else -> AppError.Unknown(this)
}

private fun mapFirestoreException(exception: FirebaseFirestoreException): AppError =
    when (exception.code) {
        FirebaseFirestoreException.Code.UNAVAILABLE -> AppError.Network
        FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> AppError.Timeout
        FirebaseFirestoreException.Code.UNAUTHENTICATED,
        FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            AppError.Auth(AuthErrorCode.REQUIRES_RECENT_LOGIN)

        else -> AppError.Unknown(exception)
    }

private fun mapFirebaseAuthException(exception: FirebaseAuthException): AppError {
    val code = exception.errorCode.trim()
    return when {
        code == "ERROR_NETWORK_REQUEST_FAILED" -> AppError.Network
        code == AuthErrorCode.ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL ->
            AppError.Auth(AuthErrorCode.ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL)

        code == AuthErrorCode.EMAIL_ALREADY_IN_USE ->
            AppError.Auth(AuthErrorCode.EMAIL_ALREADY_IN_USE)

        exception is FirebaseAuthUserCollisionException ->
            AppError.Auth(AuthErrorCode.EMAIL_ALREADY_IN_USE)

        exception is FirebaseAuthWeakPasswordException ||
            code == AuthErrorCode.WEAK_PASSWORD ->
            AppError.Auth(AuthErrorCode.WEAK_PASSWORD)

        code == AuthErrorCode.REQUIRES_RECENT_LOGIN ||
            exception is FirebaseAuthRecentLoginRequiredException ->
            AppError.Auth(AuthErrorCode.REQUIRES_RECENT_LOGIN)

        code == AuthErrorCode.USER_DISABLED ->
            AppError.Auth(AuthErrorCode.USER_DISABLED)

        exception is FirebaseAuthInvalidCredentialsException ||
            exception is FirebaseAuthInvalidUserException ||
            code == "ERROR_WRONG_PASSWORD" ||
            code == "ERROR_INVALID_EMAIL" ||
            code == AuthErrorCode.INVALID_CREDENTIALS ||
            code == AuthErrorCode.USER_NOT_FOUND ->
            AppError.Auth(AuthErrorCode.INVALID_CREDENTIALS)

        else -> AppError.Auth(code.ifEmpty { AuthErrorCode.UNKNOWN })
    }
}
