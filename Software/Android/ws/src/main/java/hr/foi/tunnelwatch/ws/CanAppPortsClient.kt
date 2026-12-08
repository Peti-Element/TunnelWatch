package hr.foi.tunnelwatch.ws

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET

// Podaci o pojedinom CAN portu
data class CanPortDto(
    val name: String,
    val halName: String?,
    val enabled: Boolean
)

// Odgovor stvarnog CAN App API-ja
data class CanPortsResponse(
    val ports: List<CanPortDto>
)

// REST sučelje za CAN App
interface CanAppPortsService {

    @GET("api/v1/can/ports")
    suspend fun getPorts(): CanPortsResponse
}

// Mrežni klijent za dohvat dostupnih CAN portova
class CanAppPortsClient {

    suspend fun getPorts(
        address: String,
        networkPort: Int
    ): CanPortsResponse {

        val baseUrl = "http://$address:$networkPort/"

        val retrofit = Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(CanAppHttpClient.client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()


        val service = retrofit.create(
            CanAppPortsService::class.java
        )

        return service.getPorts()
    }
}