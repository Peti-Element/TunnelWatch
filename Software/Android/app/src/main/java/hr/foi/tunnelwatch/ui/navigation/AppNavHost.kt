package hr.foi.tunnelwatch.ui.navigation

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import hr.foi.tunnelwatch.AppContainer
import hr.foi.tunnelwatch.R
import hr.foi.tunnelwatch.alarm_rules.navigation.components.AlarmRuleFormPage
import hr.foi.tunnelwatch.alarm_rules.navigation.components.AlarmRulesPage
import hr.foi.tunnelwatch.alarm_rules.viewmodels.AlarmRuleFormViewModel
import hr.foi.tunnelwatch.alarm_rules.viewmodels.AlarmRulesViewModel
import hr.foi.tunnelwatch.ui.common.PlaceholderScreen
import hr.foi.tunnelwatch.ui.common.rememberLocalNetworkAccess
import hr.foi.tunnelwatch.ui.gateways.GatewayFormScreen
import hr.foi.tunnelwatch.ui.gateways.GatewayFormViewModel
import hr.foi.tunnelwatch.ui.gateways.GatewayListScreen
import hr.foi.tunnelwatch.ui.gateways.GatewayListViewModel
import hr.foi.tunnelwatch.LiveDashboardApp
import android.util.Log
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import hr.foi.tunnelwatch.ui.dashboard.DashboardViewModel
import hr.foi.tunnelwatch.ui.dashboard.DashboardGatewayState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.DisposableEffect

private object Routes {
    val GATEWAY_LIST = TopLevelDestination.GATEWAYS.route
    const val GATEWAY_FORM = "gateways/form?id={id}"
    val ALARM_RULE_LIST = TopLevelDestination.ALARMS.route
    const val ALARM_RULE_FORM = "alarm-rules/form?id={id}"
    val MORE = TopLevelDestination.MORE.route

    // Kartica Dashboard otvara "dashboard" (bez gatewaya), gumb Open dashboard otvara dashboard(id)
    const val DASHBOARD = "dashboard?gatewayId={gatewayId}"

    const val NO_ID = -1L
    const val NO_RULE_ID = -1

    fun gatewayForm(id: Long? = null) = if (id == null) "gateways/form" else "gateways/form?id=$id"

    fun alarmRuleForm(id: Int? = null) = if (id == null) "alarm-rules/form" else "alarm-rules/form?id=$id"

    fun dashboard(gatewayId: Long) = "dashboard?gatewayId=$gatewayId"
}

/**
 * Navigacija samo dok je ekran aktivan (RESUMED). Drugi klik tijekom prijelaza se ignorira,
 * pa dupli klik ne otvara formu dvaput (isto što radi dropUnlessResumed, ali s parametrom).
 */
private fun NavBackStackEntry.ifResumed(action: () -> Unit) {
    if (lifecycle.currentState == Lifecycle.State.RESUMED) action()
}

/** Kartica je odabrana ako je trenutni ekran njezina ruta (bez parametara iza "?"). */
private fun NavDestination?.isOn(destination: TopLevelDestination): Boolean =
    this?.hierarchy?.any { it.route?.substringBefore('?') == destination.route } == true

/**
 * Prelazak na karticu: ne slaže kartice jednu na drugu, nego se vraća na početnu
 * i pamti stanje svake kartice (npr. pomak popisa) kad se na nju vratimo.
 */
