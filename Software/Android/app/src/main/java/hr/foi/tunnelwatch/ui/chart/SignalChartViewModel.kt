package hr.foi.tunnelwatch.ui.chart

import androidx.lifecycle.ViewModel
import hr.foi.tunnelwatch.data.SignalHistoryBuffer
import hr.foi.tunnelwatch.domain.SignalKey
import hr.foi.tunnelwatch.domain.SignalPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class SignalChartUiState(
    val name: String,
    val unit: String? = null,
    val points: List<SignalPoint> = emptyList(),
    val isStale: Boolean = false,
)

/**
 * Reads the history of one signal from the shared buffer.
 * A signal is stale when its newest point has not changed for a while,
 * measured on the phone clock (the moment the change was noticed).
 */
class SignalChartViewModel(
    private val buffer: SignalHistoryBuffer,
    private val key: SignalKey,
    private val now: () -> Long = System::currentTimeMillis,
) : ViewModel() {

    private val _state = MutableStateFlow(SignalChartUiState(name = key.tag))
    val state: StateFlow<SignalChartUiState> = _state.asStateFlow()

    private var newestTimestamp: Long? = null
    private var newestChangedAt = 0L

    fun refresh() {
        val points = buffer.pointsFor(key)
        val latest = buffer.latestValue(key)
        val newest = points.lastOrNull()?.timestamp
        val currentTime = now()

        if (newest != newestTimestamp) {
            newestTimestamp = newest
            newestChangedAt = currentTime
        }

        _state.value = SignalChartUiState(
            name = latest?.name ?: key.tag,
            unit = latest?.unit,
            points = points,
            isStale = newest != null && currentTime - newestChangedAt >= STALE_AFTER_MILLIS,
        )
    }

    companion object {
        const val STALE_AFTER_MILLIS = 10_000L
    }
}