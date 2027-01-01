package com.madebylisek.fleetpilot.feature.owner.fleet

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.madebylisek.fleetpilot.data.model.MAX_MILEAGE_KM
import com.madebylisek.fleetpilot.data.model.MileageRecord
import com.madebylisek.fleetpilot.data.model.Vehicle
import com.madebylisek.fleetpilot.data.model.mileageDate
import com.madebylisek.fleetpilot.data.model.todayForMileage
import com.madebylisek.fleetpilot.data.repository.MileageChangedException
import com.madebylisek.fleetpilot.data.repository.MileageRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

internal data class MileageHistoryState(
    val records: List<MileageRecord> = emptyList(),
    val loading: Boolean = true,
    val error: Boolean = false
) {
    val supersededIds = records.mapNotNull(MileageRecord::sourceId).toSet()
    private val effective = records.filter { it.id !in supersededIds }.associateBy(MileageRecord::sequence)

    fun current(sequence: Long) = effective[sequence]
    fun minimum(source: MileageRecord) = effective[source.sequence - 1]?.mileageKm ?: 0L
    fun maximum(source: MileageRecord) = effective[source.sequence + 1]?.mileageKm ?: MAX_MILEAGE_KM
}

internal data class MileageSaveState(
    val saving: Boolean = false,
    val savedId: String? = null,
    val error: String? = null
) {
    val busy get() = saving || savedId != null
}

internal class MileageViewModel(
    private val organizationId: String,
    private val uid: String,
    private val vehicleId: String,
    private val savedState: SavedStateHandle,
    private val repository: MileageRepository = MileageRepository()
) : ViewModel() {
    private val reloads = MutableStateFlow(0)
    private val operationId = savedState.get<String>("operationId") ?: UUID.randomUUID().toString().also {
        savedState["operationId"] = it
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val history = reloads.flatMapLatest {
        repository.observe(organizationId, vehicleId)
            .map { records ->
                MileageHistoryState(
                    records.sortedWith(
                        compareByDescending<MileageRecord> { it.sequence }
                            .thenByDescending { it.createdAt }.thenBy { it.id }
                    ), loading = false
                )
            }
            .onStart { emit(MileageHistoryState()) }
            .catch { emit(MileageHistoryState(loading = false, error = true)) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(2_000), MileageHistoryState())

    private val _save = MutableStateFlow(MileageSaveState())
    val save = _save.asStateFlow()

    fun reload() = reloads.update { it + 1 }

    fun clearError() = _save.update { it.copy(error = null) }

    fun append(vehicle: Vehicle, mileage: String, date: LocalDate, note: String) {
        if (_save.value.busy || vehicle.archivedAt != null) return
        val mileageKm = parseMileage(mileage) ?: return
        val normalized = note.trim()
        if (readingMileageError(mileage, vehicle) != null || readingDateError(date, vehicle) != null ||
            normalized.length > 2000
        ) return
        val sequence = savedState.get<Long>("appendSequence") ?: (vehicle.lastMileageSequence + 1).also {
            savedState["appendSequence"] = it
        }
        submit("r$sequence") {
            repository.append(organizationId, vehicleId, uid, operationId, sequence, mileageKm, date, normalized.ifEmpty { null })
        }
    }

    fun correct(vehicle: Vehicle, source: MileageRecord, mileage: String, reason: String) {
        if (_save.value.busy || vehicle.archivedAt != null) return
        val history = history.value
        val mileageKm = parseMileage(mileage) ?: return
        val normalized = reason.trim()
        if (history.current(source.sequence)?.id != source.id ||
            correctionMileageError(mileage, source, history) != null || normalized.length !in 1..500
        ) return
        submit("c-$operationId") {
            repository.correct(organizationId, vehicleId, uid, operationId, source, mileageKm, normalized)
        }
    }

    private fun submit(id: String, block: suspend () -> Unit) {
        _save.value = MileageSaveState(saving = true)
        viewModelScope.launch {
            try {
                block()
                _save.value = MileageSaveState(savedId = id)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                val conflict = generateSequence<Throwable>(exception) { it.cause }.any { it is MileageChangedException }
                if (conflict) savedState.remove<Long>("appendSequence")
                _save.value = MileageSaveState(error = if (conflict) {
                    "Dane przebiegu zmieniły się podczas zapisu. Sprawdź najnowsze odczyty."
                } else {
                    "Nie udało się zapisać przebiegu. Spróbuj ponownie."
                })
            }
        }
    }
}

private fun parseMileage(value: String): Long? =
    value.trim().takeIf { it.isNotEmpty() && it.all { digit -> digit in '0'..'9' } }
        ?.toLongOrNull()?.takeIf { it in 0..MAX_MILEAGE_KM }

internal fun readingMileageError(value: String, vehicle: Vehicle): String? {
    val mileage = parseMileage(value) ?: return "Wpisz przebieg w pełnych kilometrach."
    return if (mileage < vehicle.currentMileageKm) {
        "Odczyt nie może być niższy od ostatniego. Użyj korekty."
    } else null
}

internal fun readingDateError(date: LocalDate, vehicle: Vehicle): String? = when {
    date > todayForMileage() -> "Wybierz datę dzisiejszą lub wcześniejszą."
    date < mileageDate(vehicle.lastMileageAt) -> "Data nie może poprzedzać ostatniego odczytu."
    else -> null
}

internal fun correctionMileageError(value: String, source: MileageRecord, history: MileageHistoryState): String? {
    val mileage = parseMileage(value) ?: return "Wpisz przebieg w pełnych kilometrach."
    val min = history.minimum(source)
    val max = history.maximum(source)
    return when {
        mileage == source.mileageKm -> "Wpisz wartość inną niż odczyt źródłowy."
        mileage < min -> "Przebieg nie może być niższy niż ${mileageLabel(min)} z poprzedniego odczytu."
        mileage > max -> "Przebieg nie może przekraczać ${mileageLabel(max)} z następnego odczytu."
        else -> null
    }
}
