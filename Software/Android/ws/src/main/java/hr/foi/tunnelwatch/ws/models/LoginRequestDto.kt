package hr.foi.tunnelwatch.ws.models

import com.google.gson.annotations.SerializedName

/** POST /api/auth/login. */
data class LoginRequestDto(
    @SerializedName("username") val username: String,
    @SerializedName("password") val password: String,
)
