package hr.foi.tunnelwatch.ws.services

import hr.foi.tunnelwatch.ws.models.AlarmRuleRequestDto
import hr.foi.tunnelwatch.ws.models.AlarmRuleResponseDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface AlarmRulesService {

    @GET("api/rules")
    suspend fun getRules(): List<AlarmRuleResponseDto>

    @GET("api/rules/{id}")
    suspend fun getRule(@Path("id") id: Int): Response<AlarmRuleResponseDto>

    @POST("api/rules")
    suspend fun createRule(@Body request: AlarmRuleRequestDto): AlarmRuleResponseDto

    @PUT("api/rules/{id}")
    suspend fun updateRule(@Path("id") id: Int, @Body request: AlarmRuleRequestDto): AlarmRuleResponseDto

    @DELETE("api/rules/{id}")
    suspend fun deleteRule(@Path("id") id: Int): Response<Unit>
}