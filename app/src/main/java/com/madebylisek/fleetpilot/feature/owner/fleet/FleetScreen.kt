package com.madebylisek.fleetpilot.feature.owner.fleet

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.madebylisek.fleetpilot.R
import com.madebylisek.fleetpilot.core.components.FleetPilotButton
import com.madebylisek.fleetpilot.core.components.FleetPilotButtonVariant
import com.madebylisek.fleetpilot.core.components.FleetPilotInfoCard
import com.madebylisek.fleetpilot.core.components.FleetPilotTextField
import com.madebylisek.fleetpilot.core.components.OwnerRoundButton
import com.madebylisek.fleetpilot.core.theme.FleetPilotTheme
import com.madebylisek.fleetpilot.data.model.Vehicle
import com.madebylisek.fleetpilot.data.model.VehicleStatus
import java.text.NumberFormat
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale

@Composable
fun FleetRoute(state: FleetUiState, model: FleetViewModel, onAdd: () -> Unit, onSearch: () -> Unit, onOpen: (String) -> Unit) {
    FleetScreen(state, model::showCards, model::setFilters, model::reload, onAdd, onSearch, onOpen)
}

@Composable
private fun FleetScreen(
    state: FleetUiState,
    onLayout: (Boolean) -> Unit,
    onFilters: (FleetFilters) -> Unit,
    onRetry: () -> Unit,
    onAdd: () -> Unit,
    onSearch: () -> Unit,
    onOpen: (String) -> Unit
) {
    val colors = FleetPilotTheme.colors
    val visible = remember(state.vehicles, state.filters) { state.visibleVehicles }
    var showFilters by rememberSaveable { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Flota", style = MaterialTheme.typography.headlineLarge, color = colors.onSurface)
                if (!state.loading && !state.error) {
                    Text(vehicleCount(visible.size), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                }
            }
            FleetPilotButton("+ Dodaj pojazd", onAdd)
        }
        if (state.vehicles.isNotEmpty() || state.filters.count > 0) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    Modifier.background(colors.surfaceContainer, RoundedCornerShape(12.dp))
                        .padding(horizontal = 4.dp).selectableGroup()
                ) {
                    LayoutOption("Karty", state.cards) { onLayout(true) }
                    LayoutOption("Lista", !state.cards) { onLayout(false) }
                }
                Surface(
                    onClick = { showFilters = true },
                    shape = RoundedCornerShape(12.dp),
                    color = colors.surfaceContainer,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(Modifier.heightIn(min = 48.dp).padding(horizontal = 6.dp), contentAlignment = Alignment.Center) {
                        val count = state.filters.count
                        Text(
                            if (count == 0) "Filtry i sortowanie" else "Filtry ($count)",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (count == 0) colors.onSurface else colors.primary
                        )
                    }
                }
                OwnerRoundButton(R.drawable.ic_search, "Szukaj pojazdu", colors.surfaceContainer, colors.onSurface, onSearch)
            }
        }
        if (state.filters.count > 0) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    listOfNotNull(state.filters.status?.label, state.filters.brand, state.filters.model)
                        .joinToString(" · "),
                    Modifier.weight(1f), color = colors.onSurface, style = MaterialTheme.typography.labelMedium
                )
                FleetPilotButton("Wyczyść filtry", { onFilters(FleetFilters()) }, variant = FleetPilotButtonVariant.TEXT)
            }
        }
        when {
            state.loading || state.error -> FleetLoadFeedback(state.loading, onRetry)
            state.vehicles.isEmpty() -> FleetPilotInfoCard(
                title = "Dodaj pierwszy pojazd",
                description = "Utwórz swoją flotę, aby zarządzać przebiegiem, dokumentami i kosztami.",
                iconRes = R.drawable.ic_local_shipping
            )
            visible.isEmpty() -> FleetPilotInfoCard(
                title = "Brak pojazdów",
                description = "Zmień lub wyczyść filtry.",
                iconRes = R.drawable.ic_search
            )
            else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(if (state.cards) 8.dp else 0.dp)) {
                items(visible, key = Vehicle::id) { vehicle ->
                    VehicleItem(vehicle, state.cards) { onOpen(vehicle.id) }
                }
            }
        }
    }
    if (showFilters) {
        FleetFiltersSheet(state, { showFilters = false }) {
            onFilters(it)
            showFilters = false
        }
    }
}

