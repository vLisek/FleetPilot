package com.madebylisek.fleetpilot.data.repository

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Transaction
import com.madebylisek.fleetpilot.data.model.MAX_MILEAGE_KM
import com.madebylisek.fleetpilot.data.model.MileageRecord
import com.madebylisek.fleetpilot.data.model.MileageSource
import com.madebylisek.fleetpilot.data.model.mileageDate
import com.madebylisek.fleetpilot.data.model.todayForMileage
import java.time.LocalDate
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

internal class MileageChangedException : IllegalStateException()

internal class MileageRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private fun vehicle(organizationId: String, vehicleId: String) =
        firestore.collection("organizations").document(organizationId).collection("vehicles").document(vehicleId)

    fun observe(organizationId: String, vehicleId: String) = callbackFlow {
        val registration = vehicle(organizationId, vehicleId).collection("mileageRecords")
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                if (snapshot == null || snapshot.metadata.hasPendingWrites()) return@addSnapshotListener
                try {
                    trySend(snapshot.documents.map { it.toMileageRecord() })
                } catch (exception: Exception) {
                    close(exception)
                }
            }
        awaitClose { registration.remove() }
    }

    suspend fun append(
        organizationId: String,
        vehicleId: String,
        uid: String,
        operationId: String,
        sequence: Long,
        mileageKm: Long,
        date: LocalDate,
        note: String?
    ) {
        val vehicle = vehicle(organizationId, vehicleId)
        val record = vehicle.collection("mileageRecords").document(originalId(sequence))
        firestore.runTransaction { transaction ->
            val existing = transaction.get(record)
            if (existing.exists()) {
                if (existing.getString("operationId") != operationId || existing.getString("createdBy") != uid) {
                    throw MileageChangedException()
                }
                return@runTransaction Unit
            }
            val current = transaction.get(vehicle)
            if (current.getTimestamp("archivedAt") != null || current.lastSequence() + 1 != sequence ||
                mileageKm !in requireNotNull(current.getLong("currentMileageKm"))..MAX_MILEAGE_KM ||
                date < mileageDate(requireNotNull(current.getTimestamp("lastMileageAt"))) || date > todayForMileage()
            ) {
                throw MileageChangedException()
            }
            val fields = recordFields(uid, MileageSource.READING, sequence, mileageKm, date) + ("operationId" to operationId)
            transaction.set(record, if (note == null) fields else fields + ("note" to note))
            transaction.update(
                vehicle, mapOf(
                    "lastMileageSequence" to sequence,
                    "lastMileageAt" to Timestamp(date.toEpochDay() * 86_400L, 0),
                    "currentMileageKm" to mileageKm,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            Unit
        }.await()
    }

    suspend fun correct(
        organizationId: String,
        vehicleId: String,
        uid: String,
        operationId: String,
        source: MileageRecord,
        mileageKm: Long,
        reason: String
    ) {
        val vehicle = vehicle(organizationId, vehicleId)
        val record = vehicle.collection("mileageRecords").document("c-$operationId")
        val pointer = vehicle.collection("mileageCorrections").document(originalId(source.sequence))
        firestore.runTransaction { transaction ->
            val existing = transaction.get(record)
            if (existing.exists()) {
                check(existing.getString("createdBy") == uid && existing.getString("sourceId") == source.id)
                return@runTransaction Unit
            }
            val current = transaction.get(vehicle)
            val last = current.lastSequence()
            if (current.getTimestamp("archivedAt") != null || source.sequence !in 0..last) {
                throw MileageChangedException()
            }
            val effective = transaction.effectiveReading(vehicle, source.sequence)
            val minimum = if (source.sequence == 0L) 0 else
                transaction.effectiveReading(vehicle, source.sequence - 1).mileageKm
            val maximum = if (source.sequence == last) MAX_MILEAGE_KM else
                transaction.effectiveReading(vehicle, source.sequence + 1).mileageKm
            if (effective.id != source.id || mileageKm == effective.mileageKm || mileageKm !in minimum..maximum) {
                throw MileageChangedException()
            }

            transaction.set(record, recordFields(
                uid, MileageSource.CORRECTION, source.sequence, mileageKm, effective.readingDate
            ) + mapOf("sourceId" to effective.id, "reason" to reason))
            // The pointer is a projection for neighbour checks. Every reading stays immutable.
            transaction.set(pointer, mapOf("recordId" to record.id))
            if (source.sequence == last) {
                transaction.update(
                    vehicle, mapOf("currentMileageKm" to mileageKm, "updatedAt" to FieldValue.serverTimestamp())
                )
            }
            Unit
        }.await()
    }

    private fun Transaction.effectiveReading(vehicle: DocumentReference, sequence: Long): MileageRecord {
        val slot = originalId(sequence)
        val pointer = get(vehicle.collection("mileageCorrections").document(slot))
        val id = pointer.getString("recordId") ?: slot
        return get(vehicle.collection("mileageRecords").document(id)).toMileageRecord()
    }

    private fun recordFields(uid: String, source: MileageSource, sequence: Long, mileageKm: Long, date: LocalDate) = mapOf(
        "source" to source.name,
        "sequence" to sequence,
        "mileageKm" to mileageKm,
        "readingDate" to date.toString(),
        "createdBy" to uid,
        "createdAt" to FieldValue.serverTimestamp()
    )

    private fun DocumentSnapshot.lastSequence() = getLong("lastMileageSequence") ?: 0L
    private fun originalId(sequence: Long) = if (sequence == 0L) "initial" else "r$sequence"

    private fun DocumentSnapshot.toMileageRecord() = MileageRecord(
        id = id,
        sequence = if (id == "initial") 0 else requireNotNull(getLong("sequence")),
        mileageKm = requireNotNull(getLong("mileageKm")),
        readingDate = LocalDate.parse(requireNotNull(getString("readingDate"))),
        createdBy = requireNotNull(getString("createdBy")),
        createdAt = requireNotNull(getTimestamp("createdAt")),
        source = if (id == "initial") MileageSource.INITIAL else MileageSource.valueOf(requireNotNull(getString("source"))),
        sourceId = getString("sourceId"),
        reason = getString("reason"),
        note = getString("note")
    )
}
