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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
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
fun OwnerRegistrationScreen(
    state: OwnerRegistrationUiState,
    onFullNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTermsChange: (Boolean) -> Unit,
    onSubmit: () -> Unit,
    onBackClick: () -> Unit
) {
    val colors = FleetPilotTheme.colors
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val creatingAccount = state.step == OwnerRegistrationStep.CREATE_ACCOUNT
    val savingProfile = state.step == OwnerRegistrationStep.SAVE_PROFILE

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
                contentDescription = "Wróć do logowania",
                onClick = onBackClick,
                enabled = !state.isLoading,
                modifier = Modifier.background(colors.surfaceContainer, CircleShape)
            )
            BrandLogo(symbolSize = 28.dp, spacing = 8.dp)
        }

        Spacer(Modifier.height(36.dp))

        Text("01 / 03 · KONTO", style = MaterialTheme.typography.labelMedium, color = colors.primary)
        Spacer(Modifier.height(20.dp))
        Text(
            text = "Utwórz konto",
            style = MaterialTheme.typography.headlineLarge,
            color = colors.onSurface
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = if (savingProfile) "Uzupełnij dane, aby zapisać profil właściciela."
            else "Załóż konto, aby zarządzać własną flotą.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant
        )
        Spacer(Modifier.height(20.dp))

        if (creatingAccount || savingProfile) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                FleetPilotTextField(
                    value = state.fullName,
                    onValueChange = onFullNameChange,
                    label = "Imię i nazwisko",
                    placeholder = "np. Marek Kowalski",
                    errorMessage = state.fullNameError,
                    enabled = !state.isLoading,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    )
                )
                FleetPilotTextField(
                    value = state.email,
                    onValueChange = onEmailChange,
                    label = "Adres e-mail",
                    errorMessage = state.emailError,
                    enabled = !state.isLoading,
                    readOnly = savingProfile,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next
                    ),
                    leadingIcon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_mail),
                            contentDescription = null,
                            tint = colors.onSurfaceVariant
                        )
                    }
                )
                if (creatingAccount) {
                    FleetPilotPasswordField(
                        value = state.password,
                        onValueChange = onPasswordChange,
                        supportingText = "Co najmniej 12 znaków. Użyj unikalnego hasła.",
                        errorMessage = state.passwordError,
                        enabled = !state.isLoading
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            FleetPilotCheckbox(
                checked = state.termsAccepted,
                onCheckedChange = onTermsChange,
                text = "Akceptuję regulamin i potwierdzam zapoznanie się z polityką prywatności.",
                enabled = !state.isLoading
            )
            state.termsError?.let { RegistrationError(it) }
            Spacer(Modifier.height(32.dp))
        }

        state.requestError?.let {
            RegistrationError(it)
            Spacer(Modifier.height(12.dp))
        }

        when (state.step) {
            OwnerRegistrationStep.COMPLETE -> FleetPilotInfoCard(
                title = "Profil właściciela jest gotowy",
                description = "Dane konta zostały zapisane.",
                iconRes = R.drawable.ic_info,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )

            OwnerRegistrationStep.ROLE_CONFLICT -> FleetPilotInfoCard(
                title = "To konto należy do kierowcy",
                description = "Wróć do logowania, aby użyć konta kierowcy.",
                iconRes = R.drawable.ic_info,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )

            OwnerRegistrationStep.SESSION_CHANGED -> Unit

            OwnerRegistrationStep.CREATE_ACCOUNT,
            OwnerRegistrationStep.SAVE_PROFILE,
            OwnerRegistrationStep.CHECK_PROFILE -> {
                val submitLabel = when {
                    creatingAccount -> "Utwórz konto"
                    savingProfile && state.requestError != null -> "Ponów zapis profilu"
                    savingProfile -> "Zapisz profil"
                    else -> "Sprawdź profil ponownie"
                }
                FleetPilotButton(
                    text = submitLabel,
                    onClick = {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                        onSubmit()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    loading = state.isLoading
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        FleetPilotButton(
            text = if (creatingAccount) "Mam już konto" else "Wróć do logowania",
            onClick = onBackClick,
            modifier = Modifier.fillMaxWidth(),
            variant = FleetPilotButtonVariant.TEXT,
            enabled = !state.isLoading
        )
    }
}

@Composable
private fun RegistrationError(message: String) {
    Text(
        text = message,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        style = MaterialTheme.typography.bodyMedium,
        color = FleetPilotTheme.colors.error
    )
}
