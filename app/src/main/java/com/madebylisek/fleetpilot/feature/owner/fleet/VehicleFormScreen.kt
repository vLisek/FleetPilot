package com.madebylisek.fleetpilot.feature.owner.fleet

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.createSavedStateHandle
import com.madebylisek.fleetpilot.core.components.FleetPilotButton
import com.madebylisek.fleetpilot.core.components.FleetPilotButtonVariant
import com.madebylisek.fleetpilot.core.components.FleetPilotTextField
import com.madebylisek.fleetpilot.core.theme.FleetPilotTheme
import com.madebylisek.fleetpilot.data.model.FuelType
import com.madebylisek.fleetpilot.data.model.Transmission
import com.madebylisek.fleetpilot.data.model.VehicleStatus
import com.madebylisek.fleetpilot.data.model.VehicleType
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun VehicleFormRoute(
    organizationId: String,
    uid: String,
    vehicleId: String?,
    onBack: () -> Unit,
    onSaved: (String) -> Unit
) {
    val model: VehicleFormViewModel = viewModel {
        VehicleFormViewModel(organizationId, uid, vehicleId, createSavedStateHandle())
    }
    val state by model.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.savedId) { state.savedId?.let(onSaved) }
    val back = { if (!model.back()) onBack() }
    BackHandler(onBack = back)
    VehicleFormScreen(state, vehicleId != null, model::change, back, model::proceed, model::retry)
}

private val stepTitles = listOf("Identyfikacja", "Dane techniczne", "Stan licznika", "Terminy i informacje")
private val stepDescriptions = listOf(
    "Wprowadź podstawowe dane pojazdu.",
    "Uzupełnij informacje o rodzaju pojazdu i napędzie.",
    "Pierwszy odczyt będzie początkiem historii przebiegu.",
    "Uzupełnij dostępne dane lub dodaj je później."
)
private val brands = listOf("Ford", "Mercedes-Benz", "Renault", "Volkswagen", "Toyota")
private val models = mapOf(
    "Ford" to listOf("Transit", "Transit Custom", "Ranger", "Focus"),
    "Mercedes-Benz" to listOf("Sprinter", "Vito", "Citan"),
    "Renault" to listOf("Master", "Trafic", "Kangoo"),
    "Volkswagen" to listOf("Crafter", "Transporter", "Caddy"),
    "Toyota" to listOf("Proace", "Proace City", "Hilux")
)
private val dateFields = setOf(
    VehicleField.READING_DATE, VehicleField.OC, VehicleField.AC, VehicleField.INSPECTION, VehicleField.PURCHASE_DATE
)
internal val displayDate = DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale.forLanguageTag("pl-PL"))

@Composable
private fun VehicleFormScreen(
    state: VehicleFormState,
    editing: Boolean,
    onChange: (VehicleField, String) -> Unit,
    onBack: () -> Unit,
    onSubmit: () -> Unit,
    onRetry: () -> Unit
) {
    val colors = FleetPilotTheme.colors
    val focus = LocalFocusManager.current
    var selector by rememberSaveable { mutableStateOf<VehicleField?>(null) }
    Column(
        Modifier.fillMaxSize().imePadding().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        FleetHeader(
            if (editing) "Edytuj dane" else "Dodaj pojazd", onBack,
            subtitle = if (editing) null else "Krok ${state.step + 1} z 4"
        )
        if (state.loading || state.loadFailed) {
            FleetLoadFeedback(state.loading, onRetry)
            return
        }
        if (!editing) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(4) { index ->
                    Box(
                        Modifier.weight(1f).height(4.dp).background(
                            if (index <= state.step) colors.primary else colors.outlineVariant, RoundedCornerShape(4.dp)
                        )
                    )
                }
            }
        }
        key(state.step) {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    if (editing) state.original?.data?.name.orEmpty() else stepTitles[state.step],
                    style = MaterialTheme.typography.headlineMedium, color = colors.onSurface
                )
                Text(
                    if (editing) "Dane identyfikacyjne i techniczne pojazdu." else stepDescriptions[state.step],
                    style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant
                )
                val open: (VehicleField) -> Unit = {
                    focus.clearFocus()
                    selector = it
                }
                if (editing || state.step == 0) IdentificationFields(state, onChange, open)
                if (editing || state.step == 1) TechnicalFields(state, onChange, open, editing)
                if (!editing && state.step == 2) {
                    FormText(state, VehicleField.MILEAGE, onChange, keyboard = KeyboardType.Number)
                    FormChoice(state, VehicleField.READING_DATE, open)
                    Text(
                        "Data i przebieg zostaną zapisane w historii licznika.",
                        style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant
                    )
                    FormChoice(state, VehicleField.STATUS, open)
                }
                if (!editing && state.step == 3) InformationFields(state, onChange, open)
            }
        }
        if (state.saveFailed) {
            Text("Nie udało się zapisać pojazdu. Spróbuj ponownie.", color = colors.error)
        }
        FleetPilotButton(
            text = when {
                editing -> "Zapisz"
                state.step == 3 -> "Dodaj pojazd"
                else -> "Dalej"
            },
            onClick = {
                focus.clearFocus()
                onSubmit()
            },
            modifier = Modifier.fillMaxWidth(),
            loading = state.saving,
            enabled = state.savedId == null
        )
    }

    val field = selector
    if (field != null && !state.saving) {
        val pick: (String) -> Unit = {
            onChange(field, it)
            selector = null
        }
        if (field in dateFields) {
            VehicleDatePicker(
                value = state[field].takeIf(String::isNotEmpty)?.let(LocalDate::parse),
                required = field.required,
                maxDate = if (field == VehicleField.READING_DATE) LocalDate.now() else null,
                onDismiss = { selector = null },
                onPick = { pick(it?.toString().orEmpty()) }
            )
        } else {
            VehicleOptionPicker(field, state, { selector = null }, pick)
        }
    }
}

