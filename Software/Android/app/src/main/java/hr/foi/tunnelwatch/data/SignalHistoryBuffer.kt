package hr.foi.tunnelwatch.data

import hr.foi.tunnelwatch.domain.SignalKey
import hr.foi.tunnelwatch.domain.SignalPoint
import hr.foi.tunnelwatch.domain.SignalValue

/**
 * Keeps the most recent values of each signal for the short-term chart.
 * The window is measured from the newest timestamp of the signal, so the
 * gateway clock and the phone clock do not have to match.
 */
class SignalHistoryBuffer(
    private val windowMillis: Long = DEFAULT_WINDOW_MILLIS,
    private val maxPointsPerSignal: Int = DEFAULT_MAX_POINTS,
) {
    private val pointsByKey = HashMap<SignalKey, ArrayDeque<SignalPoint>>()
    private val latestByKey = HashMap<SignalKey, SignalValue>()

    @Synchronized
    fun add(value: SignalValue) {
        if (!value.value.isFinite()) return
        val latest = latestByKey[value.key]
        if (latest == null || value.timestamp >= latest.timestamp) {
            latestByKey[value.key] = value
        }
        val points = pointsByKey.getOrPut(value.key) { ArrayDeque() }
        val point = SignalPoint(value.timestamp, value.value)
        val last = points.lastOrNull()

        if (last == null || point.timestamp >= last.timestamp) {
            points.addLast(point)
        } else {
            val index = points.indexOfFirst { it.timestamp > point.timestamp }
            points.add(index, point)
        }
        prune(points)
    }

    @Synchronized
    fun pointsFor(key: SignalKey): List<SignalPoint> =
        pointsByKey[key]?.toList() ?: emptyList()

    @Synchronized
    fun latestValue(key: SignalKey): SignalValue? = latestByKey[key]

    @Synchronized
    fun clear() {
        pointsByKey.clear()
        latestByKey.clear()
    }

    private fun prune(points: ArrayDeque<SignalPoint>) {
        val oldestAllowed = points.last().timestamp - windowMillis
        while (points.first().timestamp < oldestAllowed) {
            points.removeFirst()
        }
        while (points.size > maxPointsPerSignal) {
            points.removeFirst()
        }
    }

    companion object {
        const val DEFAULT_WINDOW_MILLIS = 5 * 60 * 1000L
        const val DEFAULT_MAX_POINTS = 10_000
    }
}