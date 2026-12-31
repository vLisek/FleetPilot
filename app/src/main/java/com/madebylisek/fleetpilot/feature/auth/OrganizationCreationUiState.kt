package com.madebylisek.fleetpilot.feature.auth

import com.madebylisek.fleetpilot.data.model.Organization

data class OrganizationCreationUiState(
    val name: String = "",
    val nip: String = "",
    val nameError: String? = null,
    val nipError: String? = null,
    val requestError: String? = null,
    val isLoading: Boolean = true,
    val canCreate: Boolean = false,
    val organization: Organization? = null
)
