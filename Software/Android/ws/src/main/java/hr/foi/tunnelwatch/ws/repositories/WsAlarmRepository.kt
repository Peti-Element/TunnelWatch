package hr.foi.tunnelwatch.ws.repositories

import hr.foi.tunnelwatch.core.alarms.Alarm
import hr.foi.tunnelwatch.core.alarms.IAlarmRepository
import hr.foi.tunnelwatch.ws.NetworkService
import hr.foi.tunnelwatch.ws.services.IAlarmsService

class WsAlarmRepository(private val service: IAlarmsService = NetworkService.alarmService): IAlarmRepository {
    override suspend fun getActive(): List<Alarm> = service.getActive().map(AlarmMapper::toDomain)
}