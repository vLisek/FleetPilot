package com.madebylisek.fleetpilot.feature.owner.fleet

import android.os.Bundle
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.madebylisek.fleetpilot.data.model.FuelType
import com.madebylisek.fleetpilot.data.model.REGISTRATION_CONFLICT
import com.madebylisek.fleetpilot.data.model.VehicleBodyType
import com.madebylisek.fleetpilot.data.model.Transmission
import com.madebylisek.fleetpilot.data.model.Vehicle
import com.madebylisek.fleetpilot.data.model.VehicleData
import com.madebylisek.fleetpilot.data.model.VehicleInformation
import com.madebylisek.fleetpilot.data.model.VehicleStatus
import com.madebylisek.fleetpilot.data.model.VehicleType
import com.madebylisek.fleetpilot.data.model.registrationKey
import com.madebylisek.fleetpilot.data.model.sanitizeRegistration
import com.madebylisek.fleetpilot.data.model.spacePolishRegistration
import com.madebylisek.fleetpilot.data.model.todayForMileage
import com.madebylisek.fleetpilot.data.model.validRegistration
import com.madebylisek.fleetpilot.data.repository.DuplicateRegistrationException
import com.madebylisek.fleetpilot.data.repository.VehicleRepository
import java.time.LocalDate
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal enum class VehicleFormMode(val title: String) {
    CREATE("Dodaj pojazd"), UPDATE("Zaktualizuj dane"), CORRECT("Korekta danych")
}

internal enum class VehicleField(val label: String, val step: Int) {
    BRAND("Marka", 0), MODEL("Model", 0), CUSTOM_NAME("Nazwa własna", 0),
    REGISTRATION("Rejestracja", 0), YEAR("Rok produkcji", 0), VIN("VIN", 0),
    TYPE("Rodzaj pojazdu", 1), BODY("Zabudowa", 1), FUEL("Rodzaj paliwa", 1),
    CAPACITY("Pojemność silnika (cm³)", 1), POWER("Moc silnika (KM)", 1),
    TRANSMISSION("Skrzynia biegów", 1), TANK("Pojemność zbiornika (l)", 1),
    MILEAGE("Aktualny przebieg (km)", 2), READING_DATE("Data odczytu", 2),
    STATUS("Status początkowy", 2),
    OC("Ważność OC", 3), AC("Ważność AC", 3), INSPECTION("Badanie techniczne", 3),
    SERVICE_KM("Serwis co (km)", 3), SERVICE_MONTHS("Lub co (mies.)", 3),
    PURCHASE_DATE("Data zakupu", 3), PRICE("Cena zakupu (zł)", 3), NOTES("Notatki", 3);

    val required get() = this in requiredFields

    companion object {
        private val requiredFields = setOf(BRAND, MODEL, REGISTRATION, YEAR, TYPE, FUEL, MILEAGE, READING_DATE, STATUS)
    }
}

internal data class VehicleFormState(
    val fields: Map<VehicleField, String>,
    val step: Int,
    val original: Vehicle? = null,
    val errors: Map<VehicleField, String> = emptyMap(),
    val loading: Boolean = false,
    val loadFailed: Boolean = false,
    val saving: Boolean = false,
    val saveFailed: Boolean = false,
    val savedId: String? = null,
    val confirming: Boolean = false
) {
    operator fun get(field: VehicleField) = fields[field].orEmpty()
    val category get() = VehicleType.entries.firstOrNull { it.name == this[VehicleField.TYPE] }

    fun hasDuplicateRegistration(vehicles: List<Vehicle>): Boolean {
        val registration = this[VehicleField.REGISTRATION].trim()
        if (!validRegistration(registration) || registration == original?.data?.registrationNumber) return false
        val key = registrationKey(registration)
        return vehicles.any { it.id != original?.id && registrationKey(it.data.registrationNumber) == key }
    }
}

