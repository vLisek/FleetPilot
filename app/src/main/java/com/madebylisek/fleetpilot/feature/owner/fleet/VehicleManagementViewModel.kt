package com.madebylisek.fleetpilot.feature.owner.fleet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.madebylisek.fleetpilot.data.model.Vehicle
import com.madebylisek.fleetpilot.data.model.VehicleArchiveReason
import com.madebylisek.fleetpilot.data.model.VehicleStatus
import com.madebylisek.fleetpilot.data.repository.DuplicateRegistrationException
import com.madebylisek.fleetpilot.data.repository.VehicleRepository
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal data class VehicleOperationState(
    val saving: Boolean = false,
    val failure: Boolean = false,
    val duplicateRegistration: Boolean = false,
    val complete: Boolean = false,
    val statusError: String? = null,
    val reasonError: String? = null,
    val dateError: String? = null,
    val noteError: String? = null
)

internal class VehicleManagementViewModel(
    private val organizationId: String,
    private val repository: VehicleRepository = VehicleRepository()
) : ViewModel() {
    private val _state = MutableStateFlow(VehicleOperationState())
    val state = _state.asStateFlow()

    fun clearErrors() {
        if (!_state.value.saving && !_state.value.complete) _state.value = VehicleOperationState()
    }

    fun changeStatus(
        vehicle: Vehicle,
        status: VehicleStatus,
        reason: String,
        note: String,
        expectedAvailableOn: LocalDate?
    ) {
        val normalizedReason = reason.trim()
        val normalizedNote = note.trim()
        val errors = VehicleOperationState(
            statusError = if (status == vehicle.status) "Wybierz inny status." else null,
            reasonError = when {
                normalizedReason.isEmpty() -> "Podaj powód zmiany."
                normalizedReason.length > 200 -> "Użyj maksymalnie 200 znaków."
                else -> null
            },
            noteError = noteError(normalizedNote)
        )
        submit(errors) {
            repository.changeStatus(
                organizationId, vehicle, status, normalizedReason,
                normalizedNote.ifEmpty { null }, expectedAvailableOn
            )
        }
    }

    fun archive(vehicle: Vehicle, reason: VehicleArchiveReason?, note: String, date: LocalDate) {
        val normalizedNote = note.trim()
        val errors = VehicleOperationState(
            reasonError = if (reason == null) "Wybierz powód archiwizacji." else null,
            dateError = if (date > LocalDate.now()) "Wybierz dzisiejszą lub wcześniejszą datę." else null,
            noteError = noteError(normalizedNote)
        )
        submit(errors) {
            repository.archive(organizationId, vehicle.id, requireNotNull(reason), normalizedNote.ifEmpty { null }, date)
        }
    }

    fun restore(vehicle: Vehicle) = submit { repository.restore(organizationId, vehicle) }

    private fun noteError(note: String) = if (note.length > 2000) "Użyj maksymalnie 2000 znaków." else null

    private fun submit(errors: VehicleOperationState = VehicleOperationState(), operation: suspend () -> Unit) {
        if (_state.value.saving || _state.value.complete) return
        if (errors.statusError != null || errors.reasonError != null || errors.dateError != null || errors.noteError != null) {
            _state.value = errors
            return
        }
        _state.value = VehicleOperationState(saving = true)
        viewModelScope.launch {
            try {
                operation()
                _state.value = VehicleOperationState(complete = true)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                val duplicate = generateSequence<Throwable>(exception) { it.cause }.any { it is DuplicateRegistrationException }
                _state.value = VehicleOperationState(failure = true, duplicateRegistration = duplicate)
            }
        }
    }
}
