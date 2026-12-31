package com.madebylisek.fleetpilot.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.firestore.FirebaseFirestoreException
import com.madebylisek.fleetpilot.data.model.Organization
import com.madebylisek.fleetpilot.data.model.UserRole
import com.madebylisek.fleetpilot.data.repository.AuthRepository
import com.madebylisek.fleetpilot.data.repository.OrganizationRepository
import com.madebylisek.fleetpilot.data.repository.UserRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface SessionState {
    data object Checking : SessionState
    data class SignedOut(val revision: Long) : SessionState
    data class VerifyEmail(val uid: String) : SessionState
    data class ResumeProfile(val uid: String, val revision: Long) : SessionState
    data class CreateOrganization(val uid: String) : SessionState
    data class Workspace(val uid: String, val role: UserRole, val organization: Organization) : SessionState
    data class Error(val message: String) : SessionState
}

class SessionViewModel(
    private val authRepository: AuthRepository = AuthRepository(),
    private val userRepository: UserRepository = UserRepository(),
    private val organizations: OrganizationRepository = OrganizationRepository()
) : ViewModel() {

    private val _state = MutableStateFlow<SessionState>(SessionState.Checking)
    val state = _state.asStateFlow()

    private var observedUid: String? = null
    private var receivedInitialSession = false
    private var onboardingActive = false
    private var lookup: Job? = null
    private var automaticVerificationUid: String? = null
    private var revision = 0L
    private var navigationPending = true

    init {
        viewModelScope.launch {
            authRepository.observeSessionUid().collect { uid ->
                if (uid != authRepository.currentUser?.uid) return@collect
                if (!receivedInitialSession || uid != observedUid) {
                    val accountCreatedDuringOnboarding = onboardingActive && observedUid == null && uid != null
                    observedUid = uid
                    receivedInitialSession = true
                    if (!accountCreatedDuringOnboarding) resolve()
                }
            }
        }
    }

    fun beginOnboarding() {
        onboardingActive = true
    }

    fun onLoginSucceeded() {
        if (onboardingActive || authRepository.currentUser?.uid != observedUid) resolve()
    }

    fun consumeNavigation(destination: SessionState): Boolean {
        if (!navigationPending || _state.value != destination) return false
        navigationPending = false
        return true
    }

    fun resolve(sendVerificationFor: String? = null) {
        onboardingActive = false
        lookup?.cancel()
        navigationPending = true
        val requestRevision = ++revision
        val uid = authRepository.currentUser?.uid
        observedUid = uid
        if (automaticVerificationUid != uid) automaticVerificationUid = null
        if (sendVerificationFor != null && sendVerificationFor == uid) automaticVerificationUid = uid
        if (uid == null) {
            _state.value = SessionState.SignedOut(requestRevision)
            return
        }

        _state.value = SessionState.Checking
        lookup = viewModelScope.launch {
            try {
                val destination = resolveDestination(uid, requestRevision)
                if (authRepository.currentUser?.uid == uid) {
                    _state.value = destination
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: FirebaseAuthInvalidUserException) {
                if (authRepository.currentUser?.uid == uid) signOut()
            } catch (exception: Exception) {
                if (authRepository.currentUser?.uid == uid) {
                    _state.value = SessionState.Error(readError(exception))
                }
            }
        }
    }

    fun takeAutomaticVerification(uid: String): Boolean {
        if (automaticVerificationUid != uid) return false
        automaticVerificationUid = null
        return true
    }

    fun signOut() {
        authRepository.signOut()
        resolve()
    }

    private suspend fun resolveDestination(uid: String, requestRevision: Long): SessionState {
        val user = checkNotNull(authRepository.reloadUser(uid))
        if (!user.isEmailVerified) {
            return SessionState.VerifyEmail(uid)
        }
        automaticVerificationUid = null
        authRepository.refreshIdToken(user)
        val profile = userRepository.getProfile(uid) ?: return SessionState.ResumeProfile(uid, requestRevision)
        val organizationId = profile.organizationId
        if (profile.role == UserRole.OWNER && organizationId == null) {
            return SessionState.CreateOrganization(uid)
        }
        if (organizationId.isNullOrBlank() || '/' in organizationId) {
            return SessionState.Error("Profil użytkownika nie ma prawidłowego przypisania do organizacji.")
        }
        val organization = organizations.getOrganization(organizationId)
        if (profile.role == UserRole.OWNER && organization.ownerId != uid) {
            return SessionState.Error("Organizacja nie jest przypisana do tego właściciela.")
        }
        return SessionState.Workspace(uid, profile.role, organization)
    }

    private fun readError(exception: Exception): String = when {
        exception is FirebaseNetworkException -> "Brak połączenia z internetem. Spróbuj ponownie."
        exception is FirebaseFirestoreException -> when (exception.code) {
            FirebaseFirestoreException.Code.UNAVAILABLE,
            FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
                "Nie udało się połączyć z serwerem. Spróbuj ponownie."
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                "Nie udało się potwierdzić dostępu do danych konta. Spróbuj ponownie."
            else -> "Nie udało się odczytać danych konta. Spróbuj ponownie."
        }
        else -> "Nie udało się odczytać danych konta. Spróbuj ponownie."
    }
}
