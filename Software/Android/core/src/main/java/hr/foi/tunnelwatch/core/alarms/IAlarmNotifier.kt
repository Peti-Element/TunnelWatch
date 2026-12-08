package hr.foi.tunnelwatch.core.alarms

interface IAlarmNotifier {
    fun show(alarm: Alarm)
}