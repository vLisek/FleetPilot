package com.madebylisek.fleetpilot.feature.owner.fleet

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.google.firebase.Timestamp
import com.madebylisek.fleetpilot.R
import com.madebylisek.fleetpilot.core.components.FleetPilotButton
import com.madebylisek.fleetpilot.core.components.FleetPilotButtonVariant
import com.madebylisek.fleetpilot.core.components.FleetPilotInfoCard
import com.madebylisek.fleetpilot.core.theme.FleetPilotTheme
import com.madebylisek.fleetpilot.data.model.Vehicle
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

@Composable
fun VehicleDetailsScreen(
    state: FleetUiState,
    id: String,
    backLabel: String,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onStatus: () -> Unit,
    onArchive: () -> Unit
) {
    val colors = FleetPilotTheme.colors
    val vehicle = state.vehicles.firstOrNull { it.id == id }
    Column(
        Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FleetPilotButton(backLabel, onBack, variant = FleetPilotButtonVariant.TEXT)
            if (vehicle != null && !state.loading && !state.error) {
                Surface(
                    onClick = onEdit,
                    color = colors.surfaceContainer,
                    shape = CircleShape
                ) {
                    Row(
                        Modifier.heightIn(min = 48.dp).padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Edytuj dane", style = MaterialTheme.typography.labelLarge, color = colors.onSurface)
                    }
                }
            }
        }
        when {
            state.loading || state.error -> FleetLoadFeedback(state.loading, onRetry)
            vehicle == null -> VehicleUnavailable()
            else -> Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                VehicleOverview(vehicle, onStatus)
                VehicleDeadlines(vehicle)
                VehiclePanel {
                    Text("Koszty eksploatacji", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Dane pojawią się po uruchomieniu modułu kosztów.",
                        style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant
                    )
                }
                VehicleIdentification(vehicle)
                VehiclePanel {
                    Text("Stan eksploatacyjny", style = MaterialTheme.typography.titleMedium)
                    VehicleStatusLabel(vehicle.status)
                    vehicle.statusReason?.let { VehicleValue("Powód zmiany", it) }
                    vehicle.statusChangedAt?.let { VehicleValue("Data zmiany", it.calendarDate().format(displayDate)) }
                    vehicle.expectedAvailableOn?.let { VehicleValue("Przewidywana dostępność", it.format(displayDate)) }
                    vehicle.statusNote?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                    FleetPilotButton("Zmień status", onStatus, variant = FleetPilotButtonVariant.TEXT)
                }
                FleetPilotButton(
                    "Archiwizuj pojazd", onArchive, Modifier.fillMaxWidth(), FleetPilotButtonVariant.DESTRUCTIVE
                )
            }
        }
    }
}

