package hr.foi.tunnelwatch.notification_local

import hr.foi.tunnelwatch.core.alarmrules.AlarmSeverity
import org.junit.Assert.assertEquals
import org.junit.Test

class AlarmNotificationChannelsTests {
    @Test
    fun channelId_eachSeverityHasOwnChannel() {
        assertEquals(AlarmNotificationChannels.INFO, AlarmNotificationChannels.channelId(
            AlarmSeverity.INFO))
        assertEquals(AlarmNotificationChannels.WARNING, AlarmNotificationChannels.channelId(AlarmSeverity.WARNING))
        assertEquals(AlarmNotificationChannels.CRITICAL, AlarmNotificationChannels.channelId(AlarmSeverity.CRITICAL))
    }

    @Test
    fun channelIds_areDistinct() {
        val ids = AlarmSeverity.entries.map(AlarmNotificationChannels::channelId)
        assertEquals(ids.size, ids.toSet().size)
    }
}