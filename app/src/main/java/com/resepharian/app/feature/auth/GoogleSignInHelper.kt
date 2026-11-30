package com.resepharian.app.feature.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.resepharian.app.R
import kotlinx.coroutines.CancellationException

/**
 * Hasil permintaan kredensial akun Google melalui Credential Manager.
 */
sealed interface GoogleSignInResult {
    data class Success(val idToken: String) : GoogleSignInResult
    data object Cancelled : GoogleSignInResult
    data object NoCredential : GoogleSignInResult
    data class Failed(val cause: Throwable? = null) : GoogleSignInResult
}

/**
 * Pembungkus Credential Manager dengan [GetGoogleIdOption] dan `default_web_client_id`.
 */
class GoogleSignInHelper {

    suspend fun signIn(context: Context): GoogleSignInResult {
        val serverClientId = context.getString(R.string.default_web_client_id).trim()
        if (serverClientId.isEmpty()) {
            return GoogleSignInResult.Failed()
        }

        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(serverClientId)
            .setAutoSelectEnabled(false)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        val activityContext = context.findActivity() ?: context
        val credentialManager = CredentialManager.create(activityContext)

        return try {
            val response = credentialManager.getCredential(
                context = activityContext,
                request = request
            )
            val credential = response.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val idToken = googleCredential.idToken.trim()
                if (idToken.isNotEmpty()) {
                    GoogleSignInResult.Success(idToken)
                } else {
                    GoogleSignInResult.Failed()
                }
            } else {
                GoogleSignInResult.Failed()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: GetCredentialCancellationException) {
            GoogleSignInResult.Cancelled
        } catch (_: NoCredentialException) {
            GoogleSignInResult.NoCredential
        } catch (e: GoogleIdTokenParsingException) {
            GoogleSignInResult.Failed(e)
        } catch (e: GetCredentialException) {
            GoogleSignInResult.Failed(e)
        } catch (t: Throwable) {
            GoogleSignInResult.Failed(t)
        }
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}
