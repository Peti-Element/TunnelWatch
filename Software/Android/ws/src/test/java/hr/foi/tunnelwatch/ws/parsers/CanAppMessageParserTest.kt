package hr.foi.tunnelwatch.ws.parsers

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


    @Test
    fun parsesRealCanAppMessage() {
        val json = """
        {
          "type": "parsed",
          "port": "can0",
          "timestamp": 1796339686504,
          "messages": [
            {
              "id": 217056256,
              "category": "known",
              "group": "ELECTRONIC ENGINE CONTROLLER 1",
              "timestamp": 1796339685309,
              "variables": [
                {
                  "name": "Drivers's demand engine - percent torque",
                  "tag": "drivers_demand_engine_percent_torque",
                  "type": "BYTE",
                  "value": 9,
                  "unit": "%"
                },
                {
                  "name": "Engine speed",
                  "tag": "engine_speed",
                  "type": "WORD",
                  "value": 769.625,
                  "unit": "rpm"
                }
              ]
            }
          ]
        }
    """.trimIndent()

        val result = CanAppMessageParser.parse(json)

        assertEquals(2, result.size)

        val engineSpeed = result.first {
            it.tag == "engine_speed"
        }

        assertEquals("can0", engineSpeed.port)
        assertEquals("engine_speed", engineSpeed.tag)
        assertEquals("Engine speed", engineSpeed.name)
        assertEquals(769.625, engineSpeed.value, 0.0001)
        assertEquals("rpm", engineSpeed.unit)
        assertEquals(1796339685309L, engineSpeed.timestamp)

        val torque = result.first {
            it.tag == "drivers_demand_engine_percent_torque"
        }

        assertEquals(9.0, torque.value, 0.0001)
        assertEquals("%", torque.unit)
    }

    @Test
    fun skipsUnknownCanMessages() {
        val json = """
        {
          "type": "parsed",
          "port": "can0",
          "timestamp": 1796339716342,
          "messages": [
            {
              "id": 1046,
              "category": "unknown",
              "timestamp": 1796339715181,
              "variables": []
            },
            {
              "id": 1047,
              "category": "unknown",
              "timestamp": 1796339715189,
              "variables": []
            }
          ]
        }
    """.trimIndent()

        val result = CanAppMessageParser.parse(json)

        assertTrue(result.isEmpty())
    }

    @Test
    fun acceptsNumericStringsAndSkipsInvalidValues() {
        val json = """
        {
          "type": "parsed",
          "port": "can1",
          "timestamp": 1796339686504,
          "messages": [
            {
              "timestamp": 1796339685309,
              "variables": [
                {
                  "name": "Engine speed",
                  "tag": "engine_speed",
                  "value": "769.625",
                  "unit": "rpm"
                },
                {
                  "name": "Invalid signal",
                  "tag": "invalid",
                  "value": "not_a_number",
                  "unit": "rpm"
                },
                {
                  "name": "Missing value",
                  "tag": "missing",
                  "unit": "%"
                }
              ]
            }
          ]
        }
    """.trimIndent()

        val result = CanAppMessageParser.parse(json)

        assertEquals(1, result.size)
        assertEquals("can1", result[0].port)
        assertEquals("engine_speed", result[0].tag)
        assertEquals(769.625, result[0].value, 0.0001)
    }

}

