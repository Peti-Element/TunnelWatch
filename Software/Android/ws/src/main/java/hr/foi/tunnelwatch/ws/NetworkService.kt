package hr.foi.tunnelwatch.ws

import hr.foi.tunnelwatch.ws.services.AlarmRulesService
import hr.foi.tunnelwatch.ws.services.AuthService
import hr.foi.tunnelwatch.ws.services.IAlarmsService
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/**
 * Backend API klijent. Odvojen od CAN App klijenta kako bi interceptor za
 * Authorization: Bearer išao samo prema backendu, nikad prema gatewayu.
 */
class BackendClient(
    baseUrl: String = DEFAULT_BASE_URL,
    okHttpClient: OkHttpClient = defaultOkHttpClient(),
) {
    private val retrofit: Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val alarmRulesService: AlarmRulesService = retrofit.create(AlarmRulesService::class.java)
    val alarmService: IAlarmsService = retrofit.create(IAlarmsService::class.java)
    val authService: AuthService = retrofit.create(AuthService::class.java)

    companion object {
        const val DEFAULT_BASE_URL = "http://10.0.2.2:5161/"
        private const val TIMEOUT_SECONDS = 10L

        fun defaultOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()
    }
}

object NetworkService {
    private val defaultClient = BackendClient()

    val alarmRulesService: AlarmRulesService get() = defaultClient.alarmRulesService
    val alarmService: IAlarmsService get() = defaultClient.alarmService
    val authService: AuthService get() = defaultClient.authService
}
