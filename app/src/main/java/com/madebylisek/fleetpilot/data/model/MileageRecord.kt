package com.madebylisek.fleetpilot.data.model

import com.google.firebase.Timestamp
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

enum class MileageSource(val label: String) {
    INITIAL("Dodanie pojazdu"), READING("Odczyt właściciela"), CORRECTION("Korekta przebiegu")
}

data class MileageRecord(
    val id: String,
    val sequence: Long,
    val mileageKm: Long,
    val readingDate: LocalDate,
    val createdBy: String,
    val createdAt: Timestamp,
    val source: MileageSource,
    val sourceId: String? = null,
    val reason: String? = null,
    val note: String? = null
)

internal const val MAX_MILEAGE_KM = 9_999_999L

internal fun mileageDate(timestamp: Timestamp): LocalDate =
    Instant.ofEpochSecond(timestamp.seconds).atOffset(ZoneOffset.UTC).toLocalDate()

internal fun todayForMileage(): LocalDate = LocalDate.now(ZoneOffset.UTC)
