package com.madebylisek.fleetpilot.core.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.madebylisek.fleetpilot.R
import com.madebylisek.fleetpilot.core.theme.FleetPilotTheme

@Composable
fun FleetPilotSelector(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    error: String? = null,
    onClick: () -> Unit
) {
    val colors = FleetPilotTheme.colors

    val borderColor = when {
        error != null -> colors.error
        !enabled -> colors.outline.copy(alpha = 0.38f)
        else -> colors.outline
    }

    FleetPilotFieldLayout(
        label = label,
        modifier = modifier,
        enabled = enabled,
        errorMessage = error
    ) {
        Surface(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier
                .fillMaxWidth()
                .semantics {
                    role = Role.Button
                    error?.let { this.error(it) }
                },
            shape = RoundedCornerShape(8.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, borderColor)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = value,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (enabled) {
                        colors.onSurface
                    } else {
                        colors.onSurface.copy(alpha = 0.38f)
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Icon(
                    painter = painterResource(R.drawable.ic_chevron_right),
                    contentDescription = null,
                    modifier = Modifier
                        .size(24.dp)
                        .rotate(90f),
                    tint = if (enabled) {
                        colors.onSurfaceVariant
                    } else {
                        colors.onSurfaceVariant.copy(alpha = 0.38f)
                    }
                )
            }
        }
    }
}