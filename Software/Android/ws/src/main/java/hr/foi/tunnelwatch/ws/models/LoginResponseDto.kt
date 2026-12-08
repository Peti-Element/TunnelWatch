package hr.foi.tunnelwatch.ws.models

import com.google.gson.annotations.SerializedName

/** Backend response: {"token": "<jwt>"}. */
data class LoginResponseDto(
    @SerializedName("token") val token: String?,
)
