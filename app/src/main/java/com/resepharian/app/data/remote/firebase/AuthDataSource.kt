package com.resepharian.app.data.remote.firebase

import com.google.android.gms.tasks.Task
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import com.resepharian.app.domain.model.UserProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.Executor
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Kode error kanonis untuk kesalahan autentikasi pada [com.resepharian.app.core.common.AppError.Auth].
 */
object AuthErrorCode {
    const val EMAIL_ALREADY_IN_USE = "ERROR_EMAIL_ALREADY_IN_USE"
    const val WEAK_PASSWORD = "ERROR_WEAK_PASSWORD"
    const val INVALID_CREDENTIALS = "ERROR_INVALID_CREDENTIAL"
    const val ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL =
        "ERROR_ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL"
    const val USER_NOT_FOUND = "ERROR_USER_NOT_FOUND"
    const val USER_DISABLED = "ERROR_USER_DISABLED"
    const val REQUIRES_RECENT_LOGIN = "ERROR_REQUIRES_RECENT_LOGIN"
    const val UNKNOWN = "ERROR_AUTH_UNKNOWN"
}

/**
 * Kredensial untuk proses re-autentikasi sebelum operasi sensitif seperti hapus akun.
 */
sealed interface AuthReauthCredential {
    data class EmailPassword(val email: String, val password: String) : AuthReauthCredential
    data class Google(val idToken: String) : AuthReauthCredential
}

/**
 * Kontrak sumber data autentikasi Firebase Auth dan dokumen profil `users/{uid}`.
 */
interface AuthDataSource {

    val authState: Flow<UserProfile?>

    suspend fun signUp(name: String, email: String, password: String): UserProfile

    suspend fun signIn(email: String, password: String): UserProfile

    suspend fun signInWithGoogleToken(idToken: String): UserProfile

    suspend fun sendPasswordReset(email: String)

    suspend fun signOut()

    suspend fun reauthenticate(credential: AuthReauthCredential)

    suspend fun deleteUserDocumentTree(uid: String)

    suspend fun deleteAccount()

    suspend fun getSignInProviders(): Set<String>
}

/**
 * Implementasi [AuthDataSource] menggunakan [FirebaseAuth] dan [FirebaseFirestore].
 */
