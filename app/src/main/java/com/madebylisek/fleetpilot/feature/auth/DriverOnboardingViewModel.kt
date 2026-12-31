package com.madebylisek.fleetpilot.feature.auth

import android.util.Patterns
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestoreException
import com.madebylisek.fleetpilot.data.model.InvitationStatus
import com.madebylisek.fleetpilot.data.repository.AuthRepository
import com.madebylisek.fleetpilot.data.repository.InvitationAcceptance
import com.madebylisek.fleetpilot.data.repository.InvitationRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DriverOnboardingViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val authRepository: AuthRepository,
    private val invitations: InvitationRepository
) : ViewModel() {

    constructor(savedStateHandle: SavedStateHandle) :
        this(savedStateHandle, AuthRepository(), InvitationRepository())

    private val _uiState = MutableStateFlow(
        DriverOnboardingUiState(
            step = if (savedStateHandle.get<String>(ORGANIZATION) == null) DriverOnboardingStep.INVITATION
            else DriverOnboardingStep.REGISTRATION,
            code = savedStateHandle.get<String>(CODE).orEmpty(),
            organizationName = savedStateHandle[ORGANIZATION],
            fullName = savedStateHandle.get<String>(NAME).orEmpty(),
            termsAccepted = savedStateHandle[TERMS] ?: false
        )
    )
    val uiState = _uiState.asStateFlow()

    fun refreshSession() {
        val state = _uiState.value
        if (state.organizationName == null) return
        val user = authRepository.currentUser
        val uid = user?.uid
        val step = when {
            uid != null && uid == savedStateHandle.get<String>(COMPLETE_UID) ->
                DriverOnboardingStep.COMPLETE
            user?.isEmailVerified == true && uid == savedStateHandle.get<String>(VERIFIED_UID) ->
                DriverOnboardingStep.ACCEPTANCE
            else -> DriverOnboardingStep.REGISTRATION
        }
        _uiState.update { it.copy(step = step, accountEmail = user?.email) }
    }

    fun onCodeChange(value: String) {
        _uiState.update {
            if (it.step == DriverOnboardingStep.INVITATION && !it.isLoading) {
                it.copy(code = value, error = null)
            } else {
                it
            }
        }
    }

    fun pasteCode(text: String?) {
        if (text.isNullOrBlank()) showError("Schowek nie zawiera kodu zaproszenia.")
        else onCodeChange(text.trim())
    }

    fun onNameChange(value: String) {
        savedStateHandle[NAME] = value
        _uiState.update { it.copy(fullName = value, nameError = null) }
    }

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, emailError = null, error = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, passwordError = null, error = null) }
    }

    fun onTermsChange(accepted: Boolean) {
        savedStateHandle[TERMS] = accepted
        _uiState.update { it.copy(termsAccepted = accepted, termsError = null) }
    }

    fun checkInvitation() {
        val state = _uiState.value
        if (state.isLoading || state.step != DriverOnboardingStep.INVITATION) return
        val code = InvitationRepository.normalizeCode(state.code)
        if (code == null) {
            showError("Wprowadź poprawny kod zaproszenia (32 znaki).")
            return
        }

        request("Nie udało się sprawdzić zaproszenia. Spróbuj ponownie.", INVITATION_UNAVAILABLE) {
            val preview = invitations.getPreview(code)
            if (preview.status != InvitationStatus.PENDING) {
                showError(INVITATION_UNAVAILABLE)
                return@request
            }
            savedStateHandle[CODE] = preview.code
            savedStateHandle[ORGANIZATION] = preview.organizationName
            _uiState.update { it.copy(code = preview.code, organizationName = preview.organizationName) }
            refreshSession()
        }
    }

    fun continueToVerification() {
        val state = _uiState.value
        if (state.isLoading || state.step != DriverOnboardingStep.REGISTRATION || state.verification != null) return
        val existingUser = authRepository.currentUser
        val name = state.fullName.trim()
        val email = state.email.trim()
        val nameError = if (name.codePointCount(0, name.length) !in 1..100)
            "Wprowadź imię i nazwisko o długości od 1 do 100 znaków." else null
        val emailError = if (existingUser == null &&
            (email.length > 254 || !Patterns.EMAIL_ADDRESS.matcher(email).matches())
        ) "Wprowadź poprawny adres e-mail." else null
        val passwordError = if (existingUser == null && state.password.codePointCount(0, state.password.length) < 12)
            "Hasło musi mieć co najmniej 12 znaków." else null
        val termsError = if (!state.termsAccepted)
            "Zaakceptuj regulamin i potwierdź zapoznanie się z polityką prywatności." else null
        _uiState.update {
            it.copy(nameError = nameError, emailError = emailError, passwordError = passwordError, termsError = termsError)
        }
        if (nameError != null || emailError != null || passwordError != null || termsError != null) return

        request("Nie udało się przygotować konta. Sprawdź dane i spróbuj ponownie.") {
            val user = existingUser ?: authRepository.createAccount(email, state.password)
            if (authRepository.currentUser?.uid != user.uid || user.email.isNullOrBlank()) {
                showError(SESSION_ERROR)
                return@request
            }
            savedStateHandle[NAME] = name
            savedStateHandle[REGISTRATION_UID] = user.uid
            _uiState.update {
                it.copy(
                    fullName = name,
                    password = "",
                    accountEmail = user.email,
                    verification = DriverVerificationRequest(user.uid, sendAutomatically = existingUser == null)
                )
            }
        }
    }

    fun consumeVerificationRequest() {
        _uiState.update { it.copy(verification = null) }
    }

    fun openAcceptance(uid: String): Boolean {
        val user = authRepository.currentUser
        if (user == null || user.uid != uid || !user.isEmailVerified ||
            _uiState.value.organizationName == null
        ) return false
        savedStateHandle[VERIFIED_UID] = uid
        _uiState.update { it.copy(error = null, verification = null) }
        refreshSession()
        return true
    }

    fun resumeAcceptance(uid: String): Boolean =
        savedStateHandle.get<String>(REGISTRATION_UID) == uid &&
            _uiState.value.termsAccepted && openAcceptance(uid)

    fun acceptInvitation() {
        val state = _uiState.value
        if (state.isLoading || state.step != DriverOnboardingStep.ACCEPTANCE) return
        val user = authRepository.currentUser
        if (user == null || !user.isEmailVerified || user.uid != savedStateHandle.get<String>(VERIFIED_UID)) {
            refreshSession()
            showError(SESSION_ERROR)
            return
        }
        val code = savedStateHandle.get<String>(CODE) ?: return
        if (!state.termsAccepted || state.fullName.isBlank()) {
            returnToRegistration()
            return
        }

        request("Nie udało się zaakceptować zaproszenia. Spróbuj ponownie.", ACCEPTANCE_UNAVAILABLE) {
            val result = invitations.acceptInvitation(code, user.uid, state.fullName)
            if (authRepository.currentUser?.uid != user.uid) {
                refreshSession()
                showError(SESSION_ERROR)
                return@request
            }
            when (result) {
                InvitationAcceptance.ACCEPTED -> {
                    savedStateHandle[COMPLETE_UID] = user.uid
                    refreshSession()
                }
                InvitationAcceptance.UNAVAILABLE -> showError(ACCEPTANCE_UNAVAILABLE)
                InvitationAcceptance.PROFILE_EXISTS -> showError("To konto ma już profil FleetPilot.")
            }
        }
    }

    fun returnToRegistration() {
        savedStateHandle.remove<String>(VERIFIED_UID)
        _uiState.update { it.copy(step = DriverOnboardingStep.REGISTRATION, error = null) }
        refreshSession()
    }

    fun clearInvitation() {
        savedStateHandle.remove<String>(CODE)
        savedStateHandle.remove<String>(ORGANIZATION)
        savedStateHandle.remove<String>(NAME)
        savedStateHandle.remove<Boolean>(TERMS)
        savedStateHandle.remove<String>(REGISTRATION_UID)
        savedStateHandle.remove<String>(VERIFIED_UID)
        savedStateHandle.remove<String>(COMPLETE_UID)
        savedStateHandle.remove<Boolean>(RESUME)
        _uiState.value = DriverOnboardingUiState()
    }

    fun prepareLogin(resume: Boolean, signOut: Boolean) {
        if (signOut) authRepository.signOut()
        savedStateHandle.remove<String>(VERIFIED_UID)
        savedStateHandle[RESUME] = resume
        savedStateHandle.remove<Boolean>(TERMS)
        _uiState.update {
            it.copy(password = "", termsAccepted = false, verification = null, error = null)
        }
        refreshSession()
    }

    fun consumeResumeAfterLogin(): Boolean = savedStateHandle.remove<Boolean>(RESUME) == true

    private fun request(fallback: String, denied: String = fallback, operation: suspend () -> Unit) {
        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            try {
                operation()
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: FirebaseFirestoreException) {
                showError(
                    when (exception.code) {
                        FirebaseFirestoreException.Code.PERMISSION_DENIED,
                        FirebaseFirestoreException.Code.NOT_FOUND -> denied
                        FirebaseFirestoreException.Code.UNAVAILABLE,
                        FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> NETWORK_ERROR
                        else -> fallback
                    }
                )
            } catch (exception: FirebaseNetworkException) {
                showError(NETWORK_ERROR)
            } catch (exception: FirebaseTooManyRequestsException) {
                showError("Zbyt wiele prób. Spróbuj ponownie później.")
            } catch (exception: FirebaseAuthWeakPasswordException) {
                showError("Wybierz silniejsze hasło.")
            } catch (exception: Exception) {
                showError(fallback)
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    private fun showError(message: String) {
        _uiState.update { it.copy(error = message) }
    }

    private companion object {
        const val CODE = "driver.code"
        const val ORGANIZATION = "driver.organization"
        const val NAME = "driver.name"
        const val TERMS = "driver.terms"
        const val REGISTRATION_UID = "driver.registrationUid"
        const val VERIFIED_UID = "driver.verifiedUid"
        const val COMPLETE_UID = "driver.completeUid"
        const val RESUME = "driver.resumeAfterLogin"
        const val INVITATION_UNAVAILABLE = "Zaproszenie jest nieprawidłowe lub nie jest już aktywne."
        const val ACCEPTANCE_UNAVAILABLE =
            "Nie można zaakceptować zaproszenia. Sprawdź jego ważność i adres e-mail użyty do logowania."
        const val NETWORK_ERROR = "Nie udało się połączyć z serwerem. Spróbuj ponownie."
        const val SESSION_ERROR = "Sesja się zmieniła. Zaloguj się i sprawdź potwierdzenie adresu ponownie."
    }
}
