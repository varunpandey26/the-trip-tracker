package com.thetriptracker.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.thetriptracker.app.ui.components.PrimaryButton
import com.thetriptracker.app.ui.components.TripBottomSheet
import com.thetriptracker.app.ui.screens.ActivityScreen
import com.thetriptracker.app.ui.screens.AddExpensePlaceholder
import com.thetriptracker.app.ui.screens.BalancesScreen
import com.thetriptracker.app.ui.screens.DashboardScreen
import com.thetriptracker.app.ui.screens.MapScreen
import com.thetriptracker.app.ui.settings.SettingsScreen
import com.thetriptracker.app.ui.theme.Trip
import kotlinx.serialization.Serializable

@Serializable object DashboardRoute
@Serializable object MapRoute
@Serializable object BalancesRoute
@Serializable object ActivityRoute
@Serializable object SettingsRoute

private fun Tab.route(): Any = when (this) {
    Tab.DASHBOARD -> DashboardRoute
    Tab.MAP -> MapRoute
    Tab.BALANCES -> BalancesRoute
    Tab.ACTIVITY -> ActivityRoute
}

/** The app's top level: screens in a NavHost, the bottom bar, and the add-expense sheet. */
@Composable
fun TripTrackerApp() {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val destination = entry?.destination
    val currentTab = Tab.entries.firstOrNull { tab -> destination?.hasRoute(tab.route()::class) == true }
    var adding by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        containerColor = Trip.colors.background,
        contentColor = Trip.colors.ink,
        bottomBar = {
            // Settings and other pushed screens hide the bar.
            if (currentTab != null) {
                BottomBar(
                    current = currentTab,
                    onSelect = { tab ->
                        nav.navigate(tab.route()) {
                            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onAdd = { adding = true },
                )
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().background(Trip.colors.background).padding(bottom = padding.calculateBottomPadding())) {
            NavHost(navController = nav, startDestination = DashboardRoute) {
                composable<DashboardRoute> { DashboardScreen(onOpenSettings = { nav.navigate(SettingsRoute) }) }
                composable<MapRoute> { MapScreen() }
                composable<BalancesRoute> { BalancesScreen() }
                composable<ActivityRoute> { ActivityScreen() }
                composable<SettingsRoute> { SettingsScreen(onBack = { nav.popBackStack() }) }
            }
        }
    }

    if (adding) {
        TripBottomSheet(onDismiss = { adding = false }) {
            AddExpensePlaceholder()
            PrimaryButton("Close", onClick = { adding = false }, modifier = Modifier)
        }
    }
}
