package hr.foi.tunnelwatch.ws

import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/**
 * Zajednički HTTP klijent za CAN App REST i WebSocket.
 * Koristi se tijekom cijelog životnog vijeka aplikacijskog procesa.
 */
internal object CanAppHttpClient {

    val client: OkHttpClient = OkHttpClient.Builder()
        .pingInterval(15, TimeUnit.SECONDS)
        .build()
}