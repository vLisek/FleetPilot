package com.madebylisek.fleetpilot.feature.auth

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.madebylisek.fleetpilot.R
import com.madebylisek.fleetpilot.core.components.BrandLogo
import com.madebylisek.fleetpilot.core.components.BrandLogoVariant
import com.madebylisek.fleetpilot.core.components.FleetPilotButton
import com.madebylisek.fleetpilot.core.components.FleetPilotButtonVariant
import com.madebylisek.fleetpilot.core.components.FleetPilotIconButton
import com.madebylisek.fleetpilot.core.components.FleetPilotInfoCard
import com.madebylisek.fleetpilot.core.components.FleetPilotTextField
import com.madebylisek.fleetpilot.core.theme.FleetPilotTheme

@Composable
fun PasswordResetScreen(
    state: PasswordResetUiState,
    onEmailChange: (String) -> Unit,
    onSendLinkClick: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FleetPilotTheme.colors
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .imePadding()
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                    }
                )
            }
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
    ) {
        // Nagłówek nawigacyjny
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            FleetPilotIconButton(
                iconRes = R.drawable.ic_arrow_back,
                contentDescription = "Wróć",
                onClick = onBackClick,
                modifier = Modifier.align(Alignment.CenterStart)
            )

            BrandLogo(
                variant = BrandLogoVariant.HORIZONTAL,
                symbolSize = 32.dp,
                spacing = 8.dp
            )
        }

        Spacer(modifier = Modifier.height(40.dp))

        // Oznaczenie sekcji
        Text(
            text = "ODZYSKIWANIE KONTA",
            style = MaterialTheme.typography.labelMedium,
            color = colors.primary
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Nagłówek ekranu
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Zresetuj hasło",
                style = MaterialTheme.typography.headlineLarge,
                color = colors.onSurface
            )

            Text(
                text = "Podaj adres e-mail konta. Jeśli jest zarejestrowany, otrzymasz instrukcję zmiany hasła.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Adres e-mail
        FleetPilotTextField(
            value = state.email,
            onValueChange = onEmailChange,
            label = "Adres e-mail",
            errorMessage = state.emailError,
            enabled = !state.isLoading,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Done
            ),
            leadingIcon = {
                Icon(
                    painter = painterResource(R.drawable.ic_mail),
                    contentDescription = null,
                    tint = colors.onSurfaceVariant
                )
            }
        )

        state.requestError?.let { error ->
            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = error,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.error
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Wysłanie linku
        FleetPilotButton(
            text = if (state.isSubmitted) {
                "Żądanie wysłane"
            } else {
                "Wyślij link"
            },
            onClick = {
                focusManager.clearFocus()
                keyboardController?.hide()
                onSendLinkClick()
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !state.isLoading && !state.isSubmitted,
            loading = state.isLoading
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Potwierdzenie przetworzenia żądania
        if (state.isSubmitted) {
            FleetPilotInfoCard(
                title = "Sprawdź skrzynkę",
                description = "Jeśli podany adres e-mail jest zarejestrowany w FleetPilot, otrzymasz wiadomość z instrukcją resetowania hasła.",
                iconRes = R.drawable.ic_info
            )

            Spacer(modifier = Modifier.height(16.dp))
        }

        // Informacja o bezpieczeństwie
        FleetPilotInfoCard(
            title = "Bezpieczne odzyskiwanie",
            description = "Link do resetowania jest jednorazowy i ma ograniczony czas ważności.",
            iconRes = R.drawable.ic_info
        )

        Spacer(modifier = Modifier.height(24.dp))

        FleetPilotButton(
            text = "Wróć do logowania",
            onClick = onBackClick,
            modifier = Modifier.fillMaxWidth(),
            variant = FleetPilotButtonVariant.TEXT
        )

        Spacer(modifier = Modifier.height(24.dp))
    }
}