internal class VehicleFormViewModel(
    private val organizationId: String,
    private val uid: String,
    private val vehicleId: String?,
    private val mode: VehicleFormMode,
    private val savedState: SavedStateHandle,
    private val repository: VehicleRepository = VehicleRepository()
) : ViewModel() {
    private val operationId = savedState.get<String>("operationId") ?: UUID.randomUUID().toString().also {
        savedState["operationId"] = it
    }
    private val restored = savedState.get<Bundle>("fields")?.let { bundle ->
        VehicleField.entries.mapNotNull { field -> bundle.getString(field.name)?.let { field to it } }.toMap()
    }
    private val defaults = if (vehicleId == null) mapOf(
        VehicleField.READING_DATE to todayForMileage().toString(),
        VehicleField.STATUS to VehicleStatus.AVAILABLE.name
    ) else emptyMap()

    private val _state = MutableStateFlow(
        VehicleFormState(restored ?: defaults, savedState["step"] ?: 0, loading = vehicleId != null)
    )
    val state = _state.asStateFlow()

    init {
        if (vehicleId != null) load(restored)
    }

    fun retry() = load(restored)

    private fun load(draft: Map<VehicleField, String>?) {
        val id = vehicleId ?: return
        _state.update { it.copy(loading = true, loadFailed = false) }
        viewModelScope.launch {
            try {
                val vehicle = repository.getActive(organizationId, id)
                val fields = vehicle.formFields() + draft.orEmpty()
                _state.update { it.copy(original = vehicle, fields = fields, loading = false) }
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                _state.update { it.copy(loading = false, loadFailed = true) }
            }
        }
    }

    fun change(field: VehicleField, value: String) {
        val state = _state.value
        if (state.saving || state.savedId != null) return
        val input = if (field == VehicleField.REGISTRATION) formattedRegistration(value, state[field]) else value
        var fields = state.fields + (field to input)
        var errors = state.errors - field
        if (field == VehicleField.BRAND && !state[field].equals(value, ignoreCase = true)) {
            fields = fields + (VehicleField.MODEL to "")
            errors = errors - VehicleField.MODEL
        }
        if (field == VehicleField.TYPE && value != state[VehicleField.TYPE]) {
            val category = VehicleType.entries.firstOrNull { it.name == value }
            if (category == VehicleType.OTHER || state.category == VehicleType.OTHER ||
                !VehicleBodyType.accepts(category, state[VehicleField.BODY])
            ) {
                fields = fields + (VehicleField.BODY to "")
            }
            errors = errors - VehicleField.BODY
        }
        val originalFields = state.original?.formFields().orEmpty()
        savedState["fields"] = Bundle().apply {
            fields.filter { (key, text) -> originalFields[key] != text }
                .forEach { (key, text) -> putString(key.name, text) }
        }
        _state.value = state.copy(fields = fields, errors = errors, saveFailed = false)
    }

    private fun formattedRegistration(value: String, previous: String): String {
        return sanitizeRegistration(value)
    }

    fun back(): Boolean {
        val state = _state.value
        if (state.saving || state.savedId != null) return true
        if (state.confirming) {
            dismissConfirmation()
            return true
        }
        if (state.step == 0) return false
        setStep(state.step - 1)
        return true
    }

    fun proceed(activeVehicles: List<Vehicle>) {
        val state = _state.value
        if (state.loading || state.loadFailed || state.saving || state.savedId != null || state.confirming) return
        val lastStep = state.step == 3
        val fields = when (mode) {
            VehicleFormMode.UPDATE -> listOf(VehicleField.CUSTOM_NAME, VehicleField.REGISTRATION, VehicleField.NOTES)
            VehicleFormMode.CORRECT -> VehicleField.entries.filter {
                it.step <= 1 && it != VehicleField.CUSTOM_NAME && it != VehicleField.REGISTRATION
            }
            VehicleFormMode.CREATE -> VehicleField.entries.filter { lastStep || it.step == state.step }
        }
        val errors = fields.mapNotNull { field ->
            val error = when {
                field == VehicleField.REGISTRATION && state.hasDuplicateRegistration(activeVehicles) -> REGISTRATION_CONFLICT
                field == VehicleField.BODY && !VehicleBodyType.accepts(state.category, state[field].trim()) -> "Sprawdź zabudowę pojazdu."
                else -> validate(field, state[field].trim())
            }
            error?.let { field to it }
        }.toMap()
        if (errors.isNotEmpty()) {
            if (mode == VehicleFormMode.CREATE && lastStep) setStep(errors.keys.minOf { it.step })
            _state.update { it.copy(errors = errors) }
            return
        }
        when {
            mode == VehicleFormMode.CREATE && !lastStep -> setStep(state.step + 1)
            mode == VehicleFormMode.CORRECT -> _state.update { it.copy(confirming = true) }
            else -> save(state)
        }
    }

    fun dismissConfirmation() = _state.update { it.copy(confirming = false) }

    fun confirmCorrection() {
        val state = _state.value
        if (mode == VehicleFormMode.CORRECT && state.confirming && !state.saving) save(state)
    }

    private fun save(state: VehicleFormState) {
        _state.update { it.copy(saving = true, saveFailed = false, confirming = false) }
        viewModelScope.launch {
            try {
                when (mode) {
                    VehicleFormMode.CREATE -> repository.create(
                        organizationId, operationId, uid, state.vehicleData(), VehicleStatus.valueOf(state[VehicleField.STATUS]),
                        requireNotNull(state.number(VehicleField.MILEAGE)), requireNotNull(state.date(VehicleField.READING_DATE)),
                        state.vehicleInformation()
                    )
                    VehicleFormMode.UPDATE -> repository.updateBasics(
                        organizationId, requireNotNull(state.original), state.text(VehicleField.CUSTOM_NAME),
                        state[VehicleField.REGISTRATION].trim(), state.text(VehicleField.NOTES)
                    )
                    VehicleFormMode.CORRECT -> repository.correctDetails(
                        organizationId, requireNotNull(state.original), state.vehicleData()
                    )
                }
                _state.update { it.copy(saving = false, savedId = vehicleId ?: operationId) }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                val duplicate = generateSequence<Throwable>(exception) { it.cause }.any { it is DuplicateRegistrationException }
                if (duplicate) {
                    if (mode == VehicleFormMode.CREATE) setStep(0)
                    _state.update { it.copy(saving = false, errors = it.errors + (VehicleField.REGISTRATION to REGISTRATION_CONFLICT)) }
                } else {
                    _state.update { it.copy(saving = false, saveFailed = true) }
                }
            }
        }
    }

    private fun setStep(step: Int) {
        savedState["step"] = step
        _state.update { it.copy(step = step, errors = emptyMap(), saveFailed = false) }
    }
}

