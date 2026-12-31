package com.madebylisek.fleetpilot.feature.owner.dashboard

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.madebylisek.fleetpilot.R
import com.madebylisek.fleetpilot.core.theme.FleetPilotTheme

enum class OwnerQuickAction(val label: String, val subtitle: String, @param:DrawableRes val icon: Int) {
    ADD_VEHICLE("Dodaj pojazd", "Nowy pojazd we flocie", R.drawable.ic_local_shipping),
    ADD_DRIVER("Dodaj kierowcę", "Nowy kierowca w organizacji", R.drawable.ic_person_add),
    REPORT_FAULT("Zgłoś usterkę", "Problem techniczny pojazdu", R.drawable.ic_build),
    ADD_DEADLINE("Dodaj termin", "OC, badanie lub serwis", R.drawable.ic_calendar_clock),
    ADD_EXPENSE("Dodaj wydatek", "Paliwo, serwis lub części", R.drawable.ic_account_balance_wallet),
    LOG_MILEAGE("Zarejestruj przebieg", "Odczyt i zdjęcie licznika", R.drawable.ic_speed)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OwnerQuickActionsSheet(onDismiss: () -> Unit, onAction: (OwnerQuickAction) -> Unit) {
    val colors = FleetPilotTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surfaceContainer,
        contentColor = colors.onSurface,
        scrimColor = colors.scrim.copy(alpha = 0.62f),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("Szybkie akcje", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Dodaj dane lub rozpocznij operację.",
                modifier = Modifier.padding(bottom = 10.dp),
                style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant
            )
            OwnerQuickAction.entries.forEach { action -> QuickActionRow(action) { onAction(action) } }
            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp).heightIn(min = 48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.surfaceContainerHigh, contentColor = colors.onSurface
                )
            ) {
                Text("Zamknij", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun QuickActionRow(action: OwnerQuickAction, onClick: () -> Unit) {
    val colors = FleetPilotTheme.colors
    Row(
        Modifier.fillMaxWidth().heightIn(min = 62.dp).clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClick = onClick).padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(44.dp).background(colors.surfaceContainerHigh, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(painterResource(action.icon), null, Modifier.size(24.dp), colors.primary)
        }
        Column(Modifier.weight(1f)) {
            Text(action.label, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
            Text(action.subtitle, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
        Icon(painterResource(R.drawable.ic_chevron_right), null, Modifier.size(24.dp), colors.onSurfaceVariant)
    }
}
