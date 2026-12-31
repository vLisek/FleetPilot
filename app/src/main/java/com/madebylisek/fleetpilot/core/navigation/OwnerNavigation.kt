package com.madebylisek.fleetpilot.core.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.madebylisek.fleetpilot.core.components.FleetPilotInfoCard
import com.madebylisek.fleetpilot.core.components.OwnerAppShell
import com.madebylisek.fleetpilot.core.components.OwnerTab
import com.madebylisek.fleetpilot.core.theme.FleetPilotTheme
import com.madebylisek.fleetpilot.feature.owner.dashboard.OwnerDashboardScreen
import com.madebylisek.fleetpilot.feature.owner.dashboard.OwnerDashboardViewModel
import com.madebylisek.fleetpilot.feature.owner.dashboard.OwnerQuickAction
import com.madebylisek.fleetpilot.feature.owner.dashboard.OwnerQuickActionsSheet
import com.madebylisek.fleetpilot.feature.owner.dashboard.OwnerSearchScreen

private const val SEARCH = "owner/szukaj"
private const val NOTIFICATIONS = "owner/powiadomienia"
private const val DRIVERS = "owner/kierowcy"

@Composable
fun OwnerNavigation(uid: String, organizationName: String, onSignOut: () -> Unit) {
    val model: OwnerDashboardViewModel = viewModel(key = "owner-dashboard-$uid")
    val state by model.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val entry by navController.currentBackStackEntryAsState()
    val selectedRoute = entry?.destination?.route ?: OwnerTab.DASHBOARD.route
    val selectedTab = OwnerTab.entries.firstOrNull { it.route == selectedRoute }
    var showQuickActions by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(uid, model) {
        model.loadProfile(uid)
    }

    val onTabClick: (OwnerTab) -> Unit = { tab ->
        if (navController.currentDestination?.route != tab.route) {
            navController.navigate(tab.route) {
                popUpTo(OwnerTab.DASHBOARD.route) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    OwnerAppShell(
        showBars = selectedRoute != SEARCH,
        selectedTab = selectedTab,
        fullName = state.fullName,
        organizationName = organizationName,
        profileUnavailable = state.profileUnavailable,
        onTabClick = onTabClick,
        onSearch = { navController.navigate(SEARCH) { launchSingleTop = true } },
        onQuickActions = { showQuickActions = true },
        onNotifications = { navController.navigate(NOTIFICATIONS) { launchSingleTop = true } },
        onRetryProfile = { model.loadProfile(uid) },
        onSignOut = onSignOut
    ) { modifier ->
        NavHost(navController, startDestination = OwnerTab.DASHBOARD.route, modifier = modifier) {
            composable(OwnerTab.DASHBOARD.route) { OwnerDashboardScreen(onTabClick) }
            OwnerTab.entries.filter { it != OwnerTab.DASHBOARD }.forEach { tab ->
                composable(tab.route) { UnavailableOwnerModule(tab.label) }
            }
            composable(DRIVERS) { UnavailableOwnerModule("Kierowcy") }
            composable(NOTIFICATIONS) { UnavailableOwnerModule("Powiadomienia") }
            composable(SEARCH) {
                OwnerSearchScreen(
                    state = state,
                    onQueryChange = model::onQueryChange,
                    onCategoryChange = model::onSearchCategoryChange,
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }

    if (showQuickActions) {
        OwnerQuickActionsSheet(
            onDismiss = { showQuickActions = false },
            onAction = { action ->
                showQuickActions = false
                when (action) {
                    OwnerQuickAction.ADD_VEHICLE, OwnerQuickAction.LOG_MILEAGE -> onTabClick(OwnerTab.FLEET)
                    OwnerQuickAction.ADD_DRIVER -> navController.navigate(DRIVERS) { launchSingleTop = true }
                    OwnerQuickAction.REPORT_FAULT -> onTabClick(OwnerTab.FAULTS)
                    OwnerQuickAction.ADD_DEADLINE -> onTabClick(OwnerTab.DEADLINES)
                    OwnerQuickAction.ADD_EXPENSE -> onTabClick(OwnerTab.FINANCE)
                }
            }
        )
    }
}

@Composable
private fun UnavailableOwnerModule(title: String) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(title, style = MaterialTheme.typography.headlineLarge, color = FleetPilotTheme.colors.onSurface)
        FleetPilotInfoCard(
            title = "Moduł jeszcze niedostępny",
            description = "Dane i operacje pojawią się po uruchomieniu tego modułu."
        )
    }
}
