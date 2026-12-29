package com.messon.faculty.app.domain.repository

import com.messon.faculty.app.data.remote.dto.DeviceRegistrationResponse
import com.messon.faculty.app.domain.dataModel.DeviceInfo
import com.messon.faculty.app.utils.AppResult

interface DeviceRepository {
    suspend fun registerDevice(jwtToken: String?, fcmToken: String, deviceInfo: DeviceInfo): AppResult<DeviceRegistrationResponse>
    suspend fun unregisterDevice(jwtToken: String?,deviceId: String): AppResult<Unit>
    suspend fun updateDeviceToken(jwtToken: String?,deviceId: String, newFcmToken: String): AppResult<DeviceRegistrationResponse>
}