package hr.foi.tunnelwatch.data.remote

import java.util.concurrent.TimeUnit
import kotlin.coroutines.cancellation.CancellationException
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import retrofit2.Retrofit

/** Sučelje da ViewModel ne ovisi o mreži, pa se u testovima može zamijeniti lažnim. */
fun interface GatewayHealthChecker {
    suspend fun isReachable(address: String, port: Int): Boolean
}

/**
 * Pita CAN App na gatewayu GET /api/v1/health. Gateway je dostupan ako stigne uspješan
 * HTTP odgovor unutar timeouta; sve ostalo (timeout, odbijena veza, neispravna adresa) je nedostupan.
 */
class RetrofitGatewayHealthChecker(
    private val client: OkHttpClient = defaultClient(),
) : GatewayHealthChecker {

    override suspend fun isReachable(address: String, port: Int): Boolean {
        // Svaki gateway ima svoju adresu, pa se Retrofit radi po pozivu (OkHttpClient je zajednički)
        val baseUrl = try {
            HttpUrl.Builder().scheme("http").host(address.trim()).port(port).build()
        } catch (e: IllegalArgumentException) {
            return false
        }
        val api = Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .build()
            .create(CanAppApi::class.java)

        return try {
            val response = api.health()
            response.body()?.close()
            response.errorBody()?.close()
            response.isSuccessful
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            false
        }
    }

    companion object {
        /** Kratko, da korisnik ne čeka dugo na Offline kad gateway nije spojen. */
        private const val TIMEOUT_SECONDS = 3L

        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .callTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()
    }
}
