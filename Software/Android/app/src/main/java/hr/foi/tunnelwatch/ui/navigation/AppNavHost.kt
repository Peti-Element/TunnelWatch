package hr.foi.tunnelwatch.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import android.net.Uri
import hr.foi.tunnelwatch.domain.SignalKey
import hr.foi.tunnelwatch.ui.chart.SignalChartScreen
import hr.foi.tunnelwatch.ui.chart.SignalChartViewModel
import hr.foi.tunnelwatch.AppContainer
import hr.foi.tunnelwatch.R
import hr.foi.tunnelwatch.alarm_rules.navigation.components.AlarmDetailsPage
import hr.foi.tunnelwatch.alarm_rules.navigation.components.AlarmRuleFormPage
import hr.foi.tunnelwatch.alarm_rules.navigation.components.AlarmRulesPage
import hr.foi.tunnelwatch.alarm_rules.viewmodels.AlarmDetailsViewModel
import hr.foi.tunnelwatch.alarm_rules.viewmodels.AlarmRuleFormViewModel
import hr.foi.tunnelwatch.alarm_rules.viewmodels.AlarmRulesViewModel
import hr.foi.tunnelwatch.data.SessionState
import hr.foi.tunnelwatch.notification_local.NotificationPermission
import hr.foi.tunnelwatch.notification_local.rememberNotificationPermissionRequest
import hr.foi.tunnelwatch.notification_local.rememberNotificationsEnabled
import hr.foi.tunnelwatch.notification_local.ui.components.NotificationDisabledBanner
import hr.foi.tunnelwatch.ui.common.PlaceholderScreen
import hr.foi.tunnelwatch.ui.common.rememberLocalNetworkAccess
import hr.foi.tunnelwatch.ui.dashboard.DashboardRoute
import hr.foi.tunnelwatch.ui.gateways.GatewayFormScreen
import hr.foi.tunnelwatch.ui.gateways.GatewayFormViewModel
import hr.foi.tunnelwatch.ui.gateways.GatewayListScreen
import hr.foi.tunnelwatch.ui.gateways.GatewayListViewModel
import hr.foi.tunnelwatch.ui.login.LoginScreen
import hr.foi.tunnelwatch.ui.login.LoginViewModel
import hr.foi.tunnelwatch.ui.more.MoreScreen
import kotlinx.coroutines.launch

private object Routes {
    val GATEWAY_LIST = TopLevelDestination.GATEWAYS.route
    const val GATEWAY_FORM = "gateways/form?id={id}"
    val ALARM_RULE_LIST = TopLevelDestination.ALARMS.route
    const val ALARM_RULE_FORM = "alarm-rules/form?id={id}"
    const val ALARM_DETAILS = "alarms/{id}"
    val MORE = TopLevelDestination.MORE.route

    // Kartica Dashboard otvara "dashboard" (bez gatewaya), gumb Open dashboard otvara dashboard(id)
    const val DASHBOARD = "dashboard?gatewayId={gatewayId}"

    const val NO_ID = -1L
    const val NO_RULE_ID = -1

    const val SIGNAL_CHART = "signal-chart/{port}/{tag}"

    fun signalChart(port: String, tag: String) = "signal-chart/${Uri.encode(port)}/${Uri.encode(tag)}"

    fun gatewayForm(id: Long? = null) = if (id == null) "gateways/form" else "gateways/form?id=$id"

    fun alarmRuleForm(id: Int? = null) = if (id == null) "alarm-rules/form" else "alarm-rules/form?id=$id"

    fun dashboard(gatewayId: Long) = "dashboard?gatewayId=$gatewayId"

    fun alarmDetails(id: Int) = "alarms/$id"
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
fun AppNavHost(
    container: AppContainer,
    alarmToOpen: Int? = null,
    onAlarmOpened: () -> Unit = {},
) {
    val sessionState by container.sessionManager.state.collectAsStateWithLifecycle()
    // Novi ključ nakon svake prijave osigurava prazan LoginViewModel kad se korisnik kasnije odjavi.
    var loginGeneration by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        if (container.sessionManager.state.value is SessionState.Loading) {
            container.sessionManager.restore()
        }
    }

