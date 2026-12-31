package com.madebylisek.fleetpilot.data.model

import com.google.firebase.Timestamp

data class InvitationPreview(
    val code: String,
    val organizationName: String,
    val status: InvitationStatus,
    val expiresAt: Timestamp
)