@Composable
private fun IdentificationFields(state: VehicleFormState, onChange: (VehicleField, String) -> Unit, open: (VehicleField) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FormChoice(state, VehicleField.BRAND, open, Modifier.weight(1f))
        FormChoice(state, VehicleField.MODEL, open, Modifier.weight(1f), enabled = state[VehicleField.BRAND].isNotBlank())
    }
    FormText(state, VehicleField.CUSTOM_NAME, onChange, placeholder = "np. Bus 01")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FormText(state, VehicleField.REGISTRATION, onChange, Modifier.weight(1f), placeholder = "np. RZ 91234")
        FormText(state, VehicleField.YEAR, onChange, Modifier.weight(1f), KeyboardType.Number)
    }
    FormText(state, VehicleField.VIN, onChange, placeholder = "17 znaków · opcjonalnie")
}

@Composable
private fun TechnicalFields(
    state: VehicleFormState, onChange: (VehicleField, String) -> Unit, open: (VehicleField) -> Unit, editing: Boolean
) {
    FormChoice(state, VehicleField.TYPE, open)
    FormChoice(state, VehicleField.FUEL, open)
    if (!editing) Text("Dane dodatkowe", style = MaterialTheme.typography.titleMedium, color = FleetPilotTheme.colors.onSurface)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FormText(state, VehicleField.CAPACITY, onChange, Modifier.weight(1f), KeyboardType.Number)
        FormText(state, VehicleField.POWER, onChange, Modifier.weight(1f), KeyboardType.Number)
    }
    FormChoice(state, VehicleField.TRANSMISSION, open)
    FormText(state, VehicleField.TANK, onChange, keyboard = KeyboardType.Number)
}

@Composable
private fun InformationFields(state: VehicleFormState, onChange: (VehicleField, String) -> Unit, open: (VehicleField) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FormChoice(state, VehicleField.OC, open, Modifier.weight(1f))
        FormChoice(state, VehicleField.AC, open, Modifier.weight(1f))
    }
    FormChoice(state, VehicleField.INSPECTION, open)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FormText(state, VehicleField.SERVICE_KM, onChange, Modifier.weight(1f), KeyboardType.Number)
        FormText(state, VehicleField.SERVICE_MONTHS, onChange, Modifier.weight(1f), KeyboardType.Number)
    }
    Text("Dodatkowe", style = MaterialTheme.typography.titleMedium, color = FleetPilotTheme.colors.onSurface)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FormChoice(state, VehicleField.PURCHASE_DATE, open, Modifier.weight(1f))
        FormText(state, VehicleField.PRICE, onChange, Modifier.weight(1f), KeyboardType.Decimal)
    }
    FormText(state, VehicleField.NOTES, onChange, placeholder = "Dodaj informacje")
}

@Composable
private fun FormText(
    state: VehicleFormState,
    field: VehicleField,
    change: (VehicleField, String) -> Unit,
    modifier: Modifier = Modifier,
    keyboard: KeyboardType = KeyboardType.Text,
    placeholder: String? = null
) {
    FleetPilotTextField(
        state[field], { change(field, it) }, field.label + if (field.required) " *" else "",
        modifier = modifier, enabled = !state.saving, errorMessage = state.errors[field], placeholder = placeholder,
        singleLine = field != VehicleField.NOTES, keyboardOptions = KeyboardOptions(keyboardType = keyboard)
    )
}

