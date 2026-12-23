package com.messon.faculty.app.core

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.google.firebase.messaging.FirebaseMessaging
import com.messon.faculty.app.domain.dataModel.NotificationPayload
import com.messon.faculty.app.domain.dataModel.PermissionStatus
import com.messon.faculty.app.services.NotificationChannelManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds

actual class PushNotificationManager actual constructor() {

    private val context = AndroidContextHolder.appContext
    private val tokenStorage = EncryptedTokenStorage(context)

    companion object {
        val notificationsFlow = MutableSharedFlow<NotificationPayload>(extraBufferCapacity = 64)
        val tokenRefreshFlow = MutableSharedFlow<String>(extraBufferCapacity = 1)
    }

    actual fun registerForPushNotifications() {
        NotificationChannelManager.createChannels(context)
        CoroutineScope(Dispatchers.IO).launch { awaitToken() }
    }

    actual fun unregisterFromPushNotifications() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                FirebaseMessaging.getInstance().deleteToken().await()
                tokenStorage.clearToken()
            } catch (_: Exception) { }
        }
    }

    actual fun observeNotifications(): Flow<NotificationPayload> =
        notificationsFlow.asSharedFlow()

    actual fun observeTokenRefresh(): Flow<String> =
        tokenRefreshFlow.asSharedFlow()

    actual fun notificationPermissionStatus(): PermissionStatus {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) PermissionStatus.GRANTED else PermissionStatus.DENIED
        } else {
            if (NotificationManagerCompat.from(context).areNotificationsEnabled())
                PermissionStatus.GRANTED else PermissionStatus.DENIED
        }
    }

    actual suspend fun getCurrentToken(): String? = tokenStorage.getToken()

    actual suspend fun awaitToken(timeoutMs: Long): String? {
        tokenStorage.getToken()?.let {
            println("▶ awaitToken: cached token found: ${it.take(20)}...")
            return it
        }

        println("▶ awaitToken: no cached token, calling FirebaseMessaging.token.await()")
        return withTimeoutOrNull(timeoutMs.milliseconds) {
            try {
                val token = FirebaseMessaging.getInstance().token.await()
                println("▶ awaitToken: token obtained: ${token.take(20)}...")
                tokenStorage.saveToken(token)
                token
            } catch (e: Exception) {
                println("▶ awaitToken: FirebaseMessaging.token.await() failed: ${e::class.simpleName}: ${e.message}")
                e.printStackTrace()
                null
            }
        }
    }
}