package hr.foi.tunnelwatch.data

import hr.foi.tunnelwatch.core.auth.TokenStorage

class FakeTokenStorage(
    var storedToken: String? = null,
    var failOnRead: Boolean = false,
) : TokenStorage {
    var saveCalls = 0
        private set
    var clearCalls = 0
        private set

    override suspend fun getToken(): String? {
        if (failOnRead) error("Corrupted storage")
        return storedToken
    }

    override suspend fun saveToken(token: String) {
        saveCalls++
        storedToken = token
    }

    override suspend fun clearToken() {
        clearCalls++
        storedToken = null
    }
}