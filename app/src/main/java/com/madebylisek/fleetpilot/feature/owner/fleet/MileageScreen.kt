package com.madebylisek.fleetpilot.feature.owner.fleet

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.madebylisek.fleetpilot.R
import com.madebylisek.fleetpilot.core.components.FleetPilotButton
import com.madebylisek.fleetpilot.core.components.FleetPilotButtonVariant
import com.madebylisek.fleetpilot.core.components.FleetPilotDatePicker
import com.madebylisek.fleetpilot.core.components.FleetPilotHeader
import com.madebylisek.fleetpilot.core.components.FleetPilotInfoCard
import com.madebylisek.fleetpilot.core.components.FleetPilotSelector
import com.madebylisek.fleetpilot.core.components.FleetPilotTextField
import com.madebylisek.fleetpilot.core.theme.FleetPilotTheme
import com.madebylisek.fleetpilot.data.model.MileageRecord
import com.madebylisek.fleetpilot.data.model.MileageSource
import com.madebylisek.fleetpilot.data.model.Vehicle
import com.madebylisek.fleetpilot.data.model.mileageDate
import com.madebylisek.fleetpilot.data.model.todayForMileage
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

internal enum class MileagePage(val title: String) {
    HISTORY("Historia licznika"), DETAILS("Szczegóły odczytu"),
    READING("Zarejestruj przebieg"), CORRECTION("Korekta przebiegu")
}

@Composable
internal fun MileageRoute(
    page: MileagePage,
    organizationId: String,
    uid: String,
    ownerName: String?,
    vehicleId: String,
    recordId: String?,
    fleet: FleetUiState,
    onRetryFleet: () -> Unit,
    onBack: () -> Unit,
    onOpenRecord: (String) -> Unit = {},
    onAdd: () -> Unit = {},
    onCorrect: (String) -> Unit = {},
    onSaved: (String) -> Unit = {}
) {
    val model: MileageViewModel = viewModel {
        MileageViewModel(organizationId, uid, vehicleId, createSavedStateHandle())
    }
    val save by model.save.collectAsStateWithLifecycle()
    val history = if (page == MileagePage.READING) null else model.history.collectAsStateWithLifecycle().value
    val vehicle = fleet.vehicles.firstOrNull { it.id == vehicleId }
        ?: fleet.archivedVehicles.firstOrNull { it.id == vehicleId }
    LaunchedEffect(save.savedId) { save.savedId?.let(onSaved) }
    BackHandler(enabled = save.busy) {}
    Column(
        Modifier.fillMaxSize().imePadding().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        FleetPilotHeader(page.title, { if (!save.busy) onBack() })
        Box(Modifier.weight(1f)) {
            when {
                fleet.loading || fleet.error -> Column { FleetLoadFeedback(fleet.loading, onRetryFleet) }
                vehicle == null -> VehicleUnavailable()
                page == MileagePage.READING -> {
                    if (vehicle.archivedAt == null) {
                        MileageForm(vehicle, null, null, save, model)
                    } else {
                        ArchivedMileageNotice()
                    }
                }
                history == null -> Unit
                history.loading || history.error -> Column { FleetLoadFeedback(history.loading, model::reload) }
                page == MileagePage.HISTORY -> MileageHistoryScreen(vehicle, history, onAdd, onOpenRecord)
                else -> {
                    val record = history.records.firstOrNull { it.id == recordId }
                    when {
                        record == null -> FleetPilotInfoCard("Odczyt niedostępny", "Wybierz wpis z historii licznika.")
                        page == MileagePage.DETAILS -> MileageDetailsScreen(
                            vehicle, record, history, author(record, uid, ownerName), onOpenRecord, onCorrect
                        )
                        vehicle.archivedAt != null -> ArchivedMileageNotice()
                        history.current(record.sequence)?.id == record.id || save.busy ->
                            MileageForm(vehicle, record, history, save, model)
                        else -> FleetPilotInfoCard("Odczyt został skorygowany", "Wybierz aktualny wpis z historii licznika.")
                    }
                }
            }
        }
    }
}

@Composable
internal fun MileageVehiclePicker(
    fleet: FleetUiState,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    onSelect: (String) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    val vehicles = remember(fleet.vehicles, query) { fleet.search(query) }
    Column(
        Modifier.fillMaxSize().imePadding().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        FleetPilotHeader("Wybierz pojazd", onBack)
        when {
            fleet.loading || fleet.error -> FleetLoadFeedback(fleet.loading, onRetry)
            fleet.vehicles.isEmpty() -> FleetPilotInfoCard(
                "Brak aktywnych pojazdów", "Dodaj lub przywróć pojazd, aby zarejestrować przebieg."
            )
            else -> {
                VehicleSearchField(query, { query = it }, "Szukaj pojazdu")
                if (vehicles.isEmpty()) {
                    FleetPilotInfoCard("Brak wyników", "Zmień zapytanie, aby znaleźć pojazd.")
                } else {
                    LazyColumn { items(vehicles, key = Vehicle::id) { VehicleItem(it, false) { onSelect(it.id) } } }
                }
            }
        }
    }
}

