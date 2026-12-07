package hr.foi.tunnelwatch.ws.parsers

import com.google.gson.JsonElement
import com.google.gson.JsonParser
import hr.foi.tunnelwatch.core.signals.DecodedSignal
data class DecodedSignal(
    val name: String,
    val value: Double,
    val unit: String?,
    val timestamp: Long,
    val tag: String = name,
    val port: String = ""
)

object CanAppMessageParser {

    fun parse(json: String): List<DecodedSignal> {

        val rootElement = try {
            JsonParser.parseString(json)
        } catch (e: Exception) {
            return emptyList()
        }

        if (!rootElement.isJsonObject) {
            return emptyList()
        }

        val root = rootElement.asJsonObject

        val messagesElement = root.get("messages")

        if (messagesElement == null ||
            !messagesElement.isJsonArray
        ) {
            return emptyList()
        }

        val port = root.get("port").stringOrNull() ?: ""

        val rootTimestamp = root.get("timestamp").longOrNull()

        val result = mutableListOf<DecodedSignal>()

        for (messageElement in messagesElement.asJsonArray) {

            if (!messageElement.isJsonObject) continue

            val message = messageElement.asJsonObject

            val timestamp =
                message.get("timestamp").longOrNull()
                    ?: rootTimestamp
                    ?: continue

            val variables = message.get("variables")

            // STVARNI CAN APP FORMAT:
            // messages[].variables[]
            if (variables != null && variables.isJsonArray) {

                for (variableElement in variables.asJsonArray) {

                    if (!variableElement.isJsonObject) continue

                    val variable = variableElement.asJsonObject

                    val tag = variable.get("tag")
                        .stringOrNull()
                        ?.trim()
                        ?.takeIf { it.isNotEmpty() }
                        ?: continue

                    val name = variable.get("name")
                        .stringOrNull()
                        ?.takeIf { it.isNotBlank() }
                        ?: tag

                    val value = parseNumericValue(
                        variable.get("value")
                    ) ?: continue

                    val unit = variable.get("unit")
                        .stringOrNull()

                    result.add(
                        DecodedSignal(
                            name = name,
                            value = value,
                            unit = unit,
                            timestamp = timestamp,
                            tag = tag,
                            port = port
                        )
                    )
                }

                continue
            }

            // PRIVREMENA KOMPATIBILNOST:
            // stari CanAppMock messages[].signals
            val signals = message.get("signals")

            if (signals == null || !signals.isJsonObject) {
                continue
            }

            for ((tag, signalElement) in
            signals.asJsonObject.entrySet()
            ) {

                if (!signalElement.isJsonObject) continue

                val signal = signalElement.asJsonObject

                val value = parseNumericValue(
                    signal.get("value")
                ) ?: continue

                val unit = signal.get("unit")
                    .stringOrNull()

                result.add(
                    DecodedSignal(
                        name = tag,
                        value = value,
                        unit = unit,
                        timestamp = timestamp,
                        tag = tag,
                        port = port
                    )
                )
            }
        }

        return result
    }

    // Podržava JSON broj ili string s brojem.
    // Neispravne i beskonačne vrijednosti preskače.
    private fun parseNumericValue(
        element: JsonElement?
    ): Double? {

        if (element == null || !element.isJsonPrimitive) {
            return null
        }

        val primitive = element.asJsonPrimitive

        if (!primitive.isNumber && !primitive.isString) {
            return null
        }

        val value = primitive.asString.toDoubleOrNull()
            ?: return null

        return value.takeIf { it.isFinite() }
    }

    private fun JsonElement?.stringOrNull(): String? {
        if (this == null || !this.isJsonPrimitive) {
            return null
        }

        val primitive = this.asJsonPrimitive

        return if (primitive.isString) {
            primitive.asString
        } else {
            null
        }
    }

    private fun JsonElement?.longOrNull(): Long? {
        if (this == null || !this.isJsonPrimitive) {
            return null
        }

        val primitive = this.asJsonPrimitive

        if (!primitive.isNumber && !primitive.isString) {
            return null
        }

        return primitive.asString.toLongOrNull()
    }
}
