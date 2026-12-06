package hr.foi.tunnelwatch.ui.login

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import hr.foi.tunnelwatch.core.auth.AuthRepository

data class LoginState(
    val username: String = "",
    val password: String = "",
    val usernameError: Boolean = false,
    val passwordError: Boolean = false,
)

class LoginViewModel(
    private val authRepository: AuthRepository,
) : ViewModel() {

    var state by mutableStateOf(LoginState())
        private set

    fun onUsernameChange(value: String) {

        state = state.copy(username = value)
    }

    fun onPasswordChange(value: String) {
        state = state.copy(password = value)
    }

    fun login() {
        if (state.username.isBlank() || state.password.isBlank()) {
            state = state.copy(usernameError = true, passwordError = true)
            return
        }
        // Uspješnu prijavu još ne pišemo, za nju još nema testa
    }
}