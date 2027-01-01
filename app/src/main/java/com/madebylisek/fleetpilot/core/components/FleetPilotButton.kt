package com.madebylisek.fleetpilot.core.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.madebylisek.fleetpilot.core.theme.FleetPilotTheme

enum class FleetPilotButtonVariant {
    PRIMARY,
    DESTRUCTIVE,
    TEXT
}

@Composable
fun FleetPilotButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: FleetPilotButtonVariant = FleetPilotButtonVariant.PRIMARY,
    enabled: Boolean = true,
    loading: Boolean = false
) {
    val colors = FleetPilotTheme.colors

    val buttonModifier = modifier.heightIn(min = 48.dp)

    when (variant) {
        FleetPilotButtonVariant.PRIMARY, FleetPilotButtonVariant.DESTRUCTIVE -> {
            val destructive = variant == FleetPilotButtonVariant.DESTRUCTIVE
            val container = if (destructive) colors.error else colors.primary
            val content = if (destructive) colors.onError else colors.onPrimary
            Button(
                onClick = onClick,
                modifier = buttonModifier,
                enabled = enabled && !loading,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = container,
                    contentColor = content
                )
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = content,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }

        FleetPilotButtonVariant.TEXT -> {
            TextButton(
                onClick = onClick,
                modifier = buttonModifier,
                enabled = enabled && !loading,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = colors.primary
                )
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = colors.primary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}