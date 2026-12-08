package hr.foi.tunnelwatch.ui.login

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import hr.foi.tunnelwatch.core.auth.AuthRepository
import hr.foi.tunnelwatch.core.auth.LoginResult
import kotlinx.coroutines.launch

enum class LoginError { INVALID_CREDENTIALS, NETWORK_ERROR}

data class LoginState(
    val username: String = "",
    val password: String = "",
    val usernameError: Boolean = false,
    val passwordError: Boolean = false,
    val isLoading: Boolean = false,
    val error: LoginError? = null,
)

class LoginViewModel(
    private val authRepository: AuthRepository,
    private val onAuthenticated: suspend (String) -> Unit = {},
) : ViewModel() {

    var state by mutableStateOf(LoginState())
        private set

    fun onUsernameChange(value: String) {
        state = state.copy(username = value, usernameError = false, error = null)
    }

    fun onPasswordChange(value: String) {
        state = state.copy(password = value, passwordError = false, error = null)
    }

    fun login() {
        if (state.isLoading) return

        val usernameError = state.username.isBlank()
        val passwordError = state.password.isBlank()

        if (usernameError || passwordError) {
            state = state.copy(usernameError = usernameError, passwordError = passwordError)
            return
        }

        val username = state.username.trim()
        val password = state.password
        state = state.copy(isLoading = true, error = null)


        viewModelScope.launch {
            when (val result = authRepository.login(username, password)) {
                LoginResult.InvalidCredentials ->
                    state = state.copy(isLoading = false, error = LoginError.INVALID_CREDENTIALS)
                LoginResult.NetworkError ->
                    state = state.copy(isLoading = false, error = LoginError.NETWORK_ERROR)
                is LoginResult.Success -> {
                    onAuthenticated(result.token)
                    state = state.copy(isLoading = false)
                }
            }
        }
    }
}