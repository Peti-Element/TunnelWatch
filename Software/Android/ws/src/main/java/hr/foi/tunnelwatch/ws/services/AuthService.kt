package hr.foi.tunnelwatch.ws.services

import hr.foi.tunnelwatch.ws.models.LoginRequestDto
import hr.foi.tunnelwatch.ws.models.LoginResponseDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

interface AuthService {

    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequestDto): Response<LoginResponseDto>
}
