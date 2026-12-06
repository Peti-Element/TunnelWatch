package hr.foi.tunnelwatch

import android.app.Application
import hr.foi.tunnelwatch.notification_local.AlarmNotificationChannels

/** Živi koliko i aplikacija, pa drži AppContainer (jedna baza za cijelu aplikaciju). */
class TunnelWatchApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        AlarmNotificationChannels.create(this)
    }
}
