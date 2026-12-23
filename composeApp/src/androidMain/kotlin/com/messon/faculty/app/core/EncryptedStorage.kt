package com.messon.faculty.app.core

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.security.KeyStore

class EncryptedTokenStorage(context: Context) {
    companion object {
        const val KEY_FCM_TOKEN = "fcm_token"
        private const val PREFS_NAME = "push_prefs"
        private const val TAG = "EncryptedTokenStorage"
    }

    private val appContext = context.applicationContext
    private val prefs: SharedPreferences = openOrRecover()

    private fun openOrRecover(): SharedPreferences {
        return try {
            build()
        } catch (e: Exception) {
            Log.w(TAG, "EncryptedSharedPreferences init failed, recovering", e)
            deleteCorruptedState()
            try {
                build()
            } catch (e2: Exception) {
                Log.e(TAG, "Recovery failed, falling back to plaintext prefs", e2)
                appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            }
        }
    }

    private fun build(): SharedPreferences {
        val masterKey = MasterKey.Builder(appContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        return EncryptedSharedPreferences.create(
            appContext,
            PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    private fun deleteCorruptedState() {
        // 1. Delete the corrupted prefs file
        runCatching { appContext.deleteSharedPreferences(PREFS_NAME) }
            .onFailure { Log.w(TAG, "Failed to delete prefs", it) }

        // 2. Delete the surviving Keystore master key alias
        runCatching {
            val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            if (keyStore.containsAlias(MasterKey.DEFAULT_MASTER_KEY_ALIAS)) {
                keyStore.deleteEntry(MasterKey.DEFAULT_MASTER_KEY_ALIAS)
            }
        }.onFailure { Log.w(TAG, "Failed to delete keystore alias", it) }
    }

    fun saveToken(token: String) {
        prefs.edit().putString(KEY_FCM_TOKEN, token).apply()
    }

    fun getToken(): String? {
        return prefs.getString(KEY_FCM_TOKEN, null)
    }

    fun clearToken() {
        prefs.edit().remove(KEY_FCM_TOKEN).apply()
    }
}