class FirebaseAuthDataSource internal constructor(
    private val firebaseAuth: FirebaseAuth,
    private val updateDisplayName: suspend (FirebaseUser, String) -> Unit,
    private val writeUserDocument: suspend (uid: String, data: Map<String, Any>) -> Unit,
    private val deleteUserDocumentTreeAction: suspend (uid: String) -> Unit,
    private val nowMillisProvider: () -> Long
) : AuthDataSource {

    internal constructor(
        firebaseAuth: FirebaseAuth,
        updateDisplayName: suspend (FirebaseUser, String) -> Unit,
        writeUserDocument: suspend (uid: String, data: Map<String, Any>) -> Unit,
        nowMillisProvider: () -> Long
    ) : this(
        firebaseAuth = firebaseAuth,
        updateDisplayName = updateDisplayName,
        writeUserDocument = writeUserDocument,
        deleteUserDocumentTreeAction = { },
        nowMillisProvider = nowMillisProvider
    )

    @Inject
    constructor(
        firebaseAuth: FirebaseAuth,
        firestore: FirebaseFirestore
    ) : this(
        firebaseAuth = firebaseAuth,
        updateDisplayName = { user, displayName ->
            val request = UserProfileChangeRequest.Builder()
                .setDisplayName(displayName)
                .build()
            user.updateProfile(request).awaitUnit()
        },
        writeUserDocument = { uid, data ->
            firestore.collection(COLLECTION_USERS)
                .document(uid)
                .set(data)
                .awaitUnit()
        },
        deleteUserDocumentTreeAction = { uid ->
            val userDocRef = firestore.collection(COLLECTION_USERS).document(uid)
            val docRefs = mutableListOf<DocumentReference>()
            for (subcollection in USER_SUBCOLLECTIONS) {
                val snapshot = userDocRef.collection(subcollection).get().awaitResult()
                snapshot.documents.forEach { doc -> docRefs.add(doc.reference) }
            }
            docRefs.add(userDocRef)
            for (chunk in docRefs.chunked(MAX_FIRESTORE_BATCH_SIZE)) {
                val batch = firestore.batch()
                chunk.forEach { ref -> batch.delete(ref) }
                batch.commit().awaitUnit()
            }
        },
        nowMillisProvider = System::currentTimeMillis
    )

    override val authState: Flow<UserProfile?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            trySend(auth.currentUser?.toUserProfile())
        }
        firebaseAuth.addAuthStateListener(listener)
        trySend(firebaseAuth.currentUser?.toUserProfile())
        awaitClose {
            firebaseAuth.removeAuthStateListener(listener)
        }
    }.distinctUntilChanged()

    override suspend fun signUp(name: String, email: String, password: String): UserProfile {
        val cleanName = name.trim()
        val cleanEmail = email.trim()
        val result = firebaseAuth.createUserWithEmailAndPassword(cleanEmail, password).awaitResult()
        val user = result.user ?: throw IllegalStateException("FirebaseUser null setelah pendaftaran")

        return try {
            updateDisplayName(user, cleanName)
            val createdAt = nowMillisProvider()
            val document = mapOf<String, Any>(
                FIELD_DISPLAY_NAME to cleanName,
                FIELD_EMAIL to (user.email ?: cleanEmail),
                FIELD_CREATED_AT to createdAt
            )
            writeUserDocument(user.uid, document)
            UserProfile(
                uid = user.uid,
                displayName = cleanName,
                email = user.email ?: cleanEmail,
                createdAt = createdAt
            )
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            val rollbackFailure = runCatching { user.delete().awaitUnit() }.exceptionOrNull()
            firebaseAuth.signOut()
            if (rollbackFailure != null) {
                t.addSuppressed(rollbackFailure)
            }
            throw t
        }
    }

    override suspend fun signIn(email: String, password: String): UserProfile {
        val result = firebaseAuth.signInWithEmailAndPassword(email.trim(), password).awaitResult()
        val user = result.user ?: throw IllegalStateException("FirebaseUser null setelah login")
        return user.toUserProfile()
    }

    override suspend fun signInWithGoogleToken(idToken: String): UserProfile {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        val result = firebaseAuth.signInWithCredential(credential).awaitResult()
        val user = result.user ?: throw IllegalStateException("FirebaseUser null setelah login Google")
        return user.toUserProfile()
    }

    override suspend fun sendPasswordReset(email: String) {
        firebaseAuth.sendPasswordResetEmail(email.trim()).awaitUnit()
    }

    override suspend fun signOut() {
        firebaseAuth.signOut()
    }

    override suspend fun reauthenticate(credential: AuthReauthCredential) {
        val user = requireCurrentUser()
        val firebaseCredential = when (credential) {
            is AuthReauthCredential.EmailPassword ->
                EmailAuthProvider.getCredential(credential.email.trim(), credential.password)

            is AuthReauthCredential.Google ->
                GoogleAuthProvider.getCredential(credential.idToken, null)
        }
        user.reauthenticate(firebaseCredential).awaitUnit()
    }

    override suspend fun deleteUserDocumentTree(uid: String) {
        val cleanUid = uid.trim()
        require(cleanUid.isNotEmpty()) { "UID tidak boleh kosong saat menghapus dokumen Firestore" }
        deleteUserDocumentTreeAction(cleanUid)
    }

    override suspend fun deleteAccount() {
        val user = requireCurrentUser()
        user.delete().awaitUnit()
    }

    override suspend fun getSignInProviders(): Set<String> =
        firebaseAuth.currentUser
            ?.providerData
            ?.map { it.providerId }
            ?.toSet()
            .orEmpty()

    private fun requireCurrentUser(): FirebaseUser =
        firebaseAuth.currentUser ?: throw FirebaseAuthInvalidUserException(
            AuthErrorCode.USER_NOT_FOUND,
            "Tidak ada pengguna yang sedang masuk"
        )

    private fun FirebaseUser.toUserProfile(): UserProfile = UserProfile(
        uid = uid,
        displayName = displayName,
        email = email,
        createdAt = metadata?.creationTimestamp
    )

    private companion object {
        const val COLLECTION_USERS = "users"
        const val FIELD_DISPLAY_NAME = "displayName"
        const val FIELD_EMAIL = "email"
        const val FIELD_CREATED_AT = "createdAt"
        const val MAX_FIRESTORE_BATCH_SIZE = 450
        val USER_SUBCOLLECTIONS = listOf(
            "favorites",
            "recipes",
            "shoppingRecipes",
            "shoppingItems"
        )
    }
}

private val directTaskExecutor = Executor { runnable -> runnable.run() }

private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { continuation ->
    addOnCompleteListener(directTaskExecutor) { task ->
        if (task.isCanceled) {
            continuation.cancel()
        } else {
            val exception = task.exception
            if (exception != null) {
                continuation.resumeWithException(exception)
            } else {
                continuation.resume(task.result)
            }
        }
    }
}

private suspend fun Task<Void>.awaitUnit() = suspendCancellableCoroutine<Unit> { continuation ->
    addOnCompleteListener(directTaskExecutor) { task ->
        if (task.isCanceled) {
            continuation.cancel()
        } else {
            val exception = task.exception
            if (exception != null) {
                continuation.resumeWithException(exception)
            } else {
                continuation.resume(Unit)
            }
        }
    }
}
