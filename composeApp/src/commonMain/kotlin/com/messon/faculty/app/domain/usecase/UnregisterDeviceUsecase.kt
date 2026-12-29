package com.messon.faculty.app.domain.usecase

import com.messon.faculty.app.core.AppError
import com.messon.faculty.app.domain.repository.DeviceRepository
import com.messon.faculty.app.utils.AppResult
import com.messon.faculty.app.utils.Result

class UnregisterDeviceUseCase(
    private val deviceRepository: DeviceRepository,
    private val jwtTokenProvider: suspend () -> String?,
) {
    suspend operator fun invoke(deviceId: String): AppResult<Unit> {
        val jwt = jwtTokenProvider()
            ?: return Result.Error(AppError.Auth("No access token", null))
        return deviceRepository.unregisterDevice(jwt, deviceId)
    }
}
