package com.madebylisek.fleetpilot.feature.owner.fleet

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.madebylisek.fleetpilot.core.components.FleetPilotBottomSheet
import com.madebylisek.fleetpilot.core.components.FleetPilotButton
import com.madebylisek.fleetpilot.core.components.FleetPilotWheelPicker
import com.madebylisek.fleetpilot.core.components.rememberFleetPilotWheelPickerState

@Composable
internal fun ProductionYearPicker(value: Int?, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    val years = productionYears()
    val initial = (value ?: (years.last - 1)).coerceIn(years)
    val wheel = rememberFleetPilotWheelPickerState(initialIndex = years.last - initial)
    val labels = remember(years) { years.reversed().map(Int::toString) }

    FleetPilotBottomSheet(
        "Rok produkcji", onDismiss, scrollable = false,
        footer = {
            FleetPilotButton(
                "Zastosuj", { onPick(years.last - wheel.selectedIndex) }, Modifier.fillMaxWidth(),
                enabled = !wheel.isScrollInProgress
            )
        }
    ) {
        FleetPilotWheelPicker(labels, wheel)
    }
}
