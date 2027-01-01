package com.madebylisek.fleetpilot.data.model

import com.google.firebase.Timestamp
import java.time.LocalDate

enum class VehicleStatus(val label: String) {
    AVAILABLE("Dostępny"), IN_SERVICE("W serwisie"), UNAVAILABLE("Niedostępny")
}

enum class VehicleArchiveReason(val label: String) {
    SOLD("Sprzedaż"), LEASE_ENDED("Koniec leasingu"),
    DECOMMISSIONED("Wycofanie z eksploatacji"), OTHER("Inny")
}

enum class VehicleType(val label: String) {
    PASSENGER_CAR("Samochód osobowy"), VAN("Samochód dostawczy"), TRUCK("Samochód ciężarowy"),
    MOTORCYCLE("Motocykl"), TRACTOR_UNIT("Ciągnik siodłowy"), OTHER("Inny")
}

enum class VehicleBodyType(val label: String) {
    BOX_VAN("Furgon"), REFRIGERATED("Chłodnia"), INSULATED("Izoterma"), CURTAINSIDE("Firanka"),
    BOX("Kontener"), CAR_TRANSPORTER("Laweta"), TIPPER("Wywrotka"), FLATBED("Platforma"),
    TANKER("Cysterna"), OTHER("Inna");

    companion object {
        private val van = listOf(BOX_VAN, REFRIGERATED, INSULATED, CURTAINSIDE, BOX, CAR_TRANSPORTER, FLATBED, OTHER)
        private val truck = listOf(REFRIGERATED, INSULATED, CURTAINSIDE, BOX, CAR_TRANSPORTER, TIPPER, FLATBED, TANKER, OTHER)

        fun forCategory(category: VehicleType?) = when (category) {
            VehicleType.VAN -> van
            VehicleType.TRUCK -> truck
            else -> emptyList()
        }

        fun accepts(category: VehicleType?, value: String): Boolean =
            value.isEmpty() || if (category == VehicleType.OTHER) value.length <= 80
            else forCategory(category).any { it.name == value }
    }
}

enum class FuelType(val label: String) {
    PETROL("Benzyna"), DIESEL("Diesel"), LPG("LPG"), CNG("CNG"), HYBRID("Hybryda"),
    ELECTRIC("Elektryczny"), HYDROGEN("Wodór"), OTHER("Inne")
}

enum class Transmission(val label: String) {
    MANUAL("Manualna"), AUTOMATIC("Automatyczna"), SEMI_AUTOMATIC("Półautomatyczna")
}

data class VehicleData(
    val brand: String,
    val model: String,
    val registrationNumber: String,
    val productionYear: Int,
    val vehicleType: VehicleType,
    val fuelType: FuelType,
    val customName: String? = null,
    val vin: String? = null,
    val engineCapacityCc: Long? = null,
    val enginePowerHp: Long? = null,
    val transmission: Transmission? = null,
    val tankCapacityLiters: Long? = null,
    val bodyType: String? = null
) {
    val name: String get() = customName ?: brandModel
    val brandModel: String get() = "$brand $model"
    val bodyTypeLabel: String?
        get() = if (vehicleType == VehicleType.OTHER) bodyType
        else VehicleBodyType.forCategory(vehicleType).firstOrNull { it.name == bodyType }?.label
}

data class VehicleInformation(
    val ocExpiresOn: LocalDate? = null,
    val acExpiresOn: LocalDate? = null,
    val inspectionExpiresOn: LocalDate? = null,
    val serviceIntervalKm: Long? = null,
    val serviceIntervalMonths: Long? = null,
    val purchaseDate: LocalDate? = null,
    val purchasePriceGrosz: Long? = null,
    val notes: String? = null
)

data class Vehicle(
    val id: String,
    val data: VehicleData,
    val status: VehicleStatus,
    val currentMileageKm: Long,
    val lastMileageAt: Timestamp,
    val createdAt: Timestamp,
    val updatedAt: Timestamp,
    val createdBy: String,
    val information: VehicleInformation,
    val photoPath: String?,
    val archivedAt: Timestamp?,
    val statusReason: String? = null,
    val statusNote: String? = null,
    val statusChangedAt: Timestamp? = null,
    val expectedAvailableOn: LocalDate? = null,
    val archiveReason: VehicleArchiveReason? = null,
    val archiveNote: String? = null,
    val archivedOn: LocalDate? = null,
    val lastMileageSequence: Long = 0
) {
    fun matches(query: String): Boolean {
        val term = query.trim()
        if (term.isEmpty()) return true
        val compact = registrationKey(term)
        return listOf(data.brandModel, data.customName, data.registrationNumber, data.vin)
            .any { it?.contains(term, ignoreCase = true) == true } ||
            (compact.isNotEmpty() && registrationKey(data.registrationNumber).contains(compact))
    }
}
