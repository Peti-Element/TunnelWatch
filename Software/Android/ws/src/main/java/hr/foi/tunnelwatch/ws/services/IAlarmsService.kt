package hr.foi.tunnelwatch.ws.services

import hr.foi.tunnelwatch.ws.models.AlarmResponseDto
import retrofit2.http.GET

interface IAlarmsService {
    @GET("api/alarms/active")
    suspend fun getActive(): List<AlarmResponseDto>
}