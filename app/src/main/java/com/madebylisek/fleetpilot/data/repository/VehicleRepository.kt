package com.madebylisek.fleetpilot.data.repository

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Source
import com.madebylisek.fleetpilot.data.model.FuelType
import com.madebylisek.fleetpilot.data.model.Transmission
import com.madebylisek.fleetpilot.data.model.Vehicle
import com.madebylisek.fleetpilot.data.model.VehicleArchiveReason
import com.madebylisek.fleetpilot.data.model.VehicleData
import com.madebylisek.fleetpilot.data.model.VehicleInformation
import com.madebylisek.fleetpilot.data.model.VehicleStatus
import com.madebylisek.fleetpilot.data.model.VehicleType
import java.time.LocalDate
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class VehicleRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private fun vehicles(organizationId: String) =
        firestore.collection("organizations").document(organizationId).collection("vehicles")

    fun observeVehicles(organizationId: String) = callbackFlow {
        val registration = vehicles(organizationId).addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            if (snapshot == null || snapshot.metadata.hasPendingWrites()) return@addSnapshotListener
            try {
                trySend(snapshot.documents.map { it.toVehicle() })
            } catch (exception: Exception) {
                close(exception)
            }
        }
        awaitClose { registration.remove() }
    }

    suspend fun getActive(organizationId: String, id: String): Vehicle {
        val document = vehicles(organizationId).document(id).get(Source.SERVER).await()
        check(document.exists() && document.get("archivedAt") == null)
        return document.toVehicle()
    }

    suspend fun create(
        organizationId: String,
        id: String,
        uid: String,
        data: VehicleData,
        status: VehicleStatus,
        mileageKm: Long,
        readingDate: LocalDate,
        information: VehicleInformation
    ) {
        val vehicle = vehicles(organizationId).document(id)
        val initialReading = vehicle.collection("mileageRecords").document("initial")
        firestore.runTransaction { transaction ->
            val existing = transaction.get(vehicle)
            if (existing.exists()) {
                // A retry after a lost response must resolve to the original vehicle.
                check(existing.getString("createdBy") == uid && transaction.get(initialReading).exists())
            } else {
                transaction.set(
                    vehicle,
                    data.fields().filterValues { it != null } + mapOf(
                        "status" to status.name,
                        "currentMileageKm" to mileageKm,
                        "lastMileageAt" to Timestamp(readingDate.toEpochDay() * 86_400L, 0),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                        "createdBy" to uid,
                        "archivedAt" to null
                    ) + information.fields()
                )
                transaction.set(
                    initialReading,
                    mapOf(
                        "mileageKm" to mileageKm,
                        "readingDate" to readingDate.toString(),
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }.await()
    }

    suspend fun update(organizationId: String, id: String, data: VehicleData, original: VehicleData) {
        val previous = original.fields()
        val changes = data.fields().filter { (key, value) -> previous[key] != value }
        if (changes.isEmpty()) return
        val updates = changes.mapValues { (_, value) -> value ?: FieldValue.delete() }
        updateVehicle(organizationId, id, updates) { it.getTimestamp("archivedAt") == null }
    }

    suspend fun changeStatus(
        organizationId: String,
        original: Vehicle,
        status: VehicleStatus,
        reason: String,
        note: String?,
        expectedAvailableOn: LocalDate?
    ) = updateVehicle(
        organizationId, original.id,
        mapOf(
            "status" to status.name,
            "statusReason" to reason,
            "statusNote" to (note ?: FieldValue.delete()),
            "statusChangedAt" to FieldValue.serverTimestamp(),
            "expectedAvailableOn" to (expectedAvailableOn?.toString() ?: FieldValue.delete())
        )
    ) { current ->
        current.getTimestamp("archivedAt") == null &&
            current.getString("status") == original.status.name &&
            current.getTimestamp("statusChangedAt") == original.statusChangedAt &&
            status != original.status
    }

    suspend fun archive(
        organizationId: String,
        id: String,
        reason: VehicleArchiveReason,
        note: String?,
        archivedOn: LocalDate
    ) = updateVehicle(
        organizationId, id,
        mapOf(
            "archivedAt" to FieldValue.serverTimestamp(),
            "archivedOn" to archivedOn.toString(),
            "archiveReason" to reason.name,
            "archiveNote" to (note ?: FieldValue.delete())
        )
    ) { it.getTimestamp("archivedAt") == null }

    suspend fun restore(organizationId: String, original: Vehicle) = updateVehicle(
        organizationId, original.id,
        listOf("archivedAt", "archivedOn", "archiveReason", "archiveNote").associateWith { FieldValue.delete() }
    ) { original.archivedAt != null && it.getTimestamp("archivedAt") == original.archivedAt }

    private suspend fun updateVehicle(
        organizationId: String,
        id: String,
        fields: Map<String, Any>,
        canUpdate: (DocumentSnapshot) -> Boolean
    ) {
        val vehicle = vehicles(organizationId).document(id)
        firestore.runTransaction { transaction ->
            val current = transaction.get(vehicle)
            check(current.exists() && canUpdate(current))
            transaction.update(vehicle, fields + ("updatedAt" to FieldValue.serverTimestamp()))
        }.await()
    }

    private fun VehicleData.fields(): Map<String, Any?> = mapOf(
        "brand" to brand,
        "model" to model,
        "registrationNumber" to registrationNumber,
        "productionYear" to productionYear,
        "vehicleType" to vehicleType.name,
        "fuelType" to fuelType.name,
        "customName" to customName,
        "vin" to vin,
        "engineCapacityCc" to engineCapacityCc,
        "enginePowerHp" to enginePowerHp,
        "transmission" to transmission?.name,
        "tankCapacityLiters" to tankCapacityLiters
    )

    private fun VehicleInformation.fields() = mapOf(
        "ocExpiresOn" to ocExpiresOn?.toString(),
        "acExpiresOn" to acExpiresOn?.toString(),
        "inspectionExpiresOn" to inspectionExpiresOn?.toString(),
        "serviceIntervalKm" to serviceIntervalKm,
        "serviceIntervalMonths" to serviceIntervalMonths,
        "purchaseDate" to purchaseDate?.toString(),
        "purchasePriceGrosz" to purchasePriceGrosz,
        "notes" to notes
    ).filterValues { it != null }

    private fun DocumentSnapshot.toVehicle(): Vehicle {
        fun requiredString(field: String) = requireNotNull(getString(field))
        fun date(field: String) = getString(field)?.let(LocalDate::parse)
        return Vehicle(
            id = id,
            data = VehicleData(
                brand = requiredString("brand"),
                model = requiredString("model"),
                registrationNumber = requiredString("registrationNumber"),
                productionYear = requireNotNull(getLong("productionYear")).toInt(),
                vehicleType = VehicleType.valueOf(requiredString("vehicleType")),
                fuelType = FuelType.valueOf(requiredString("fuelType")),
                customName = getString("customName"),
                vin = getString("vin"),
                engineCapacityCc = getLong("engineCapacityCc"),
                enginePowerHp = getLong("enginePowerHp"),
                transmission = getString("transmission")?.let(Transmission::valueOf),
                tankCapacityLiters = getLong("tankCapacityLiters")
            ),
            status = VehicleStatus.valueOf(requiredString("status")),
            currentMileageKm = requireNotNull(getLong("currentMileageKm")),
            lastMileageAt = requireNotNull(getTimestamp("lastMileageAt")),
            createdAt = requireNotNull(getTimestamp("createdAt")),
            updatedAt = requireNotNull(getTimestamp("updatedAt")),
            createdBy = requiredString("createdBy"),
            information = VehicleInformation(
                ocExpiresOn = date("ocExpiresOn"),
                acExpiresOn = date("acExpiresOn"),
                inspectionExpiresOn = date("inspectionExpiresOn"),
                serviceIntervalKm = getLong("serviceIntervalKm"),
                serviceIntervalMonths = getLong("serviceIntervalMonths"),
                purchaseDate = date("purchaseDate"),
                purchasePriceGrosz = getLong("purchasePriceGrosz"),
                notes = getString("notes")
            ),
            photoPath = getString("photoPath"),
            archivedAt = getTimestamp("archivedAt"),
            statusReason = getString("statusReason"),
            statusNote = getString("statusNote"),
            statusChangedAt = getTimestamp("statusChangedAt"),
            expectedAvailableOn = date("expectedAvailableOn"),
            archiveReason = getString("archiveReason")?.let(VehicleArchiveReason::valueOf),
            archiveNote = getString("archiveNote"),
            archivedOn = date("archivedOn")
        )
    }
}
