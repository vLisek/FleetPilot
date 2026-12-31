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
import com.madebylisek.fleetpilot.core.components.FleetPilotButtonVariant
import com.madebylisek.fleetpilot.core.components.FleetPilotCheckbox
import com.madebylisek.fleetpilot.core.components.FleetPilotIconButton
import com.madebylisek.fleetpilot.core.components.FleetPilotInfoCard
import com.madebylisek.fleetpilot.core.components.FleetPilotPasswordField
import com.madebylisek.fleetpilot.core.components.FleetPilotTextField
import com.madebylisek.fleetpilot.core.theme.FleetPilotTheme

@Composable
fun DriverOnboardingScreen(
    state: DriverOnboardingUiState,
    onBack: () -> Unit,
    onCodeChange: (String) -> Unit,
    onPaste: () -> Unit,
    onCheckInvitation: () -> Unit,
    onNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTermsChange: (Boolean) -> Unit,
    onVerifyEmail: () -> Unit,
    onAcceptInvitation: () -> Unit,
    onUseExistingAccount: () -> Unit
) {
    val colors = FleetPilotTheme.colors
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val title = when (state.step) {
        DriverOnboardingStep.INVITATION -> "Dołącz do floty"
        DriverOnboardingStep.REGISTRATION -> "Dołącz jako kierowca"
        DriverOnboardingStep.ACCEPTANCE -> "Zaakceptuj zaproszenie"
        DriverOnboardingStep.COMPLETE -> "Dołączono do floty"
    }

    Column(
        modifier = Modifier.fillMaxSize().safeDrawingPadding().imePadding()
            .verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FleetPilotIconButton(
                iconRes = R.drawable.ic_arrow_back,
                contentDescription = "Wróć",
                onClick = onBack,
                enabled = !state.isLoading,
                modifier = Modifier.background(colors.surfaceContainer, CircleShape)
            )
            BrandLogo(symbolSize = 28.dp, spacing = 8.dp)
        }
        Spacer(Modifier.height(36.dp))
        Text(
            text = if (state.step == DriverOnboardingStep.REGISTRATION) "ZAPROSZENIE · ZWERYFIKOWANE"
            else "ZAPROSZENIE",
            style = MaterialTheme.typography.labelMedium,
            color = colors.primary
        )
        Spacer(Modifier.height(20.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineLarge,
            color = colors.onSurface,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
        )
        Spacer(Modifier.height(16.dp))

        when (state.step) {
            DriverOnboardingStep.INVITATION -> {
                Text(
                    text = "Wpisz lub wklej kod zaproszenia otrzymany od zarządcy floty.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
                Spacer(Modifier.height(20.dp))
                FleetPilotTextField(
                    value = state.code,
                    onValueChange = onCodeChange,
                    label = "Kod zaproszenia *",
                    placeholder = "32 znaki z zaproszenia",
                    enabled = !state.isLoading,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done)
                )
                DriverTextButton("Wklej kod", onPaste, enabled = !state.isLoading)
            }
            DriverOnboardingStep.REGISTRATION -> {
                Text(
                    text = "Użyj adresu e-mail, na który otrzymano zaproszenie.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
                Spacer(Modifier.height(20.dp))
                DriverOrganizationCard(state)
                Spacer(Modifier.height(20.dp))
                DriverRegistrationFields(
                    state, onNameChange, onEmailChange, onPasswordChange, onTermsChange
                )
            }
            DriverOnboardingStep.ACCEPTANCE, DriverOnboardingStep.COMPLETE -> DriverOrganizationCard(state)
        }

        state.error?.let {
            Spacer(Modifier.height(12.dp))
            DriverError(it)
        }

        val primaryAction = when (state.step) {
            DriverOnboardingStep.INVITATION -> "Sprawdź zaproszenie" to onCheckInvitation
            DriverOnboardingStep.REGISTRATION -> "Przejdź do weryfikacji" to onVerifyEmail
            DriverOnboardingStep.ACCEPTANCE -> "Zaakceptuj zaproszenie" to onAcceptInvitation
            DriverOnboardingStep.COMPLETE -> null
        }
        primaryAction?.let { (label, action) ->
            Spacer(Modifier.height(20.dp))
            FleetPilotButton(
                text = label,
                onClick = {
                    focusManager.clearFocus()
                    keyboard?.hide()
                    action()
                },
                modifier = Modifier.fillMaxWidth(),
                loading = state.isLoading
            )
        }

        Spacer(Modifier.height(20.dp))
        when (state.step) {
            DriverOnboardingStep.INVITATION -> {
                FleetPilotInfoCard(
                    title = "Nie masz kodu?",
                    description = "Poproś zarządcę floty o zaproszenie."
                )
                Spacer(Modifier.height(20.dp))
                DriverTextButton("Wróć do logowania", onBack, enabled = !state.isLoading)
            }
            DriverOnboardingStep.REGISTRATION -> DriverTextButton(
                if (state.accountEmail == null) "Mam już konto" else "Użyj innego konta",
                onUseExistingAccount, enabled = !state.isLoading
            )
            DriverOnboardingStep.ACCEPTANCE -> DriverTextButton("Użyj innego konta", onUseExistingAccount, enabled = !state.isLoading)
            DriverOnboardingStep.COMPLETE -> DriverTextButton("Wróć do logowania", onBack)
        }
    }
}

@Composable
private fun DriverRegistrationFields(
    state: DriverOnboardingUiState,
    onNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTermsChange: (Boolean) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        FleetPilotTextField(
            value = state.accountEmail ?: state.email,
            onValueChange = onEmailChange,
            label = "Adres e-mail",
            readOnly = state.accountEmail != null,
            errorMessage = state.emailError,
            enabled = !state.isLoading,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next)
        )
        FleetPilotTextField(
            value = state.fullName,
            onValueChange = onNameChange,
            label = "Imię i nazwisko",
            placeholder = "np. Jan Kowalski",
            errorMessage = state.nameError,
            enabled = !state.isLoading,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next)
        )
        if (state.accountEmail == null) {
            FleetPilotPasswordField(
                value = state.password,
                onValueChange = onPasswordChange,
                label = "Ustaw hasło",
                supportingText = "Co najmniej 12 znaków.",
                errorMessage = state.passwordError,
                enabled = !state.isLoading
            )
        }
        FleetPilotCheckbox(
            checked = state.termsAccepted,
            onCheckedChange = onTermsChange,
            text = "Akceptuję regulamin i potwierdzam zapoznanie się z polityką prywatności.",
            enabled = !state.isLoading
        )
        state.termsError?.let { DriverError(it) }
    }
}

@Composable
private fun DriverOrganizationCard(state: DriverOnboardingUiState) {
    FleetPilotInfoCard(
        title = state.organizationName.orEmpty(),
        description = "Rola: kierowca"
    )
}

@Composable
private fun DriverTextButton(text: String, onClick: () -> Unit, enabled: Boolean = true) {
    FleetPilotButton(
        text = text,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        variant = FleetPilotButtonVariant.TEXT,
        enabled = enabled
    )
}

@Composable
private fun DriverError(message: String) {
    Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = FleetPilotTheme.colors.error,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
    )
}
