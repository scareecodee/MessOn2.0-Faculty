package com.messon.faculty.app.data.remote.network

import com.messon.faculty.app.data.remote.dto.DeviceRegistrationRequest
import com.messon.faculty.app.data.remote.dto.DeviceRegistrationResponse
import com.messon.faculty.app.data.remote.dto.DeviceUpdateRequest
import com.messon.faculty.app.utils.AppResult

interface NotificationApi {
    suspend fun registerDevice(jwtToken: String?, request: DeviceRegistrationRequest): AppResult<DeviceRegistrationResponse>
    suspend fun unregisterDevice(jwtToken: String?,deviceId: String): AppResult<Unit>
    suspend fun updateDevice(jwtToken: String?,deviceId: String, request: DeviceUpdateRequest): AppResult<DeviceRegistrationResponse>
}