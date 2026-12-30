package com.madebylisek.fleetpilot.core.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

private val FleetPilotLightColorScheme = lightColorScheme(
    primary = FleetPilotLightColors.primary,
    onPrimary = FleetPilotLightColors.onPrimary,
    primaryContainer = FleetPilotLightColors.primaryContainer,
    onPrimaryContainer = FleetPilotLightColors.onPrimaryContainer,

    secondary = FleetPilotLightColors.secondary,
    onSecondary = FleetPilotLightColors.onSecondary,
    secondaryContainer = FleetPilotLightColors.secondaryContainer,
    onSecondaryContainer = FleetPilotLightColors.onSecondaryContainer,

    background = FleetPilotLightColors.surface,
    onBackground = FleetPilotLightColors.onSurface,

    surface = FleetPilotLightColors.surface,
    onSurface = FleetPilotLightColors.onSurface,
    onSurfaceVariant = FleetPilotLightColors.onSurfaceVariant,
    surfaceVariant = FleetPilotLightColors.surfaceContainerHigh,

    surfaceDim = FleetPilotLightColors.surfaceDim,
    surfaceBright = FleetPilotLightColors.surfaceBright,
    surfaceContainerLowest = FleetPilotLightColors.surfaceContainerLowest,
    surfaceContainerLow = FleetPilotLightColors.surfaceContainerLow,
    surfaceContainer = FleetPilotLightColors.surfaceContainer,
    surfaceContainerHigh = FleetPilotLightColors.surfaceContainerHigh,
    surfaceContainerHighest = FleetPilotLightColors.surfaceContainerHighest,

    outline = FleetPilotLightColors.outline,
    outlineVariant = FleetPilotLightColors.outlineVariant,

    error = FleetPilotLightColors.error,
    onError = FleetPilotLightColors.onError,
    errorContainer = FleetPilotLightColors.errorContainer,
    onErrorContainer = FleetPilotLightColors.onErrorContainer,

    inverseSurface = FleetPilotLightColors.inverseSurface,
    inverseOnSurface = FleetPilotLightColors.inverseOnSurface,
    inversePrimary = FleetPilotLightColors.inversePrimary,

    surfaceTint = FleetPilotLightColors.primary,
    scrim = FleetPilotLightColors.scrim
)

private val FleetPilotDarkColorScheme = darkColorScheme(
    primary = FleetPilotDarkColors.primary,
    onPrimary = FleetPilotDarkColors.onPrimary,
    primaryContainer = FleetPilotDarkColors.primaryContainer,
    onPrimaryContainer = FleetPilotDarkColors.onPrimaryContainer,

    secondary = FleetPilotDarkColors.secondary,
    onSecondary = FleetPilotDarkColors.onSecondary,
    secondaryContainer = FleetPilotDarkColors.secondaryContainer,
    onSecondaryContainer = FleetPilotDarkColors.onSecondaryContainer,

    background = FleetPilotDarkColors.surface,
    onBackground = FleetPilotDarkColors.onSurface,

    surface = FleetPilotDarkColors.surface,
    onSurface = FleetPilotDarkColors.onSurface,
    onSurfaceVariant = FleetPilotDarkColors.onSurfaceVariant,
    surfaceVariant = FleetPilotDarkColors.surfaceContainerHigh,

    surfaceDim = FleetPilotDarkColors.surfaceDim,
    surfaceBright = FleetPilotDarkColors.surfaceBright,
    surfaceContainerLowest = FleetPilotDarkColors.surfaceContainerLowest,
    surfaceContainerLow = FleetPilotDarkColors.surfaceContainerLow,
    surfaceContainer = FleetPilotDarkColors.surfaceContainer,
    surfaceContainerHigh = FleetPilotDarkColors.surfaceContainerHigh,
    surfaceContainerHighest = FleetPilotDarkColors.surfaceContainerHighest,

    outline = FleetPilotDarkColors.outline,
    outlineVariant = FleetPilotDarkColors.outlineVariant,

    error = FleetPilotDarkColors.error,
    onError = FleetPilotDarkColors.onError,
    errorContainer = FleetPilotDarkColors.errorContainer,
    onErrorContainer = FleetPilotDarkColors.onErrorContainer,

    inverseSurface = FleetPilotDarkColors.inverseSurface,
    inverseOnSurface = FleetPilotDarkColors.inverseOnSurface,
    inversePrimary = FleetPilotDarkColors.inversePrimary,

    surfaceTint = FleetPilotDarkColors.primary,
    scrim = FleetPilotDarkColors.scrim
)

object FleetPilotTheme {
    val colors: FleetPilotColors
        @Composable
        @ReadOnlyComposable
        get() = LocalFleetPilotColors.current
}

@Composable
fun FleetPilotTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) {
        FleetPilotDarkColors
    } else {
        FleetPilotLightColors
    }

    val colorScheme = if (darkTheme) {
        FleetPilotDarkColorScheme
    } else {
        FleetPilotLightColorScheme
    }

    CompositionLocalProvider(
        LocalFleetPilotColors provides colors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}