    val isAuthenticated = sessionState is SessionState.Authenticated
    LaunchedEffect(isAuthenticated) {
        if (isAuthenticated) loginGeneration++
    }

    when (val session = sessionState) {
        SessionState.Loading -> Surface(Modifier.fillMaxSize()) {}
        is SessionState.Unauthenticated -> {
            val loginViewModel = viewModel(key = "login_$loginGeneration") {
                LoginViewModel(
                    authRepository = container.authRepository,
                    onAuthenticated = container.sessionManager::signIn,
                )
            }
            LoginScreen(
                viewModel = loginViewModel,
                sessionExpired = session.sessionExpired,
            )
        }
        is SessionState.Authenticated -> AuthenticatedNavHost(
            container = container,
            alarmToOpen = alarmToOpen,
            onAlarmOpened = onAlarmOpened,
        )
    }
}

@Composable
private fun AuthenticatedNavHost(
    container: AppContainer,
    alarmToOpen: Int?,
    onAlarmOpened: () -> Unit,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val scope = rememberCoroutineScope()

    LaunchedEffect(alarmToOpen) {
        val id = alarmToOpen ?: return@LaunchedEffect
        navController.navigate(Routes.alarmDetails(id)) { launchSingleTop = true }
        onAlarmOpened()
    }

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

                DashboardRoute(
                    container = container,
                    selectedGatewayId = selectedGatewayId,
                    onSelectGateway = { gatewayId ->
                        navController.navigate(
                            Routes.dashboard(gatewayId)
                        ) {
                            launchSingleTop = true
                        }
                    }
                )
            }



            composable(Routes.ALARM_RULE_LIST) { entry ->
                val viewModel = viewModel { AlarmRulesViewModel(container.alarmRuleRepository) }
                val loadRules = rememberLocalNetworkAccess(onReady = viewModel::load)
                val requestNotificationsThenLoad = rememberNotificationPermissionRequest(onDone = loadRules)
                val notificationsEnabled = rememberNotificationsEnabled()
                val context = LocalContext.current
                LaunchedEffect(Unit) { requestNotificationsThenLoad() }
                Column {
                    if(!notificationsEnabled) {
                        NotificationDisabledBanner(onOpenSettings = { NotificationPermission.openSettings(context) })
                    }
                    Box(modifier = Modifier.weight(1f)) {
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
                }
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
            composable(
                route = Routes.ALARM_DETAILS,
                arguments = listOf(navArgument("id") { type = NavType.IntType }),
            ) { entry ->
                val id = entry.arguments?.getInt("id") ?: return@composable
                val viewModel = viewModel(key = "alarm-$id") { AlarmDetailsViewModel(container.alarmRepository, id) }
                val load = rememberLocalNetworkAccess(onReady = viewModel::load)
                LaunchedEffect(Unit) { load() }
                AlarmDetailsPage(
                    state = viewModel.state,
                    onBack = { entry.ifResumed { navController.popBackStack() } },
                    onRetry = load,
                )
            }

            composable(
                route = Routes.SIGNAL_CHART,
                arguments = listOf(
                    navArgument("port") { type = NavType.StringType },
                    navArgument("tag") { type = NavType.StringType },
                ),
            ) { entry ->
                val port = entry.arguments?.getString("port").orEmpty()
                val tag = entry.arguments?.getString("tag").orEmpty()
                val viewModel = viewModel {
                    SignalChartViewModel(container.signalHistoryBuffer, SignalKey(port, tag))
                }
                SignalChartScreen(viewModel)
            }

            composable(Routes.MORE) {
                MoreScreen(
                    onSignOut = { scope.launch { container.sessionManager.signOut() } },
                )
            }
        }
    }
}
