package hr.foi.tunnelwatch.core.signals

private val DELAYS_SECONDS = listOf(1L, 2L, 4L, 8L, 16L, 30L)

fun reconnectDelayMillis(attempt: Int): Long {
    val index = (attempt - 1).coerceIn(0, DELAYS_SECONDS.lastIndex)
    return DELAYS_SECONDS[index] * 1000
}