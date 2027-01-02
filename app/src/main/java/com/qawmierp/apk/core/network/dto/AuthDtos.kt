package com.qawmierp.apk.core.network.dto

import kotlinx.serialization.Serializable

@Serializable
data class LoginRequest(
    val identifier: String,
    val password: String
)

@Serializable
data class RegisterRequest(
    val madrasa_name: String,
    val full_name: String,
    val email: String,
    val password: String,
    val phone: String,
    val address: String
)

@Serializable
data class RefreshRequest(
    val refresh_token: String
)

@Serializable
data class AuthDataDto(
    val access_token: String,
    val refresh_token: String,
    val token_type: String = "Bearer",
    val expires_in: @Serializable(with = FlexibleLong3600Serializer::class) Long = 3600,
    val expires_at: @Serializable(with = FlexibleLongDefaultSerializer::class) Long = 0,
    val user: UserDto,
    val madrasa: MadrasaDto? = null
)

@Serializable
data class RefreshDataDto(
    val access_token: String,
    val refresh_token: String,
    val token_type: String = "Bearer",
    val expires_in: @Serializable(with = FlexibleLong3600Serializer::class) Long = 3600,
    val expires_at: @Serializable(with = FlexibleLongDefaultSerializer::class) Long = 0
)

@Serializable
data class MeDataDto(
    val user: UserDto,
    val madrasa: MadrasaDto? = null
)

@Serializable
data class LogoutDataDto(
    val logged_out: @Serializable(with = FlexibleBooleanDefaultSerializer::class) Boolean = true
)

@Serializable
data class UserDto(
    val id: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val email: String? = null,
    val full_name: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val phone: String? = null,
    val role: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "student",
    val roles: @Serializable(with = FlexibleStringListSerializer::class) List<String> = emptyList(),
    val permissions: @Serializable(with = FlexibleStringListSerializer::class) List<String> = emptyList(),
    val madrasa_id: String? = null,
    val student_id_code: @Serializable(with = FlexibleStringSerializer::class) String? = null,
    val teacher_id: String? = null,
    val is_portal_user: @Serializable(with = FlexibleBooleanSerializer::class) Boolean? = null,
    val photo_url: String? = null,
    val designation: String? = null,
    val is_default_password: @Serializable(with = FlexibleBooleanDefaultSerializer::class) Boolean = false
)

@Serializable
data class MadrasaDto(
    val id: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val name: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val address: String? = null,
    val contact_phone: String? = null,
    val contact_email: String? = null,
    val logo_url: String? = null
)

@Serializable
data class ChangePasswordRequest(
    val current_password: String,
    val new_password: String
)

@Serializable
data class ChangePasswordResultDto(
    val changed: @Serializable(with = FlexibleBooleanDefaultSerializer::class) Boolean = false
)
