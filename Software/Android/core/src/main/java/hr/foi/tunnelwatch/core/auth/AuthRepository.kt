package hr.foi.tunnelwatch.core.auth

interface AuthRepository {
    suspend fun login(username: String, password: String): LoginResult
}

sealed interface LoginResult {
    data class Success(val token: String) : LoginResult
    data object InvalidCredentials : LoginResult
    data object NetworkError : LoginResult
}