private fun validate(field: VehicleField, value: String): String? {
    if (value.isEmpty()) return if (field.required) "Uzupełnij pole." else null
    val valid = when (field) {
        VehicleField.BRAND, VehicleField.MODEL -> value.length <= 80
        VehicleField.CUSTOM_NAME -> value.length <= 100
        VehicleField.REGISTRATION -> validRegistration(value)
        VehicleField.VIN -> value.uppercase(Locale.ROOT).matches(Regex("[A-HJ-NPR-Z0-9]{17}"))
        VehicleField.YEAR -> value.toIntOrNull()?.let { it in productionYears() } == true
        VehicleField.TYPE -> VehicleType.entries.any { it.name == value }
        VehicleField.BODY -> value.length <= 80
        VehicleField.FUEL -> FuelType.entries.any { it.name == value }
        VehicleField.STATUS -> VehicleStatus.entries.any { it.name == value }
        VehicleField.TRANSMISSION -> Transmission.entries.any { it.name == value }
        VehicleField.MILEAGE -> value.validNumber(0, 9_999_999)
        VehicleField.CAPACITY -> value.validNumber(1, 100_000)
        VehicleField.POWER, VehicleField.TANK -> value.validNumber(1, 10_000)
        VehicleField.SERVICE_KM -> value.validNumber(1, 9_999_999)
        VehicleField.SERVICE_MONTHS -> value.validNumber(1, 1_200)
        VehicleField.READING_DATE -> parseDate(value)?.let { it <= todayForMileage() } == true
        VehicleField.OC, VehicleField.AC, VehicleField.INSPECTION, VehicleField.PURCHASE_DATE -> parseDate(value) != null
        VehicleField.PRICE -> priceInGrosz(value)?.let { it in 0..999_999_999_999L } == true
        VehicleField.NOTES -> value.length <= 2_000
    }
    return when {
        valid -> null
        field == VehicleField.VIN -> "Wpisz 17 znaków VIN bez liter I, O i Q."
        field == VehicleField.READING_DATE -> "Wybierz datę z przeszłości lub dzisiejszą."
        else -> "Sprawdź wartość pola."
    }
}

