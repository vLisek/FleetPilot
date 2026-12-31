package com.madebylisek.fleetpilot.feature.auth

import android.os.SystemClock
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.madebylisek.fleetpilot.data.repository.AuthRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class EmailVerificationViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val authRepository: AuthRepository
) : ViewModel() {

    constructor(savedStateHandle: SavedStateHandle) : this(savedStateHandle, AuthRepository())

    private val _uiState = MutableStateFlow(EmailVerificationUiState())
    val uiState = _uiState.asStateFlow()

    private var activeUid: String? = null
    private var countdown: Job? = null
    private var request: Job? = null

    fun start(uid: String, sendAutomatically: Boolean) {
        if (activeUid == uid) return
        resetSession()

        activeUid = uid
        val user = authRepository.currentUser?.takeIf { it.uid == uid }
        _uiState.value = EmailVerificationUiState(
            email = user?.email,
            emailSent = savedStateHandle[sentKey(uid)] ?: false
        )
        if (user?.email.isNullOrBlank()) {
            showSessionUnavailable()
            return
        }

        updateCountdown(uid)
        val action = if (sendAutomatically && remainingMillis(uid) == 0L) {
            EmailVerificationAction.SEND
        } else {
            EmailVerificationAction.CHECK
        }
        perform(action, reportPending = false)
    }

    fun checkVerification() {
        perform(EmailVerificationAction.CHECK, reportPending = true)
    }

    fun resend() {
        val uid = activeUid ?: return
        if (remainingMillis(uid) == 0L) perform(EmailVerificationAction.SEND)
    }

    fun signOut(): Boolean {
        if (activeUid == null || _uiState.value.pendingAction != null) return false

        authRepository.signOut()
        resetSession()
        return true
    }

    fun resetSession() {
        request?.cancel()
        countdown?.cancel()
        activeUid = null
        _uiState.value = EmailVerificationUiState()
    }

    private fun perform(action: EmailVerificationAction, reportPending: Boolean = false) {
        val uid = activeUid ?: return
        val state = _uiState.value
        if (state.pendingAction != null || state.sessionUnavailable || state.isVerified) return

        _uiState.update { it.copy(pendingAction = action, message = null, error = null) }
        request = viewModelScope.launch {
            try {
                val user = authRepository.reloadUser(uid)
                val email = user?.email
                if (user == null || email.isNullOrBlank()) {
                    showSessionUnavailable()
                    return@launch
                }

                _uiState.update { it.copy(email = email) }
                when {
                    user.isEmailVerified -> {
                        authRepository.refreshIdToken(user)
                        if (authRepository.currentUser?.uid == uid) {
                            _uiState.update { it.copy(isVerified = true) }
                        } else {
                            showSessionUnavailable()
                        }
                    }

                    action == EmailVerificationAction.SEND -> {
                        authRepository.sendEmailVerification(user)
                        savedStateHandle[sentKey(uid)] = true
                        startCooldown(uid)
                        if (authRepository.currentUser?.uid == uid) {
                            _uiState.update { it.copy(emailSent = true) }
                        } else {
                            showSessionUnavailable()
                        }
                    }

                    reportPending -> _uiState.update {
                        it.copy(message = "Adres e-mail nie jest jeszcze potwierdzony. Otwórz link z wiadomości i sprawdź ponownie.")
                    }
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: FirebaseAuthInvalidUserException) {
                showSessionUnavailable()
            } catch (exception: FirebaseTooManyRequestsException) {
                if (action == EmailVerificationAction.SEND) startCooldown(uid)
                _uiState.update { it.copy(error = "Firebase ograniczył liczbę prób. Spróbuj ponownie później.") }
            } catch (exception: FirebaseNetworkException) {
                _uiState.update { it.copy(error = "Brak połączenia z internetem. Spróbuj ponownie.") }
            } catch (exception: Exception) {
                _uiState.update {
                    it.copy(error = "Nie udało się dokończyć operacji. Spróbuj ponownie.")
                }
            } finally {
                if (currentCoroutineContext().isActive) {
                    _uiState.update { it.copy(pendingAction = null) }
                }
            }
        }
    }

    private fun showSessionUnavailable() {
        _uiState.update {
            it.copy(
                email = null,
                sessionUnavailable = true,
                error = "Sesja jest niedostępna. Wróć do logowania i zaloguj się ponownie."
            )
        }
    }

    private fun startCooldown(uid: String) {
        savedStateHandle[cooldownKey(uid)] = SystemClock.elapsedRealtime()
        updateCountdown(uid)
    }

    private fun updateCountdown(uid: String) {
        countdown?.cancel()
        countdown = viewModelScope.launch {
            while (true) {
                val remaining = remainingMillis(uid)
                val seconds = ((remaining + 999) / 1_000).toInt()
                _uiState.update { it.copy(resendSeconds = seconds) }
                if (remaining == 0L) break
                delay(remaining - (seconds - 1) * 1_000L)
            }
        }
    }

    private fun remainingMillis(uid: String): Long {
        val startedAt = savedStateHandle.get<Long>(cooldownKey(uid)) ?: return 0
        val elapsed = SystemClock.elapsedRealtime() - startedAt
        return if (elapsed in 0 until RESEND_COOLDOWN_MILLIS) RESEND_COOLDOWN_MILLIS - elapsed else 0
    }

    private fun cooldownKey(uid: String) = "verification.cooldown.$uid"
    private fun sentKey(uid: String) = "verification.sent.$uid"

    private companion object {
        const val RESEND_COOLDOWN_MILLIS = 60_000L
    }
}