@Composable
private fun VehicleOverview(vehicle: Vehicle, onStatus: () -> Unit) {
    val colors = FleetPilotTheme.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colors.surfaceContainer,
        contentColor = colors.onSurface
    ) {
        Column {
            Column(
                Modifier.fillMaxWidth().heightIn(min = 152.dp)
                    .background(colors.surfaceContainerHighest).padding(16.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(painterResource(R.drawable.ic_local_shipping), null, Modifier.size(44.dp), colors.onSurfaceVariant)
                Text(
                    "Brak podglądu zdjęcia", Modifier.padding(top = 8.dp),
                    style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant
                )
            }
            Column(Modifier.padding(16.dp)) {
                Text(vehicle.data.name, style = MaterialTheme.typography.headlineMedium)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${vehicle.data.registrationNumber} · ${vehicle.data.productionYear}",
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant
                    )
                    Row(
                        Modifier.heightIn(min = 48.dp).clickable(
                            role = Role.Button, onClickLabel = "Zmień status", onClick = onStatus
                        ),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VehicleStatusLabel(vehicle.status)
                        Icon(painterResource(R.drawable.ic_chevron_right), null, Modifier.size(24.dp), colors.primary)
                    }
                }
                Text("Przebieg", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                Text(mileageLabel(vehicle.currentMileageKm), style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Odczyt ${vehicle.lastMileageAt.calendarDate().format(displayDate)}",
                    style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant
                )
                Text(
                    "Historia licznika", Modifier.padding(top = 10.dp),
                    style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun VehicleDeadlines(vehicle: Vehicle) {
    val colors = FleetPilotTheme.colors
    val deadlines = listOf(
        "Ubezpieczenie OC" to vehicle.information.ocExpiresOn,
        "Ubezpieczenie AC" to vehicle.information.acExpiresOn,
        "Badanie techniczne" to vehicle.information.inspectionExpiresOn
    ).mapNotNull { (label, date) -> date?.let { label to it } }.sortedBy { it.second }
    VehiclePanel {
        Text("Najbliższe terminy", style = MaterialTheme.typography.titleMedium)
        if (deadlines.isEmpty()) {
            Text("Nie dodano terminów.", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        }
        val today = LocalDate.now()
        deadlines.forEach { (label, date) ->
            val days = ChronoUnit.DAYS.between(today, date)
            val remaining = when (days) {
                0L -> "Dzisiaj"
                1L -> "Jutro"
                else -> if (days < 0) "Po terminie" else "Za $days dni"
            }
            VehicleValue(
                label, "$remaining · ${date.format(displayDate)}",
                highlight = days <= 7
            )
        }
    }
}

@Composable
private fun VehicleIdentification(vehicle: Vehicle) {
    val data = vehicle.data
    VehiclePanel {
        Text("Dane pojazdu", style = MaterialTheme.typography.titleMedium)
        VehicleValue("Marka i model", data.brandModel)
        data.customName?.let { VehicleValue("Nazwa własna", it) }
        VehicleValue("Rejestracja", data.registrationNumber)
        VehicleValue("Rok produkcji", data.productionYear.toString())
        data.vin?.let { VehicleValue("VIN", it) }
        VehicleValue("Rodzaj pojazdu", data.vehicleType.label)
        VehicleValue("Rodzaj paliwa", data.fuelType.label)
        data.engineCapacityCc?.let { VehicleValue("Pojemność silnika", "$it cm³") }
        data.enginePowerHp?.let { VehicleValue("Moc silnika", "$it KM") }
        data.transmission?.let { VehicleValue("Skrzynia biegów", it.label) }
        data.tankCapacityLiters?.let { VehicleValue("Pojemność zbiornika", "$it l") }
    }
}

@Composable
fun VehicleArchiveScreen(state: FleetUiState, onRetry: () -> Unit, onBack: () -> Unit, onOpen: (String) -> Unit) {
    val colors = FleetPilotTheme.colors
    Column(
        Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        FleetHeader("Archiwum floty", onBack)
        Text("Pojazdy zarchiwizowane", style = MaterialTheme.typography.headlineMedium, color = colors.onSurface)
        when {
            state.loading || state.error -> FleetLoadFeedback(state.loading, onRetry)
            state.archivedVehicles.isEmpty() -> FleetPilotInfoCard(
                "Archiwum jest puste", "Wycofane pojazdy pojawią się tutaj wraz z historią.",
                iconRes = R.drawable.ic_search, modifier = Modifier.padding(top = 20.dp)
            )
            else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    Text("Historia pozostaje dostępna.", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                }
                items(state.archivedVehicles, key = Vehicle::id) { vehicle ->
                    Surface(
                        onClick = { onOpen(vehicle.id) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = colors.surfaceContainer,
                        contentColor = colors.onSurface
                    ) {
                        Row(
                            Modifier.heightIn(min = 72.dp).padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(vehicle.data.name, style = MaterialTheme.typography.titleSmall)
                                val date = vehicle.archiveDate()?.format(displayDate)
                                Text(
                                    listOfNotNull(vehicle.data.registrationNumber, date?.let { "wycofany $it" }).joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant
                                )
                            }
                            Icon(painterResource(R.drawable.ic_chevron_right), null, Modifier.size(24.dp), colors.onSurfaceVariant)
                        }
                    }
                }
                item {
                    FleetPilotInfoCard(
                        "Dane historyczne", "Zarchiwizowane pojazdy pozostają dostępne do odczytu w archiwum."
                    )
                }
            }
        }
    }
}

@Composable
internal fun ArchivedVehicleScreen(
    vehicle: Vehicle,
    state: VehicleOperationState,
    onRestore: () -> Unit
) {
    val colors = FleetPilotTheme.colors
    Column(
        Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            VehicleHeading(vehicle, "${vehicle.data.registrationNumber} · ${vehicle.data.productionYear}")
            VehiclePanel {
                Text("Zarchiwizowany", style = MaterialTheme.typography.titleSmall)
                Text(mileageLabel(vehicle.currentMileageKm), style = MaterialTheme.typography.headlineMedium)
                val details = listOfNotNull(vehicle.archiveDate()?.format(displayDate), vehicle.archiveReason?.label)
                if (details.isNotEmpty()) {
                    Text(details.joinToString(" · "), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                }
                vehicle.archiveNote?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                VehicleValue("Stan eksploatacyjny", vehicle.status.label)
            }
            VehiclePanel {
                listOf("Historia licznika", "Dokumenty", "Historia kosztów").forEachIndexed { index, label ->
                    if (index > 0) HorizontalDivider(color = colors.outlineVariant)
                    Text(label, Modifier.padding(vertical = 5.dp), style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
                }
            }
            FleetPilotInfoCard(
                "Tryb tylko do odczytu",
                "Przywrócenie pojazdu umożliwi ponowne aktualizowanie danych."
            )
            VehicleIdentification(vehicle)
        }
        if (state.failure) {
            Text("Nie udało się przywrócić pojazdu. Spróbuj ponownie.", color = colors.error)
        }
        FleetPilotButton(
            "Przywróć do floty", onRestore, Modifier.fillMaxWidth(), enabled = !state.complete, loading = state.saving
        )
    }
}

@Composable
internal fun VehicleHeading(vehicle: Vehicle, subtitle: String) {
    val colors = FleetPilotTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(vehicle.data.name, style = MaterialTheme.typography.headlineMedium, color = colors.onSurface)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
    }
}

@Composable
internal fun VehiclePanel(content: @Composable ColumnScope.() -> Unit) {
    val colors = FleetPilotTheme.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colors.surfaceContainer,
        contentColor = colors.onSurface
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

@Composable
private fun VehicleValue(label: String, value: String, highlight: Boolean = false) {
    val colors = FleetPilotTheme.colors
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
        Text(
            value, style = MaterialTheme.typography.bodySmall,
            color = if (highlight) colors.error else colors.onSurfaceVariant
        )
    }
}

@Composable
internal fun VehicleUnavailable() {
    FleetPilotInfoCard("Pojazd niedostępny", "Wróć do listy, aby wybrać pojazd.")
}

private fun Vehicle.archiveDate() = archivedOn ?: archivedAt?.calendarDate()
private fun Timestamp.calendarDate() = Instant.ofEpochSecond(seconds).atOffset(ZoneOffset.UTC).toLocalDate()
