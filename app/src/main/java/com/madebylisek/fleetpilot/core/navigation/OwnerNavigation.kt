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
import com.madebylisek.fleetpilot.data.model.UserRole
import com.madebylisek.fleetpilot.feature.owner.dashboard.OwnerDashboardScreen
import com.madebylisek.fleetpilot.feature.owner.dashboard.OwnerDashboardViewModel
import com.madebylisek.fleetpilot.feature.owner.dashboard.OwnerQuickAction
import com.madebylisek.fleetpilot.feature.owner.dashboard.OwnerQuickActionsSheet
import com.madebylisek.fleetpilot.feature.owner.dashboard.OwnerSearchScreen
import com.madebylisek.fleetpilot.feature.owner.fleet.FleetRoute
import com.madebylisek.fleetpilot.feature.owner.fleet.FleetSearchScreen
import com.madebylisek.fleetpilot.feature.owner.fleet.FleetViewModel
import com.madebylisek.fleetpilot.feature.owner.fleet.MileagePage
import com.madebylisek.fleetpilot.feature.owner.fleet.MileageRoute
import com.madebylisek.fleetpilot.feature.owner.fleet.MileageVehiclePicker
import com.madebylisek.fleetpilot.feature.owner.fleet.VehicleAction
import com.madebylisek.fleetpilot.feature.owner.fleet.VehicleArchiveScreen
import com.madebylisek.fleetpilot.feature.owner.fleet.VehicleDetailsScreen
import com.madebylisek.fleetpilot.feature.owner.fleet.VehicleFormMode
import com.madebylisek.fleetpilot.feature.owner.fleet.VehicleFormRoute
import com.madebylisek.fleetpilot.feature.owner.fleet.VehicleManagementRoute
import com.madebylisek.fleetpilot.feature.shared.profile.OrganizationRoute
import com.madebylisek.fleetpilot.feature.shared.profile.OrganizationViewModel
import com.madebylisek.fleetpilot.feature.shared.profile.PersonalDataRoute
import com.madebylisek.fleetpilot.feature.shared.profile.ProfileScreen
import com.madebylisek.fleetpilot.feature.shared.profile.ProfileViewModel
import com.madebylisek.fleetpilot.feature.shared.settings.ChangePasswordRoute
import com.madebylisek.fleetpilot.feature.shared.settings.ChangePasswordViewModel
import com.madebylisek.fleetpilot.feature.shared.settings.AboutScreen
import com.madebylisek.fleetpilot.feature.shared.settings.SettingsRoute
import com.madebylisek.fleetpilot.feature.shared.settings.SettingsViewModel

private const val FLEET_SEARCH = "owner/flota/szukaj"
private const val ADD_VEHICLE = "owner/flota/dodaj"
private const val MILEAGE_PICKER = "owner/przebiegi/wybierz"
private const val MILEAGE = "owner/przebiegi"
private const val MILEAGE_HISTORY = "$MILEAGE/{id}/historia"
private const val MILEAGE_ADD = "$MILEAGE/{id}/dodaj"
private const val MILEAGE_RECORD = "$MILEAGE/{id}/odczyt/{recordId}"
private const val MILEAGE_CORRECTION = "$MILEAGE_RECORD/korekta"
private const val VEHICLE = "owner/flota/pojazd"
private const val ARCHIVE = "owner/flota/archiwum"
private const val VEHICLE_DETAILS = "$VEHICLE/{id}"
private const val VEHICLE_EDIT = "$VEHICLE_DETAILS/edytuj"
private const val VEHICLE_CORRECT = "$VEHICLE_DETAILS/koryguj"
private const val VEHICLE_STATUS = "$VEHICLE_DETAILS/status"
private const val VEHICLE_ARCHIVE = "$VEHICLE_DETAILS/archiwizuj"
private const val ARCHIVED_VEHICLE = "$ARCHIVE/{id}"
private const val SEARCH = "owner/szukaj"
private const val NOTIFICATIONS = "owner/powiadomienia"
private const val DRIVERS = "owner/kierowcy"
private const val PROFILE = "owner/profil"
private const val ORGANIZATION = "owner/profil/organizacja"
private const val SETTINGS = "owner/ustawienia"
private const val PERSONAL_DATA = "owner/profil/dane-osobowe"
private const val ABOUT = "owner/ustawienia/informacje"
private const val CHANGE_PASSWORD = "owner/ustawienia/zmien-haslo"