private fun vehicleCount(count: Int): String = when {
    count == 1 -> "1 pojazd"
    count % 10 in 2..4 && count % 100 !in 12..14 -> "$count pojazdy"
    else -> "$count pojazdów"
}

@Composable
private fun LayoutOption(label: String, selected: Boolean, click: () -> Unit) {
    val colors = FleetPilotTheme.colors
    Box(
        Modifier.heightIn(min = 48.dp).background(
            if (selected) colors.surfaceContainerHigh else Color.Transparent, RoundedCornerShape(8.dp)
        ).selectable(selected, role = Role.Tab, onClick = click).padding(horizontal = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = if (selected) colors.primary else colors.onSurfaceVariant)
    }
}

@Composable
fun VehicleItem(vehicle: Vehicle, card: Boolean, onClick: () -> Unit) {
    val colors = FleetPilotTheme.colors
    val mileage = remember(vehicle.currentMileageKm) { mileageLabel(vehicle.currentMileageKm) }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        color = if (card) colors.surfaceContainer else colors.surface,
        shape = RoundedCornerShape(if (card) 20.dp else 0.dp)
    ) {
        Row(
            Modifier.heightIn(min = 56.dp).padding(horizontal = if (card) 12.dp else 0.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(if (card) 92.dp else 38.dp)
                    .background(colors.surfaceContainerHighest, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(painterResource(R.drawable.ic_local_shipping), null, Modifier.size(24.dp), colors.onSurfaceVariant)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(vehicle.data.name, style = MaterialTheme.typography.titleSmall, color = colors.onSurface, maxLines = 2,
                    overflow = TextOverflow.Ellipsis)
                if (card && vehicle.data.customName != null) {
                    Text(vehicle.data.brandModel, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                }
                Text(
                    if (card) "${vehicle.data.registrationNumber} · $mileage" else vehicle.data.registrationNumber,
                    style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant
                )
                if (card) {
                    VehicleStatusLabel(vehicle.status)
                    val ocDays = vehicle.information.ocExpiresOn?.let { ChronoUnit.DAYS.between(LocalDate.now(), it) }
                    val notice = when {
                        ocDays != null && ocDays < 0 -> "OC po terminie"
                        ocDays == 0L -> "OC wygasa dziś"
                        ocDays == 1L -> "OC wygasa jutro"
                        ocDays != null && ocDays in 2..7 -> "OC za $ocDays dni"
                        else -> null
                    }
                    if (notice != null) {
                        Text(notice, style = MaterialTheme.typography.labelSmall, color = colors.error)
                    }
                }
            }
            if (!card) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(mileage, style = MaterialTheme.typography.labelMedium, color = colors.onSurface)
                    VehicleStatusLabel(vehicle.status)
                }
            }
            Icon(painterResource(R.drawable.ic_chevron_right), null, Modifier.size(24.dp), colors.onSurfaceVariant)
        }
    }
    if (!card) HorizontalDivider(color = colors.outlineVariant)
}

private fun mileageLabel(mileage: Long) =
    "${NumberFormat.getIntegerInstance(Locale.forLanguageTag("pl-PL")).format(mileage)} km"

@Composable
private fun VehicleStatusLabel(status: VehicleStatus) {
    val colors = FleetPilotTheme.colors
    val dot = when (status) {
        VehicleStatus.AVAILABLE -> colors.success
        VehicleStatus.IN_SERVICE -> colors.warning
        VehicleStatus.UNAVAILABLE -> colors.error
    }
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(6.dp).background(dot, CircleShape))
        Text(status.label, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
    }
}

@Composable
fun FleetLoadFeedback(loading: Boolean, onRetry: () -> Unit) {
    if (loading) {
        Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = FleetPilotTheme.colors.primary)
        }
    } else {
        FleetPilotInfoCard("Nie udało się wczytać danych", "Sprawdź połączenie i spróbuj ponownie.")
        FleetPilotButton("Spróbuj ponownie", onRetry)
    }
}

