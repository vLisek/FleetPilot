package com.madebylisek.fleetpilot.data.repository

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.madebylisek.fleetpilot.data.model.Organization
import com.madebylisek.fleetpilot.data.model.OrganizationValidation
import com.madebylisek.fleetpilot.data.model.UserRole
import kotlinx.coroutines.tasks.await

class OrganizationRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val users = firestore.collection("users")
    private val organizations = firestore.collection("organizations")

    suspend fun getForOwner(ownerId: String): Organization? {
        val profile = users.document(ownerId).get(Source.SERVER).await()
        check(!profile.metadata.hasPendingWrites())
        val organizationId = profile.ownerOrganizationId() ?: return null
        return getOwnedOrganization(organizationId, ownerId)
    }

    suspend fun createOrGetForOwner(ownerId: String, name: String, nip: String?): Organization {
        val profile = users.document(ownerId)
        val newOrganization = organizations.document()

        val organizationId = firestore.runTransaction { transaction ->
            val existingId = transaction.get(profile).ownerOrganizationId()
            if (existingId != null) {
                existingId
            } else {
                transaction.set(
                    newOrganization,
                    mapOf(
                        "name" to name,
                        "nip" to nip,
                        "ownerId" to ownerId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                transaction.update(profile, "organizationId", newOrganization.id)
                newOrganization.id
            }
        }.await()

        return getOwnedOrganization(organizationId, ownerId)
    }

    suspend fun updateOrganizationDetails(
        organizationId: String,
        ownerId: String,
        name: String,
        nip: String?
    ) {
        require(name == OrganizationValidation.normalizeName(name))
        require(OrganizationValidation.nameError(name) == null)
        require(OrganizationValidation.nipError(nip) == null)

        val document = organizations.document(organizationId)
        firestore.runTransaction { transaction ->
            val current = transaction.get(document)
            check(current.exists() && current.getString("ownerId") == ownerId)
            transaction.update(document, mapOf("name" to name, "nip" to nip))
        }.await()
    }

    private fun DocumentSnapshot.ownerOrganizationId(): String? {
        check(exists() && getString("role") == UserRole.OWNER.name && contains("organizationId"))
        return getString("organizationId")
    }

    private suspend fun getOwnedOrganization(id: String, ownerId: String): Organization =
        getOrganization(id).also { check(it.ownerId == ownerId) }

    suspend fun getOrganization(id: String): Organization {
        val document = organizations.document(id).get(Source.SERVER).await()
        check(document.exists() && !document.metadata.hasPendingWrites())
        return Organization(
            id = document.id,
            name = requireNotNull(document.getString("name")),
            nip = document.getString("nip"),
            ownerId = requireNotNull(document.getString("ownerId")),
            createdAt = requireNotNull(document.getTimestamp("createdAt"))
        )
    }
}
