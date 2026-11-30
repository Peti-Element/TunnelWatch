package hr.foi.tunnelwatch.ui.navigation

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import hr.foi.tunnelwatch.ui.common.PlaceholderScreen
import hr.foi.tunnelwatch.ui.gateways.GatewayFormScreen
import hr.foi.tunnelwatch.ui.gateways.GatewayFormViewModel
import hr.foi.tunnelwatch.ui.gateways.GatewayListScreen
import hr.foi.tunnelwatch.ui.gateways.GatewayListViewModel

private object Routes {
    val GATEWAY_LIST = TopLevelDestination.GATEWAYS.route
    const val GATEWAY_FORM = "gateways/form?id={id}"
    val ALARMS = TopLevelDestination.ALARMS.route
    val MORE = TopLevelDestination.MORE.route

    // Kartica Dashboard otvara "dashboard" (bez gatewaya), gumb Open dashboard otvara dashboard(id)
    const val DASHBOARD = "dashboard?gatewayId={gatewayId}"

    const val NO_ID = -1L

    fun gatewayForm(id: Long? = null) = if (id == null) "gateways/form" else "gateways/form?id=$id"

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

    // Donja traka samo na glavnim ekranima, ne i na formi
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
                val viewModel = viewModel { GatewayListViewModel(container.gatewayRepository) }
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
                arguments = listOf(navArgument("gatewayId") {
                    type = NavType.LongType
                    defaultValue = Routes.NO_ID
                }),
            ) {
                // Mjesto za dashboard ekran (PELEMENT-53); gatewayId je NO_ID ako gateway nije odabran
                PlaceholderScreen(R.string.nav_dashboard)
            }
            composable(Routes.ALARMS) { PlaceholderScreen(R.string.nav_alarms) }
            composable(Routes.MORE) { PlaceholderScreen(R.string.nav_more) }
        }
    }
}
