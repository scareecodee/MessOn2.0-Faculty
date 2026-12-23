package com.messon.faculty.app.domain.repository

import co.touchlab.kermit.Logger
import com.messon.faculty.app.data.remote.dto.DeviceRegistrationRequest
import com.messon.faculty.app.data.remote.dto.DeviceUpdateRequest
import com.messon.faculty.app.data.remote.network.NotificationApi
import com.messon.faculty.app.domain.dataModel.DeviceInfo
import com.messon.faculty.app.utils.AppResult
import com.messon.faculty.app.data.remote.dto.DeviceRegistrationResponse


class DeviceRepositoryImpl(
    private val notificationApi: NotificationApi
) : DeviceRepository {
    val Log = Logger.withTag("CMP_LOG")

    override suspend fun registerDevice(
        token: String,
        deviceInfo: DeviceInfo
    ): AppResult<DeviceRegistrationResponse> {
        val request = DeviceRegistrationRequest(
            token = token,
            platform = deviceInfo.platform.name,
            deviceId = deviceInfo.deviceId,
            appVersion = deviceInfo.appVersion,
            osVersion = deviceInfo.osVersion,
            locale = deviceInfo.locale
        )

        Log.d(tag ="Notification kumar", message = { token })
        return notificationApi.registerDevice(request)
    }

    override suspend fun unregisterDevice(deviceId: String): AppResult<Unit> {
        return notificationApi.unregisterDevice(deviceId)
    }

    override suspend fun updateDeviceToken(
        deviceId: String,
        newToken: String
    ): AppResult<DeviceRegistrationResponse> {
        val request = DeviceUpdateRequest(token = newToken)
        return notificationApi.updateDevice(deviceId, request)
    }
}