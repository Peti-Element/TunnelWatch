package hr.foi.tunnelwatch.notifications

import hr.foi.tunnelwatch.core.alarms.NewAlarmChecker
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

class AlarmNotificationPolling(private val checker: NewAlarmChecker, private val intervalMillis: Long = DEFAULT_INTERVAL_MILLIS) {
    suspend fun run(){
        while (true){
            try {
                checker.check()
            }catch (e: CancellationException){
                throw e
            }catch (e: Exception){}
            delay(intervalMillis.milliseconds)
        }
    }

    companion object{
        const val DEFAULT_INTERVAL_MILLIS = 10_000L
    }
}