@Composable
private fun FormChoice(
    state: VehicleFormState,
    field: VehicleField,
    open: (VehicleField) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val value = state[field]
    val display = when {
        !enabled -> "Najpierw wybierz markę"
        value.isEmpty() -> if (field in dateFields) "Wybierz datę" else "Wybierz"
        field in dateFields -> LocalDate.parse(value).format(displayDate)
        else -> options(field, state).firstOrNull { it.first == value }?.second ?: value
    }
    FleetSelector(
        field.label + if (field.required) " *" else "", display, modifier,
        enabled = enabled && !state.saving, error = state.errors[field], onClick = { open(field) }
    )
}

private fun options(field: VehicleField, state: VehicleFormState): List<Pair<String, String>> = when (field) {
    VehicleField.BRAND -> brands.map { it to it }
    VehicleField.MODEL -> models.entries.firstOrNull { it.key.equals(state[VehicleField.BRAND], ignoreCase = true) }
        ?.value.orEmpty().map { it to it }
    VehicleField.TYPE -> VehicleType.entries.map { it.name to it.label }
    VehicleField.FUEL -> FuelType.entries.map { it.name to it.label }
    VehicleField.STATUS -> VehicleStatus.entries.map { it.name to it.label }
    VehicleField.TRANSMISSION -> Transmission.entries.map { it.name to it.label }
    else -> emptyList()
}

@Composable
private fun VehicleOptionPicker(field: VehicleField, state: VehicleFormState, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    val options = options(field, state)
    val canEnterCustom = field == VehicleField.BRAND || field == VehicleField.MODEL
    var custom by rememberSaveable(field) {
        mutableStateOf(canEnterCustom && ((state[field].isNotBlank() && options.none { it.first == state[field] }) || options.isEmpty()))
    }
    var value by rememberSaveable(field) { mutableStateOf(if (custom) state[field] else "") }
    FleetSheet(onDismiss) {
        val title = when (field) {
            VehicleField.BRAND -> "Marka pojazdu"
            VehicleField.MODEL -> "Model · ${state[VehicleField.BRAND]}"
            else -> field.label
        }
        Text(title, style = MaterialTheme.typography.titleLarge)
        if (custom) {
            FleetPilotTextField(value, { value = it }, field.label)
            FleetPilotButton("Zastosuj", { onPick(value.trim()) }, Modifier.fillMaxWidth(), enabled = value.trim().length in 1..80)
            if (options.isNotEmpty()) {
                FleetPilotButton("Wybierz z listy", { custom = false }, variant = FleetPilotButtonVariant.TEXT)
            }
        } else {
            options.forEach { (key, label) ->
                FleetSelector(label, if (key == state[field]) "Wybrano" else "", onClick = { onPick(key) })
            }
            if (canEnterCustom) {
                val label = if (field == VehicleField.BRAND) "Inna marka — wpisz nazwę" else "Inny model — wpisz nazwę"
                FleetPilotButton(label, { custom = true }, variant = FleetPilotButtonVariant.TEXT)
            } else if (!field.required && state[field].isNotEmpty()) {
                FleetPilotButton("Wyczyść", { onPick("") }, variant = FleetPilotButtonVariant.TEXT)
            }
        }
    }
}

private const val MILLIS_PER_DAY = 86_400_000L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun VehicleDatePicker(
    value: LocalDate?,
    required: Boolean,
    onDismiss: () -> Unit,
    onPick: (LocalDate?) -> Unit,
    maxDate: LocalDate? = null
) {
    val colors = FleetPilotTheme.colors
    val picker = rememberDatePickerState(
        initialSelectedDateMillis = value?.toEpochDay()?.times(MILLIS_PER_DAY),
        yearRange = 1..(maxDate?.year ?: 9999),
        selectableDates = remember(maxDate) {
            object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) =
                    maxDate == null || utcTimeMillis <= maxDate.toEpochDay() * MILLIS_PER_DAY
            }
        }
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        colors = DatePickerDefaults.colors(containerColor = colors.surfaceContainer),
        confirmButton = {
            FleetPilotButton("Zastosuj", {
                picker.selectedDateMillis?.let { onPick(LocalDate.ofEpochDay(Math.floorDiv(it, MILLIS_PER_DAY))) }
            }, enabled = picker.selectedDateMillis != null, variant = FleetPilotButtonVariant.TEXT)
        },
        dismissButton = {
            if (!required && value != null) {
                FleetPilotButton("Wyczyść", { onPick(null) }, variant = FleetPilotButtonVariant.TEXT)
            } else {
                FleetPilotButton("Anuluj", onDismiss, variant = FleetPilotButtonVariant.TEXT)
            }
        }
    ) {
        DatePicker(
            state = picker,
            colors = DatePickerDefaults.colors(
                containerColor = colors.surfaceContainer, selectedDayContainerColor = colors.primary,
                selectedDayContentColor = colors.onPrimary, todayContentColor = colors.primary, todayDateBorderColor = colors.primary
            )
        )
    }
}
