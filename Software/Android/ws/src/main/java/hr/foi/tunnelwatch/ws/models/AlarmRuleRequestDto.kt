package hr.foi.tunnelwatch.ws.models

import com.google.gson.annotations.SerializedName

/** Tijelo zahtjeva za POST i PUT /api/rules - isto kao odgovor, ali bez id-ja (id je u URL-u ili ga dodjeljuje baza). */
data class AlarmRuleRequestDto(
    @SerializedName("gatewayId") val gatewayId: String,
    @SerializedName("signalName") val signalName: String,
    @SerializedName("operator") val operator: String,
    @SerializedName("threshold") val threshold: Double,
    @SerializedName("durationSeconds") val durationSeconds: Int,
    @SerializedName("hysteresis") val hysteresis: Double,
    @SerializedName("severity") val severity: String,
    @SerializedName("repeatSuppressionSeconds") val repeatSuppressionSeconds: Int,
    @SerializedName("enabled") val enabled: Boolean,
)