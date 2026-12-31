package com.madebylisek.fleetpilot.feature.auth

enum class DriverOnboardingStep {
    INVITATION,
    REGISTRATION,
    ACCEPTANCE,
    COMPLETE
}

data class DriverVerificationRequest(val uid: String, val sendAutomatically: Boolean)

data class DriverOnboardingUiState(
    val step: DriverOnboardingStep = DriverOnboardingStep.INVITATION,
    val code: String = "",
    val organizationName: String? = null,
    val fullName: String = "",
    val email: String = "",
    val accountEmail: String? = null,
    val password: String = "",
    val termsAccepted: Boolean = false,
    val nameError: String? = null,
    val emailError: String? = null,
    val passwordError: String? = null,
    val termsError: String? = null,
    val error: String? = null,
    val isLoading: Boolean = false,
    val verification: DriverVerificationRequest? = null
)
