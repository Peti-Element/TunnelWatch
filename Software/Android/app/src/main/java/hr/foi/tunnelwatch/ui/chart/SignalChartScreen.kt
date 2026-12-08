package hr.foi.tunnelwatch.ui.chart

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import hr.foi.tunnelwatch.domain.SignalPoint
import hr.foi.tunnelwatch.ui.components.SignalLineChart
import kotlinx.coroutines.delay
import kotlin.math.sin

private const val REFRESH_INTERVAL_MILLIS = 500L

@Composable
fun SignalChartScreen(viewModel: SignalChartViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    // Refresh only while the screen is visible.
    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                viewModel.refresh()
                delay(REFRESH_INTERVAL_MILLIS)
            }
        }
    }

    SignalChartContent(state)
}

@Composable
fun SignalChartContent(state: SignalChartUiState, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().padding(16.dp)) {
        Text(text = state.name, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(16.dp))
        SignalLineChart(
            points = state.points,
            unit = state.unit,
            isStale = state.isStale,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SignalChartContentPreview() {
    val start = 1_796_339_000_000L
    val points = List(300) { i -> SignalPoint(start + i * 1_000L, 1500 + 400 * sin(i / 20.0)) }
    MaterialTheme {
        SignalChartContent(SignalChartUiState(name = "Engine speed", unit = "rpm", points = points))
    }
}

@Preview(showBackground = true)
@Composable
private fun SignalChartContentWaitingPreview() {
    MaterialTheme {
        SignalChartContent(SignalChartUiState(name = "engine_speed"))
    }
}