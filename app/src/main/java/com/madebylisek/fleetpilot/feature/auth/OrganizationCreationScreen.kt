package com.madebylisek.fleetpilot.feature.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.madebylisek.fleetpilot.R
import com.madebylisek.fleetpilot.core.components.BrandLogo
import com.madebylisek.fleetpilot.core.components.FleetPilotButton
import com.madebylisek.fleetpilot.core.components.FleetPilotIconButton
import com.madebylisek.fleetpilot.core.components.FleetPilotInfoCard
import com.madebylisek.fleetpilot.core.components.FleetPilotTextField
import com.madebylisek.fleetpilot.core.theme.FleetPilotTheme

@Composable
fun OrganizationCreationScreen(
    state: OrganizationCreationUiState,
    onNameChange: (String) -> Unit,
    onNipChange: (String) -> Unit,
    onCreate: () -> Unit,
    onRetryLoad: () -> Unit,
    onBackClick: () -> Unit
) {
    val colors = FleetPilotTheme.colors
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FleetPilotIconButton(
                iconRes = R.drawable.ic_arrow_back,
                contentDescription = "Wróć do weryfikacji adresu e-mail",
                onClick = onBackClick,
                enabled = !state.isLoading,
                modifier = Modifier.background(colors.surfaceContainer, CircleShape)
            )
            BrandLogo(symbolSize = 28.dp, spacing = 8.dp)
        }

        Spacer(Modifier.height(36.dp))
        Text(
            text = "03 / 03 · ORGANIZACJA",
            style = MaterialTheme.typography.labelMedium,
            color = colors.primary
        )
        Spacer(Modifier.height(20.dp))
        Text(
            text = if (state.organization == null) "Twoja organizacja" else "Organizacja utworzona",
            style = MaterialTheme.typography.headlineLarge,
            color = colors.onSurface,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
        )
        Spacer(Modifier.height(16.dp))

        val organization = state.organization
        if (organization != null) {
            FleetPilotInfoCard(
                title = organization.name,
                description = "Masz dostęp do tej organizacji jako właściciel."
            )
            return@Column
        }

        if (state.canCreate) {
            Text(
                text = "Utwórz przestrzeń, w której będziesz zarządzać pojazdami i kierowcami.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
            Spacer(Modifier.height(20.dp))
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                FleetPilotTextField(
                    value = state.name,
                    onValueChange = onNameChange,
                    label = "Nazwa organizacji *",
                    placeholder = "FleetPilot Transport",
                    errorMessage = state.nameError,
                    enabled = !state.isLoading,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    )
                )
                FleetPilotTextField(
                    value = state.nip,
                    onValueChange = onNipChange,
                    label = "NIP (opcjonalnie)",
                    placeholder = "000 000 00 00",
                    errorMessage = state.nipError,
                    enabled = !state.isLoading,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    )
                )
            }
            Spacer(Modifier.height(20.dp))
            FleetPilotInfoCard(
                title = "Rola: właściciel",
                description = "Tworząc organizację, zostaniesz jej właścicielem."
            )
            Spacer(Modifier.height(20.dp))
        }

        state.requestError?.let { error ->
            Text(
                text = error,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.error,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
            Spacer(Modifier.height(12.dp))
        }

        FleetPilotButton(
            text = when {
                !state.canCreate && state.isLoading -> "Sprawdzanie organizacji"
                !state.canCreate -> "Spróbuj ponownie"
                state.requestError != null -> "Ponów zapis"
                else -> "Utwórz organizację"
            },
            onClick = {
                focusManager.clearFocus()
                keyboardController?.hide()
                if (state.canCreate) onCreate() else onRetryLoad()
            },
            modifier = Modifier.fillMaxWidth(),
            loading = state.isLoading
        )
    }
}
