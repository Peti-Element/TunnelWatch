package hr.foi.tunnelwatch.notification_local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShownAlarmIdsTest {
    @Test
    fun encodeThenDecode_returnsSameIds() {
        val ids = setOf(1, 42, 1000)

        assertEquals(ids, ShownAlarmIds.decode(ShownAlarmIds.encode(ids)))
    }

    @Test
    fun decode_nothingSaved_isEmpty() {
        assertTrue(ShownAlarmIds.decode(null).isEmpty())
    }

    @Test
    fun decode_invalidValue_isSkipped() {
        assertEquals(setOf(7), ShownAlarmIds.decode(setOf("7", "abc", "")))
    }
}