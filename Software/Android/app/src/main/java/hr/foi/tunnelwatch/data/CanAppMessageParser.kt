
package hr.foi.tunnelwatch.data

import com.google.gson.JsonParser

data class DecodedSignal(
    val name: String,
    val value: Double,
    val unit: String?,
    val timestamp: Long
)

object CanAppMessageParser {

    fun parse(json: String): List<DecodedSignal> {
        return try {
            val root = JsonParser.parseString(json).asJsonObject

            val messages = root.get("messages")
                ?.takeIf { it.isJsonArray }
                ?.asJsonArray
                ?: return emptyList()

            buildList {
                for (message in messages) {
                    if (!message.isJsonObject) continue

                    val obj = message.asJsonObject

                    val timestamp = runCatching {
                        obj.get("timestamp").asLong
                    }.getOrNull() ?: continue

                    val signals = obj.get("signals")
                    if (signals == null || !signals.isJsonObject) {
                        continue
                    }

                    for ((name, element) in signals.asJsonObject.entrySet()) {
                        if (!element.isJsonObject) continue

                        val signal = element.asJsonObject

                        val valueElement = signal.get("value")
                        if (valueElement == null ||
                            !valueElement.isJsonPrimitive ||
                            !valueElement.asJsonPrimitive.isNumber
                        ) continue

                        val value = runCatching {
                            valueElement.asDouble
                        }.getOrNull() ?: continue

                        if (!value.isFinite()) continue

                        val unitElement = signal.get("unit")
                        val unit = if (
                            unitElement != null &&
                            unitElement.isJsonPrimitive &&
                            unitElement.asJsonPrimitive.isString
                        ) {
                            unitElement.asString
                        } else {
                            null
                        }

                        add(
                            DecodedSignal(
                                name = name,
                                value = value,
                                unit = unit,
                                timestamp = timestamp
                            )
                        )
                    }
                }
            }
        } catch (e: Exception) {
            emptyList()
        }
    }
}
