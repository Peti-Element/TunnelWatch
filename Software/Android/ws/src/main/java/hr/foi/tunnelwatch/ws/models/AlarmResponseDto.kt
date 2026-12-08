package hr.foi.tunnelwatch.ws.models

import com.google.gson.annotations.SerializedName

data class AlarmResponseDto(
    @SerializedName("id") val id: Int,
    @SerializedName("ruleId") val ruleId: Int?,
    @SerializedName("gatewayId") val gatewayId: String,
    @SerializedName("signalName") val signalName: String,
    @SerializedName("value") val value: Double,
    @SerializedName("unit") val unit: String?,
    @SerializedName("severity") val severity: String,
    @SerializedName("raisedAt") val raisedAt: String,
    @SerializedName("isSimulated") val isSimulated: Boolean
)