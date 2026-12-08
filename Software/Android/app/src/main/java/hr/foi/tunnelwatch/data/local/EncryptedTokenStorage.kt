package hr.foi.tunnelwatch.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import hr.foi.tunnelwatch.core.auth.TokenStorage
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.first

private const val AUTH_DATASTORE_NAME = "auth_session"

private val Context.authDataStore by preferencesDataStore(name = AUTH_DATASTORE_NAME)

class EncryptedTokenStorage(
    context: Context,
    private val cryptoManager: CryptoManager = CryptoManager(),
) : TokenStorage {

    private val dataStore = context.applicationContext.authDataStore

    override suspend fun getToken(): String? {
        val encrypted = dataStore.data.first()[TOKEN_KEY] ?: return null
        return try {
            cryptoManager.decrypt(encrypted)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Umjesto rušenja, traži novi token
            clearToken()
            null
        }
    }

    override suspend fun saveToken(token: String) {
        val encrypted = cryptoManager.encrypt(token)
        dataStore.edit { prefs -> prefs[TOKEN_KEY] = encrypted }
    }

    override suspend fun clearToken() {
        dataStore.edit { prefs -> prefs.remove(TOKEN_KEY) }
    }

    private companion object {
        val TOKEN_KEY = stringPreferencesKey("jwt_token")
    }
}