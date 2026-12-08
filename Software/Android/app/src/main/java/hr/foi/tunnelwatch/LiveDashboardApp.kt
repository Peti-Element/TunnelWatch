package hr.foi.tunnelwatch

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import hr.foi.tunnelwatch.core.signals.DecodedSignal
import androidx.compose.ui.res.stringResource
import hr.foi.tunnelwatch.domain.Gateway
import hr.foi.tunnelwatch.core.signals.CanConnectionState
import androidx.compose.ui.platform.LocalConfiguration


private fun formatSignalValue(value: Double): String {
    return String.format(
        Locale.US,
        "%.2f",
        value
    ).trimEnd('0').trimEnd('.')
}

@Composable
fun LiveDashboardApp(
    gateway: Gateway,
    canSignals: List<DecodedSignal>,
    canConnectionState: CanConnectionState,
    favourites: Set<String>,
    onToggleFavourite: (String) -> Unit,
    modifier: Modifier = Modifier
) {

    val locale = LocalConfiguration.current.locales[0]


    val mockSignals = canSignals.map { signal ->
        SignalUi(
            id = "${signal.port}:${signal.tag}",
            name = signal.name,
            value = formatSignalValue(signal.value),
            unit = when (signal.unit) {
                "degC" -> "°C"
                else -> signal.unit.orEmpty()
            },
            lastUpdated = SimpleDateFormat(
                "HH:mm:ss",
                locale
            ).format(Date(signal.timestamp))
        )
    }

    Column(
        modifier = modifier.fillMaxSize()
    ) {


        DashboardScreen(
            signals = mockSignals,
            favourites = favourites,
            connectionState = canConnectionState,
            machineName = gateway.displayName,



            connectionStatusText = when (canConnectionState) {
                CanConnectionState.CONNECTED ->
                    stringResource(R.string.dashboard_connection_connected)

                CanConnectionState.CONNECTING ->
                    stringResource(R.string.dashboard_connection_connecting)

                CanConnectionState.WAITING_FOR_DATA ->
                    stringResource(R.string.dashboard_connection_waiting)

                CanConnectionState.ERROR ->
                    stringResource(R.string.dashboard_connection_error)
            },


            onToggleFavourite = onToggleFavourite,

            modifier = Modifier.weight(1f)
        )

    }
}
