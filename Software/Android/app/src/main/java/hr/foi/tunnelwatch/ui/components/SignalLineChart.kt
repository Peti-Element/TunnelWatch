package hr.foi.tunnelwatch.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import hr.foi.tunnelwatch.R
import hr.foi.tunnelwatch.data.SignalHistoryBuffer
import hr.foi.tunnelwatch.domain.SignalPoint
import kotlin.math.sin
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

@Composable
fun SignalLineChart(
    points: List<SignalPoint>,
    unit: String?,
    modifier: Modifier = Modifier,
    windowMillis: Long = SignalHistoryBuffer.DEFAULT_WINDOW_MILLIS,
    isStale: Boolean = false,
) {
    if (points.isEmpty()) {
        Box(modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(R.string.chart_waiting_for_data),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }

    val unitSuffix = unit?.takeIf { it.isNotBlank() }?.let { " $it" } ?: ""
    val last = points.last()
    val min = points.minOf { it.value }
    val max = points.maxOf { it.value }
    val range = valueRange(points)

    val lineColor = if (isStale) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    val chartDescription = stringResource(
        R.string.chart_content_description,
        formatValue(last.value) + unitSuffix,
        formatValue(min) + unitSuffix,
        formatValue(max) + unitSuffix,
    )

    Column(modifier.fillMaxWidth()) {
        Text(
            text = formatValue(last.value) + unitSuffix,
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(
            text = if (isStale) {
                stringResource(R.string.chart_no_new_data, formatTime(last.timestamp))
            } else {
                stringResource(R.string.chart_last_update, formatTime(last.timestamp))
            },
            style = MaterialTheme.typography.bodySmall,
            color = if (isStale) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Canvas(
            Modifier
                .fillMaxWidth()
                .height(200.dp)
                .padding(vertical = 8.dp)
                .semantics { contentDescription = chartDescription }
        ) {
            val endTime = last.timestamp
            val startTime = endTime - windowMillis
            val span = range.endInclusive - range.start

            fun x(timestamp: Long) = ((timestamp - startTime).toFloat() / windowMillis) * size.width
            fun y(value: Double) = size.height - ((value - range.start) / span).toFloat() * size.height

            drawLine(gridColor, Offset(0f, 0f), Offset(size.width, 0f))
            drawLine(gridColor, Offset(0f, size.height), Offset(size.width, size.height))

            val drawn = downsample(points, size.width.toInt())
            if (drawn.size == 1) {
                drawCircle(lineColor, radius = 3.dp.toPx(), center = Offset(x(drawn[0].timestamp), y(drawn[0].value)))
                return@Canvas
            }

            val path = Path()
            drawn.forEachIndexed { index, point ->
                if (index == 0) path.moveTo(x(point.timestamp), y(point.value))
                else path.lineTo(x(point.timestamp), y(point.value))
            }
            drawPath(path, lineColor, style = Stroke(width = 2.dp.toPx()))
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = stringResource(R.string.chart_min, formatValue(min) + unitSuffix),
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                text = stringResource(R.string.chart_max, formatValue(max) + unitSuffix),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

private fun previewPoints(count: Int = 300): List<SignalPoint> {
    val start = 1_796_339_000_000L
    return List(count) { i -> SignalPoint(start + i * 1_000L, 1500 + 400 * sin(i / 20.0)) }
}

@Preview(showBackground = true)
@Composable
private fun SignalLineChartPreview() {
    MaterialTheme { SignalLineChart(previewPoints(), unit = "rpm", modifier = Modifier.padding(16.dp)) }
}

@Preview(showBackground = true)
@Composable
private fun SignalLineChartStalePreview() {
    MaterialTheme { SignalLineChart(previewPoints(), unit = "rpm", isStale = true, modifier = Modifier.padding(16.dp)) }
}

@Preview(showBackground = true)
@Composable
private fun SignalLineChartSinglePointPreview() {
    MaterialTheme { SignalLineChart(previewPoints(1), unit = "°C", modifier = Modifier.padding(16.dp)) }
}

@Preview(showBackground = true)
@Composable
private fun SignalLineChartEmptyPreview() {
    MaterialTheme { SignalLineChart(emptyList(), unit = "rpm", modifier = Modifier.padding(16.dp)) }
}