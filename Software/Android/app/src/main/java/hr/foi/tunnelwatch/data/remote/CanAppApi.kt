package hr.foi.tunnelwatch.data.remote

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.GET

/**
 * REST API aplikacije CAN App na gatewayu (http://<adresa>:<port>/api/v1).
 * Zasad samo health; ostali endpointi dodaju se kad zatrebaju.
 */
interface CanAppApi {

    /** Format odgovora nije bitan, gleda se samo je li HTTP odgovor uspješan. */
    @GET("api/v1/health")
    suspend fun health(): Response<ResponseBody>
}
