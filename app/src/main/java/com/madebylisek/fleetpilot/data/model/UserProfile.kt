package com.madebylisek.fleetpilot.data.model

import com.google.firebase.Timestamp

enum class UserRole {
    OWNER,
    DRIVER
}

data class UserProfile(
    val uid: String,
    val fullName: String,
    val email: String,
    val role: UserRole,
    val organizationId: String?,
    val createdAt: Timestamp,
    val termsAcceptedAt: Timestamp,
    val privacyAcknowledgedAt: Timestamp,
    val invitationCode: String? = null,
    val phoneNumber: String? = null
)