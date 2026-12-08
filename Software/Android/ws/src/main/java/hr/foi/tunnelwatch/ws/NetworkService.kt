package hr.foi.tunnelwatch.ws

import hr.foi.tunnelwatch.ws.services.AlarmRulesService
import hr.foi.tunnelwatch.ws.services.IAlarmsService
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object NetworkService {
    private const val BASE_URL = "http://10.0.2.2:5161/"

    private val retrofit: Retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val alarmRulesService: AlarmRulesService = retrofit.create(AlarmRulesService::class.java)

    val alarmService: IAlarmsService = retrofit.create(IAlarmsService::class.java)
}