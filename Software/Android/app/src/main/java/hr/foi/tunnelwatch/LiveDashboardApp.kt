
package hr.foi.tunnelwatch

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import hr.foi.tunnelwatch.data.LatestSignalDto
import hr.foi.tunnelwatch.data.TunnelWatchApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import android.util.Log
import androidx.compose.ui.platform.LocalContext
import hr.foi.tunnelwatch.data.FavouritesRepository
import kotlinx.coroutines.launch

// Pretvaranje podataka iz backenda u naš UI model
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

    val gatewayId = "tdce-sim"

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
    var signals by remember {
        mutableStateOf<List<SignalUi>>(emptyList())
    }

    var loading by remember {
        mutableStateOf(true)
    }

    var error by remember {
        mutableStateOf(false)
    }

    LaunchedEffect(Unit) {
        while (true) {
            try {
                val response = TunnelWatchApi.service
                    .getLatestSignals("tdce-sim")

                signals = response.map { it.toSignalUi() }
                error = false

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = true
                Log.e("TunnelWatchAPI", "Greška pri dohvaćanju signala", e)
            } finally {
                loading = false
            }

            // Osvježavanje svake 3 sekunde
            delay(3000)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {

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
            signals = signals,
            favourites = favourites,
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
