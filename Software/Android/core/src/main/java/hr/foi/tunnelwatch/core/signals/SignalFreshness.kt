package hr.foi.tunnelwatch.core.signals

class SignalFreshness(private val now: () -> Long) {

    private val signalMap = mutableMapOf<String, Long>()

    fun onReceived(signalId: String) {
        signalMap[signalId] = now()
    }

    fun isStale(signalId: String): Boolean {
        val receivedAt = signalMap[signalId] ?: return false
        val age = now() - receivedAt
        return age >= STALE_AFTER_MILLIS
    }

    companion object {
        const val STALE_AFTER_MILLIS = 10_000L
    }
}