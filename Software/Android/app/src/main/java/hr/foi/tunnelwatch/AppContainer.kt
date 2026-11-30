package hr.foi.tunnelwatch

import android.content.Context
import hr.foi.tunnelwatch.data.GatewayRepository
import hr.foi.tunnelwatch.data.local.AppDatabase

/**
 * Ručni DI: ovdje se jednom stvaraju baza i repozitoriji koje dijeli cijela aplikacija.
 */
class AppContainer(context: Context) {

    private val database = AppDatabase.create(context)

    val gatewayRepository = GatewayRepository(database.gatewayDao())
}
