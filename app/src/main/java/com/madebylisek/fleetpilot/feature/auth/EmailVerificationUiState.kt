package com.madebylisek.fleetpilot.feature.auth

enum class EmailVerificationAction {
    CHECK,
    SEND
}

data class EmailVerificationUiState(
    val email: String? = null,
    val emailSent: Boolean = false,
    val isVerified: Boolean = false,
    val sessionUnavailable: Boolean = false,
    val pendingAction: EmailVerificationAction? = null,
    val resendSeconds: Int = 0,
    val message: String? = null,
    val error: String? = null
)
