package com.madebylisek.fleetpilot.feature.auth

enum class OwnerRegistrationStep {
    CREATE_ACCOUNT,
    CHECK_PROFILE,
    SAVE_PROFILE,
    COMPLETE,
    ROLE_CONFLICT,
    SESSION_CHANGED
}

data class OwnerRegistrationUiState(
    val step: OwnerRegistrationStep = OwnerRegistrationStep.CREATE_ACCOUNT,
    val fullName: String = "",
    val email: String = "",
    val password: String = "",
    val termsAccepted: Boolean = false,
    val fullNameError: String? = null,
    val emailError: String? = null,
    val passwordError: String? = null,
    val termsError: String? = null,
    val requestError: String? = null,
    val isLoading: Boolean = false,
    val verification: OwnerVerificationEntry? = null
)

data class OwnerVerificationEntry(val uid: String, val sendAutomatically: Boolean)
