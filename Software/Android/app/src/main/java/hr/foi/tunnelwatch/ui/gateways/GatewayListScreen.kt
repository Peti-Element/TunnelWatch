package hr.foi.tunnelwatch.ui.gateways

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import hr.foi.tunnelwatch.R
import hr.foi.tunnelwatch.domain.Gateway

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GatewayListScreen(
    viewModel: GatewayListViewModel,
    onAddClick: () -> Unit,
    onEditClick: (Long) -> Unit,
) {
    val gateways by viewModel.gateways.collectAsState()
    // Gateway za koji je otvoren dijalog brisanja; null = dijalog zatvoren
    var gatewayToDelete by remember { mutableStateOf<Gateway?>(null) }

    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.app_name)) }) },
    ) { padding ->
        val list = gateways
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(padding),
        ) {
            item { Header(onAddClick = onAddClick) }
            when {
                list == null -> Unit
                list.isEmpty() -> item { EmptyState() }
                else -> items(list, key = { it.id }) { gateway ->
                    GatewayCard(
                        gateway = gateway,
                        onEditClick = { onEditClick(gateway.id) },
                        onDeleteClick = { gatewayToDelete = gateway },
                    )
                }
            }
        }
    }

    gatewayToDelete?.let { gateway ->
        AlertDialog(
            onDismissRequest = { gatewayToDelete = null },
            title = { Text(stringResource(R.string.gateway_delete_title)) },
            text = { Text(stringResource(R.string.gateway_delete_message, gateway.displayName)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.delete(gateway)
                    gatewayToDelete = null
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { gatewayToDelete = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun Header(onAddClick: () -> Unit) {
    Column {
        Text(stringResource(R.string.gateways_title), style = MaterialTheme.typography.headlineSmall)
        Text(
            stringResource(R.string.gateways_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.gateways_saved), style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(R.string.gateways_choose),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            OutlinedButton(onClick = onAddClick) { Text(stringResource(R.string.gateway_add_button)) }
        }
    }
}

// Mjesto za oznaku Online/Offline i Open dashboard ostaje u kartici za sljedeće zadatke
@Composable
private fun GatewayCard(gateway: Gateway, onEditClick: () -> Unit, onDeleteClick: () -> Unit) {
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(start = 16.dp, top = 12.dp, end = 8.dp, bottom = 4.dp)) {
            Text(gateway.displayName, style = MaterialTheme.typography.titleMedium)
            Text(
                "${gateway.address} : ${gateway.port}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row {
                TextButton(onClick = onEditClick) { Text(stringResource(R.string.edit)) }
                TextButton(onClick = onDeleteClick) { Text(stringResource(R.string.delete)) }
            }
        }
    }
}

@Composable
private fun EmptyState() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(R.string.gateways_empty_title), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.gateways_empty_message), textAlign = TextAlign.Center)
    }
}
