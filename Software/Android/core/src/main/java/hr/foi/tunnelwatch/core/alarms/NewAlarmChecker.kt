package hr.foi.tunnelwatch.core.alarms

class NewAlarmChecker(private val repository: IAlarmRepository, private val notifier: IAlarmNotifier, private val shown: IShownAlarmStore) {
    suspend fun check(): List<Alarm>{
        val active = repository.getActive()
        val alreadyShown = shown.load()

        val newAlarms = active.filter { it.id !in alreadyShown }.sortedBy { it.raisedAt }
        newAlarms.forEach(notifier::show)

        shown.save(active.map { it.id }.toSet())
        return newAlarms
    }
}