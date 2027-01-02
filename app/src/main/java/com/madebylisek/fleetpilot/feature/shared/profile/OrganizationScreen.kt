package com.madebylisek.fleetpilot.feature.shared.profile

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.madebylisek.fleetpilot.core.components.FleetPilotButton
import com.madebylisek.fleetpilot.core.components.FleetPilotDiscardDialog
import com.madebylisek.fleetpilot.core.components.FleetPilotHeader
import com.madebylisek.fleetpilot.core.components.FleetPilotInfoCard
import com.madebylisek.fleetpilot.core.components.FleetPilotTextField
import com.madebylisek.fleetpilot.core.theme.FleetPilotTheme

@Composable
fun OrganizationRoute(
    viewModel: OrganizationViewModel,
    onBack: () -> Unit,
    onSaved: (String) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = FleetPilotTheme.colors
    val focus = LocalFocusManager.current
    var showDiscardDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.savedName) {
        state.savedName?.let(onSaved)
    }

    val requestBack: () -> Unit = {
        if (!state.saving && state.savedName == null) {
            focus.clearFocus()
            if (state.hasChanges) showDiscardDialog = true else onBack()
        }
    }

    BackHandler(onBack = requestBack)

    Column(
        modifier = Modifier.fillMaxSize().imePadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        FleetPilotHeader(title = "Organizacja", onBack = requestBack)
        when {
            state.loading -> Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = colors.primary)
            }
            state.loadFailed -> {
                FleetPilotInfoCard(
                    title = "Nie udało się pobrać organizacji",
                    description = state.requestError ?: "Spróbuj ponownie."
                )
                FleetPilotButton("Spróbuj ponownie", viewModel::retry, Modifier.fillMaxWidth())
            }
            else -> {
                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text("Dane organizacji", style = MaterialTheme.typography.headlineSmall, color = colors.onSurface)
                    Text("Zarządzaj podstawowymi danymi swojej organizacji.",
                        style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                    FleetPilotTextField(
                        value = state.name,
                        onValueChange = viewModel::onNameChange,
                        label = "Nazwa organizacji *",
                        enabled = !state.saving && state.savedName == null,
                        errorMessage = state.nameError
                    )
                    FleetPilotTextField(
                        value = state.nip,
                        onValueChange = viewModel::onNipChange,
                        label = "NIP",
                        placeholder = "10 cyfr",
                        supportingText = "Opcjonalny",
                        enabled = !state.saving && state.savedName == null,
                        errorMessage = state.nipError,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    state.requestError?.let {
                        FleetPilotInfoCard(title = "Nie udało się zapisać zmian", description = it)
                    }
                }
                FleetPilotButton(
                    text = "Zapisz zmiany",
                    onClick = { focus.clearFocus(); viewModel.save() },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = state.hasChanges && !state.saving && state.savedName == null,
                    loading = state.saving
                )
            }
        }
    }

    if (showDiscardDialog) {
        FleetPilotDiscardDialog(
            title = "Odrzucić zmiany?",
            description = "Niezapisane zmiany danych organizacji zostaną utracone.",
            onDismiss = { showDiscardDialog = false },
            onConfirm = { showDiscardDialog = false; onBack() }
        )
    }
}
