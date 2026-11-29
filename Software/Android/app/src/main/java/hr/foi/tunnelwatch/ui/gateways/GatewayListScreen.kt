package hr.foi.tunnelwatch.ui.gateways

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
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
    onGatewayClick: (Long) -> Unit,
) {
    val gateways by viewModel.gateways.collectAsState()
    // Gateway za koji je otvoren dijalog brisanja; null = dijalog zatvoren
    var gatewayToDelete by remember { mutableStateOf<Gateway?>(null) }

    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.gateways_title)) }) },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = onAddClick) {
                Text(stringResource(R.string.gateway_add))
            }
        },
    ) { padding ->
        val list = gateways
        when {
            list == null -> Unit
            list.isEmpty() -> EmptyState(Modifier.padding(padding))
            else -> LazyColumn(contentPadding = padding) {
                items(list, key = { it.id }) { gateway ->
                    GatewayItem(
                        gateway = gateway,
                        onClick = { onGatewayClick(gateway.id) },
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
private fun GatewayItem(gateway: Gateway, onClick: () -> Unit, onDeleteClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(gateway.displayName) },
        supportingContent = { Text("${gateway.address}:${gateway.port}") },
        trailingContent = {
            TextButton(onClick = onDeleteClick) { Text(stringResource(R.string.delete)) }
        },
        modifier = Modifier.clickable(onClick = onClick),
    )
    HorizontalDivider()
}

@Composable
private fun EmptyState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(R.string.gateways_empty_title), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.gateways_empty_message), textAlign = TextAlign.Center)
    }
}
