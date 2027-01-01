package com.madebylisek.fleetpilot.core.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.madebylisek.fleetpilot.core.theme.FleetPilotTheme

@Composable
fun FleetPilotDiscardDialog(
    title: String,
    description: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    confirmLabel: String = "Odrzuć zmiany",
    dismissLabel: String = "Kontynuuj"
) {
    val colors = FleetPilotTheme.colors

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            FleetPilotButton(
                text = confirmLabel,
                onClick = onConfirm,
                variant = FleetPilotButtonVariant.TEXT
            )
        },
        dismissButton = {
            FleetPilotButton(
                text = dismissLabel,
                onClick = onDismiss,
                variant = FleetPilotButtonVariant.TEXT
            )
        },
        containerColor = colors.surfaceContainer,
        titleContentColor = colors.onSurface,
        textContentColor = colors.onSurfaceVariant
    )
}