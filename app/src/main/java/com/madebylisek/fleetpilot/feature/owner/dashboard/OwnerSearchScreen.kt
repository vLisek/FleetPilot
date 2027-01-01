package com.madebylisek.fleetpilot.feature.owner.dashboard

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.madebylisek.fleetpilot.R
import com.madebylisek.fleetpilot.core.components.FleetPilotInfoCard
import com.madebylisek.fleetpilot.core.components.OwnerRoundButton
import com.madebylisek.fleetpilot.core.theme.FleetPilotTheme
import com.madebylisek.fleetpilot.data.model.Vehicle
import com.madebylisek.fleetpilot.feature.owner.fleet.FleetLoadFeedback
import com.madebylisek.fleetpilot.feature.owner.fleet.FleetUiState
import com.madebylisek.fleetpilot.feature.owner.fleet.VehicleItem

@Composable
fun OwnerSearchScreen(
    state: OwnerDashboardUiState,
    onQueryChange: (String) -> Unit,
    onCategoryChange: (OwnerSearchCategory) -> Unit,
    fleet: FleetUiState,
    onRetryFleet: () -> Unit,
    onOpenVehicle: (String) -> Unit,
    onBack: () -> Unit
) {
    val colors = FleetPilotTheme.colors
    val vehicles = remember(fleet.vehicles, state.query) { fleet.search(state.query) }
    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OwnerRoundButton(R.drawable.ic_arrow_back, "Wróć", colors.surfaceContainer, colors.onSurface, onBack)
                Text("Szukaj w organizacji", style = MaterialTheme.typography.titleLarge, color = colors.onSurface)
            }
        }
        item {
            OutlinedTextField(
                value = state.query,
                onValueChange = onQueryChange,
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Szukaj w organizacji" },
                placeholder = { Text("Wpisz nazwę lub numer rejestracyjny") },
                leadingIcon = { Icon(painterResource(R.drawable.ic_search), null, tint = colors.onSurfaceVariant) },
                trailingIcon = {
                    if (state.query.isNotEmpty()) {
                        TextButton(onClick = { onQueryChange("") }) {
                            Text("Wyczyść", color = colors.primary, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colors.surfaceContainer,
                    unfocusedContainerColor = colors.surfaceContainer,
                    focusedBorderColor = colors.primary,
                    unfocusedBorderColor = colors.outlineVariant,
                    cursorColor = colors.primary
                )
            )
        }
        item { SearchCategories(state.searchCategory, onCategoryChange) }
        if (state.query.isBlank()) {
            item {
                FleetPilotInfoCard(
                    title = "Zacznij od wpisania frazy",
                    description = "Możesz szukać według marki, modelu, nazwy pojazdu, numeru rejestracyjnego lub VIN."
                )
            }
        } else {
            item { Text("Wyniki wyszukiwania", style = MaterialTheme.typography.titleLarge, color = colors.onSurface) }
            val categories = if (state.searchCategory == OwnerSearchCategory.ALL) {
                OwnerSearchCategory.entries.filter { it != OwnerSearchCategory.ALL }
            } else {
                listOf(state.searchCategory)
            }
            categories.forEach { category ->
                item { Text(category.label, style = MaterialTheme.typography.titleMedium, color = colors.onSurface) }
                if (category == OwnerSearchCategory.VEHICLES) {
                    when {
                        fleet.loading || fleet.error -> item { Column { FleetLoadFeedback(fleet.loading, onRetryFleet) } }
                        vehicles.isEmpty() -> item { Text("Brak pasujących pojazdów.", color = colors.onSurfaceVariant) }
                        else -> items(vehicles, key = Vehicle::id) { vehicle ->
                            VehicleItem(vehicle, false) { onOpenVehicle(vehicle.id) }
                        }
                    }
                } else {
                    item {
                        Text(
                            "Wyszukiwanie w tej kategorii nie jest jeszcze dostępne.",
                            style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchCategories(selected: OwnerSearchCategory, onSelect: (OwnerSearchCategory) -> Unit) {
    val colors = FleetPilotTheme.colors
    Row(
        Modifier.fillMaxWidth().background(colors.surfaceContainer, RoundedCornerShape(14.dp))
            .padding(4.dp).selectableGroup()
    ) {
        OwnerSearchCategory.entries.forEach { category ->
            val isSelected = selected == category
            val shape = RoundedCornerShape(10.dp)
            Box(
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).clip(shape)
                    .then(if (isSelected) Modifier.background(colors.surfaceContainerHigh) else Modifier)
                    .selectable(isSelected, role = Role.Tab, onClick = { onSelect(category) })
                    .padding(horizontal = 2.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    category.label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center,
                    color = if (isSelected) colors.primary else colors.onSurfaceVariant
                )
            }
        }
    }
}
