package hr.foi.tunnelwatch.core.alarms

interface IAlarmRepository {
    suspend fun getActive(): List<Alarm>
}