private fun String.validNumber(min: Long, max: Long) =
    all { it in '0'..'9' } && toLongOrNull()?.let { it in min..max } == true

private fun parseDate(value: String) =
    runCatching { LocalDate.parse(value) }.getOrNull()?.takeIf { it.year in 1..9999 }

private fun priceInGrosz(value: String): Long? {
    if (!value.matches(Regex("[0-9]+([.,][0-9]{1,2})?"))) return null
    return runCatching { value.replace(',', '.').toBigDecimal().movePointRight(2).longValueExact() }.getOrNull()
}

private fun VehicleFormState.text(field: VehicleField) = this[field].trim().ifEmpty { null }
private fun VehicleFormState.number(field: VehicleField) = text(field)?.toLongOrNull()
private fun VehicleFormState.date(field: VehicleField) = text(field)?.let(::parseDate)

private fun VehicleFormState.vehicleData() = VehicleData(
    brand = this[VehicleField.BRAND].trim(),
    model = this[VehicleField.MODEL].trim(),
    registrationNumber = this[VehicleField.REGISTRATION].trim().uppercase(Locale.ROOT),
    productionYear = this[VehicleField.YEAR].trim().toInt(),
    vehicleType = VehicleType.valueOf(this[VehicleField.TYPE]),
    fuelType = FuelType.valueOf(this[VehicleField.FUEL]),
    customName = text(VehicleField.CUSTOM_NAME),
    vin = text(VehicleField.VIN)?.uppercase(Locale.ROOT),
    engineCapacityCc = number(VehicleField.CAPACITY),
    enginePowerHp = number(VehicleField.POWER),
    transmission = text(VehicleField.TRANSMISSION)?.let(Transmission::valueOf),
    tankCapacityLiters = number(VehicleField.TANK),
    bodyType = text(VehicleField.BODY)
)

private fun VehicleFormState.vehicleInformation() = VehicleInformation(
    ocExpiresOn = date(VehicleField.OC),
    acExpiresOn = date(VehicleField.AC),
    inspectionExpiresOn = date(VehicleField.INSPECTION),
    serviceIntervalKm = number(VehicleField.SERVICE_KM),
    serviceIntervalMonths = number(VehicleField.SERVICE_MONTHS),
    purchaseDate = date(VehicleField.PURCHASE_DATE),
    purchasePriceGrosz = text(VehicleField.PRICE)?.let(::priceInGrosz),
    notes = text(VehicleField.NOTES)
)

private fun Vehicle.formFields() = with(data) { mapOf(
    VehicleField.BRAND to brand,
    VehicleField.MODEL to model,
    VehicleField.REGISTRATION to registrationNumber,
    VehicleField.YEAR to productionYear.toString(),
    VehicleField.TYPE to vehicleType.name,
    VehicleField.FUEL to fuelType.name,
    VehicleField.CUSTOM_NAME to customName.orEmpty(),
    VehicleField.VIN to vin.orEmpty(),
    VehicleField.CAPACITY to engineCapacityCc?.toString().orEmpty(),
    VehicleField.POWER to enginePowerHp?.toString().orEmpty(),
    VehicleField.TRANSMISSION to transmission?.name.orEmpty(),
    VehicleField.TANK to tankCapacityLiters?.toString().orEmpty(),
    VehicleField.BODY to bodyType.orEmpty(),
    VehicleField.NOTES to information.notes.orEmpty()
) }

internal fun productionYears() = 1886..(todayForMileage().year + 1)
