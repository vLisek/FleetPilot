package com.madebylisek.fleetpilot.feature.driver.workspace

import androidx.compose.runtime.Composable
import com.madebylisek.fleetpilot.core.components.FleetPilotButton
import com.madebylisek.fleetpilot.feature.auth.SessionPage

@Composable
fun DriverWorkspaceScreen(organizationName: String, onSignOut: () -> Unit) {
    SessionPage("Panel kierowcy", organizationName) {
        FleetPilotButton("Wyloguj się", onSignOut)
    }
}
