package com.madebylisek.fleetpilot.data.repository

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.madebylisek.fleetpilot.data.model.UserProfile
import com.madebylisek.fleetpilot.data.model.UserRole
import kotlinx.coroutines.tasks.await

data class OwnerProfileWriteResult(val role: UserRole, val created: Boolean)

class UserRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val users = firestore.collection("users")

    suspend fun getProfile(uid: String): UserProfile? {
        val snapshot = users.document(uid).get(Source.SERVER).await()
        check(!snapshot.metadata.hasPendingWrites())
        if (!snapshot.exists()) return null
        check(snapshot.contains("organizationId"))
        return snapshot.toUserProfile()
    }

    suspend fun updatePersonalData(
        uid: String,
        fullName: String,
        phoneNumber: String?
    ) {
        val normalizedName = fullName.trim()

        val normalizedPhone = phoneNumber
            ?.filterNot { it.isWhitespace() || it == '-' }
            ?.takeIf { it.isNotEmpty() }

        require(normalizedName.length in 1..100)

        require(
            normalizedPhone == null ||
                    normalizedPhone.matches(Regex("[+]?[0-9]{7,15}"))
        )

        users.document(uid).update(
            mapOf(
                "fullName" to normalizedName,
                "phoneNumber" to normalizedPhone
            )
        ).await()
    }

    suspend fun createOwnerProfileIfMissing(
        uid: String,
        fullName: String,
        email: String
    ): OwnerProfileWriteResult {
        val document = users.document(uid)
        return firestore.runTransaction { transaction ->
            val existingProfile = transaction.get(document)
            if (existingProfile.exists()) {
                OwnerProfileWriteResult(existingProfile.readRole(), created = false)
            } else {
                transaction.set(
                    document,
                    mapOf(
                        "fullName" to fullName,
                        "email" to email,
                        "role" to UserRole.OWNER.name,
                        "organizationId" to null,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "termsAcceptedAt" to FieldValue.serverTimestamp(),
                        "privacyAcknowledgedAt" to FieldValue.serverTimestamp()
                    )
                )
                OwnerProfileWriteResult(UserRole.OWNER, created = true)
            }
        }.await()
    }

    private fun DocumentSnapshot.toUserProfile() = UserProfile(
        uid = id,
        fullName = requireNotNull(getString("fullName")),
        email = requireNotNull(getString("email")),
        role = readRole(),
        organizationId = getString("organizationId"),
        createdAt = requireNotNull(getTimestamp("createdAt")),
        termsAcceptedAt = requireNotNull(getTimestamp("termsAcceptedAt")),
        privacyAcknowledgedAt = requireNotNull(getTimestamp("privacyAcknowledgedAt")),
        invitationCode = getString("invitationCode"),
        phoneNumber = getString("phoneNumber")
    )

    private fun DocumentSnapshot.readRole(): UserRole =
        UserRole.valueOf(requireNotNull(getString("role")))
}
