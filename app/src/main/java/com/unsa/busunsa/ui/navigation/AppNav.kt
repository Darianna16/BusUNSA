package com.unsa.busunsa.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.unsa.busunsa.data.AlertType
import com.unsa.busunsa.data.MockData
import com.unsa.busunsa.ui.AppViewModel
import com.unsa.busunsa.ui.components.AppBottomBar
import com.unsa.busunsa.ui.screens.*

object Routes {
    const val SPLASH = "splash"
    const val LOGIN = "login"
    const val MAP = "map"
    const val BUS_DETAIL = "busDetail/{busId}"
    const val ROUTES = "routes"
    const val ROUTE_DETAIL = "routeDetail/{routeId}"
    const val ALERTS = "alerts"
    const val ALERT_DETAIL = "alertDetail/{alertId}"
    const val PROFILE = "profile"
    const val ACCESSIBILITY = "accessibility"
    const val HELP = "help"

    fun busDetail(busId: String) = "busDetail/$busId"
    fun routeDetail(routeId: Int) = "routeDetail/$routeId"
    fun alertDetail(alertId: Int) = "alertDetail/$alertId"
}

private val tabRoutes = listOf(Routes.MAP, Routes.ROUTES, Routes.ALERTS, Routes.PROFILE)

/** Qué pestaña de la barra inferior queda marcada según la pantalla actual. */
private fun tabOf(route: String?): Int = when (route) {
    Routes.MAP, Routes.BUS_DETAIL -> 0
    Routes.ROUTES, Routes.ROUTE_DETAIL -> 1
    Routes.ALERTS, Routes.ALERT_DETAIL -> 2
    else -> 3
}

private fun NavHostController.goToTab(route: String) = navigate(route) {
    popUpTo(Routes.MAP) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

@Composable
fun BusUnsaApp(vm: AppViewModel) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val showBar = route != null && route != Routes.SPLASH && route != Routes.LOGIN
    val unread = MockData.alerts.count { it.type == AlertType.BUS && it.id !in vm.readAlerts }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBar) AppBottomBar(tabOf(route), unread) { nav.goToTab(tabRoutes[it]) }
        }
    ) { padding ->
        NavHost(nav, startDestination = Routes.SPLASH, modifier = Modifier.padding(padding)) {
            composable(Routes.SPLASH) {
                SplashScreen {
                    nav.navigate(Routes.LOGIN) { popUpTo(Routes.SPLASH) { inclusive = true } }
                }
            }
            composable(Routes.LOGIN) {
                LoginScreen(vm) {
                    nav.navigate(Routes.MAP) { popUpTo(Routes.LOGIN) { inclusive = true } }
                }
            }
            composable(Routes.MAP) {
                MapScreen(vm, onBusClick = { nav.navigate(Routes.busDetail(it)) })
            }
            composable(
                Routes.BUS_DETAIL,
                arguments = listOf(navArgument("busId") { type = NavType.StringType })
            ) {
                BusDetailScreen(
                    busId = it.arguments?.getString("busId").orEmpty(),
                    vm = vm,
                    onBack = { nav.popBackStack() },
                    onBackToMap = { nav.goToTab(Routes.MAP) }
                )
            }
            composable(Routes.ROUTES) {
                RoutesScreen(
                    vm,
                    onRouteClick = { nav.navigate(Routes.routeDetail(it)) },
                    onShowMap = { nav.goToTab(Routes.MAP) }
                )
            }
            composable(
                Routes.ROUTE_DETAIL,
                arguments = listOf(navArgument("routeId") { type = NavType.IntType })
            ) {
                RouteDetailScreen(
                    routeId = it.arguments?.getInt("routeId") ?: 1,
                    vm = vm,
                    onBack = { nav.popBackStack() },
                    onShowMap = { nav.goToTab(Routes.MAP) }
                )
            }
            composable(Routes.ALERTS) {
                AlertsScreen(vm, onAlertClick = { nav.navigate(Routes.alertDetail(it)) })
            }
            composable(
                Routes.ALERT_DETAIL,
                arguments = listOf(navArgument("alertId") { type = NavType.IntType })
            ) {
                AlertDetailScreen(
                    alertId = it.arguments?.getInt("alertId") ?: 1,
                    onBack = { nav.popBackStack() },
                    onShowMap = { nav.goToTab(Routes.MAP) }
                )
            }
            composable(Routes.PROFILE) {
                ProfileScreen(
                    vm,
                    onAccessibility = { nav.navigate(Routes.ACCESSIBILITY) },
                    onHelp = { nav.navigate(Routes.HELP) },
                    onEditRoute = { nav.goToTab(Routes.ROUTES) },
                    onLogout = {
                        vm.signOut()
                        nav.navigate(Routes.LOGIN) { popUpTo(nav.graph.id) { inclusive = true } }
                    }
                )
            }
            composable(Routes.ACCESSIBILITY) { AccessibilityScreen(vm) { nav.popBackStack() } }
            composable(Routes.HELP) { HelpScreen(vm) { nav.popBackStack() } }
        }
    }
}
