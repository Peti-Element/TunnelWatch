
package hr.foi.tunnelwatch

import android.util.Log
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import hr.foi.tunnelwatch.data.CanAppWebSocketClient
import hr.foi.tunnelwatch.data.FavouritesRepository
import hr.foi.tunnelwatch.data.LatestSignalDto
import hr.foi.tunnelwatch.data.TunnelWatchApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale
import hr.foi.tunnelwatch.data.CanAppPortApi
import hr.foi.tunnelwatch.data.CanAppStatusWebSocketClient
import hr.foi.tunnelwatch.data.CanConnectionState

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
            null -> ""
            else -> unit
        },
        lastUpdated = formattedTime
    )
}

@Composable
fun LiveDashboardApp(
    modifier: Modifier = Modifier
) {

    var selectedCanPort by remember {
        mutableStateOf<String?>(null)
    }


    LaunchedEffect(Unit) {
        try {
            val ports = CanAppPortApi.service.getPorts()

            Log.d(
                "TunnelWatchWS",
                "Dostupni CAN portovi: $ports"
            )

            selectedCanPort = ports.firstOrNull()

            if (selectedCanPort == null) {
                Log.w(
                    "TunnelWatchWS",
                    "Nema dostupnih CAN portova!"
                )
            }

        } catch (e: CancellationException) {
            throw e

        } catch (e: Exception) {
            Log.e(
                "TunnelWatchWS",
                "Greška pri dohvaćanju CAN portova",
                e
            )
        }
    }


    val gatewayId = "tdce-sim"

    // -------------------------------------
    // 1. TRAJNO SPREMANJE FAVORITA
    // -------------------------------------

    val context = LocalContext.current.applicationContext

    val favouritesRepository = remember(context) {
        FavouritesRepository(context)
    }

    val favouritesFlow = remember(
        favouritesRepository,
        gatewayId
    ) {
        favouritesRepository.favouritesFor(gatewayId)
    }

    val favourites by favouritesFlow.collectAsState(
        initial = emptySet()
    )

    val coroutineScope = rememberCoroutineScope()

    // -------------------------------------
    // 2. STANJE REST PODATAKA
    // -------------------------------------

    var signals by remember {
        mutableStateOf<List<SignalUi>>(emptyList())
    }

    var loading by remember {
        mutableStateOf(true)
    }

    var error by remember {
        mutableStateOf(false)
    }

    // -------------------------------------
    // 3. STANJE WEBSOCKET PODATAKA
    // -------------------------------------

    var mockSignals by remember {
        mutableStateOf<List<SignalUi>>(emptyList())
    }

    // -------------------------------------
    // 4. WEBSOCKET KLIJENT
    // -------------------------------------

    var canConnectionState by remember {
        mutableStateOf(CanConnectionState.CONNECTING)
    }

    val webSocketClient = remember(coroutineScope) {
        CanAppWebSocketClient(
            onConnectionState = { newState ->
                coroutineScope.launch {
                    canConnectionState = newState
                }
            }
        ) { decodedSignals ->

            coroutineScope.launch {
                val updates = decodedSignals.associate { signal ->

                    val formattedTime = SimpleDateFormat(
                        "HH:mm:ss",
                        Locale.getDefault()
                    ).format(Date(signal.timestamp))

                    val formattedValue = String.format(
                        Locale.US,
                        "%.2f",
                        signal.value
                    ).trimEnd('0').trimEnd('.')

                    val uiSignal = SignalUi(
                        id = "mock:${signal.name}",
                        name = "MOCK: " +
                                signal.name.replace("_", " "),
                        value = formattedValue,
                        unit = when (signal.unit) {
                            "degC" -> "°C"
                            null -> ""
                            else -> signal.unit
                        },
                        lastUpdated = formattedTime
                    )

                    uiSignal.id to uiSignal
                }

                // Ažuriraj primljene signale,
                // a zadrži one koji nisu ažurirani
                mockSignals = (
                        mockSignals.associateBy { it.id } + updates
                        ).values.toList()
            }
        }
    }

    // -------------------------------------
    // 5. POVEZIVANJE NA WEBSOCKET
    // -------------------------------------

    DisposableEffect(webSocketClient, selectedCanPort) {

        val port = selectedCanPort

        if (port != null) {
            webSocketClient.connect(port)
        }

        onDispose {
            if (port != null) {
                webSocketClient.disconnect()
            }
        }
    }


// 5.1 WEBSOCKET ZA STATUS UREĐAJA - NOVO

    val statusWebSocketClient = remember {
        CanAppStatusWebSocketClient { message ->
            Log.d(
                "TunnelWatchStatus",
                "Primljen status uređaja: $message"
            )
        }
    }

    DisposableEffect(statusWebSocketClient) {

        statusWebSocketClient.connect()

        onDispose {
            statusWebSocketClient.disconnect()
        }
    }


    // -------------------------------------
    // 6. REST DOHVAT SVAKIH 3 SEKUNDE
    // -------------------------------------

    LaunchedEffect(gatewayId) {

        while (true) {
            try {

                val response = TunnelWatchApi.service
                    .getLatestSignals(gatewayId)

                signals = response.map {
                    it.toSignalUi()
                }

                error = false

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {

                error = true

                Log.e(
                    "TunnelWatchAPI",
                    "Greška pri dohvaćanju signala",
                    e
                )

            } finally {
                loading = false
            }

            delay(3000)
        }
    }

    // -------------------------------------
    // 7. PRIKAZ DASHBOARDA
    // -------------------------------------

    Column(
        modifier = modifier.fillMaxSize()
    ) {

        if (loading) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (error) {
            Text(
                text = "Backend nije dostupan.",
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(12.dp)
            )
        }


        DashboardScreen(
            signals = signals + mockSignals,
            favourites = favourites,


            // NOVO: status WebSocket veze
            connectionStatusText = when (canConnectionState) {
                CanConnectionState.CONNECTING -> "Povezivanje..."
                CanConnectionState.WAITING_FOR_DATA -> "Čekanje podataka..."
                CanConnectionState.CONNECTED -> "Povezano"
                CanConnectionState.ERROR -> "Greška veze"
            },

            onToggleFavourite = { signalId ->
                coroutineScope.launch {
                    favouritesRepository.toggleFavourite(
                        gatewayId,
                        signalId
                    )
                }
            },

            modifier = Modifier.weight(1f)
        )

    }
}
