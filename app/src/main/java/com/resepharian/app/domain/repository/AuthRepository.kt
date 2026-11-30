package com.resepharian.app.domain.repository

import com.resepharian.app.core.common.AppResult
import com.resepharian.app.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow

/**
 * Kontrak repository autentikasi dan sesi pengguna.
 */
interface AuthRepository {

    val currentUid: Flow<String?>

    val currentUser: Flow<UserProfile?>

    suspend fun signInWithEmail(email: String, password: String): AppResult<UserProfile>

    suspend fun registerWithEmail(
        displayName: String,
        email: String,
        password: String
    ): AppResult<UserProfile>

    suspend fun signInWithGoogle(idToken: String): AppResult<UserProfile>

    suspend fun sendPasswordReset(email: String): AppResult<Unit>

    suspend fun signOut(): AppResult<Unit>

    suspend fun reauthenticateWithEmail(email: String, password: String): AppResult<Unit>

    suspend fun reauthenticateWithGoogle(idToken: String): AppResult<Unit>

    suspend fun deleteRemoteUserData(uid: String): AppResult<Unit>

    suspend fun clearLocalUserData(uid: String): AppResult<Unit>

    suspend fun deleteAccount(): AppResult<Unit>

    suspend fun getSignInProviders(): Set<String>
}
