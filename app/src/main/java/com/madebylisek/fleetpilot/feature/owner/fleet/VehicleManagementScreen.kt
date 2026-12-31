package com.madebylisek.fleetpilot.feature.owner.fleet

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.madebylisek.fleetpilot.core.components.FleetPilotButton
import com.madebylisek.fleetpilot.core.components.FleetPilotButtonVariant
import com.madebylisek.fleetpilot.core.components.FleetPilotInfoCard
import com.madebylisek.fleetpilot.core.components.FleetPilotTextField
import com.madebylisek.fleetpilot.core.theme.FleetPilotTheme
import com.madebylisek.fleetpilot.data.model.Vehicle
import com.madebylisek.fleetpilot.data.model.VehicleArchiveReason
import com.madebylisek.fleetpilot.data.model.VehicleStatus
import java.time.LocalDate

enum class VehicleAction(val title: String) {
    STATUS("Stan eksploatacyjny"), ARCHIVE("Archiwizacja pojazdu"), RESTORE("Pojazd zarchiwizowany")
}

@Composable
fun VehicleManagementRoute(
    action: VehicleAction,
    organizationId: String,
    id: String,
    fleet: FleetUiState,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    onComplete: () -> Unit
) {
    val model: VehicleManagementViewModel = viewModel { VehicleManagementViewModel(organizationId) }
    val state by model.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.complete) { if (state.complete) onComplete() }
    val busy = state.saving || state.complete
    BackHandler(enabled = busy) {}
    val vehicles = if (action == VehicleAction.RESTORE) fleet.archivedVehicles else fleet.vehicles
    val vehicle = vehicles.firstOrNull { it.id == id }
    Column(
        Modifier.fillMaxSize().imePadding().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        FleetHeader(action.title, { if (!busy) onBack() })
        Box(Modifier.weight(1f)) {
            when {
                fleet.loading || fleet.error -> Column { FleetLoadFeedback(fleet.loading, onRetry) }
                vehicle == null && busy -> FleetLoadFeedback(true, onRetry)
                vehicle == null -> VehicleUnavailable()
                action == VehicleAction.STATUS -> VehicleStatusScreen(vehicle, state, model)
                action == VehicleAction.ARCHIVE -> VehicleArchivingScreen(vehicle, state, model)
                else -> ArchivedVehicleScreen(vehicle, state) { model.restore(vehicle) }
            }
        }
    }
}

