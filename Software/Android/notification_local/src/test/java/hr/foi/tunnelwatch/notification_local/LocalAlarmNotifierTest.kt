package hr.foi.tunnelwatch.notification_local

import hr.foi.tunnelwatch.core.alarmrules.AlarmSeverity
import junit.framework.TestCase.assertEquals
import org.junit.Test

class LocalAlarmNotifierTest {
    @Test
    fun severityLabel_eachSeverityHasOwnText() {
        val labels = AlarmSeverity.entries.map(LocalAlarmNotifier::severityLabel)

        assertEquals(labels.size, labels.toSet().size)
    }
}