package com.madebylisek.fleetpilot.feature.shared.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.madebylisek.fleetpilot.R
import com.madebylisek.fleetpilot.core.components.FleetPilotDiscardDialog
import com.madebylisek.fleetpilot.core.components.FleetPilotHeader
import com.madebylisek.fleetpilot.core.theme.FleetPilotTheme
import com.madebylisek.fleetpilot.data.model.UserRole

@Composable
fun ProfileScreen(
    fullName: String?,
    email: String?,
    organizationName: String,
    role: UserRole,
    profileUnavailable: Boolean,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    onSettings: () -> Unit,
    onPersonalData: () -> Unit,
    onSignOut: () -> Unit,
    onOrganization: (() -> Unit)? = null
) {
    val colors = FleetPilotTheme.colors
    var showSignOutDialog by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        FleetPilotHeader(
            title = "Twój profil",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ProfileIdentityCard(
                fullName = fullName,
                email = email,
                organizationName = organizationName,
                role = role
            )

            if (profileUnavailable) {
                ProfileActionCard(
                    title = "Ponów odczyt profilu",
                    description = "Nie udało się pobrać danych użytkownika.",
                    onClick = onRetry
                )
            }

            if (role == UserRole.OWNER && onOrganization != null) {
                Text(
                    text = "Zarządzanie",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface
                )
                ProfileActionCard(
                    title = "Organizacja",
                    description = "Nazwa organizacji i NIP",
                    onClick = onOrganization
                )
            }

            Text(
                text = "Konto i aplikacja",
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSurface
            )

            ProfileActionCard(
                title = "Dane osobowe",
                description = "Imię i nazwisko, dane kontaktowe",
                onClick = onPersonalData
            )

            ProfileActionCard(
                title = "Ustawienia",
                description = "Motyw, bezpieczeństwo i informacje",
                onClick = onSettings
            )

            Surface(
                onClick = { showSignOutDialog = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = colors.surfaceContainer
            ) {
                Box(
                    modifier = Modifier.padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Wyloguj się",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.error
                    )
                }
            }
        }
    }

    if (showSignOutDialog) {
        FleetPilotDiscardDialog(
            title = "Wylogować się?",
            description = "Aby ponownie uzyskać dostęp do konta, zaloguj się.",
            onDismiss = { showSignOutDialog = false },
            onConfirm = {
                showSignOutDialog = false
                onSignOut()
            },
            confirmLabel = "Wyloguj się",
            dismissLabel = "Anuluj"
        )
    }
}

@Composable
private fun ProfileIdentityCard(
    fullName: String?,
    email: String?,
    organizationName: String,
    role: UserRole
) {
    val colors = FleetPilotTheme.colors

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = colors.surfaceContainer
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .background(
                            colors.primaryContainer,
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (fullName.isNullOrBlank()) {
                        Icon(
                            painter = painterResource(R.drawable.ic_person),
                            contentDescription = null,
                            modifier = Modifier.size(28.dp),
                            tint = colors.onPrimaryContainer
                        )
                    } else {
                        Text(
                            text = profileInitials(fullName),
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.onPrimaryContainer
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = fullName ?: "Twój profil",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.onSurface
                    )

                    if (!email.isNullOrBlank()) {
                        Text(
                            text = email,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }

                    Text(
                        text = when (role) {
                            UserRole.OWNER -> "Właściciel"
                            UserRole.DRIVER -> "Kierowca"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.primary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Organizacja",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant
                )

                Text(
                    text = organizationName,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurface,
                    textAlign = androidx.compose.ui.text.style.TextAlign.End
                )
            }
        }
    }
}

@Composable
private fun ProfileActionCard(
    title: String,
    description: String,
    onClick: () -> Unit
) {
    val colors = FleetPilotTheme.colors

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = colors.surfaceContainer
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.onSurface
                )

                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }

            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = colors.onSurfaceVariant
            )
        }
    }
}

private fun profileInitials(fullName: String): String {
    val names = fullName.trim()
        .split(Regex("\\s+"))
        .filter(String::isNotBlank)

    val initials = if (names.size > 1) {
        listOf(names.first(), names.last())
    } else {
        names
    }

    return initials.joinToString("") {
        it.substring(0, it.offsetByCodePoints(0, 1)).uppercase()
    }
}