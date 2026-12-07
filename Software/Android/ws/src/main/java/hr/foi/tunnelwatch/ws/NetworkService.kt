package hr.foi.tunnelwatch.ws

import hr.foi.tunnelwatch.ws.services.AlarmRulesService
import hr.foi.tunnelwatch.ws.services.LatestSignalsService
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object NetworkService {

    private const val BASE_URL = "http://10.0.2.2:5161/"

    private val retrofit: Retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    // Postojeći servis za alarmna pravila
    val alarmRulesService: AlarmRulesService =
        retrofit.create(AlarmRulesService::class.java)

    // PELEMENT-53: dohvat zadnjih vrijednosti signala
    val latestSignalsService: LatestSignalsService =
        retrofit.create(LatestSignalsService::class.java)
}