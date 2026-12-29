package com.messon.faculty.app.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import com.messon.faculty.app.core.AppError
import com.messon.faculty.app.core.PushNotificationManager
import com.messon.faculty.app.core.auth.AuthSecureStorage
import com.messon.faculty.app.domain.dataModel.DeviceInfo
import com.messon.faculty.app.domain.dataModel.NotificationState
import com.messon.faculty.app.domain.dataModel.PermissionStatus
import com.messon.faculty.app.domain.repository.DeviceRepository
import com.messon.faculty.app.domain.usecase.RegisterDeviceUseCase
import com.messon.faculty.app.domain.usecase.UnregisterDeviceUseCase
import com.messon.faculty.app.presentation.ui.uiState.NotificationUiState
import com.messon.faculty.app.utils.onFailure
import com.messon.faculty.app.utils.onSuccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch



class NotificationViewModel(
    private val registerDeviceUseCase: RegisterDeviceUseCase,
    private val unregisterDeviceUseCase: UnregisterDeviceUseCase,
    private val deviceRepository: DeviceRepository,
    private val pushNotificationManager: PushNotificationManager,
    private val secureStorage: AuthSecureStorage,
    ) : ViewModel() {
    val Log = Logger.withTag("CMP_LOG")
    private val _uiState = MutableStateFlow(NotificationUiState())
    val uiState: StateFlow<NotificationUiState> = _uiState.asStateFlow()

    private var currentDeviceId: String? = null
    private var latestToken: String? = null

    init {
        println("DEBUG NotificationViewModel init")
        viewModelScope.launch(Dispatchers.Main) {
            pushNotificationManager.observeNotifications().collect { payload ->
                _uiState.update { state ->
                    state.copy(
                        notifications = state.notifications + payload,
                        unreadCount = state.unreadCount + 1
                    )
                }
            }
        }

        viewModelScope.launch(Dispatchers.IO) {
            pushNotificationManager.observeTokenRefresh().collect { newToken ->
                latestToken = newToken
                val state = _uiState.value.notificationState
                if (state is NotificationState.Registered) {
                    currentDeviceId?.let { deviceId ->
                        val jwtToken = secureStorage.getAccessToken()
                        deviceRepository.updateDeviceToken(jwtToken=jwtToken,deviceId, newToken).onSuccess {
                            _uiState.update { it.copy(notificationState = NotificationState.Registered(newToken)) }
                        }
                    }
                }
            }
        }
    }

    fun onLogout(deviceId: String) {
        _uiState.update { it.copy(notificationState = NotificationState.Unregistering) }
        viewModelScope.launch(Dispatchers.IO) {
            unregisterDeviceUseCase(
                deviceId = deviceId
            )
                .onSuccess {
                    _uiState.update { it.copy(notificationState = NotificationState.Unregistered) }
                    pushNotificationManager.unregisterFromPushNotifications()
                    currentDeviceId = null
                    latestToken = null
                }
                .onFailure { error ->
                    _uiState.update { it.copy(notificationState = NotificationState.Error(error)) }
                }
        }
    }

    fun checkPermission(): PermissionStatus {
        return pushNotificationManager.notificationPermissionStatus()
    }

    fun onPermissionResult(status: PermissionStatus, deviceInfo: DeviceInfo?) {
        Log.d(tag = "Notification kumar", message = { "▶ VM onPermissionResult: status=$status, deviceInfo=${deviceInfo != null}" })
        _uiState.update { it.copy(permissionStatus = status) }
        when (status) {
            PermissionStatus.GRANTED -> {
                if (deviceInfo == null) {
                    Log.e(tag = "Notification kumar", message = { "▶ deviceInfo is null — skipping registerDevice" })
                } else {
                    registerDevice(deviceInfo)
                }
            }
            else -> {
                Log.d(tag = "Notification kumar", message = { "▶ permission denied → setting PermissionDenied state" })
                _uiState.update {
                    it.copy(notificationState = NotificationState.PermissionDenied)
                }
            }
        }
    }

    fun retryRegistration(deviceInfo: DeviceInfo) {
        _uiState.update { it.copy(notificationState = NotificationState.Unregistered) }
        registerDevice(deviceInfo)
    }

    fun markNotificationsRead() {
        _uiState.update { it.copy(unreadCount = 0) }
    }


    fun registerDevice(deviceInfo: DeviceInfo) {
        Log.d(tag = "Notification kumar", message = { "▶ VM registerDevice called, state=${_uiState.value.notificationState}, permission=${_uiState.value.permissionStatus}" })

        val current = _uiState.value.notificationState
        if (current is NotificationState.Registering || current is NotificationState.Registered) {
            Log.d(tag = "Notification kumar", message = { "▶ registerDevice skipped, state=$current" })
            return
        }

        if (_uiState.value.permissionStatus != PermissionStatus.GRANTED) {
            Log.d(tag = "Notification kumar", message = { "▶ registerDevice: permission not granted, setting PermissionDenied" })
            _uiState.update { it.copy(notificationState = NotificationState.PermissionDenied) }
            return
        }

        Log.d(tag = "Notification kumar", message = { "▶ registerDevice: setting Registering, launching coroutine" })
        _uiState.update { it.copy(notificationState = NotificationState.Registering) }

        viewModelScope.launch(Dispatchers.IO) {
            Log.d(tag = "Notification kumar", message = { "▶ calling registerForPushNotifications" })
            pushNotificationManager.registerForPushNotifications()

            Log.d(tag = "Notification kumar", message = { "▶ calling awaitToken (10s timeout)" })
            val token = pushNotificationManager.awaitToken(timeoutMs = 10_000)
            Log.d(tag = "Notification kumar", message = { "▶ awaitToken returned: ${token?.take(20)}" })

            if (token == null) {
                Log.e(tag = "Notification kumar", message = { "▶ FCM token unavailable — timeout" })
                _uiState.update {
                    it.copy(notificationState = NotificationState.Error(error = AppError.Unknown("FCM Token Unavailable")))
                }
                return@launch
            }
            latestToken = token

            Log.d(tag = "Notification kumar", message = { "▶ calling registerDeviceUseCase" })
            registerDeviceUseCase(deviceInfo)
                .onSuccess { response ->
                    Log.d(tag = "Notification kumar", message = { "▶ registerDeviceUseCase success" })
                    currentDeviceId = deviceInfo.deviceId
                    _uiState.update {
                        it.copy(notificationState = NotificationState.Registered(token))
                    }
                }
                .onFailure { error ->
                    Log.e(tag = "Notification kumar", message = { "▶ registerDeviceUseCase failed: $error" })
                    _uiState.update {
                        it.copy(notificationState = NotificationState.Error(error))
                    }
                }
        }
    }

}