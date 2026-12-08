package hr.foi.tunnelwatch.ui.components

import hr.foi.tunnelwatch.domain.SignalPoint
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil

/** Range used for the Y axis. A flat signal gets some padding so the line is not drawn on the edge. */
fun valueRange(points: List<SignalPoint>): ClosedFloatingPointRange<Double> {
    val min = points.minOf { it.value }
    val max = points.maxOf { it.value }
    if (min != max) return min..max

    val padding = if (min == 0.0) 1.0 else abs(min) * 0.1
    return (min - padding)..(max + padding)
}

/**
 * Reduces the number of points to draw. Each bucket keeps its lowest and highest
 * value, so short spikes are still visible on the chart.
 */
fun downsample(points: List<SignalPoint>, maxBuckets: Int): List<SignalPoint> {
    if (maxBuckets <= 0 || points.size <= maxBuckets * 2) return points

    val bucketSize = ceil(points.size / maxBuckets.toDouble()).toInt()
    val reduced = points.chunked(bucketSize).flatMap { bucket ->
        val low = bucket.minBy { it.value }
        val high = bucket.maxBy { it.value }
        if (low === high) listOf(low) else listOf(low, high).sortedBy { it.timestamp }
    }
    // The line has to end at the newest value shown above the chart.
    return if (reduced.last() === points.last()) reduced else reduced + points.last()
}

fun formatValue(value: Double): String =
    String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.').let { if (it == "-0") "0" else it }

private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")

fun formatTime(timestamp: Long): String =
    Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).format(timeFormatter)