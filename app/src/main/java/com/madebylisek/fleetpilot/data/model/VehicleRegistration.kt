package com.madebylisek.fleetpilot.data.model

import java.util.Locale

internal const val MAX_REGISTRATION_LENGTH = 15
internal const val REGISTRATION_CONFLICT = "Pojazd o tym numerze rejestracyjnym jest już w aktywnej flocie."

private val polishPlate = Regex("([A-Z]{2,3})([0-9][A-Z0-9]*)")
private val supportedPlate = Regex("[A-Z0-9]([A-Z0-9 -]{0,13}[A-Z0-9])?")

internal fun registrationKey(value: String): String =
    value.uppercase(Locale.ROOT).filter { it in 'A'..'Z' || it in '0'..'9' }

internal fun validRegistration(value: String): Boolean = supportedPlate.matches(value)

internal fun sanitizeRegistration(value: String): String =
    value.uppercase(Locale.ROOT)
        .filter { it in 'A'..'Z' || it in '0'..'9' || it == ' ' || it == '-' }
        .trimStart(' ', '-').take(MAX_REGISTRATION_LENGTH)

internal fun spacePolishRegistration(value: String): String {
    val match = polishPlate.matchEntire(value) ?: return value
    if (value.length >= MAX_REGISTRATION_LENGTH) return value
    return "${match.groupValues[1]} ${match.groupValues[2]}"
}
