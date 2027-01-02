package com.madebylisek.fleetpilot.feature.shared.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.madebylisek.fleetpilot.core.components.FleetPilotButton
import com.madebylisek.fleetpilot.core.components.FleetPilotDiscardDialog
import com.madebylisek.fleetpilot.core.components.FleetPilotHeader
import com.madebylisek.fleetpilot.core.components.FleetPilotPasswordField
import com.madebylisek.fleetpilot.core.theme.FleetPilotTheme

@Composable
fun ChangePasswordRoute(
    viewModel: ChangePasswordViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    ChangePasswordScreen(
        state = state,
        onCurrentPasswordChange = viewModel::onCurrentPasswordChange,
        onNewPasswordChange = viewModel::onNewPasswordChange,
        onConfirmPasswordChange = viewModel::onConfirmPasswordChange,
        onSubmit = viewModel::submit,
        onBack = onBack
    )
}

@Composable
private fun ChangePasswordScreen(
    state: ChangePasswordUiState,
    onCurrentPasswordChange: (String) -> Unit,
    onNewPasswordChange: (String) -> Unit,
    onConfirmPasswordChange: (String) -> Unit,
    onSubmit: () -> Unit,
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
            title = "Zmień hasło",
            onBack = requestBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Bezpieczeństwo konta",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.onSurface
            )

            Text(
                text = "Aby zmienić hasło, potwierdź swoją tożsamość, podając aktualne hasło.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )

            FleetPilotPasswordField(
                value = state.currentPassword,
                onValueChange = onCurrentPasswordChange,
                label = "Aktualne hasło",
                errorMessage = state.currentPasswordError,
                enabled = !state.saving && !state.saved
            )

            FleetPilotPasswordField(
                value = state.newPassword,
                onValueChange = onNewPasswordChange,
                label = "Nowe hasło",
                supportingText = "Co najmniej 12 znaków",
                errorMessage = state.newPasswordError,
                enabled = !state.saving && !state.saved
            )

            FleetPilotPasswordField(
                value = state.confirmPassword,
                onValueChange = onConfirmPasswordChange,
                label = "Powtórz nowe hasło",
                errorMessage = state.confirmPasswordError,
                enabled = !state.saving && !state.saved
            )

            state.requestError?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.error
                )
            }
        }

        FleetPilotButton(
            text = "Zmień hasło",
            onClick = {
                focus.clearFocus()
                onSubmit()
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = state.canSubmit,
            loading = state.saving
        )
    }

    if (showDiscardDialog) {
        FleetPilotDiscardDialog(
            title = "Anulować zmianę hasła?",
            description = "Wprowadzone dane zostaną odrzucone. Twoje dotychczasowe hasło pozostanie bez zmian.",
            onDismiss = {
                showDiscardDialog = false
            },
            onConfirm = {
                showDiscardDialog = false
                onBack()
            }
        )
    }

    if (state.saved) {
        AlertDialog(
            onDismissRequest = onBack,
            title = {
                Text("Hasło zostało zmienione")
            },
            text = {
                Text(
                    "Przy następnym logowaniu użyj nowego hasła."
                )
            },
            confirmButton = {
                FleetPilotButton(
                    text = "Gotowe",
                    onClick = onBack
                )
            },
            containerColor = colors.surfaceContainer,
            titleContentColor = colors.onSurface,
            textContentColor = colors.onSurfaceVariant
        )
    }
}