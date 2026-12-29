package hr.foi.tunnelwatch.ui.dashboard

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import hr.foi.tunnelwatch.AppContainer
import hr.foi.tunnelwatch.LiveDashboardApp
import hr.foi.tunnelwatch.R
import hr.foi.tunnelwatch.ui.common.NetworkAvailableEffect
import hr.foi.tunnelwatch.ui.common.rememberLocalNetworkAccess

@Composable
fun DashboardRoute(
    container: AppContainer,
    selectedGatewayId: Long?,
    onSelectGateway: (Long) -> Unit
) {

    val dashboardViewModel: DashboardViewModel = viewModel {
        DashboardViewModel(
            container.gatewayRepository,
            container.canAppPortsClient,
            container.favouritesRepository
        )
    }

    LaunchedEffect(selectedGatewayId) {
        dashboardViewModel.loadGateway(selectedGatewayId)
    }

    val gatewayState by dashboardViewModel.gatewayState
        .collectAsStateWithLifecycle()

    val availableGateways by dashboardViewModel.availableGateways
        .collectAsStateWithLifecycle()

    when (val state = gatewayState) {

        DashboardGatewayState.NotSelected -> {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = stringResource(
                        R.string.dashboard_select_gateway
                    )
                )

                Spacer(Modifier.height(12.dp))

                if (availableGateways.isEmpty()) {
                    Text(
                        text = stringResource(
                            R.string.dashboard_no_gateways
                        )
                    )
                }

                availableGateways.forEach { gateway ->
                    Button(
                        onClick = {
                            onSelectGateway(gateway.id)
                        }
                    ) {
                        Text(
                            "${gateway.displayName} " +
                                    "(${gateway.address}:${gateway.port})"
                        )
                    }
                }
            }
        }

        DashboardGatewayState.Loading -> {
            CircularProgressIndicator()
        }

        is DashboardGatewayState.Ready -> {

            val gateway = state.gateway

            // Dozvola za lokalnu mrezu (Android 17+)
            var localNetworkReady by remember(
                gateway.id,
                gateway.address,
                gateway.port
            ) {
                mutableStateOf(false)
            }

            var localNetworkDenied by remember(
                gateway.id,
                gateway.address,
                gateway.port
            ) {
                mutableStateOf(false)
            }

            val requestLocalNetworkAccess =
                rememberLocalNetworkAccess(
                    onReady = {
                        localNetworkDenied = false
                        localNetworkReady = true
                    },
                    onDenied = {
                        localNetworkReady = false
                        localNetworkDenied = true
                    }
                )

            LaunchedEffect(
                gateway.id,
                gateway.address,
                gateway.port
            ) {
                requestLocalNetworkAccess()
            }

            // Favoriti
            val favourites by dashboardViewModel.favourites
                .collectAsStateWithLifecycle()

            DisposableEffect(
                dashboardViewModel,
                gateway.id
            ) {
                dashboardViewModel.startObservingFavourites(
                    gateway.id
                )

                onDispose {
                    dashboardViewModel.stopObservingFavourites()
                }
            }

            // CAN port discovery samo dok je ekran aktivan
            LifecycleStartEffect(
                dashboardViewModel,
                gateway.id,
                gateway.address,
                gateway.port,
                localNetworkReady
            ) {
                if (localNetworkReady) {
                    dashboardViewModel.loadCanPorts(gateway)
                }

                onStopOrDispose {
                    dashboardViewModel.stopCanPortDiscovery()
                }
            }

            val portSelection by dashboardViewModel.selectedCanPort
                .collectAsStateWithLifecycle()

            val activeCanPort = portSelection
                ?.takeIf {
                    it.gatewayId == gateway.id &&
                            it.address == gateway.address &&
                            it.networkPort == gateway.port
                }
                ?.canPort

            // WebSocket signali i stanje veze
            val canSignals by dashboardViewModel.canSignals
                .collectAsStateWithLifecycle()

            val canConnectionState by dashboardViewModel.canConnectionState
                .collectAsStateWithLifecycle()

            // WebSocket samo dok je ekran aktivan
            LifecycleStartEffect(
                dashboardViewModel,
                gateway.id,
                gateway.address,
                gateway.port,
                activeCanPort,
                localNetworkReady
            ) {
                if (localNetworkReady && activeCanPort != null) {
                    dashboardViewModel.startCanWebSocket(
                        gateway = gateway,
                        canPort = activeCanPort
                    )
                }

                onStopOrDispose {
                    dashboardViewModel.stopCanWebSocket()
                }
            }

            NetworkAvailableEffect(dashboardViewModel) {
                dashboardViewModel.onNetworkAvailable()
            }

            // Prikaz poruke ako je dozvola odbijena
            if (localNetworkDenied) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = stringResource(
                            R.string.dashboard_local_network_permission_denied
                        ),
                        color = MaterialTheme.colorScheme.error
                    )

                    Spacer(Modifier.height(12.dp))

                    Button(
                        onClick = {
                            requestLocalNetworkAccess()
                        }
                    ) {
                        Text(
                            text = stringResource(
                                R.string.dashboard_retry_permission
                            )
                        )
                    }
                }
            } else {
                LiveDashboardApp(
                    gateway = gateway,
                    canSignals = canSignals,
                    canConnectionState = canConnectionState,
                    favourites = favourites,
                    onToggleFavourite = { signalId ->
                        dashboardViewModel.toggleFavourite(signalId)
                    },
                    modifier = Modifier
                )
            }
        }

        DashboardGatewayState.NotFound -> {
            Text(
                text = stringResource(
                    R.string.dashboard_gateway_not_found
                )
            )
        }

        is DashboardGatewayState.Error -> {
            Text(
                text = state.message,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}
