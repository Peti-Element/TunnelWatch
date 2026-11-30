
package hr.foi.tunnelwatch

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

// Model jednog signala stroja
data class SignalUi(
    val id: String,
    val name: String,
    val value: String,
    val unit: String
)

// Privremeni podaci za testiranje
val testSignals = listOf(
    SignalUi("engine_speed", "Broj okretaja", "850", "rpm"),
    SignalUi("coolant", "Temperatura motora", "88", "°C"),
    SignalUi("oil", "Tlak ulja", "320", "kPa"),
    SignalUi("fuel", "Razina goriva", "65", "%")
)

@Composable
fun DashboardScreen(modifier: Modifier = Modifier) {

    // Popis omiljenih signala
    val favourites = remember {
        mutableStateListOf<String>()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "TunnelWatch Dashboard",
            style = MaterialTheme.typography.headlineSmall
        )

        Text(
            text = "Testni podaci",
            style = MaterialTheme.typography.bodySmall
        )

        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(
                testSignals.sortedByDescending {
                    it.id in favourites
                },
                key = { it.id }
            ) { signal ->

                Card(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(signal.name)

                            Text(
                                text = "${signal.value} ${signal.unit}",
                                style = MaterialTheme.typography.titleLarge
                            )
                        }

                        IconButton(
                            onClick = {
                                if (signal.id in favourites) {
                                    favourites.remove(signal.id)
                                } else {
                                    favourites.add(signal.id)
                                }
                            }
                        ) {
                            Text(
                                text = if (signal.id in favourites)
                                    "★" else "☆",
                                style = MaterialTheme.typography.headlineMedium
                            )
                        }
                    }
                }
            }
        }
    }
}
