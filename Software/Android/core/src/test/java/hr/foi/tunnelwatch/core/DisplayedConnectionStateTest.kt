package hr.foi.tunnelwatch.core

import hr.foi.tunnelwatch.core.signals.CanConnectionState
import hr.foi.tunnelwatch.core.signals.displayedConnectionState
import org.junit.Assert.assertEquals
import org.junit.Test

class DisplayedConnectionStateTest {

    @Test
    fun `connected without fresh data is shown as waiting for data`() {
        val state = displayedConnectionState(CanConnectionState.CONNECTED, false)
        assertEquals(CanConnectionState.WAITING_FOR_DATA, state)
    }

    @Test
    fun `connected with fresh data is shown as connected`() {
        val state = displayedConnectionState(CanConnectionState.CONNECTED, true)
        assertEquals(CanConnectionState.CONNECTED, state)
    }

    @Test
    fun `error stays error even when the data is fresh`(){
        val state = displayedConnectionState(CanConnectionState.ERROR, true)
        assertEquals(CanConnectionState.ERROR, state)
    }
}