package hr.foi.tunnelwatch.data

import hr.foi.tunnelwatch.core.auth.TokenStorage
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface SessionState {
    data object Loading : SessionState
    data class Authenticated(val token: String) : SessionState
    data class Unauthenticated(val sessionExpired: Boolean = false) : SessionState
}

class SessionManager(
    private val tokenStorage: TokenStorage,
) {
    private val _state = MutableStateFlow<SessionState>(SessionState.Loading)
    val state: StateFlow<SessionState> = _state.asStateFlow()

    fun currentToken(): String? = (_state.value as? SessionState.Authenticated)?.token

    /** Samo lokalno spremljeni token */
    suspend fun restore() {
        val token = try {
            tokenStorage.getToken()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
        _state.value = if (token.isNullOrBlank()) {
            SessionState.Unauthenticated()
        } else {
            SessionState.Authenticated(token)
        }
    }

    suspend fun signIn(token: String) {
        tokenStorage.saveToken(token)
        _state.value = SessionState.Authenticated(token)
    }

    suspend fun signOut() {
        tokenStorage.clearToken()
        _state.value = SessionState.Unauthenticated(sessionExpired = false)
    }

    /** Za PELEMENT-109: kad backend vrati 401. Zakašnjeli 401 sa starim tokenom ne odjavljuje novu sesiju. */
    suspend fun expireSession(expiredToken: String? = null) {
        val current = _state.value as? SessionState.Authenticated ?: return
        if (expiredToken != null && current.token != expiredToken) return
        _state.value = SessionState.Unauthenticated(sessionExpired = true)
        tokenStorage.clearToken()
    }
}