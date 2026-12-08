package hr.foi.tunnelwatch

import android.content.Context
import hr.foi.tunnelwatch.core.alarmrules.AlarmRuleRepository
import hr.foi.tunnelwatch.core.alarms.IAlarmRepository
import hr.foi.tunnelwatch.core.alarms.NewAlarmChecker
import hr.foi.tunnelwatch.data.GatewayRepository
import hr.foi.tunnelwatch.data.local.AppDatabase
import hr.foi.tunnelwatch.data.remote.GatewayHealthChecker
import hr.foi.tunnelwatch.data.remote.RetrofitGatewayHealthChecker
import hr.foi.tunnelwatch.notification_local.LocalAlarmNotifier
import hr.foi.tunnelwatch.notification_local.PreferencesShownAlarmStore
import hr.foi.tunnelwatch.notifications.AlarmNotificationPolling
import hr.foi.tunnelwatch.ws.repositories.WsAlarmRepository
import hr.foi.tunnelwatch.ws.repositories.WsAlarmRuleRepository

/**
 * Ručni DI: ovdje se jednom stvaraju baza i repozitoriji koje dijeli cijela aplikacija.
 */
class AppContainer(context: Context) {

    private val database = AppDatabase.create(context)

    val gatewayRepository = GatewayRepository(database.gatewayDao())

    val gatewayHealthChecker: GatewayHealthChecker = RetrofitGatewayHealthChecker()

    val alarmRuleRepository: AlarmRuleRepository = WsAlarmRuleRepository()

    val alarmRepository: IAlarmRepository = WsAlarmRepository()

    val alarmNotificationPolling = AlarmNotificationPolling(
        NewAlarmChecker(
            repository = alarmRepository,
            notifier = LocalAlarmNotifier(context) { alarm ->
                MainActivity.openAlarmIntent(
                    context,
                    alarm.id
                )
            },
            shown = PreferencesShownAlarmStore(context),
        )
    )
}
