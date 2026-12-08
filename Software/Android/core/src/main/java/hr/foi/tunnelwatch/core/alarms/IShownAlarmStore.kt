package hr.foi.tunnelwatch.core.alarms

interface IShownAlarmStore {
    fun load(): Set<Int>
    fun save(ids: Set<Int>)
}