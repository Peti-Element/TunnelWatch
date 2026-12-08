package hr.foi.tunnelwatch.domain

data class SignalKey(val port: String, val tag: String)

data class SignalValue(
    val port: String,
    val tag: String,
    val name: String,
    val value: Double,
    val unit: String?,
    val timestamp: Long,
) {
    val key: SignalKey get() = SignalKey(port, tag)
}

data class SignalPoint(val timestamp: Long, val value: Double)