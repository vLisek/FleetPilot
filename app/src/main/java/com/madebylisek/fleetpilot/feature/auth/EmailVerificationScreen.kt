package com.madebylisek.fleetpilot.feature.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.madebylisek.fleetpilot.R
import com.madebylisek.fleetpilot.core.components.BrandLogo
import com.madebylisek.fleetpilot.core.components.FleetPilotButton
import com.madebylisek.fleetpilot.core.components.FleetPilotButtonVariant
import com.madebylisek.fleetpilot.core.components.FleetPilotIconButton
import com.madebylisek.fleetpilot.core.components.FleetPilotInfoCard
import com.madebylisek.fleetpilot.core.theme.FleetPilotTheme

@Composable
fun EmailVerificationScreen(
    state: EmailVerificationUiState,
    onCheck: () -> Unit,
    onResend: () -> Unit,
    continueLabel: String,
    onContinue: () -> Unit,
    onBackClick: () -> Unit
) {
    val colors = FleetPilotTheme.colors
    val busy = state.pendingAction != null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FleetPilotIconButton(
                iconRes = R.drawable.ic_arrow_back,
                contentDescription = "Wyloguj i wróć do logowania",
                onClick = onBackClick,
                enabled = !busy,
                modifier = Modifier.background(colors.surfaceContainer, CircleShape)
            )
            BrandLogo(symbolSize = 28.dp, spacing = 8.dp)
        }

        Spacer(Modifier.height(36.dp))
        Text(
            text = "02 / 03 · POTWIERDZENIE",
            style = MaterialTheme.typography.labelMedium,
            color = colors.primary
        )
        Spacer(Modifier.height(20.dp))
        Text(
            text = if (state.isVerified) "Adres e-mail potwierdzony" else "Sprawdź skrzynkę",
            style = MaterialTheme.typography.headlineLarge,
            color = colors.onSurface,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
        )
        if (!state.isVerified && !state.sessionUnavailable) {
            Spacer(Modifier.height(16.dp))
            Text(
                text = when {
                    state.emailSent -> "Wysłaliśmy link potwierdzający na adres Twojego konta."
                    state.pendingAction == EmailVerificationAction.SEND -> "Przygotowujemy wysyłkę linku potwierdzającego."
                    else -> "Potwierdź adres e-mail przypisany do Twojego konta."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
        }

        state.email?.let { email ->
            Spacer(Modifier.height(20.dp))
            VerificationAddressCard(email = email, state = state)
        }

        state.error?.let { error ->
            Spacer(Modifier.height(12.dp))
            Text(
                text = error,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.error,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
        }
        state.message?.let { message ->
            Spacer(Modifier.height(12.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
        }

        if (state.isVerified) {
            Spacer(Modifier.height(20.dp))
            FleetPilotButton(
                text = continueLabel,
                onClick = onContinue,
                modifier = Modifier.fillMaxWidth(),
                enabled = !busy
            )
        } else if (!state.sessionUnavailable) {
            val canRequest = !busy && state.email != null
            Spacer(Modifier.height(20.dp))
            FleetPilotButton(
                text = "Sprawdź potwierdzenie",
                onClick = onCheck,
                modifier = Modifier.fillMaxWidth(),
                enabled = canRequest,
                loading = state.pendingAction == EmailVerificationAction.CHECK
            )
            Spacer(Modifier.height(20.dp))
            FleetPilotButton(
                text = if (state.resendSeconds > 0) "Wyślij link ponownie (${state.resendSeconds} s)"
                else "Wyślij link ponownie",
                onClick = onResend,
                modifier = Modifier.fillMaxWidth(),
                variant = FleetPilotButtonVariant.TEXT,
                enabled = canRequest && state.resendSeconds == 0,
                loading = state.pendingAction == EmailVerificationAction.SEND
            )
            Spacer(Modifier.height(20.dp))
            FleetPilotInfoCard(
                title = "Nie widzisz wiadomości?",
                description = "Sprawdź folder spam lub wyślij link ponownie."
            )
        }
    }
}

@Composable
private fun VerificationAddressCard(email: String, state: EmailVerificationUiState) {
    val colors = FleetPilotTheme.colors

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainer)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(colors.primaryContainer, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_mail),
                    contentDescription = null,
                    tint = colors.onPrimaryContainer
                )
            }
            Text(email, style = MaterialTheme.typography.titleSmall, color = colors.onSurface)
            if (!state.isVerified) {
                Text(
                    text = if (state.emailSent) "Otwórz link w wiadomości, aby potwierdzić adres."
                    else "Jeśli masz już link, otwórz go w wiadomości. Możesz też wysłać nowy.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
        }
    }
}
