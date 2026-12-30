package com.madebylisek.fleetpilot.core.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class FleetPilotColors(
    // Brand
    val brandSymbol: Color,
    val brandWordmark: Color,

    // Primary
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,

    // Secondary
    val secondary: Color,
    val onSecondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,

    // Surface
    val surface: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val surfaceDim: Color,
    val surfaceBright: Color,
    val surfaceContainerLowest: Color,
    val surfaceContainerLow: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val surfaceContainerHighest: Color,

    // Outline
    val outline: Color,
    val outlineVariant: Color,

    // Success
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,

    // Warning
    val warning: Color,
    val onWarning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,

    // Error
    val error: Color,
    val onError: Color,
    val errorContainer: Color,
    val onErrorContainer: Color,

    // Info
    val info: Color,
    val onInfo: Color,
    val infoContainer: Color,
    val onInfoContainer: Color,

    // Inverse
    val inverseSurface: Color,
    val inverseOnSurface: Color,
    val inversePrimary: Color,

    // System
    val scrim: Color,
    val shadow: Color
)

val FleetPilotLightColors = FleetPilotColors(
    // Brand
    brandSymbol = Amber700,
    brandWordmark = Graphite900,

    // Primary
    primary = Amber700,
    onPrimary = BaseWhite,
    primaryContainer = Amber100,
    onPrimaryContainer = Amber800,

    // Secondary
    secondary = Graphite700,
    onSecondary = BaseWhite,
    secondaryContainer = Graphite200,
    onSecondaryContainer = Graphite800,

    // Surface
    surface = Graphite50,
    onSurface = Graphite900,
    onSurfaceVariant = Graphite600,
    surfaceDim = Graphite300,
    surfaceBright = Graphite50,
    surfaceContainerLowest = BaseWhite,
    surfaceContainerLow = Graphite50,
    surfaceContainer = Graphite100,
    surfaceContainerHigh = Graphite200,
    surfaceContainerHighest = Graphite300,

    // Outline
    outline = Graphite500,
    outlineVariant = Graphite300,

    // Success
    success = Green700,
    onSuccess = BaseWhite,
    successContainer = Green100,
    onSuccessContainer = Green900,

    // Warning
    warning = Yellow700,
    onWarning = BaseWhite,
    warningContainer = Yellow100,
    onWarningContainer = Yellow900,

    // Error
    error = Red700,
    onError = BaseWhite,
    errorContainer = Red100,
    onErrorContainer = Red900,

    // Info
    info = Blue700,
    onInfo = BaseWhite,
    infoContainer = Blue100,
    onInfoContainer = Blue900,

    // Inverse
    inverseSurface = Graphite800,
    inverseOnSurface = Graphite100,
    inversePrimary = Amber300,

    // System
    scrim = BaseBlack,
    shadow = BaseBlack
)

val FleetPilotDarkColors = FleetPilotColors(
    // Brand
    brandSymbol = Amber300,
    brandWordmark = Graphite100,

    // Primary
    primary = Amber300,
    onPrimary = Graphite900,
    primaryContainer = Amber800,
    onPrimaryContainer = Amber200,

    // Secondary
    secondary = Graphite300,
    onSecondary = Graphite900,
    secondaryContainer = Graphite700,
    onSecondaryContainer = Graphite100,

    // Surface
    surface = Graphite900,
    onSurface = Graphite100,
    onSurfaceVariant = Graphite300,
    surfaceDim = Graphite900,
    surfaceBright = Graphite700,
    surfaceContainerLowest = Graphite950,
    surfaceContainerLow = Graphite900,
    surfaceContainer = Graphite800,
    surfaceContainerHigh = Graphite700,
    surfaceContainerHighest = Graphite600,

    // Outline
    outline = Graphite400,
    outlineVariant = Graphite700,

    // Success
    success = Green400,
    onSuccess = Green950,
    successContainer = Green950,
    onSuccessContainer = Green300,

    // Warning
    warning = Yellow400,
    onWarning = Yellow950,
    warningContainer = Yellow950,
    onWarningContainer = Yellow300,

    // Error
    error = Red400,
    onError = Red950,
    errorContainer = Red950,
    onErrorContainer = Red300,

    // Info
    info = Blue400,
    onInfo = Blue950,
    infoContainer = Blue950,
    onInfoContainer = Blue300,

    // Inverse
    inverseSurface = Graphite100,
    inverseOnSurface = Graphite900,
    inversePrimary = Amber700,

    // System
    scrim = BaseBlack,
    shadow = BaseBlack
)

internal val LocalFleetPilotColors =
    staticCompositionLocalOf { FleetPilotDarkColors }