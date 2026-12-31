package com.madebylisek.fleetpilot.core.components

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.madebylisek.fleetpilot.R
import com.madebylisek.fleetpilot.core.theme.FleetPilotTheme

@Composable
fun FleetPilotPasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Hasło",
    supportingText: String? = null,
    errorMessage: String? = null,
    enabled: Boolean = true
) {
    var passwordVisible by remember {
        mutableStateOf(false)
    }

    FleetPilotTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        label = label,
        supportingText = supportingText,
        errorMessage = errorMessage,
        enabled = enabled,
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password
        ),
        visualTransformation = if (passwordVisible) {
            VisualTransformation.None
        } else {
            PasswordVisualTransformation()
        },
        leadingIcon = {
            Icon(
                painter = painterResource(R.drawable.ic_lock),
                contentDescription = null,
                tint = FleetPilotTheme.colors.onSurfaceVariant
            )
        },
        trailingIcon = {
            IconButton(
                enabled = enabled,
                onClick = {
                    passwordVisible = !passwordVisible
                }
            ) {
                Icon(
                    painter = painterResource(
                        if (passwordVisible) {
                            R.drawable.ic_visibility
                        } else {
                            R.drawable.ic_visibility_off
                        }
                    ),
                    contentDescription = if (passwordVisible) {
                        "Ukryj hasło"
                    } else {
                        "Pokaż hasło"
                    },
                    tint = FleetPilotTheme.colors.onSurfaceVariant
                )
            }
        }
    )
}