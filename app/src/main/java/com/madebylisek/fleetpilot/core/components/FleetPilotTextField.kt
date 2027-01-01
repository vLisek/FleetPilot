package com.madebylisek.fleetpilot.core.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.madebylisek.fleetpilot.core.theme.FleetPilotTheme
import kotlinx.coroutines.launch

@Composable
fun FleetPilotTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    supportingText: String? = null,
    errorMessage: String? = null,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    FleetPilotFieldLayout(
        label = label,
        modifier = modifier,
        enabled = enabled,
        errorMessage = errorMessage,
        supportingText = supportingText
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = fieldModifier(),
            placeholder = placeholder?.let {
                { Text(it) }
            },
            enabled = enabled,
            readOnly = readOnly,
            isError = errorMessage != null,
            singleLine = singleLine,
            keyboardOptions = keyboardOptions,
            visualTransformation = visualTransformation,
            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,
            textStyle = MaterialTheme.typography.bodyLarge,
            shape = RoundedCornerShape(8.dp),
            colors = fleetPilotFieldColors()
        )
    }
}

@Composable
fun FleetPilotTextField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    errorMessage: String? = null,
    enabled: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default
) {
    FleetPilotFieldLayout(
        label = label,
        modifier = modifier,
        enabled = enabled,
        errorMessage = errorMessage
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = fieldModifier(),
            placeholder = placeholder?.let {
                { Text(it) }
            },
            enabled = enabled,
            isError = errorMessage != null,
            singleLine = true,
            keyboardOptions = keyboardOptions,
            textStyle = MaterialTheme.typography.bodyLarge,
            shape = RoundedCornerShape(8.dp),
            colors = fleetPilotFieldColors()
        )
    }
}

@Composable
internal fun FleetPilotFieldLayout(
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    errorMessage: String? = null,
    supportingText: String? = null,
    content: @Composable () -> Unit
) {
    val colors = FleetPilotTheme.colors

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = when {
                errorMessage != null -> colors.error
                !enabled -> colors.onSurfaceVariant.copy(alpha = 0.38f)
                else -> colors.onSurfaceVariant
            }
        )

        content()

        val message = errorMessage ?: supportingText

        if (message != null) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = if (errorMessage != null) {
                    colors.error
                } else {
                    colors.onSurfaceVariant
                }
            )
        }
    }
}

@Composable
private fun fieldModifier(): Modifier {
    val requester = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()

    return Modifier
        .fillMaxWidth()
        .heightIn(min = 56.dp)
        .bringIntoViewRequester(requester)
        .onFocusChanged {
            if (it.isFocused) {
                scope.launch {
                    requester.bringIntoView()
                }
            }
        }
}

@Composable
private fun fleetPilotFieldColors() =
    FleetPilotTheme.colors.let { colors ->
        OutlinedTextFieldDefaults.colors(
            focusedTextColor = colors.onSurface,
            unfocusedTextColor = colors.onSurface,
            focusedBorderColor = colors.primary,
            unfocusedBorderColor = colors.outline,
            focusedPlaceholderColor = colors.onSurfaceVariant,
            unfocusedPlaceholderColor = colors.onSurfaceVariant,
            cursorColor = colors.primary,
            errorBorderColor = colors.error,
            errorCursorColor = colors.error,
            disabledBorderColor = colors.outline.copy(alpha = 0.38f),
            disabledTextColor = colors.onSurface.copy(alpha = 0.38f)
        )
    }