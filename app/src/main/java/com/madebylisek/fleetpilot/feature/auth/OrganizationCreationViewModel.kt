package com.madebylisek.fleetpilot.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.firestore.FirebaseFirestoreException
import com.madebylisek.fleetpilot.data.model.Organization
import com.madebylisek.fleetpilot.data.repository.AuthRepository
import com.madebylisek.fleetpilot.data.repository.OrganizationRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class OrganizationCreationViewModel(
    private val authRepository: AuthRepository = AuthRepository(),
    private val organizationRepository: OrganizationRepository = OrganizationRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(OrganizationCreationUiState())
    val uiState = _uiState.asStateFlow()

    private var ownerId: String? = null

    fun start(uid: String) {
        if (ownerId != null) return
        ownerId = uid
        loadOrganization(uid)
    }

    fun onNameChange(value: String) {
        _uiState.update { it.copy(name = value, nameError = null) }
    }

    fun onNipChange(value: String) {
        _uiState.update { it.copy(nip = value, nipError = null) }
    }

    fun retryLoad() {
        val state = _uiState.value
        if (!state.isLoading && !state.canCreate && state.organization == null) {
            ownerId?.let(::loadOrganization)
        }
    }

    fun createOrganization() {
        val uid = ownerId ?: return
        val state = _uiState.value
        if (!state.canCreate || state.isLoading) return

        val name = state.name.trim()
        val nip = state.nip.trim().takeIf { it.isNotEmpty() }?.filterNot {
            it.isWhitespace() || it == '-'
        }
        val nameError = when {
            name.isEmpty() -> "Wprowadź nazwę organizacji."
            name.codePointCount(0, name.length) > 100 -> "Nazwa może mieć najwyżej 100 znaków."
            else -> null
        }
        val nipError = when {
            nip == null -> null
            nip.length != 10 || nip.any { it !in '0'..'9' } -> "NIP musi składać się z 10 cyfr."
            !hasValidNipChecksum(nip) -> "Sprawdź cyfrę kontrolną NIP-u."
            else -> null
        }
        _uiState.update { it.copy(nameError = nameError, nipError = nipError, requestError = null) }
        if (nameError != null || nipError != null) return

        runRequest(uid, "Nie udało się potwierdzić zapisu organizacji. Spróbuj ponownie.") {
            organizationRepository.createOrGetForOwner(uid, name, nip)
        }
    }

    private fun loadOrganization(uid: String) {
        runRequest(uid, "Nie udało się sprawdzić organizacji. Spróbuj ponownie.") {
            organizationRepository.getForOwner(uid)
        }
    }

    private fun runRequest(
        uid: String,
        fallbackError: String,
        operation: suspend () -> Organization?
    ) {
        if (!hasVerifiedSession(uid)) {
            showSessionError()
            return
        }

        _uiState.update { it.copy(isLoading = true, requestError = null) }
        viewModelScope.launch {
            try {
                val organization = operation()
                if (hasVerifiedSession(uid)) {
                    _uiState.update {
                        it.copy(
                            organization = organization,
                            canCreate = organization == null,
                            isLoading = false
                        )
                    }
                } else {
                    showSessionError()
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                if (hasVerifiedSession(uid)) {
                    _uiState.update {
                        it.copy(isLoading = false, requestError = requestError(exception, fallbackError))
                    }
                } else {
                    showSessionError()
                }
            }
        }
    }

    private fun hasVerifiedSession(uid: String): Boolean =
        authRepository.currentUser?.let { it.uid == uid && it.isEmailVerified } == true

    private fun showSessionError() {
        _uiState.update {
            it.copy(
                isLoading = false,
                canCreate = false,
                organization = null,
                requestError = "Wróć do weryfikacji adresu e-mail i upewnij się, że sesja jest aktywna."
            )
        }
    }

    private fun hasValidNipChecksum(nip: String): Boolean {
        val sum = NIP_WEIGHTS.mapIndexed { index, weight -> nip[index].digitToInt() * weight }.sum()
        return sum % 11 == nip.last().digitToInt()
    }

    private fun requestError(exception: Exception, fallback: String): String = when {
        exception is FirebaseNetworkException -> "Brak połączenia z internetem. Spróbuj ponownie."
        exception is FirebaseFirestoreException -> when (exception.code) {
            FirebaseFirestoreException.Code.UNAVAILABLE,
            FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
                "Nie udało się połączyć z serwerem. Spróbuj ponownie."

            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                "Brak uprawnień do wykonania tej operacji."

            else -> fallback
        }
        else -> fallback
    }

    private companion object {
        val NIP_WEIGHTS = listOf(6, 5, 7, 2, 3, 4, 5, 6, 7)
    }
}
