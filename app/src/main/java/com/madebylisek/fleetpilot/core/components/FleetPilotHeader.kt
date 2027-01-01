package com.madebylisek.fleetpilot.core.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.madebylisek.fleetpilot.R
import com.madebylisek.fleetpilot.core.theme.FleetPilotTheme

@Composable
fun FleetPilotHeader(
    title: String,
    onBack: (() -> Unit)? = null,
    subtitle: String? = null,
    onClose: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {}
) {
    val colors = FleetPilotTheme.colors

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (onBack != null) {
            FleetPilotIconButton(
                iconRes = R.drawable.ic_arrow_back,
                contentDescription = "Wróć",
                onClick = onBack,
                modifier = Modifier.background(
                    colors.surfaceContainerHigh,
                    CircleShape
                ),
                tint = colors.onSurface
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
                color = colors.onSurface
            )

            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
        }

        actions()

        if (onClose != null) {
            FleetPilotIconButton(
                R.drawable.ic_close,
                "Zamknij",
                onClose,
                Modifier.background(
                    colors.surfaceContainerHigh,
                    CircleShape
                ),
                tint = colors.onSurface
            )
        }
    }
}