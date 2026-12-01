
package hr.foi.tunnelwatch

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

// Model pojedinog signala
data class SignalUi(
    val id: String,
    val name: String,
    val value: String,
    val unit: String,
    val lastUpdated: String
)

// Privremeni testni signali
val testSignals = listOf(
    SignalUi(
        "engine_speed",
        "Engine speed",
        "1450",
        "rpm",
        "14:32"
    ),
    SignalUi(
        "coolant",
        "Coolant temp.",
        "84",
        "°C",
        "14:32"
    ),
    SignalUi(
        "oil",
        "Oil pressure",
        "3.2",
        "bar",
        "14:32"
    ),
    SignalUi(
        "battery",
        "Battery voltage",
        "24.6",
        "V",
        "14:32"
    )
)

// Glavni Dashboard
@Composable
fun DashboardScreen(
    signals: List<SignalUi>,
    favourites: Set<String>,
    onToggleFavourite: (String) -> Unit,
    connectionStatusText: String,
    modifier: Modifier = Modifier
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
            text = "Live dashboard",
            style = MaterialTheme.typography.headlineMedium
        )

        Text(
            text = "Current signal values and connection state",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Trenutni CAN App i status veze
        MachineStatusCard(
            machineName = "CAN App (mock)",
            statusText = connectionStatusText
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Naslov i filtriranje favorita
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Live signals",
                style = MaterialTheme.typography.titleMedium
            )

            TextButton(
                onClick = {
                    showOnlyFavourites = !showOnlyFavourites
                }
            ) {
                Text(
                    if (showOnlyFavourites)
                        "★ All signals"
                    else
                        "☆ Favourites"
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
@Composable
fun SignalCard(
    signal: SignalUi,
    isFavourite: Boolean,
    onFavouriteClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(155.dp),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant
        ),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = signal.name,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = onFavouriteClick,
                    modifier = Modifier.size(28.dp)
                ) {
                    Text(
                        text = if (isFavourite) "★" else "☆",
                        style = MaterialTheme.typography.titleLarge
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Text(
                text = signal.value,
                style = MaterialTheme.typography.headlineLarge
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = signal.unit,
                    style = MaterialTheme.typography.bodySmall
                )

                Text(
                    text = signal.lastUpdated,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// Kartica koja prikazuje status WebSocket veze
@Composable
fun MachineStatusCard(
    machineName: String,
    statusText: String
) {
    val statusColor = when (statusText) {
        "Povezano" ->
            MaterialTheme.colorScheme.primary

        "Greška veze" ->
            MaterialTheme.colorScheme.error

        "Čekanje podataka..." ->
            MaterialTheme.colorScheme.tertiary

        else ->
            MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = machineName,
                style = MaterialTheme.typography.titleSmall
            )

            Text(
                text = statusText,
                style = MaterialTheme.typography.labelMedium,
                color = statusColor
            )
        }
    }
}
