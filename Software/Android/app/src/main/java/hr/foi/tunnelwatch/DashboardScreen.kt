package hr.foi.tunnelwatch

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import hr.foi.tunnelwatch.core.signals.CanConnectionState
import androidx.compose.ui.res.stringResource
import hr.foi.tunnelwatch.ui.components.SignalCard
import hr.foi.tunnelwatch.ui.components.MachineStatusCard



@Composable
fun DashboardScreen(
    signals: List<SignalUi>,
    favourites: Set<String>,
    onToggleFavourite: (String) -> Unit,
    connectionStatusText: String,
    machineName: String,
    modifier: Modifier = Modifier,
    connectionState: CanConnectionState,
) {

    var showOnlyFavourites by remember {
        mutableStateOf(false)
    }

    val visibleSignals = signals
        .filter {
            !showOnlyFavourites || it.id in favourites
        }
        .sortedByDescending {
            it.id in favourites
        }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {

        Text(
            text = stringResource(R.string.dashboard_title),
            style = MaterialTheme.typography.headlineMedium
        )

        Text(
            text = stringResource(R.string.dashboard_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Trenutni CAN App i status veze

        MachineStatusCard(
            machineName = machineName,
            statusText = connectionStatusText,
            connectionState = connectionState,
        )


        Spacer(modifier = Modifier.height(16.dp))

        // Naslov i filtriranje favorita
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.dashboard_live_signals),
                style = MaterialTheme.typography.titleMedium
            )

            TextButton(
                onClick = {
                    showOnlyFavourites = !showOnlyFavourites
                }
            ) {

                Text(
                    text = if (showOnlyFavourites) {
                        stringResource(R.string.dashboard_show_all_signals)
                    } else {
                        stringResource(R.string.dashboard_show_favourites)
                    }
                )

            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Modularni prikaz signala u dva stupca
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(
                visibleSignals,
                key = { it.id }
            ) { signal ->

                SignalCard(
                    signal = signal,
                    isFavourite = signal.id in favourites,
                    onFavouriteClick = {
                        onToggleFavourite(signal.id)
                    }
                )
            }
        }
    }
}

// Kartica za prikaz pojedinog signala


// Kartica koja prikazuje status WebSocket veze
