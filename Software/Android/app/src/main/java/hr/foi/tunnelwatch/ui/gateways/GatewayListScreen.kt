package hr.foi.tunnelwatch.ui.gateways

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import hr.foi.tunnelwatch.R
import hr.foi.tunnelwatch.domain.Gateway
import hr.foi.tunnelwatch.domain.GatewayStatus
import hr.foi.tunnelwatch.ui.common.rememberLocalNetworkAccess
import hr.foi.tunnelwatch.ui.theme.TunnelWatchTheme

@Composable
fun GatewayListScreen(
    viewModel: GatewayListViewModel,
    onAddClick: () -> Unit,
    onEditClick: (Long) -> Unit,
) {
    val gateways by viewModel.gateways.collectAsStateWithLifecycle()
    val statuses by viewModel.statuses.collectAsStateWithLifecycle()

    // Na Androidu 17+ prvo traži dozvolu za lokalnu mrežu, pa tek onda provjerava gatewaye
    val startStatusChecks = rememberLocalNetworkAccess(onReady = viewModel::startStatusChecks)
    LaunchedEffect(Unit) { startStatusChecks() }

    GatewayListContent(
        gateways = gateways,
        statuses = statuses,
        onAddClick = onAddClick,
        onEditClick = onEditClick,
        onDeleteConfirm = viewModel::delete,
    )
}

/** Bez ViewModela, pa se može prikazati u @Preview s lažnim podacima. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GatewayListContent(
    gateways: List<Gateway>?,
    statuses: Map<Gateway, GatewayStatus>,
    onAddClick: () -> Unit,
    onEditClick: (Long) -> Unit,
    onDeleteConfirm: (Gateway) -> Unit,
) {
    // Gateway za koji je otvoren dijalog brisanja; null = dijalog zatvoren
    var gatewayToDelete by remember { mutableStateOf<Gateway?>(null) }

    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.app_name)) }) },
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(padding),
        ) {
            item { Header(onAddClick = onAddClick) }
            when {
                gateways == null -> Unit
                gateways.isEmpty() -> item { EmptyState() }
                else -> items(gateways, key = { it.id }) { gateway ->
                    GatewayCard(
                        gateway = gateway,
                        status = statuses[gateway],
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
                    onDeleteConfirm(gateway)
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

// Mjesto za gumb Open dashboard ostaje u kartici (PELEMENT-53)
@Composable
private fun GatewayCard(
    gateway: Gateway,
    status: GatewayStatus?,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(start = 16.dp, top = 12.dp, end = 12.dp, bottom = 4.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(gateway.displayName, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${gateway.address} : ${gateway.port}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                status?.let { StatusBadge(it) }
            }
            Row {
                TextButton(onClick = onEditClick) { Text(stringResource(R.string.edit)) }
                TextButton(onClick = onDeleteClick) { Text(stringResource(R.string.delete)) }
            }
        }
    }
}

@Composable
private fun StatusBadge(status: GatewayStatus) {
    val (textRes, color) = when (status) {
        GatewayStatus.CHECKING -> R.string.gateway_status_checking to MaterialTheme.colorScheme.onSurfaceVariant
        GatewayStatus.ONLINE -> R.string.gateway_status_online to MaterialTheme.colorScheme.primary
        GatewayStatus.OFFLINE -> R.string.gateway_status_offline to MaterialTheme.colorScheme.error
    }
    Surface(
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Text(
            stringResource(textRes),
            color = color,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
        )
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

@Preview(showBackground = true)
@Composable
private fun GatewayListPreview() {
    val excavator = Gateway(id = 1, name = "Excavator A", address = "192.168.0.100")
    val loader = Gateway(id = 2, name = "Loader B", address = "192.168.0.101")
    val crane = Gateway(id = 3, name = "Crane C", address = "192.168.0.102")
    TunnelWatchTheme {
        GatewayListContent(
            gateways = listOf(excavator, loader, crane),
            statuses = mapOf(
                excavator to GatewayStatus.ONLINE,
                loader to GatewayStatus.OFFLINE,
                crane to GatewayStatus.CHECKING,
            ),
            onAddClick = {},
            onEditClick = {},
            onDeleteConfirm = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun GatewayListEmptyPreview() {
    TunnelWatchTheme {
        GatewayListContent(
            gateways = emptyList(),
            statuses = emptyMap(),
            onAddClick = {},
            onEditClick = {},
            onDeleteConfirm = {},
        )
    }
}
