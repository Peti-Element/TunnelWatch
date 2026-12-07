package hr.foi.tunnelwatch

import android.content.Context
import hr.foi.tunnelwatch.core.alarmrules.AlarmRuleRepository
import hr.foi.tunnelwatch.data.GatewayRepository
import hr.foi.tunnelwatch.data.local.AppDatabase
import hr.foi.tunnelwatch.data.remote.GatewayHealthChecker
import hr.foi.tunnelwatch.data.remote.RetrofitGatewayHealthChecker
import hr.foi.tunnelwatch.ws.repositories.WsAlarmRuleRepository
import hr.foi.tunnelwatch.ws.NetworkService
import hr.foi.tunnelwatch.ws.CanAppPortsClient
import hr.foi.tunnelwatch.data.FavouritesRepository


/**
 * Ručni DI: ovdje se jednom stvaraju baza i repozitoriji koje dijeli cijela aplikacija.
 */
class AppContainer(context: Context) {


    private val database = AppDatabase.create(context)

    val gatewayRepository = GatewayRepository(database.gatewayDao())

    val latestSignalsService = NetworkService.latestSignalsService

    // PELEMENT-53: CAN App REST komunikacija
    val canAppPortsClient = CanAppPortsClient()
    val gatewayHealthChecker: GatewayHealthChecker = RetrofitGatewayHealthChecker()

    val alarmRuleRepository: AlarmRuleRepository = WsAlarmRuleRepository()

    val favouritesRepository = FavouritesRepository(context.applicationContext)
}