@Composable
private fun MileageHistoryScreen(
    vehicle: Vehicle,
    state: MileageHistoryState,
    onAdd: () -> Unit,
    onOpen: (String) -> Unit
) {
    val colors = FleetPilotTheme.colors
    Column(
        Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                VehicleHeading(vehicle, "${vehicle.data.registrationNumber} · historia odczytów")
            }
            item {
                MileageValuePanel(
                    "Ostatni zatwierdzony odczyt", vehicle.currentMileageKm, mileageDate(vehicle.lastMileageAt)
                )
            }
            if (state.records.isEmpty()) {
                item {
                    FleetPilotInfoCard("Brak wpisów w historii", "Zarejestrowane odczyty pojawią się tutaj.")
                }
            } else {
                item { Text("Ostatnie odczyty", style = MaterialTheme.typography.titleMedium, color = colors.onSurface) }
                items(state.records, key = MileageRecord::id) { reading ->
                    Surface(
                        onClick = { onOpen(reading.id) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                        color = colors.surfaceContainer, contentColor = colors.onSurface
                    ) {
                        Row(
                            Modifier.heightIn(min = 60.dp).padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(reading.readingDate.format(displayDate), style = MaterialTheme.typography.labelMedium)
                                Text(reading.source.label, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(mileageLabel(reading.mileageKm), style = MaterialTheme.typography.titleSmall)
                                if (reading.id in state.supersededIds) {
                                    Text("Skorygowany", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                }
                            }
                            Icon(painterResource(R.drawable.ic_chevron_right), null, Modifier.size(24.dp), colors.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        if (vehicle.archivedAt == null) {
            FleetPilotButton("Zarejestruj przebieg", onAdd, Modifier.fillMaxWidth())
        } else {
            ArchivedMileageNotice()
        }
    }
}

@Composable
private fun MileageDetailsScreen(
    vehicle: Vehicle,
    record: MileageRecord,
    history: MileageHistoryState,
    author: String,
    onOpenRecord: (String) -> Unit,
    onCorrect: (String) -> Unit
) {
    val colors = FleetPilotTheme.colors
    val superseded = record.id in history.supersededIds
    val writtenAt = remember(record.createdAt) {
        DateTimeFormatter.ofPattern("dd.MM.yyyy · HH:mm").withZone(ZoneId.systemDefault())
            .format(Instant.ofEpochSecond(record.createdAt.seconds))
    }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(mileageLabel(record.mileageKm), style = MaterialTheme.typography.headlineMedium, color = colors.onSurface)
            Text(
                "${vehicle.data.name} · ${vehicle.data.registrationNumber}",
                style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant
            )
            VehiclePanel {
                RecordDetail("Data odczytu", record.readingDate.format(displayDate))
                RecordDetail(if (record.source == MileageSource.CORRECTION) "Data korekty" else "Data zapisu", writtenAt)
                RecordDetail("Autor", author)
                RecordDetail("Źródło", record.source.label)
                RecordDetail("Stan", if (superseded) "Skorygowany" else "Zarejestrowany")
                record.note?.let { RecordDetail("Notatka", it) }
                record.reason?.let { RecordDetail("Powód korekty", it) }
            }
            record.sourceId?.let { source ->
                FleetPilotButton("Odczyt źródłowy", { onOpenRecord(source) }, variant = FleetPilotButtonVariant.TEXT)
            }
            val effective = history.current(record.sequence)
            if (superseded && effective != null) {
                FleetPilotButton("Aktualna korekta", { onOpenRecord(effective.id) }, variant = FleetPilotButtonVariant.TEXT)
            }
            if (vehicle.archivedAt == null) {
                FleetPilotInfoCard(
                    "Historia odczytów", "Korekta tworzy nowy wpis powiązany z odczytem źródłowym."
                )
            }
        }
        if (vehicle.archivedAt != null) {
            ArchivedMileageNotice()
        } else if (!superseded) {
            FleetPilotButton("Zgłoś korektę", { onCorrect(record.id) }, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun RecordDetail(label: String, value: String) {
    val colors = FleetPilotTheme.colors
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        Text(value, Modifier.weight(1.45f), style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
    }
}

@Composable
private fun MileageForm(
    vehicle: Vehicle,
    source: MileageRecord?,
    history: MileageHistoryState?,
    save: MileageSaveState,
    model: MileageViewModel
) {
    val colors = FleetPilotTheme.colors
    val focus = LocalFocusManager.current
    var value by rememberSaveable { mutableStateOf("") }
    var explanation by rememberSaveable { mutableStateOf("") }
    var dateValue by rememberSaveable { mutableStateOf(todayForMileage().toString()) }
    var showDate by rememberSaveable { mutableStateOf(false) }
    val date = LocalDate.parse(dateValue)
    val mileageError = if (source == null || history == null) readingMileageError(value, vehicle)
    else correctionMileageError(value, source, history)
    val dateError = if (source == null) readingDateError(date, vehicle) else null
    val explanationError = when {
        source != null && explanation.isBlank() -> "Podaj powód korekty."
        source != null && explanation.trim().length > 500 -> "Użyj maksymalnie 500 znaków."
        source == null && explanation.trim().length > 2000 -> "Użyj maksymalnie 2000 znaków."
        else -> null
    }
    val valid = mileageError == null && dateError == null && explanationError == null

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                if (source == null) "Nowy odczyt" else "Skoryguj odczyt",
                style = MaterialTheme.typography.headlineMedium, color = colors.onSurface
            )
            Text(
                if (source == null) "${vehicle.data.name} · ${vehicle.data.registrationNumber}"
                else "${vehicle.data.name} · wpis z ${source.readingDate.format(displayDate)}",
                style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant
            )
            MileageValuePanel(
                if (source == null) "Ostatni odczyt" else "Wartość źródłowa",
                source?.mileageKm ?: vehicle.currentMileageKm, source?.readingDate ?: mileageDate(vehicle.lastMileageAt)
            )
            FleetPilotTextField(
                value, {
                    value = it
                    model.clearError()
                },
                if (source == null) "Nowy przebieg (km) *" else "Prawidłowy przebieg (km) *",
                enabled = !save.busy, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                errorMessage = mileageError.takeIf { value.isNotEmpty() }
            )
            if (source == null) {
                FleetPilotSelector(
                    "Data odczytu *", date.format(displayDate), enabled = !save.busy, error = dateError
                ) {
                    focus.clearFocus()
                    showDate = true
                }
            }
            FleetPilotTextField(
                explanation, {
                    explanation = it
                    model.clearError()
                }, if (source == null) "Notatka" else "Powód korekty *",
                placeholder = if (source == null) "Opcjonalnie" else null,
                errorMessage = explanationError.takeIf { explanation.isNotEmpty() },
                singleLine = false, enabled = !save.busy
            )
            if (source == null) {
                FleetPilotInfoCard("Weryfikacja przebiegu", "Malejące odczyty wymagają osobnej korekty.")
            } else {
                FleetPilotInfoCard(
                    "Zachowujemy wpis źródłowy",
                    if (source.sequence == vehicle.lastMileageSequence) "Korekta zaktualizuje bieżący przebieg i pozostanie w historii."
                    else "Korekta zmieni odczyt historyczny. Bieżący przebieg pojazdu pozostanie bez zmian."
                )
            }
        }
        save.error?.let { Text(it, color = colors.error, style = MaterialTheme.typography.bodyMedium) }
        FleetPilotButton(
            if (source == null) "Zapisz" else "Zapisz korektę", {
                focus.clearFocus()
                if (source == null) model.append(vehicle, value, date, explanation)
                else model.correct(vehicle, source, value, explanation)
            }, Modifier.fillMaxWidth(), enabled = valid && !save.busy, loading = save.saving
        )
    }

    if (showDate) {
        FleetPilotDatePicker(date, true, { showDate = false }, {
            if (it != null) dateValue = it.toString()
            showDate = false
            model.clearError()
        }, maxDate = todayForMileage())
    }
}

@Composable
private fun MileageValuePanel(title: String, mileage: Long, date: LocalDate) {
    val colors = FleetPilotTheme.colors
    VehiclePanel {
        Text(title, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
        Text(mileageLabel(mileage), style = MaterialTheme.typography.headlineSmall)
        Text(date.format(displayDate), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
    }
}

@Composable
private fun ArchivedMileageNotice() {
    FleetPilotInfoCard("Tryb tylko do odczytu", "Przywróć pojazd do floty, aby rejestrować i korygować przebieg.")
}

private fun author(record: MileageRecord, uid: String, ownerName: String?): String =
    ownerName?.takeIf { it.isNotBlank() && record.createdBy == uid } ?: record.createdBy
