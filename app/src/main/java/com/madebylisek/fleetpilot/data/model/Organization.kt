package com.madebylisek.fleetpilot.data.model

import com.google.firebase.Timestamp

data class Organization(
    val id: String,
    val name: String,
    val nip: String?,
    val ownerId: String,
    val createdAt: Timestamp
)
