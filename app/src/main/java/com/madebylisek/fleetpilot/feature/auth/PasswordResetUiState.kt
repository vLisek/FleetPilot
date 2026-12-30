package com.madebylisek.fleetpilot.feature.auth

data class PasswordResetUiState(
    val email: String = "",
    val emailError: String? = null,
    val requestError: String? = null,
    val isLoading: Boolean = false,
    val isSubmitted: Boolean = false
)