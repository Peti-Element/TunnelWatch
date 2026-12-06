
package hr.foi.tunnelwatch.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// Jedna DataStore instanca za aplikaciju
private val Context.favouritesDataStore by preferencesDataStore(
    name = "favourites"
)

class FavouritesRepository(context: Context) {

    private val appContext = context.applicationContext

    // Svaki gateway ima vlastiti popis favorita
    private fun favouritesKey(gatewayId: String) =
        stringSetPreferencesKey("favourite_signals_$gatewayId")

    // Dohvat spremljenih favorita
    fun favouritesFor(gatewayId: String): Flow<Set<String>> =
        appContext.favouritesDataStore.data.map { preferences ->
            preferences[favouritesKey(gatewayId)] ?: emptySet()
        }

    // Dodavanje ili uklanjanje favorita
    suspend fun toggleFavourite(
        gatewayId: String,
        signalId: String
    ) {
        appContext.favouritesDataStore.edit { preferences ->

            val key = favouritesKey(gatewayId)
            val current = preferences[key] ?: emptySet()

            preferences[key] = if (signalId in current) {
                current - signalId
            } else {
                current + signalId
            }
        }
    }
}