private fun NavController.navigateToTopLevel(destination: TopLevelDestination) {
    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
fun AppNavHost(container: AppContainer) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    // Donja traka samo na glavnim ekranima, ne i na formama
    val showBottomBar = TopLevelDestination.entries.any { currentDestination.isOn(it) }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    TopLevelDestination.entries.forEach { destination ->
                        NavigationBarItem(
                            selected = currentDestination.isOn(destination),
                            onClick = { navController.navigateToTopLevel(destination) },
                            icon = { Icon(painterResource(destination.iconRes), contentDescription = null) },
                            label = { Text(stringResource(destination.labelRes)) },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.GATEWAY_LIST,
            // consumeWindowInsets: unutarnji Scaffoldi ne dodaju isti razmak još jednom
            modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding),
        ) {
            composable(Routes.GATEWAY_LIST) { entry ->
                val viewModel = viewModel {
                    GatewayListViewModel(container.gatewayRepository, container.gatewayHealthChecker)
                }
                GatewayListScreen(
                    viewModel = viewModel,
                    onAddClick = { entry.ifResumed { navController.navigate(Routes.gatewayForm()) } },
                    onEditClick = { id -> entry.ifResumed { navController.navigate(Routes.gatewayForm(id)) } },
                )
            }
            composable(
                route = Routes.GATEWAY_FORM,
                arguments = listOf(navArgument("id") {
                    type = NavType.LongType
                    defaultValue = Routes.NO_ID
                }),
            ) { entry ->
                val id = entry.arguments?.getLong("id")?.takeIf { it != Routes.NO_ID }
                val viewModel = viewModel { GatewayFormViewModel(container.gatewayRepository, id) }
                GatewayFormScreen(
                    viewModel = viewModel,
                    onDone = { entry.ifResumed { navController.popBackStack() } },
                )
            }


            composable(
                route = Routes.DASHBOARD,
                arguments = listOf(
                    navArgument("gatewayId") {
                        type = NavType.LongType
                        defaultValue = Routes.NO_ID
                    }
                )
            ) { entry ->

                val selectedGatewayId = entry.arguments
                    ?.getLong("gatewayId")
                    ?.takeIf { it > 0L }


                val dashboardViewModel: DashboardViewModel = viewModel {
                    DashboardViewModel(
                        container.gatewayRepository,
                        container.latestSignalsService,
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
                                        navController.navigate(
                                            Routes.dashboard(gateway.id)
                                        ) {
                                            launchSingleTop = true
                                        }
                                    }
                                ) {
                                    Text(
                                        "${gateway.name} " +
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

                        // Pokreni REST dohvat dok je Dashboard aktivan
                        DisposableEffect(
                            dashboardViewModel,
                            state.gateway.id
                        ) {

                            // Privremeni ID testnog uređaja na backendu
                            dashboardViewModel.startBackendPolling(
                                "tdce-sim"
                            )

                            onDispose {
                                dashboardViewModel.stopBackendPolling()
                            }
                        }

                        // Podaci koje prima ViewModel
                        val backendSignals by dashboardViewModel.backendSignals
                            .collectAsStateWithLifecycle()

                        val backendLoading by dashboardViewModel.backendLoading
                            .collectAsStateWithLifecycle()

                        val backendError by dashboardViewModel.backendError
                            .collectAsStateWithLifecycle()

                        val favourites by dashboardViewModel.favourites
                            .collectAsStateWithLifecycle()


                        DisposableEffect(dashboardViewModel, state.gateway.id) {
                            dashboardViewModel.startObservingFavourites(
                                state.gateway.id
                            )

                            onDispose {
                                dashboardViewModel.stopObservingFavourites()
                            }
                        }


                        DisposableEffect(
                            dashboardViewModel,
                            state.gateway.id,
                            state.gateway.address,
                            state.gateway.port
                        ) {
                            dashboardViewModel.loadCanPorts(state.gateway)

                            onDispose {
                                dashboardViewModel.stopCanPortDiscovery()
                            }
                        }

                        val portSelection by dashboardViewModel.selectedCanPort
                            .collectAsStateWithLifecycle()

                        val activeCanPort = portSelection
                            ?.takeIf {
                                it.gatewayId == state.gateway.id &&
                                        it.address == state.gateway.address &&
                                        it.networkPort == state.gateway.port
                            }
                            ?.canPort


                        val canSignals by dashboardViewModel.canSignals
                            .collectAsStateWithLifecycle()

                        val canConnectionState by dashboardViewModel.canConnectionState
                            .collectAsStateWithLifecycle()


                        DisposableEffect(
                            dashboardViewModel,
                            state.gateway.id,
                            state.gateway.address,
                            state.gateway.port,
                            activeCanPort
                        ) {
                            if (activeCanPort != null) {
                                dashboardViewModel.startCanWebSocket(
                                    gateway = state.gateway,
                                    canPort = activeCanPort
                                )
                            }

                            onDispose {
                                dashboardViewModel.stopCanWebSocket()
                            }
                        }


                        // Dashboard samo prikazuje dobivene podatke


                        LiveDashboardApp(
                            gateway = state.gateway,
                            canSignals = canSignals,
                            canConnectionState = canConnectionState,
                            backendSignals = backendSignals,
                            backendLoading = backendLoading,
                            backendError = backendError,
                            favourites = favourites,
                            onToggleFavourite = { signalId ->
                                dashboardViewModel.toggleFavourite(signalId)
                            },
                            modifier = Modifier
                        )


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


            composable(Routes.ALARM_RULE_LIST) { entry ->
                val viewModel = viewModel { AlarmRulesViewModel(container.alarmRuleRepository) }
                val loadRules = rememberLocalNetworkAccess(onReady = viewModel::load)
                LaunchedEffect(Unit) { loadRules() }
                AlarmRulesPage(
                    state = viewModel.state,
                    onAddRule = { entry.ifResumed { navController.navigate(Routes.alarmRuleForm()) } },
                    onEditRule = { id -> entry.ifResumed { navController.navigate(Routes.alarmRuleForm(id)) } },
                    onEnabledChange = viewModel::setEnabled,
                    onDeleteRule = viewModel::delete,
                    onRetry = loadRules,
                    onActionFailedShown = viewModel::actionFailedShown,
                )
            }
            composable(
                route = Routes.ALARM_RULE_FORM,
                arguments = listOf(navArgument("id") {
                    type = NavType.IntType
                    defaultValue = Routes.NO_RULE_ID
                }),
            ) { entry ->
                val id = entry.arguments?.getInt("id")?.takeIf { it != Routes.NO_RULE_ID }
                val viewModel = viewModel { AlarmRuleFormViewModel(container.alarmRuleRepository, id) }
                AlarmRuleFormPage(
                    state = viewModel.state,
                    onFormChange = viewModel::onFormChange,
                    onSave = viewModel::save,
                    onCancel = { entry.ifResumed { navController.popBackStack() } },
                    onSaved = { navController.popBackStack() },
                    onRetryLoad = viewModel::load,
                    onSaveFailedShown = viewModel::saveFailedShown,
                )
            }
            composable(Routes.MORE) { PlaceholderScreen(R.string.nav_more) }
        }
    }
}
