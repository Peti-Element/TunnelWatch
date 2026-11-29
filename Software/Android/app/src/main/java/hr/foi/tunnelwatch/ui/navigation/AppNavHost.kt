package hr.foi.tunnelwatch.ui.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import hr.foi.tunnelwatch.AppContainer
import hr.foi.tunnelwatch.ui.gateways.GatewayFormScreen
import hr.foi.tunnelwatch.ui.gateways.GatewayFormViewModel
import hr.foi.tunnelwatch.ui.gateways.GatewayListScreen
import hr.foi.tunnelwatch.ui.gateways.GatewayListViewModel

private object Routes {
    const val GATEWAY_LIST = "gateways"
    const val GATEWAY_FORM = "gateways/form?id={id}"
    const val NO_ID = -1L

    fun gatewayForm(id: Long? = null) = if (id == null) "gateways/form" else "gateways/form?id=$id"
}

@Composable
fun AppNavHost(container: AppContainer) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = Routes.GATEWAY_LIST) {
        composable(Routes.GATEWAY_LIST) {
            val viewModel = viewModel { GatewayListViewModel(container.gatewayRepository) }
            GatewayListScreen(
                viewModel = viewModel,
                onAddClick = { navController.navigate(Routes.gatewayForm()) },
                onGatewayClick = { id -> navController.navigate(Routes.gatewayForm(id)) },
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
            GatewayFormScreen(viewModel = viewModel, onDone = { navController.popBackStack() })
        }
    }
}
