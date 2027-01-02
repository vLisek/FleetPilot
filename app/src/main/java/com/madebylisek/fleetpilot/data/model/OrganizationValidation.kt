package com.madebylisek.fleetpilot.data.model

internal object OrganizationValidation {
    private val nipWeights = listOf(6, 5, 7, 2, 3, 4, 5, 6, 7)

    fun normalizeName(value: String): String = value.trim()

    fun normalizeNip(value: String): String? = value.trim()
        .takeIf { it.isNotEmpty() }
        ?.filterNot { it.isWhitespace() || it == '-' }

    fun nameError(name: String): String? = when {
        name.isEmpty() -> "Wprowadź nazwę organizacji."
        name.codePointCount(0, name.length) > 100 -> "Nazwa może mieć najwyżej 100 znaków."
        else -> null
    }

    fun nipError(nip: String?): String? = when {
        nip == null -> null
        nip.length != 10 || nip.any { it !in '0'..'9' } -> "NIP musi składać się z 10 cyfr."
        nipWeights.mapIndexed { index, weight -> nip[index].digitToInt() * weight }.sum() % 11 != nip.last().digitToInt() ->
            "Sprawdź cyfrę kontrolną NIP-u."
        else -> null
    }
}
