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
        jwtToken: String?,
        fcmToken: String,
        deviceInfo: DeviceInfo
    ): AppResult<DeviceRegistrationResponse> {
        val request = DeviceRegistrationRequest(
            token = fcmToken,
            platform = deviceInfo.platform.name.lowercase(),
            deviceId = deviceInfo.deviceId,
            appVersion = deviceInfo.appVersion,
            osVersion = deviceInfo.osVersion,
            locale = deviceInfo.locale
        )
        Log.d(tag ="Notification kumar", message = {fcmToken})
        return notificationApi.registerDevice(jwtToken= jwtToken,request)
    }

    override suspend fun unregisterDevice(jwtToken: String?,deviceId: String): AppResult<Unit> {
        return notificationApi.unregisterDevice(jwtToken= jwtToken,deviceId)
    }

    override suspend fun updateDeviceToken(
        jwtToken: String?,
        deviceId: String,
        newFcmToken: String
    ): AppResult<DeviceRegistrationResponse> {
        val request = DeviceUpdateRequest(token = newFcmToken)
        return notificationApi.updateDevice(jwtToken = jwtToken,deviceId, request)
    }
}