@Composable
private fun VehicleStatusScreen(vehicle: Vehicle, state: VehicleOperationState, model: VehicleManagementViewModel) {
    val colors = FleetPilotTheme.colors
    val focus = LocalFocusManager.current
    var status by rememberSaveable(vehicle.id) { mutableStateOf(vehicle.status) }
    var reason by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var dateValue by rememberSaveable { mutableStateOf<String?>(null) }
    var showDate by rememberSaveable { mutableStateOf(false) }
    val date = dateValue?.let(LocalDate::parse)
    val enabled = !state.saving && !state.complete

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            VehicleHeading(vehicle, "${vehicle.data.registrationNumber} · dostępność techniczna")
            FleetPilotInfoCard(
                "Stan eksploatacyjny", "Przypisanie kierowcy jest niezależne od stanu technicznego."
            )
            VehiclePanel {
                Column(Modifier.selectableGroup()) {
                    VehicleStatus.entries.forEachIndexed { index, option ->
                        if (index > 0) HorizontalDivider(color = colors.outlineVariant)
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 54.dp)
                                .selectable(option == status, enabled = enabled, role = Role.RadioButton) {
                                    status = option
                                    model.clearErrors()
                                },
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(Modifier.size(8.dp).background(vehicleStatusColor(option), CircleShape))
                            Column(Modifier.weight(1f)) {
                                Text(option.label, style = MaterialTheme.typography.titleSmall)
                                val description = when (option) {
                                    VehicleStatus.AVAILABLE -> "Gotowy do eksploatacji"
                                    VehicleStatus.IN_SERVICE -> "Czasowo wyłączony"
                                    VehicleStatus.UNAVAILABLE -> "Nie może być używany"
                                }
                                Text(description, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                            }
                            RadioButton(
                                selected = option == status,
                                onClick = null,
                                enabled = enabled,
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = colors.primary, unselectedColor = colors.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            }
            state.statusError?.let { Text(it, color = colors.error, style = MaterialTheme.typography.bodySmall) }
            FleetPilotTextField(
                reason, {
                    reason = it
                    model.clearErrors()
                }, "Powód zmiany *",
                enabled = enabled, errorMessage = state.reasonError
            )
            FleetSelector(
                "Przewidywana dostępność", date?.format(displayDate) ?: "Wybierz datę",
                enabled = enabled, onClick = {
                    focus.clearFocus()
                    showDate = true
                }
            )
            FleetPilotTextField(
                note, {
                    note = it
                    model.clearErrors()
                }, "Notatka",
                placeholder = "Opcjonalnie", enabled = enabled, errorMessage = state.noteError, singleLine = false
            )
        }
        if (state.failure) {
            Text("Nie udało się zmienić statusu. Sprawdź bieżący stan pojazdu i spróbuj ponownie.", color = colors.error)
        }
        FleetPilotButton(
            "Zapisz status", {
                focus.clearFocus()
                model.changeStatus(vehicle, status, reason, note, date)
            }, Modifier.fillMaxWidth(), enabled = !state.complete, loading = state.saving
        )
    }
    if (showDate) {
        VehicleDatePicker(date, false, { showDate = false }, {
            dateValue = it?.toString()
            showDate = false
            model.clearErrors()
        })
    }
}

@Composable
private fun VehicleArchivingScreen(vehicle: Vehicle, state: VehicleOperationState, model: VehicleManagementViewModel) {
    val colors = FleetPilotTheme.colors
    val focus = LocalFocusManager.current
    var reason by rememberSaveable { mutableStateOf<VehicleArchiveReason?>(null) }
    var note by rememberSaveable { mutableStateOf("") }
    var dateValue by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    var showReasons by rememberSaveable { mutableStateOf(false) }
    var showDate by rememberSaveable { mutableStateOf(false) }
    val date = LocalDate.parse(dateValue)
    val enabled = !state.saving && !state.complete

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            VehicleHeading(vehicle, "${vehicle.data.registrationNumber} · ${mileageLabel(vehicle.currentMileageKm)}")
            FleetSelector(
                "Powód archiwizacji *", reason?.label ?: "Wybierz powód",
                enabled = enabled, error = state.reasonError, onClick = {
                    focus.clearFocus()
                    showReasons = true
                }
            )
            FleetSelector(
                "Data archiwizacji *", date.format(displayDate),
                enabled = enabled, error = state.dateError, onClick = {
                    focus.clearFocus()
                    showDate = true
                }
            )
            FleetPilotTextField(
                note, {
                    note = it
                    model.clearErrors()
                }, "Notatka",
                placeholder = "Opcjonalnie", enabled = enabled, errorMessage = state.noteError, singleLine = false
            )
            FleetPilotInfoCard(
                "Co zostanie zachowane?",
                "Dane pojazdu i jego historia pozostaną dostępne w archiwum. Pojazd zniknie z aktywnej floty."
            )
        }
        if (state.failure) {
            Text("Nie udało się zarchiwizować pojazdu. Spróbuj ponownie.", color = colors.error)
        }
        FleetPilotButton(
            "Archiwizuj", {
                focus.clearFocus()
                model.archive(vehicle, reason, note, date)
            }, Modifier.fillMaxWidth(), FleetPilotButtonVariant.DESTRUCTIVE, enabled = !state.complete, loading = state.saving
        )
    }
    if (showReasons) {
        FleetSheet({ showReasons = false }) {
            Text("Powód archiwizacji", style = MaterialTheme.typography.titleLarge)
            VehicleArchiveReason.entries.forEach { option ->
                FleetPilotButton(
                    option.label, {
                        reason = option
                        showReasons = false
                        model.clearErrors()
                    }, Modifier.fillMaxWidth(), FleetPilotButtonVariant.TEXT
                )
            }
        }
    }
    if (showDate) {
        VehicleDatePicker(date, true, { showDate = false }, {
            if (it != null) dateValue = it.toString()
            showDate = false
            model.clearErrors()
        }, maxDate = LocalDate.now())
    }
}
