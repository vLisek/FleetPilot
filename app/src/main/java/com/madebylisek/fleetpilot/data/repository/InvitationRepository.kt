package com.madebylisek.fleetpilot.data.repository

import android.util.Patterns
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.madebylisek.fleetpilot.data.model.Invitation
import com.madebylisek.fleetpilot.data.model.InvitationPreview
import com.madebylisek.fleetpilot.data.model.InvitationStatus
import com.madebylisek.fleetpilot.data.model.UserRole
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom
import java.util.concurrent.TimeUnit

enum class InvitationAcceptance {
    ACCEPTED,
    UNAVAILABLE,
    PROFILE_EXISTS
}

class InvitationRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val authRepository: AuthRepository = AuthRepository(),
    private val organizationRepository: OrganizationRepository = OrganizationRepository(firestore)
) {
    private val invitations = firestore.collection("invitations")
    private val previews = firestore.collection("invitationPreviews")
    private val secureRandom = SecureRandom()

    suspend fun createInvitation(email: String): Invitation {
        val recipientEmail = email.trim()
        require(recipientEmail.length <= 254 && Patterns.EMAIL_ADDRESS.matcher(recipientEmail).matches())

        val owner = checkNotNull(authRepository.currentUser)
        check(owner.isEmailVerified)
        val organization = checkNotNull(organizationRepository.getForOwner(owner.uid))
        check(authRepository.currentUser?.uid == owner.uid)

        val code = generateCode()
        val createdAt = Timestamp.now()
        val expiresAt = Timestamp(createdAt.seconds + VALIDITY_SECONDS, createdAt.nanoseconds)
        val invitation = Invitation(
            code = code,
            organizationId = organization.id,
            email = recipientEmail,
            role = UserRole.DRIVER,
            status = InvitationStatus.PENDING,
            createdBy = owner.uid,
            createdAt = createdAt,
            expiresAt = expiresAt,
            acceptedAt = null,
            acceptedBy = null
        )

        // Rules reject these PENDING writes if either document already exists.
        firestore.batch()
            .set(
                invitations.document(code),
                mapOf(
                    "organizationId" to invitation.organizationId,
                    "email" to invitation.email,
                    "role" to invitation.role.name,
                    "status" to invitation.status.name,
                    "createdBy" to invitation.createdBy,
                    "createdAt" to invitation.createdAt,
                    "expiresAt" to invitation.expiresAt,
                    "acceptedAt" to invitation.acceptedAt,
                    "acceptedBy" to invitation.acceptedBy
                )
            )
            .set(
                previews.document(code),
                mapOf(
                    "organizationName" to organization.name,
                    "status" to invitation.status.name,
                    "expiresAt" to invitation.expiresAt
                )
            )
            .commit()
            .await()

        return invitation
    }

    suspend fun revokeInvitation(code: String) {
        requireValidCode(code)
        val owner = checkNotNull(authRepository.currentUser)
        check(owner.isEmailVerified)
        val organization = checkNotNull(organizationRepository.getForOwner(owner.uid))
        val invitation = invitations.document(code)
        val preview = previews.document(code)

        firestore.runTransaction<Unit> { transaction ->
            val document = transaction.get(invitation)
            check(document.getString("organizationId") == organization.id)
            when (document.readStatus()) {
                InvitationStatus.PENDING -> {
                    transaction.update(invitation, "status", InvitationStatus.REVOKED.name)
                    transaction.update(preview, "status", InvitationStatus.REVOKED.name)
                }
                InvitationStatus.REVOKED -> Unit
                InvitationStatus.ACCEPTED -> throw IllegalStateException("Invitation has already been accepted.")
            }
            Unit
        }.await()
    }

    suspend fun acceptInvitation(code: String, uid: String, fullName: String): InvitationAcceptance {
        requireValidCode(code)
        val name = fullName.trim()
        require(name.codePointCount(0, name.length) in 1..100)
        val user = checkNotNull(authRepository.currentUser)
        check(user.uid == uid && user.isEmailVerified)
        val email = checkNotNull(user.email)
        val profile = firestore.collection("users").document(uid)
        val invitation = invitations.document(code)
        val preview = previews.document(code)

        return firestore.runTransaction { transaction ->
            val document = transaction.get(invitation)
            if (!document.exists() || document.getString("email") != email ||
                document.getString("role") != UserRole.DRIVER.name
            ) {
                return@runTransaction InvitationAcceptance.UNAVAILABLE
            }
            val status = document.readStatus()
            val organizationId = requireNotNull(document.getString("organizationId"))
            val existingProfile = transaction.get(profile)
            if (existingProfile.exists()) {
                val alreadyAccepted = status == InvitationStatus.ACCEPTED &&
                    document.getString("acceptedBy") == uid &&
                    existingProfile.getString("role") == UserRole.DRIVER.name &&
                    existingProfile.getString("organizationId") == organizationId &&
                    existingProfile.getString("invitationCode") == code
                return@runTransaction if (alreadyAccepted) InvitationAcceptance.ACCEPTED
                    else InvitationAcceptance.PROFILE_EXISTS
            }
            if (status != InvitationStatus.PENDING ||
                requireNotNull(document.getTimestamp("expiresAt")) <= Timestamp.now()
            ) {
                return@runTransaction InvitationAcceptance.UNAVAILABLE
            }

            transaction.set(
                profile,
                mapOf(
                    "fullName" to name,
                    "email" to email,
                    "role" to UserRole.DRIVER.name,
                    "organizationId" to organizationId,
                    "invitationCode" to code,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "termsAcceptedAt" to FieldValue.serverTimestamp(),
                    "privacyAcknowledgedAt" to FieldValue.serverTimestamp()
                )
            )
            transaction.update(
                invitation,
                mapOf(
                    "status" to InvitationStatus.ACCEPTED.name,
                    "acceptedAt" to FieldValue.serverTimestamp(),
                    "acceptedBy" to uid
                )
            )
            transaction.update(preview, "status", InvitationStatus.ACCEPTED.name)
            InvitationAcceptance.ACCEPTED
        }.await()
    }

    suspend fun getInvitation(code: String): Invitation {
        requireValidCode(code)
        val document = invitations.document(code).get(Source.SERVER).await()
        check(document.exists() && !document.metadata.hasPendingWrites())
        return Invitation(
            code = document.id,
            organizationId = requireNotNull(document.getString("organizationId")),
            email = requireNotNull(document.getString("email")),
            role = UserRole.valueOf(requireNotNull(document.getString("role"))),
            status = document.readStatus(),
            createdBy = requireNotNull(document.getString("createdBy")),
            createdAt = requireNotNull(document.getTimestamp("createdAt")),
            expiresAt = requireNotNull(document.getTimestamp("expiresAt")),
            acceptedAt = document.getTimestamp("acceptedAt"),
            acceptedBy = document.getString("acceptedBy")
        )
    }

    suspend fun getPreview(code: String): InvitationPreview {
        requireValidCode(code)
        val document = previews.document(code).get(Source.SERVER).await()
        check(document.exists() && !document.metadata.hasPendingWrites())
        return InvitationPreview(
            code = document.id,
            organizationName = requireNotNull(document.getString("organizationName")),
            status = document.readStatus(),
            expiresAt = requireNotNull(document.getTimestamp("expiresAt"))
        )
    }

    private fun generateCode(): String {
        val bytes = ByteArray(16)
        secureRandom.nextBytes(bytes)
        return bytes.joinToString("") { (it.toInt() and 0xff).toString(16).padStart(2, '0') }
    }

    private fun requireValidCode(code: String) {
        require(CODE_PATTERN.matches(code))
    }

    private fun DocumentSnapshot.readStatus(): InvitationStatus =
        InvitationStatus.valueOf(requireNotNull(getString("status")))

    companion object {
        fun normalizeCode(input: String): String? =
            input.trim().lowercase().takeIf(CODE_PATTERN::matches)

        private val CODE_PATTERN = Regex("[0-9a-f]{32}")
        private val VALIDITY_SECONDS = TimeUnit.DAYS.toSeconds(7)
    }
}
