package hr.foi.tunnelwatch.notification_local

import android.content.Context
import androidx.core.content.edit
import hr.foi.tunnelwatch.core.alarms.IShownAlarmStore

class PreferencesShownAlarmStore(context: Context): IShownAlarmStore {
    private val preferences = context.applicationContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    override fun load(): Set<Int> = ShownAlarmIds.decode(preferences.getStringSet(KEY_IDS, null))

    override fun save(ids: Set<Int>){
        preferences.edit{ putStringSet(KEY_IDS, ShownAlarmIds.encode(ids)) }
    }

    private companion object{
        const val FILE_NAME = "alarm_notifications"
        const val KEY_IDS = "shown_alarm_ids"
    }
}

internal object ShownAlarmIds{
    fun encode(ids: Set<Int>): Set<String> = ids.map(Int::toString).toSet()

    fun decode(values: Set<String>?): Set<Int> = values.orEmpty().mapNotNull(String::toIntOrNull).toSet()
}