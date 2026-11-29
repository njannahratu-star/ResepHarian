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

    suspend fun deleteAccount(): AppResult<Unit>
}
