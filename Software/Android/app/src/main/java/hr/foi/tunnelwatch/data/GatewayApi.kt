
package hr.foi.tunnelwatch.data

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path

// Podaci jednog signala koje vraća backend
data class LatestSignalDto(
    val name: String,
    val value: Double,
    val unit: String?,
    val timestamp: String
)

// Definicija API zahtjeva
interface GatewayApi {

    @GET("api/gateways/{id}/latest")
    suspend fun getLatestSignals(
        @Path("id") gatewayId: String
    ): List<LatestSignalDto>
}

// Konfiguracija veze s backendom
object TunnelWatchApi {

    private val retrofit = Retrofit.Builder()
        .baseUrl("http://127.0.0.1:5161/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val service: GatewayApi =
        retrofit.create(GatewayApi::class.java)
}
