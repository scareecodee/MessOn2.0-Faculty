package com.messon.faculty.app.core.auth

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.CustomCredential
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.messon.faculty.app.utils.NetworkError
import com.messon.faculty.app.utils.Result
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import kotlin.time.Duration.Companion.milliseconds

class GoogleAuthAndroid(
    private val serverClientId: String,
    private val context: Context,
) : GoogleAuth {

    private val credentialManager = CredentialManager.create(context)

    override suspend fun getGoogleToken(): Result<String, NetworkError> {
        if (context !is Activity) {
            Log.e("GoogleAuth", "Context is not an Activity: ${context::class.java.name}")
            return Result.Error(NetworkError.UNKNOWN)
        }

        return try {
            Log.d("GoogleAuth", "Building GetGoogleIdOption, clientId=$serverClientId")

            val option = GetGoogleIdOption.Builder()
                .setServerClientId(serverClientId)
                .setFilterByAuthorizedAccounts(false)
                .setAutoSelectEnabled(false)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(option)
                .build()

            Log.d("GoogleAuth", "Calling getCredential (15s timeout)")
            val result = withTimeout(15_000L.milliseconds) {
                credentialManager.getCredential(context, request)
            }
            Log.d("GoogleAuth", "getCredential returned, type=${result.credential.type}")

            val credential = result.credential
            Log.d("GoogleAuth", "Credential class = ${credential::class.java.name}")

            if (
                credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val token = GoogleIdTokenCredential
                    .createFrom(credential.data)
                    .idToken
                Log.d("GoogleAuth", "Got idToken (len=${token.length})")
                Result.Success(token)
            } else {
                Log.d("GoogleAuth", "Unexpected credential type: ${credential.type}")
                Result.Error(NetworkError.INVALID_CREDENTIAL)
            }

        } catch (e: TimeoutCancellationException) {
            // IMPORTANT: log before rethrowing.
            Log.d("GoogleAuth", "getCredential TIMED OUT after 15s")
            throw e

        } catch (e: CancellationException) {
            // Rethrow so the parent coroutine knows it was cancelled.
            Log.d("GoogleAuth", "Cancelled: ${e.message}")
            throw e

        } catch (e: NoCredentialException) {
            Log.d("GoogleAuth", "NoCredentialException: ${e.message}")
            Result.Error(NetworkError.UNAUTHORIZED)

        } catch (e: GetCredentialException) {
            Log.d("GoogleAuth", "GetCredentialException: ${e.message}", e)
            Result.Error(NetworkError.SERVER_ERROR)

        } catch (e: Exception) {
            Log.e("GoogleAuth", "Unknown exception", e)
            Result.Error(NetworkError.UNKNOWN)
        }
    }
}