private val fullScreenRoutes = setOf(
    SEARCH,
    FLEET_SEARCH,
    ADD_VEHICLE,
    VEHICLE_EDIT,
    VEHICLE_CORRECT,
    VEHICLE_STATUS,
    VEHICLE_ARCHIVE,
    ARCHIVE,
    ARCHIVED_VEHICLE,
    MILEAGE_PICKER,
    MILEAGE_HISTORY,
    MILEAGE_ADD,
    MILEAGE_RECORD,
    MILEAGE_CORRECTION,
    PERSONAL_DATA,
    ORGANIZATION,
    SETTINGS,
    ABOUT,
    CHANGE_PASSWORD
)

@Composable
fun OwnerNavigation(
    uid: String,
    organizationId: String,
    organizationName: String,
    onSignOut: () -> Unit,
    settingsViewModel: SettingsViewModel
) {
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
    var currentOrganizationName by rememberSaveable(uid, organizationId, organizationName) {
        mutableStateOf(organizationName)
    }

    LaunchedEffect(uid, model) {
        model.loadProfile(uid)
    }

    val onTabClick: (OwnerTab) -> Unit = { tab ->
        if (navController.currentDestination?.route != tab.route) {
            navController.navigate(tab.route) {
                popUpTo(OwnerTab.DASHBOARD.route) {
                    inclusive = false
                    saveState = false
                }
                launchSingleTop = true
                restoreState = false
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

    val onOpenMileage: (String) -> Unit = { id ->
        navController.navigate("$MILEAGE/$id/historia") { launchSingleTop = true }
    }

    OwnerAppShell(
        showBars = selectedRoute !in fullScreenRoutes,
        showTopBar = selectedRoute !in fullScreenRoutes &&
                selectedRoute != VEHICLE_DETAILS &&
                selectedRoute != PROFILE,
        selectedTab = selectedTab,
        fullName = state.fullName,
        organizationName = currentOrganizationName,
        profileUnavailable = state.profileUnavailable,
        onTabClick = onTabClick,
        onSearch = { navController.navigate(SEARCH) { launchSingleTop = true } },
        onQuickActions = { showQuickActions = true },
        onNotifications = { navController.navigate(NOTIFICATIONS) { launchSingleTop = true } },
        onOpenProfile = {
            navController.navigate(PROFILE) {
                launchSingleTop = true
            }
        }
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
                VehicleFormRoute(organizationId, uid, null, VehicleFormMode.CREATE, fleet.vehicles, onBack) { id ->
                    navController.navigate("$VEHICLE/$id") {
                        popUpTo(ADD_VEHICLE) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }
            composable(VEHICLE_DETAILS) { entry ->
                val id = requireNotNull(entry.arguments?.getString("id"))
                VehicleDetailsScreen(
                    fleet, id, fleetModel::reload, onBack,
                    onEdit = { navController.navigate("$VEHICLE/$id/edytuj") { launchSingleTop = true } },
                    onCorrect = { navController.navigate("$VEHICLE/$id/koryguj") { launchSingleTop = true } },
                    onStatus = { navController.navigate("$VEHICLE/$id/status") { launchSingleTop = true } },
                    onArchive = { navController.navigate("$VEHICLE/$id/archiwizuj") { launchSingleTop = true } },
                    onMileage = { onOpenMileage(id) }
                )
            }
            composable(VEHICLE_EDIT) { entry ->
                val id = requireNotNull(entry.arguments?.getString("id"))
                VehicleFormRoute(organizationId, uid, id, VehicleFormMode.UPDATE, fleet.vehicles, onBack) { onBack() }
            }
            composable(VEHICLE_CORRECT) { entry ->
                val id = requireNotNull(entry.arguments?.getString("id"))
                VehicleFormRoute(organizationId, uid, id, VehicleFormMode.CORRECT, fleet.vehicles, onBack) { onBack() }
            }
            composable(VEHICLE_STATUS) { entry ->
                val id = requireNotNull(entry.arguments?.getString("id"))
                VehicleManagementRoute(VehicleAction.STATUS, organizationId, id, fleet, fleetModel::reload, onBack, onComplete = onBack)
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
                VehicleManagementRoute(
                    VehicleAction.RESTORE, organizationId, id, fleet, fleetModel::reload, onBack,
                    onMileage = { onOpenMileage(id) }, onComplete = onBack
                )
            }
            composable(MILEAGE_PICKER) {
                MileageVehiclePicker(fleet, fleetModel::reload, onBack) { id ->
                    navController.navigate("$MILEAGE/$id/dodaj") { launchSingleTop = true }
                }
            }
            for ((route, page) in listOf(
                MILEAGE_HISTORY to MileagePage.HISTORY,
                MILEAGE_ADD to MileagePage.READING,
                MILEAGE_RECORD to MileagePage.DETAILS,
                MILEAGE_CORRECTION to MileagePage.CORRECTION
            )) {
                composable(route) { entry ->
                    val id = requireNotNull(entry.arguments?.getString("id"))
                    MileageRoute(
                        page, organizationId, uid, state.fullName, id,
                        entry.arguments?.getString("recordId"), fleet, fleetModel::reload, onBack,
                        onOpenRecord = { recordId ->
                            navController.navigate("$MILEAGE/$id/odczyt/$recordId") { launchSingleTop = true }
                        },
                        onAdd = { navController.navigate("$MILEAGE/$id/dodaj") { launchSingleTop = true } },
                        onCorrect = { recordId ->
                            navController.navigate("$MILEAGE/$id/odczyt/$recordId/korekta") { launchSingleTop = true }
                        },
                        onSaved = { recordId ->
                            if (page == MileagePage.READING) {
                                navController.navigate("$MILEAGE/$id/historia") {
                                    popUpTo(MILEAGE_ADD) { inclusive = true }
                                    launchSingleTop = true
                                }
                            } else {
                                navController.navigate("$MILEAGE/$id/odczyt/$recordId") {
                                    popUpTo(MILEAGE_RECORD) { inclusive = true }
                                    launchSingleTop = true
                                }
                            }
                        }
                    )
                }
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
            composable(PROFILE) {
                ProfileScreen(
                    fullName = state.fullName,
                    email = state.email,
                    organizationName = currentOrganizationName,
                    role = UserRole.OWNER,
                    profileUnavailable = state.profileUnavailable,
                    onRetry = { model.loadProfile(uid) },
                    onBack = onBack,
                    onSettings = {
                        navController.navigate(SETTINGS) {
                            launchSingleTop = true
                        }
                    },
                    onPersonalData = {
                        navController.navigate(PERSONAL_DATA) {
                            launchSingleTop = true
                        }
                    },
                    onSignOut = onSignOut,
                    onOrganization = {
                        navController.navigate(ORGANIZATION) { launchSingleTop = true }
                    }
                )
            }

            composable(ORGANIZATION) { entry ->
                val organizationViewModel: OrganizationViewModel = viewModel(
                    viewModelStoreOwner = entry
                ) {
                    OrganizationViewModel(organizationId, uid)
                }
                OrganizationRoute(
                    viewModel = organizationViewModel,
                    onBack = onBack,
                    onSaved = { name ->
                        currentOrganizationName = name
                        onBack()
                    }
                )
            }

            composable(PERSONAL_DATA) { entry ->
                val profileViewModel: ProfileViewModel = viewModel(
                    viewModelStoreOwner = entry
                ) {
                    ProfileViewModel(uid)
                }

                PersonalDataRoute(
                    viewModel = profileViewModel,
                    onBack = onBack,
                    onSaved = {
                        model.loadProfile(uid, force = true)
                        onBack()
                    }
                )
            }

            composable(SETTINGS) {
                SettingsRoute(
                    viewModel = settingsViewModel,
                    onBack = onBack,
                    onChangePassword = {
                        navController.navigate(CHANGE_PASSWORD) {
                            launchSingleTop = true
                        }
                    },
                    onAbout = {
                        navController.navigate(ABOUT) { launchSingleTop = true }
                    }
                )
            }

            composable(ABOUT) {
                AboutScreen(onBack = onBack)
            }

            composable(CHANGE_PASSWORD) { entry ->
                val changePasswordViewModel: ChangePasswordViewModel = viewModel(
                    viewModelStoreOwner = entry
                ) {
                    ChangePasswordViewModel(uid)
                }

                ChangePasswordRoute(
                    viewModel = changePasswordViewModel,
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
                    OwnerQuickAction.LOG_MILEAGE -> navController.navigate(MILEAGE_PICKER) { launchSingleTop = true }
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
