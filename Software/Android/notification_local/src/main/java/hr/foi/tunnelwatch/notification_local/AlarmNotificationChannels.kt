package hr.foi.tunnelwatch.notification_local

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.annotation.StringRes
import hr.foi.tunnelwatch.core.alarmrules.AlarmSeverity

object AlarmNotificationChannels{
    const val INFO = "alarms_info"
    const val WARNING = "alarms_warning"
    const val CRITICAL = "alarms_critical"

    private val criticalVibration = longArrayOf(0, 500, 250, 500)

    fun channelId(severity: AlarmSeverity): String = when (severity){
        AlarmSeverity.INFO -> INFO
        AlarmSeverity.WARNING -> WARNING
        AlarmSeverity.CRITICAL -> CRITICAL
    }

    fun create(context: Context){
        val info = channel(context, INFO, R.string.channel_info_name, R.string.channel_info_description, NotificationManager.IMPORTANCE_LOW)
        val warning = channel(context, WARNING, R.string.channel_warning_name, R.string.channel_warning_description, NotificationManager.IMPORTANCE_DEFAULT)
        val critical = channel(context, CRITICAL, R.string.channel_critical_name, R.string.channel_critical_description, NotificationManager.IMPORTANCE_HIGH).apply {
            enableVibration(true)
            vibrationPattern = criticalVibration
        }

        context.getSystemService(NotificationManager::class.java).createNotificationChannels(listOf(info, warning, critical))
    }

    private fun channel(context: Context, id: String, @StringRes name: Int, @StringRes description: Int, importance: Int) =
        NotificationChannel(id, context.getString(name), importance).apply{
            this.description = context.getString(description)
        }
}