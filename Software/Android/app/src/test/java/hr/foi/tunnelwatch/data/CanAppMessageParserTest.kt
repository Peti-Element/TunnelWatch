
package hr.foi.tunnelwatch.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CanAppMessageParserTest {

    // TEST 1: Ispravno parsiranje CAN poruke
    @Test
    fun parsesValidMessage() {

        val json = """
            {
              "version": 1,
              "port": "can0",
              "profile": "j1939-default",
              "messages": [
                {
                  "id": 217056256,
                  "timestamp": 1764600000000,
                  "signals": {
                    "engine_speed": {
                      "value": 750.0,
                      "unit": "rpm"
                    },
                    "ad_blue": {
                      "value": 50.0,
                      "unit": "%"
                    }
                  }
                }
              ]
            }
        """.trimIndent()

        val result = CanAppMessageParser.parse(json)

        assertEquals(2, result.size)

        val engineSpeed = result[0]

        assertEquals("engine_speed", engineSpeed.name)
        assertEquals(750.0, engineSpeed.value, 0.001)
        assertEquals("rpm", engineSpeed.unit)
        assertEquals(1764600000000L, engineSpeed.timestamp)

        val adBlue = result[1]

        assertEquals("ad_blue", adBlue.name)
        assertEquals(50.0, adBlue.value, 0.001)
        assertEquals("%", adBlue.unit)
    }

    // TEST 2: Preskakanje neispravnih signala
    @Test
    fun skipsInvalidSignals() {

        val json = """
            {
              "messages": [
                {
                  "timestamp": 1764600000000,
                  "signals": {
                    "engine_speed": {
                      "value": 900.0,
                      "unit": "rpm"
                    },
                    "broken_signal": {
                      "value": "nije broj",
                      "unit": "rpm"
                    },
                    "missing_value": {
                      "unit": "bar"
                    }
                  }
                }
              ]
            }
        """.trimIndent()

        val result = CanAppMessageParser.parse(json)

        assertEquals(1, result.size)
        assertEquals("engine_speed", result[0].name)
        assertEquals(900.0, result[0].value, 0.001)
    }

    // TEST 3: Neispravan JSON ne smije srusiti aplikaciju
    @Test
    fun handlesMalformedJson() {

        val json = """{ "messages": [ """

        val result = CanAppMessageParser.parse(json)

        assertTrue(result.isEmpty())
    }

    // TEST 4: Poruka bez signala
    @Test
    fun handlesMessageWithoutSignals() {

        val json = """
            {
              "status": "connected"
            }
        """.trimIndent()

        val result = CanAppMessageParser.parse(json)

        assertTrue(result.isEmpty())
    }
}

