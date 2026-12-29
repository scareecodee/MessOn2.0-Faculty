package com.messon.faculty.app.data.remote.dto
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class DeviceRegistrationRequest(

    @SerialName("token")
    val token: String,

    @SerialName("platform")
    val platform: String,

    @SerialName("device_id")
    val deviceId: String,

    @SerialName("app_version")
    val appVersion: String,

    @SerialName("os_version")
    val osVersion: String,

    @SerialName("locale")
    val locale: String
)

@Serializable
data class DeviceRegistrationResponse(
    @SerialName("id")
    val id: String,

    @SerialName("user_id")
    val userId: String,

    @SerialName("device_id")
    val deviceId: String,

    @SerialName("token")
    val token: String,

    @SerialName("platform")
    val platform: String,

    @SerialName("is_active")
    val isActive: Boolean,

    @SerialName("created_at")
    val createdAt: String,

    @SerialName("updated_at")
    val updatedAt: String? = null
)

@Serializable
data class DeviceUpdateRequest(
    @SerialName("token")
    val token: String? = null,

    @SerialName("app_version")
    val appVersion: String? = null,

    @SerialName("os_version")
    val osVersion: String? = null,

    @SerialName("locale")
    val locale: String? = null
)