package com.madebylisek.fleetpilot.data.model

import com.google.firebase.Timestamp

enum class InvitationStatus {
    PENDING,
    ACCEPTED,
    REVOKED
}

data class Invitation(
    val code: String,
    val organizationId: String,
    val email: String,
    val role: UserRole,
    val status: InvitationStatus,
    val createdBy: String,
    val createdAt: Timestamp,
    val expiresAt: Timestamp,
    val acceptedAt: Timestamp?,
    val acceptedBy: String?
)
