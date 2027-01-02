package com.madebylisek.fleetpilot.feature.shared.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.FirebaseFirestoreException
import com.madebylisek.fleetpilot.data.model.Organization
import com.madebylisek.fleetpilot.data.model.OrganizationValidation
import com.madebylisek.fleetpilot.data.repository.OrganizationRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OrganizationUiState(
    val organization: Organization? = null,
    val name: String = "",
    val nip: String = "",
    val nameError: String? = null,
    val nipError: String? = null,
    val loading: Boolean = true,
    val loadFailed: Boolean = false,
    val saving: Boolean = false,
    val requestError: String? = null,
    val savedName: String? = null
) {
    val hasChanges: Boolean
        get() = organization?.let {
            OrganizationValidation.normalizeName(name) != it.name ||
                OrganizationValidation.normalizeNip(nip) != it.nip
        } ?: false
}

class OrganizationViewModel(
    private val organizationId: String,
    private val ownerId: String,
    private val repository: OrganizationRepository = OrganizationRepository()
) : ViewModel() {
    private val _state = MutableStateFlow(OrganizationUiState())
    val state = _state.asStateFlow()

    init {
        load()
    }

    fun retry() {
        if (_state.value.loadFailed && !_state.value.loading) load()
    }

    private fun load() {
        _state.value = OrganizationUiState()
        viewModelScope.launch {
            try {
                val organization = repository.getOrganization(organizationId)
                check(organization.ownerId == ownerId)
                _state.value = OrganizationUiState(
                    organization = organization,
                    name = organization.name,
                    nip = organization.nip.orEmpty(),
                    loading = false
                )
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _state.update {
                    it.copy(loading = false, loadFailed = true,
                        requestError = errorMessage(exception, "Nie udało się pobrać danych organizacji."))
                }
            }
        }
    }

    fun onNameChange(value: String) {
        if (_state.value.saving || _state.value.savedName != null) return
        _state.update { it.copy(name = value, nameError = null, requestError = null) }
    }

    fun onNipChange(value: String) {
        if (_state.value.saving || _state.value.savedName != null) return
        _state.update { it.copy(nip = value, nipError = null, requestError = null) }
    }

    fun save() {
        val current = _state.value
        val organization = current.organization ?: return
        if (current.loading || current.saving || current.savedName != null || !current.hasChanges) return

        val name = OrganizationValidation.normalizeName(current.name)
        val nip = OrganizationValidation.normalizeNip(current.nip)
        val nameError = OrganizationValidation.nameError(name)
        val nipError = OrganizationValidation.nipError(nip)
        _state.update { it.copy(nameError = nameError, nipError = nipError, requestError = null) }
        if (nameError != null || nipError != null) return

        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            try {
                repository.updateOrganizationDetails(organizationId, ownerId, name, nip)
                _state.value = OrganizationUiState(
                    organization = organization.copy(name = name, nip = nip),
                    name = name,
                    nip = nip.orEmpty(),
                    loading = false,
                    savedName = name
                )
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _state.update {
                    it.copy(saving = false,
                        requestError = errorMessage(exception, "Nie udało się zapisać zmian. Spróbuj ponownie."))
                }
            }
        }
    }

    private fun errorMessage(exception: Exception, fallback: String): String =
        when ((exception as? FirebaseFirestoreException)?.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED -> "Brak uprawnień do wykonania tej operacji."
            FirebaseFirestoreException.Code.UNAVAILABLE,
            FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> "Nie udało się połączyć z serwerem. Spróbuj ponownie."
            else -> fallback
        }
}
