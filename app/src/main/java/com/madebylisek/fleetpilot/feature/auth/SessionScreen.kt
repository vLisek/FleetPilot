package com.madebylisek.fleetpilot.feature.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.madebylisek.fleetpilot.core.components.BrandLogo
import com.madebylisek.fleetpilot.core.components.FleetPilotButton
import com.madebylisek.fleetpilot.core.components.FleetPilotButtonVariant
import com.madebylisek.fleetpilot.core.theme.FleetPilotTheme

@Composable
fun SessionPage(
    title: String,
    description: String,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = FleetPilotTheme.colors
    Column(
        modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
    ) {
        BrandLogo(symbolSize = 32.dp)
        Text(title, style = MaterialTheme.typography.headlineLarge, color = colors.onSurface)
        Text(description, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        content()
    }
}

@Composable
fun SessionStatusScreen(error: String?, onRetry: () -> Unit, onSignOut: () -> Unit) {
    if (error == null) {
        SessionPage("Sprawdzanie sesji", "Pobieramy informacje o koncie FleetPilot.") {
            CircularProgressIndicator(color = FleetPilotTheme.colors.primary)
        }
    } else {
        SessionPage("Nie udało się otworzyć konta", error) {
            FleetPilotButton("Spróbuj ponownie", onRetry, modifier = Modifier.fillMaxWidth())
            FleetPilotButton("Wyloguj się", onSignOut, variant = FleetPilotButtonVariant.TEXT)
        }
    }
}

@Composable
fun ResumeProfileScreen(onOwner: () -> Unit, onDriver: () -> Unit, onSignOut: () -> Unit) {
    SessionPage("Dokończ rejestrację", "Wybierz sposób, w jaki chcesz dołączyć do FleetPilot.") {
        FleetPilotButton("Utwórz profil właściciela", onOwner, modifier = Modifier.fillMaxWidth())
        FleetPilotButton("Dołącz z zaproszeniem", onDriver, modifier = Modifier.fillMaxWidth())
        FleetPilotButton("Wyloguj się", onSignOut, variant = FleetPilotButtonVariant.TEXT)
    }
}
