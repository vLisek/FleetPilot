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
import com.madebylisek.fleetpilot.feature.owner.fleet.FleetRoute
import com.madebylisek.fleetpilot.feature.owner.fleet.FleetSearchScreen
import com.madebylisek.fleetpilot.feature.owner.fleet.FleetViewModel
import com.madebylisek.fleetpilot.feature.owner.fleet.VehicleFormRoute
import com.madebylisek.fleetpilot.feature.owner.fleet.VehicleAction
import com.madebylisek.fleetpilot.feature.owner.fleet.VehicleArchiveScreen
import com.madebylisek.fleetpilot.feature.owner.fleet.VehicleDetailsScreen
import com.madebylisek.fleetpilot.feature.owner.fleet.VehicleManagementRoute

private const val FLEET_SEARCH = "owner/flota/szukaj"
private const val ADD_VEHICLE = "owner/flota/dodaj"
private const val VEHICLE = "owner/flota/pojazd"
private const val ARCHIVE = "owner/flota/archiwum"
private const val VEHICLE_DETAILS = "$VEHICLE/{id}"
private const val VEHICLE_EDIT = "$VEHICLE_DETAILS/edytuj"
private const val VEHICLE_STATUS = "$VEHICLE_DETAILS/status"
private const val VEHICLE_ARCHIVE = "$VEHICLE_DETAILS/archiwizuj"
private const val ARCHIVED_VEHICLE = "$ARCHIVE/{id}"
private const val SEARCH = "owner/szukaj"
private const val NOTIFICATIONS = "owner/powiadomienia"
private const val DRIVERS = "owner/kierowcy"

private val fullScreenRoutes = setOf(
    SEARCH, FLEET_SEARCH, ADD_VEHICLE, VEHICLE_EDIT, VEHICLE_STATUS, VEHICLE_ARCHIVE, ARCHIVE, ARCHIVED_VEHICLE
)

@Composable
fun OwnerNavigation(uid: String, organizationId: String, organizationName: String, onSignOut: () -> Unit) {
    val model: OwnerDashboardViewModel = viewModel(key = "owner-dashboard-$uid")
    val state by model.uiState.collectAsStateWithLifecycle()
    val fleetModel: FleetViewModel = viewModel(key = "fleet-$uid-$organizationId") {
        FleetViewModel(organizationId)
    }
    val fleet by fleetModel.state.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val entry by navController.currentBackStackEntryAsState()
    val selectedRoute = entry?.destination?.route ?: OwnerTab.DASHBOARD.route
    val selectedTab = if (selectedRoute == VEHICLE_DETAILS) OwnerTab.FLEET
    else OwnerTab.entries.firstOrNull { it.route == selectedRoute }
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

    val onAddVehicle: () -> Unit = {
        navController.navigate(ADD_VEHICLE) { launchSingleTop = true }
    }
    val onOpenVehicle: (String) -> Unit = { id ->
        navController.navigate("$VEHICLE/$id") { launchSingleTop = true }
    }
    val onBack: () -> Unit = { navController.popBackStack() }

    OwnerAppShell(
        showBars = selectedRoute !in fullScreenRoutes,
        showTopBar = selectedRoute !in fullScreenRoutes && selectedRoute != VEHICLE_DETAILS,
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
            composable(OwnerTab.DASHBOARD.route) { OwnerDashboardScreen(fleet, onTabClick) }
            composable(OwnerTab.FLEET.route) {
                FleetRoute(
                    fleet, fleetModel, onAddVehicle,
                    onSearch = { navController.navigate(FLEET_SEARCH) { launchSingleTop = true } },
                    onArchive = { navController.navigate(ARCHIVE) { launchSingleTop = true } },
                    onOpen = onOpenVehicle
                )
            }
            composable(FLEET_SEARCH) {
                FleetSearchScreen(fleet, fleetModel::reload, onBack, onOpenVehicle)
            }
            composable(ADD_VEHICLE) {
                VehicleFormRoute(organizationId, uid, null, onBack) { id ->
                    navController.navigate("$VEHICLE/$id") {
                        popUpTo(ADD_VEHICLE) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }
            composable(VEHICLE_DETAILS) { entry ->
                val id = requireNotNull(entry.arguments?.getString("id"))
                val fromFleet = navController.previousBackStackEntry?.destination?.route == OwnerTab.FLEET.route
                VehicleDetailsScreen(
                    fleet, id, if (fromFleet) "‹ Flota" else "‹ Wróć", fleetModel::reload, onBack,
                    onEdit = { navController.navigate("$VEHICLE/$id/edytuj") { launchSingleTop = true } },
                    onStatus = { navController.navigate("$VEHICLE/$id/status") { launchSingleTop = true } },
                    onArchive = { navController.navigate("$VEHICLE/$id/archiwizuj") { launchSingleTop = true } }
                )
            }
            composable(VEHICLE_EDIT) { entry ->
                val id = requireNotNull(entry.arguments?.getString("id"))
                VehicleFormRoute(organizationId, uid, id, onBack) { onBack() }
            }
            composable(VEHICLE_STATUS) { entry ->
                val id = requireNotNull(entry.arguments?.getString("id"))
                VehicleManagementRoute(VehicleAction.STATUS, organizationId, id, fleet, fleetModel::reload, onBack, onBack)
            }
            composable(VEHICLE_ARCHIVE) { entry ->
                val id = requireNotNull(entry.arguments?.getString("id"))
                VehicleManagementRoute(VehicleAction.ARCHIVE, organizationId, id, fleet, fleetModel::reload, onBack) {
                    navController.navigate(ARCHIVE) {
                        popUpTo(VEHICLE_DETAILS) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }
            composable(ARCHIVE) {
                VehicleArchiveScreen(fleet, fleetModel::reload, onBack) { id ->
                    navController.navigate("$ARCHIVE/$id") { launchSingleTop = true }
                }
            }
            composable(ARCHIVED_VEHICLE) { entry ->
                val id = requireNotNull(entry.arguments?.getString("id"))
                VehicleManagementRoute(VehicleAction.RESTORE, organizationId, id, fleet, fleetModel::reload, onBack, onBack)
            }
            OwnerTab.entries.filter { it != OwnerTab.DASHBOARD && it != OwnerTab.FLEET }.forEach { tab ->
                composable(tab.route) { UnavailableOwnerModule(tab.label) }
            }
            composable(DRIVERS) { UnavailableOwnerModule("Kierowcy") }
            composable(NOTIFICATIONS) { UnavailableOwnerModule("Powiadomienia") }
            composable(SEARCH) {
                OwnerSearchScreen(
                    state = state,
                    onQueryChange = model::onQueryChange,
                    onCategoryChange = model::onSearchCategoryChange,
                    fleet = fleet,
                    onRetryFleet = fleetModel::reload,
                    onOpenVehicle = onOpenVehicle,
                    onBack = onBack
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
                    OwnerQuickAction.ADD_VEHICLE -> onAddVehicle()
                    OwnerQuickAction.LOG_MILEAGE -> onTabClick(OwnerTab.FLEET)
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
