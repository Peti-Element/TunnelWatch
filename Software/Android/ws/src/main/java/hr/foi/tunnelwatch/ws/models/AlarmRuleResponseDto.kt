package hr.foi.tunnelwatch.ws.models

import com.google.gson.annotations.SerializedName

/** Pravilo kako ga backend vraća iz /api/rules. Operator je npr. ">=", a severity npr. "Critical". */
data class AlarmRuleResponseDto(
    @SerializedName("id") val id: Int,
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