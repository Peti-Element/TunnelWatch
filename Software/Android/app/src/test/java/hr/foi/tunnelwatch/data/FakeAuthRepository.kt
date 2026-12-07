package hr.foi.tunnelwatch.data

import hr.foi.tunnelwatch.core.auth.AuthRepository
import hr.foi.tunnelwatch.core.auth.LoginResult
import kotlinx.coroutines.CompletableDeferred

class FakeAuthRepository(
    var result: LoginResult = LoginResult.Success("token"),
) : AuthRepository {
    var pending: CompletableDeferred<LoginResult>? = null
    var loginCalls = 0
        private set
    var lastUsername: String? = null
        private set
    var lastPassword: String? = null
        private set

    override suspend fun login(username: String, password: String): LoginResult {
        loginCalls++
        lastUsername = username
        lastPassword = password
        return pending?.await() ?: result
    }
}