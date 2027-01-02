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
import androidx.compose.ui.text.input.KeyboardCapitalization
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
fun PersonalDataRoute(
    viewModel: ProfileViewModel,
    onBack: () -> Unit,
    onSaved: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.saved) {
        if (state.saved) {
            onSaved()
        }
    }

    PersonalDataScreen(
        state = state,
        onFullNameChange = viewModel::onFullNameChange,
        onPhoneNumberChange = viewModel::onPhoneNumberChange,
        onSave = viewModel::save,
        onRetry = viewModel::loadProfile,
        onBack = onBack
    )
}

@Composable
private fun PersonalDataScreen(
    state: ProfileUiState,
    onFullNameChange: (String) -> Unit,
    onPhoneNumberChange: (String) -> Unit,
    onSave: () -> Unit,
    onRetry: () -> Unit,
    onBack: () -> Unit
) {
    val colors = FleetPilotTheme.colors
    val focus = LocalFocusManager.current

    var showDiscardDialog by rememberSaveable {
        mutableStateOf(false)
    }

    val requestBack: () -> Unit = {
        if (!state.saving && !state.saved) {
            focus.clearFocus()

            if (state.hasChanges) {
                showDiscardDialog = true
            } else {
                onBack()
            }
        }
    }

    BackHandler(onBack = requestBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        FleetPilotHeader(
            title = "Dane osobowe",
            onBack = requestBack
        )

        when {
            state.loading -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = colors.primary
                    )
                }
            }

            state.loadFailed -> {
                FleetPilotInfoCard(
                    title = "Nie udało się pobrać danych",
                    description = "Sprawdź połączenie z internetem i spróbuj ponownie."
                )

                FleetPilotButton(
                    text = "Spróbuj ponownie",
                    onClick = onRetry,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            else -> {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Informacje kontaktowe",
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.onSurface
                    )

                    Text(
                        text = "Zarządzaj swoimi danymi osobowymi i kontaktowymi.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )

                    FleetPilotTextField(
                        value = state.fullName,
                        onValueChange = onFullNameChange,
                        label = "Imię i nazwisko *",
                        enabled = !state.saving,
                        errorMessage = state.fullNameError,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words
                        )
                    )

                    FleetPilotTextField(
                        value = state.phoneNumber,
                        onValueChange = onPhoneNumberChange,
                        label = "Numer telefonu",
                        placeholder = "np. +48 123 456 789",
                        enabled = !state.saving,
                        errorMessage = state.phoneNumberError,
                        supportingText = "Opcjonalny",
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Phone
                        )
                    )

                    FleetPilotTextField(
                        value = state.profile?.email.orEmpty(),
                        onValueChange = {},
                        label = "Adres e-mail",
                        readOnly = true,
                        supportingText = "Adres e-mail jest powiązany z Twoim kontem."
                    )

                    if (state.saveFailed) {
                        FleetPilotInfoCard(
                            title = "Nie udało się zapisać zmian",
                            description = "Spróbuj ponownie."
                        )
                    }
                }

                FleetPilotButton(
                    text = "Zapisz zmiany",
                    onClick = {
                        focus.clearFocus()
                        onSave()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = state.hasChanges &&
                            !state.saving &&
                            !state.saved,
                    loading = state.saving
                )
            }
        }
    }

    if (showDiscardDialog) {
        FleetPilotDiscardDialog(
            title = "Odrzucić zmiany?",
            description = "Niezapisane zmiany danych osobowych zostaną utracone.",
            onDismiss = {
                showDiscardDialog = false
            },
            onConfirm = {
                showDiscardDialog = false
                onBack()
            }
        )
    }
}