@Composable
fun FleetHeader(title: String, onBack: () -> Unit, subtitle: String? = null) {
    val colors = FleetPilotTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        OwnerRoundButton(R.drawable.ic_arrow_back, "Wróć", colors.surfaceContainer, colors.onSurface, onBack)
        Column {
            Text(title, style = MaterialTheme.typography.titleLarge, color = colors.onSurface)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun FleetSearchScreen(state: FleetUiState, onRetry: () -> Unit, onBack: () -> Unit, onOpen: (String) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val results = remember(state.vehicles, query) { state.search(query) }
    Column(
        Modifier.fillMaxSize().imePadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        FleetHeader("Szukaj pojazdu", onBack)
        VehicleSearchField(query, { query = it }, "Szukaj")
        when {
            state.loading || state.error -> FleetLoadFeedback(state.loading, onRetry)
            query.isBlank() -> Text(
                "Szukaj po marce, modelu, nazwie, rejestracji lub VIN.",
                style = MaterialTheme.typography.bodyMedium, color = FleetPilotTheme.colors.onSurfaceVariant
            )
            results.isEmpty() -> {
                FleetPilotInfoCard("Brak wyników", "Zmień zapytanie lub wyszukaj po numerze rejestracyjnym.", iconRes = R.drawable.ic_search)
                FleetPilotButton("Wyczyść wyszukiwanie", { query = "" }, Modifier.fillMaxWidth(), FleetPilotButtonVariant.TEXT)
            }
            else -> LazyColumn {
                items(results, key = Vehicle::id) { vehicle -> VehicleItem(vehicle, false) { onOpen(vehicle.id) } }
            }
        }
    }
}

@Composable
fun VehicleScreen(state: FleetUiState, id: String, onRetry: () -> Unit, onBack: () -> Unit, onEdit: () -> Unit) {
    val colors = FleetPilotTheme.colors
    val vehicle = state.vehicles.firstOrNull { it.id == id }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FleetHeader("Pojazd", onBack)
        when {
            state.loading || state.error -> FleetLoadFeedback(state.loading, onRetry)
            vehicle == null -> FleetPilotInfoCard("Pojazd niedostępny", "Wróć do floty i wybierz inny pojazd.")
            else -> {
                Text(vehicle.data.name, style = MaterialTheme.typography.headlineMedium, color = colors.onSurface)
                Text(
                    "${vehicle.data.brandModel} · ${vehicle.data.registrationNumber} · ${vehicle.data.productionYear}",
                    color = colors.onSurfaceVariant
                )
                VehicleStatusLabel(vehicle.status)
                Text(mileageLabel(vehicle.currentMileageKm), color = colors.onSurface)
                FleetPilotButton("Edytuj dane", onEdit, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
internal fun VehicleSearchField(query: String, onChange: (String) -> Unit, label: String) {
    FleetPilotTextField(query, onChange, label, leadingIcon = {
        Icon(painterResource(R.drawable.ic_search), null, tint = FleetPilotTheme.colors.onSurfaceVariant)
    })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FleetSheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val colors = FleetPilotTheme.colors
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.surfaceContainer, contentColor = colors.onSurface) {
        Column(
            Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp), content = content
        )
    }
}

@Composable
private fun FleetFiltersSheet(state: FleetUiState, onDismiss: () -> Unit, onApply: (FleetFilters) -> Unit) {
    var status by rememberSaveable { mutableStateOf(state.filters.status) }
    var brand by rememberSaveable { mutableStateOf(state.filters.brand) }
    var model by rememberSaveable { mutableStateOf(state.filters.model) }
    var sort by rememberSaveable { mutableStateOf(state.filters.sort) }
    var choosingBrand by rememberSaveable { mutableStateOf<Boolean?>(null) }
    FleetSheet({ if (choosingBrand != null) choosingBrand = null else onDismiss() }) {
        val choosing = choosingBrand
        if (choosing != null) {
            var query by rememberSaveable { mutableStateOf("") }
            FleetHeader(if (choosing) "Wybierz markę" else "Wybierz model", { choosingBrand = null })
            VehicleSearchField(query, { query = it }, "Szukaj")
            val options = if (choosing) state.brands else state.models(brand)
            val selected = if (choosing) brand else model
            val allLabel = if (choosing) "Wszystkie marki" else "Wszystkie modele"
            val matches = options.filter { it.contains(query.trim(), ignoreCase = true) }
            val choices = (if (query.isBlank()) listOf<String?>(null) else emptyList()) + matches
            choices.forEach { option ->
                RadioOption(option ?: allLabel, selected.equals(option, ignoreCase = true), Modifier.fillMaxWidth()) {
                    if (choosing) {
                        if (brand != option) model = null
                        brand = option
                    } else {
                        model = option
                    }
                    choosingBrand = null
                }
                HorizontalDivider(color = FleetPilotTheme.colors.outlineVariant)
            }
            if (choices.isEmpty()) Text("Brak wyników")
        } else {
            Text("Filtry i sortowanie", style = MaterialTheme.typography.titleLarge)
            Text("Status pojazdu", style = MaterialTheme.typography.titleSmall)
            listOf(null, VehicleStatus.AVAILABLE, VehicleStatus.UNAVAILABLE, VehicleStatus.IN_SERVICE)
                .chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth()) {
                        pair.forEach { option ->
                            RadioOption(option?.label ?: "Wszystkie", status == option, Modifier.weight(1f)) {
                                status = option
                            }
                        }
                    }
                }
            HorizontalDivider(color = FleetPilotTheme.colors.outlineVariant)
            Text("Marka i model", style = MaterialTheme.typography.titleSmall)
            FleetSelector("Marka", brand ?: "Wszystkie marki", onClick = { choosingBrand = true })
            FleetSelector(
                "Model", model ?: if (brand == null) "Najpierw wybierz markę" else "Wszystkie modele",
                enabled = brand != null, onClick = { choosingBrand = false }
            )
            HorizontalDivider(color = FleetPilotTheme.colors.outlineVariant)
            Text("Sortowanie", style = MaterialTheme.typography.titleSmall)
            FleetSort.entries.chunked(2).forEach { pair ->
                Row {
                    pair.forEach { option ->
                        RadioOption(option.label, option == sort, Modifier.weight(1f)) { sort = option }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FleetPilotButton("Wyczyść", {
                    status = null
                    brand = null
                    model = null
                    sort = FleetSort.NAME_ASC
                }, variant = FleetPilotButtonVariant.TEXT)
                FleetPilotButton("Zastosuj", { onApply(FleetFilters(status, brand, model, sort)) }, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun RadioOption(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = FleetPilotTheme.colors
    Row(
        modifier.heightIn(min = 48.dp).selectable(selected, role = Role.RadioButton, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected, onClick = null,
            modifier = Modifier.width(30.dp),
            colors = RadioButtonDefaults.colors(selectedColor = colors.primary, unselectedColor = colors.onSurfaceVariant)
        )
        Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
    }
}

@Composable
internal fun FleetSelector(
    label: String, value: String, modifier: Modifier = Modifier,
    enabled: Boolean = true, error: String? = null, onClick: () -> Unit
) {
    val colors = FleetPilotTheme.colors
    Column(modifier.fillMaxWidth()) {
        Surface(
            onClick = onClick, enabled = enabled, shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(), color = colors.surfaceContainer
        ) {
            Row(
                Modifier.heightIn(min = 56.dp).padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(label, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                    Text(
                        value, style = MaterialTheme.typography.bodyMedium,
                        color = if (enabled) colors.onSurface else colors.onSurfaceVariant
                    )
                }
                Icon(painterResource(R.drawable.ic_chevron_right), null, Modifier.size(24.dp), colors.onSurfaceVariant)
            }
        }
        if (error != null) {
            Text(error, Modifier.padding(start = 12.dp), style = MaterialTheme.typography.bodySmall, color = colors.error)
        }
    }
}
