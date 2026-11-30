package hr.foi.tunnelwatch.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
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
import hr.foi.tunnelwatch.ui.gateways.GatewayFormScreen
import hr.foi.tunnelwatch.ui.gateways.GatewayFormViewModel
import hr.foi.tunnelwatch.ui.gateways.GatewayListScreen
import hr.foi.tunnelwatch.ui.gateways.GatewayListViewModel

private object Routes {
    const val GATEWAY_LIST = "gateways"
    const val GATEWAY_FORM = "gateways/form?id={id}"
    const val ALARM_RULE_LIST = "alarm-rules"
    const val ALARM_RULE_FORM = "alarm-rules/form?id={id}"
    const val NO_ID = -1L
    const val NO_RULE_ID = -1

    fun gatewayForm(id: Long? = null) = if (id == null) "gateways/form" else "gateways/form?id=$id"
    fun alarmRuleForm(id: Int? = null) =
        if (id == null) "alarm-rules/form" else "alarm-rules/form?id=$id"
}

private enum class TopLevelDestination(
    val route: String,
    @StringRes val labelRes: Int,
    @DrawableRes val iconRes: Int,
) {
    GATEWAYS(Routes.GATEWAY_LIST, R.string.nav_gateways, R.drawable.ic_nav_gateways),
    ALARM_RULES(Routes.ALARM_RULE_LIST, R.string.nav_alarm_rules, R.drawable.ic_nav_alarm_rules),
}

/**
 * Navigacija samo dok je ekran aktivan (RESUMED). Drugi klik tijekom prijelaza se ignorira,
 * pa dupli klik ne otvara formu dvaput (isto što radi dropUnlessResumed, ali s parametrom).
 */
private fun NavBackStackEntry.ifResumed(action: () -> Unit) {
    if (lifecycle.currentState == Lifecycle.State.RESUMED) action()
}

private fun NavHostController.navigateToTopLevel(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
fun AppNavHost(container: AppContainer) {
    val navController = rememberNavController()
    val currentEntry by navController.currentBackStackEntryAsState()
    val currentDestination = currentEntry?.destination
    val showBottomBar = TopLevelDestination.entries.any { it.route == currentDestination?.route }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    TopLevelDestination.entries.forEach { destination ->
                        NavigationBarItem(
                            selected = currentDestination?.hierarchy?.any { it.route == destination.route } == true,
                            onClick = { navController.navigateToTopLevel(destination.route) },
                            icon = {
                                Icon(
                                    painterResource(destination.iconRes),
                                    contentDescription = null
                                )
                            },
                            label = { Text(stringResource(destination.labelRes)) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Routes.GATEWAY_LIST,
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding)
        ) {
            composable(Routes.GATEWAY_LIST) { entry ->
                val viewModel = viewModel { GatewayListViewModel(container.gatewayRepository) }
                GatewayListScreen(
                    viewModel = viewModel,
                    onAddClick = { entry.ifResumed { navController.navigate(Routes.gatewayForm()) } },
                    onEditClick = { id ->
                        entry.ifResumed {
                            navController.navigate(
                                Routes.gatewayForm(
                                    id
                                )
                            )
                        }
                    }
                )
            }
            composable(
                route = Routes.GATEWAY_FORM,
                arguments = listOf(navArgument("id") {
                    type = NavType.LongType
                    defaultValue = Routes.NO_ID
                })
            ) { entry ->
                val id = entry.arguments?.getLong("id")?.takeIf { it != Routes.NO_ID }
                val viewModel = viewModel { GatewayFormViewModel(container.gatewayRepository, id) }
                GatewayFormScreen(
                    viewModel = viewModel,
                    onDone = { entry.ifResumed { navController.popBackStack() } }
                )
            }

            composable(Routes.ALARM_RULE_LIST) { entry ->
                val viewModel = viewModel { AlarmRulesViewModel(container.alarmRuleRepository) }
                LaunchedEffect(Unit) { viewModel.load() }
                AlarmRulesPage(
                    state = viewModel.state,
                    onAddRule = { entry.ifResumed { navController.navigate(Routes.alarmRuleForm()) } },
                    onEditRule = { id ->
                        entry.ifResumed {
                            navController.navigate(
                                Routes.alarmRuleForm(
                                    id
                                )
                            )
                        }
                    },
                    onEnabledChange = viewModel::setEnabled,
                    onDeleteRule = viewModel::delete,
                    onRetry = viewModel::load,
                    onActionFailedShown = viewModel::actionFailedShown
                )
            }
            composable(
                route = Routes.ALARM_RULE_FORM,
                arguments = listOf(navArgument("id") {
                    type = NavType.IntType
                    defaultValue = Routes.NO_RULE_ID
                })
            ) { entry ->
                val id = entry.arguments?.getInt("id")?.takeIf { it != Routes.NO_RULE_ID }
                val viewModel = viewModel {
                    AlarmRuleFormViewModel(
                        container.alarmRuleRepository,
                        id
                    )
                }
                AlarmRuleFormPage(
                    state = viewModel.state,
                    onFormChange = viewModel::onFormChange,
                    onSave = viewModel::save,
                    onCancel = { entry.ifResumed { navController.popBackStack() } },
                    onSaved = { navController.popBackStack() },
                    onRetryLoad = viewModel::load,
                    onSaveFailedShown = viewModel::saveFailedShown
                )
            }
        }
    }
}
