package com.messon.faculty.app.data.remote.network

import com.messon.faculty.app.core.AppError
import com.messon.faculty.app.data.remote.dto.DeviceRegistrationRequest
import com.messon.faculty.app.data.remote.dto.DeviceRegistrationResponse
import com.messon.faculty.app.data.remote.dto.DeviceUpdateRequest
import com.messon.faculty.app.utils.AppResult
import io.ktor.client.HttpClient
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.ServerResponseException
import io.ktor.client.request.delete
import io.ktor.client.request.header
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json
import  com.messon.faculty.app.utils.Result


private const val BASE_URL = "https://demo.messon.online"
private val json = Json { ignoreUnknownKeys = true }

class NotificationApiImpl(
    private val client: HttpClient,
) : NotificationApi {

    override suspend fun registerDevice(
        jwtToken: String?,
        request: DeviceRegistrationRequest
    ): AppResult<DeviceRegistrationResponse> = executeApiCall {
        val response = client.post("$BASE_URL/v1/devices") {
            contentType(ContentType.Application.Json)
            header("Authorization", "Bearer $jwtToken")
            setBody(request)
        }
        val raw = response.bodyAsText()
        println("DeviceReg register status=${response.status} body=$raw")
        if (!response.status.isSuccess()) {
            error("Register device failed HTTP ${response.status.value}: $raw")
        }
        json.decodeFromString<DeviceRegistrationResponse>(raw)
    }

    override suspend fun unregisterDevice(
        jwtToken: String?,
        deviceId: String
    ): AppResult<Unit> = executeApiCall {
        val response = client.delete("$BASE_URL/v1/devices/$deviceId") {
            header("Authorization", "Bearer $jwtToken")
        }
        val raw = response.bodyAsText()
        println("DeviceReg unregister status=${response.status} body=$raw")
        if (!response.status.isSuccess()) {
            error("Unregister device failed HTTP ${response.status.value}: $raw")
        }
        Unit
    }

    override suspend fun updateDevice(
        jwtToken: String?,
        deviceId: String,
        request: DeviceUpdateRequest
    ): AppResult<DeviceRegistrationResponse> = executeApiCall {
        val response = client.patch("$BASE_URL/v1/devices/$deviceId") {
            contentType(ContentType.Application.Json)
            header("Authorization", "Bearer $jwtToken")
            setBody(request)
        }
        val raw = response.bodyAsText()
        println("DeviceReg update status=${response.status} body=$raw")
        if (!response.status.isSuccess()) {
            error("Update device failed HTTP ${response.status.value}: $raw")
        }
        json.decodeFromString<DeviceRegistrationResponse>(raw)
    }

    private suspend inline fun <T> executeApiCall(
        crossinline block: suspend () -> T
    ): AppResult<T> = try {
        com.messon.faculty.app.utils.Result.Success(block())
    } catch (e: ClientRequestException) {
        com.messon.faculty.app.utils.Result.Error(
            when (e.response.status) {
                HttpStatusCode.Unauthorized -> AppError.Auth(e.message, e)
                HttpStatusCode.NotFound -> AppError.NotFound(e.message, e)
                HttpStatusCode.UnprocessableEntity -> AppError.Validation(e.message, e)
                HttpStatusCode.TooManyRequests -> {
                    val retryAfter = e.response.headers["Retry-After"]?.toIntOrNull()
                    AppError.RateLimited(retryAfter, e.message, e)
                }
                else -> AppError.Server(e.response.status.value, e.message, e)
            }
        )
    } catch (e: ServerResponseException) {
        Result.Error(AppError.Server(e.response.status.value, e.message, e))
    } catch (e: kotlinx.io.IOException) {
        Result.Error(AppError.Network(e.message ?: "Network error", e))
    } catch (e: Exception) {
        Result.Error(AppError.Unknown(e.message ?: "Unknown error", e))
    }
}