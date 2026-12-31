package com.madebylisek.fleetpilot.feature.owner.dashboard

import androidx.compose.runtime.Composable
import com.madebylisek.fleetpilot.core.components.FleetPilotButton
import com.madebylisek.fleetpilot.feature.auth.SessionPage

@Composable
fun OwnerDashboardScreen(organizationName: String, onSignOut: () -> Unit) {
    SessionPage("Panel właściciela", organizationName) {
        FleetPilotButton("Wyloguj się", onSignOut)
    }
}
