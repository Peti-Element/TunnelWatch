package hr.foi.tunnelwatch.core.signals

data class DecodedSignal(
    val name: String,
    val value: Double,
    val unit: String?,
    val timestamp: Long,
    val tag: String = name,
    val port: String = ""
)
