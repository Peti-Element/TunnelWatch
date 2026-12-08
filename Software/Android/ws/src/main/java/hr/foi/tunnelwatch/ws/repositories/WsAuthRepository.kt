package hr.foi.tunnelwatch.ws.repositories

import hr.foi.tunnelwatch.core.auth.AuthRepository
import hr.foi.tunnelwatch.core.auth.LoginResult
import hr.foi.tunnelwatch.ws.NetworkService
import hr.foi.tunnelwatch.ws.models.LoginRequestDto
import hr.foi.tunnelwatch.ws.services.AuthService
import kotlin.coroutines.cancellation.CancellationException

/**
 * AuthRepository za POST /api/auth/login.
 * Sve HTTP i mrežne greške prevodi u LoginResult kako UI ne bi lovio Retrofit/OkHttp iznimke.
 */
class WsAuthRepository(
    private val service: AuthService = NetworkService.authService,
) : AuthRepository {

    override suspend fun login(username: String, password: String): LoginResult {
        return try {
            val response = service.login(LoginRequestDto(username, password))
            when {
                response.isSuccessful -> {
                    val token = response.body()?.token
                    if (token.isNullOrBlank()) {
                        LoginResult.NetworkError
                    } else {
                        LoginResult.Success(token)
                    }
                }
                response.code() == HTTP_UNAUTHORIZED -> LoginResult.InvalidCredentials
                else -> LoginResult.NetworkError
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            LoginResult.NetworkError
        }
    }

    private companion object {
        const val HTTP_UNAUTHORIZED = 401
    }
}
