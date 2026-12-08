package hr.foi.tunnelwatch.alarm_rules

import hr.foi.tunnelwatch.alarm_rules.navigation.components.formatRaisedAt
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class FormatRaisedAtTest {
    @Test
    fun formatRaisedAt_isInPhoneTimeZone() {
        val raisedAt = Instant.parse("2026-12-08T10:00:00Z")

        assertEquals("8.12.2026. 11:00:00", formatRaisedAt(raisedAt, ZoneId.of("Europe/Zagreb")))
    }
}