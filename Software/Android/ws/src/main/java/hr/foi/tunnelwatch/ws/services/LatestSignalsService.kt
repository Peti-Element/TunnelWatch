package hr.foi.tunnelwatch.ws.services

import retrofit2.http.GET
import retrofit2.http.Path

data class LatestSignalDto(
    val name: String,
    val value: Double,
    val unit: String?,
    val timestamp: String
)

interface LatestSignalsService {

    @GET("api/gateways/{id}/latest")
    suspend fun getLatestSignals(
        @Path("id") gatewayId: String
    ): List<LatestSignalDto>
}