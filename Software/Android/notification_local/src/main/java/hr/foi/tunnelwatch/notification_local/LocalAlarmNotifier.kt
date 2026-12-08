package hr.foi.tunnelwatch.notification_local

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.StringRes
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import hr.foi.tunnelwatch.core.alarmrules.AlarmSeverity
import hr.foi.tunnelwatch.core.alarms.Alarm
import hr.foi.tunnelwatch.core.alarms.IAlarmNotifier

class LocalAlarmNotifier(context: Context, private val openAlarm: (Alarm) -> Intent): IAlarmNotifier {
    private val context = context.applicationContext

    override fun show(alarm: Alarm){
        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && ContextCompat.checkSelfPermission(context,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        val severity = context.getString(severityLabel(alarm.severity))
        val text = context.getString(
            if(alarm.isSimulated) R.string.alarm_notification_text_simulated
            else R.string.alarm_notification_text,
            alarm.valueText,
            alarm.gatewayId
        )

        val notification = NotificationCompat.Builder(context, AlarmNotificationChannels.channelId(alarm.severity)).setSmallIcon(R.drawable.ic_notification_alarm).setContentTitle(context.getString(R.string.alarm_notification_title, severity, alarm.signalName)).setContentText(text).setWhen(alarm.raisedAt.toEpochMilli()).setShowWhen(true).setContentIntent(contentIntent(alarm)).setAutoCancel(true).build()

        NotificationManagerCompat.from(context).notify(alarm.id, notification)
    }

    private fun contentIntent(alarm: Alarm): PendingIntent = PendingIntent.getActivity(context, alarm.id, openAlarm(alarm),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    internal companion object{
        @StringRes
        fun severityLabel(severity: AlarmSeverity): Int = when (severity) {
            AlarmSeverity.INFO -> R.string.alarm_severity_info
            AlarmSeverity.WARNING -> R.string.alarm_severity_warning
            AlarmSeverity.CRITICAL -> R.string.alarm_severity_critical
        }
    }
}