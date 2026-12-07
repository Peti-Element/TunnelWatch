package hr.foi.tunnelwatch

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import hr.foi.tunnelwatch.ws.CanAppWebSocketClient
import hr.foi.tunnelwatch.data.FavouritesRepository
import hr.foi.tunnelwatch.ws.services.LatestSignalDto
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale
import hr.foi.tunnelwatch.core.signals.DecodedSignal
import androidx.compose.ui.res.stringResource
import hr.foi.tunnelwatch.domain.Gateway
import hr.foi.tunnelwatch.core.signals.CanConnectionState


// Pretvaranje REST podataka iz backenda u UI model
fun LatestSignalDto.toSignalUi(): SignalUi {

    val formattedTime = runCatching {
        OffsetDateTime.parse(timestamp)
            .atZoneSameInstant(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("HH:mm"))
    }.getOrDefault("--:--")

    val formattedValue = String.format(
        Locale.US,
        "%.2f",
        value
    ).trimEnd('0').trimEnd('.')

    return SignalUi(
        id = name,
        name = name.replace("_", " "),
        value = formattedValue,
        unit = when (unit) {
            "degC" -> "°C"
            else -> unit.orEmpty()
        },
        lastUpdated = formattedTime
    )
}





@Composable
fun LiveDashboardApp(
    gateway: Gateway,
    canSignals: List<DecodedSignal>,
    canConnectionState: CanConnectionState,
    backendSignals: List<LatestSignalDto>,
    backendLoading: Boolean,
    backendError: Boolean,
    favourites: Set<String>,
    onToggleFavourite: (String) -> Unit,
    modifier: Modifier = Modifier
) {





    val coroutineScope = rememberCoroutineScope()


    val mockSignals = canSignals.map { signal ->
        SignalUi(
            id = "${signal.port}:${signal.tag}",
            name = signal.name,
            value = signal.value.toString(),
            unit = when (signal.unit) {
                "degC" -> "°C"
                else -> signal.unit.orEmpty()
            },
            lastUpdated = SimpleDateFormat(
                "HH:mm:ss",
                Locale.getDefault()
            ).format(Date(signal.timestamp))
        )
    }







// 5.1 WEBSOCKET ZA STATUS UREĐAJA - NOVO



    // -------------------------------------
    // 6. REST DOHVAT SVAKIH 3 SEKUNDE
    // -------------------------------------



    // -------------------------------------
    // 7. PRIKAZ DASHBOARDA
    // -------------------------------------

    Column(
        modifier = modifier.fillMaxSize()
    ) {

        if (backendLoading) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (backendError) {
            Text(
                text = stringResource(R.string.dashboard_backend_unavailable),
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(12.dp)
            )
        }


        DashboardScreen(
            signals = backendSignals.map { it.toSignalUi() } + mockSignals,
            favourites = favourites,
            connectionState = canConnectionState,
            machineName = gateway.name,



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
