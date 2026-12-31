package com.madebylisek.fleetpilot.feature.auth

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.madebylisek.fleetpilot.data.repository.AuthRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PasswordResetViewModel(
    private val authRepository: AuthRepository = AuthRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(PasswordResetUiState())
    val uiState = _uiState.asStateFlow()

    fun onEmailChange(value: String) {
        _uiState.update {
            it.copy(
                email = value,
                emailError = null,
                requestError = null,
                isSubmitted = false
            )
        }
    }

    fun sendResetLink() {
        val state = _uiState.value

        if (state.isLoading || state.isSubmitted) return

        val email = state.email.trim()

        val emailError = when {
            email.isBlank() ->
                "Wprowadź adres e-mail."

            !Patterns.EMAIL_ADDRESS.matcher(email).matches() ->
                "Wprowadź poprawny adres e-mail."

            else -> null
        }

        if (emailError != null) {
            _uiState.update {
                it.copy(emailError = emailError)
            }
            return
        }

        _uiState.update {
            it.copy(
                isLoading = true,
                emailError = null,
                requestError = null
            )
        }

        viewModelScope.launch {
            try {
                authRepository.sendPasswordResetEmail(email)
                markAsSubmitted()

            } catch (exception: CancellationException) {
                throw exception

            } catch (exception: FirebaseAuthInvalidUserException) {
                markAsSubmitted()

            } catch (exception: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        requestError = mapError(exception)
                    )
                }
            }
        }
    }

    private fun markAsSubmitted() {
        _uiState.update {
            it.copy(
                isLoading = false,
                isSubmitted = true,
                requestError = null
            )
        }
    }

    private fun mapError(exception: Exception): String {
        return when (exception) {
            is FirebaseNetworkException ->
                "Brak połączenia z internetem. Spróbuj ponownie."

            is FirebaseTooManyRequestsException ->
                "Zbyt wiele prób. Spróbuj ponownie później."

            else ->
                "Nie udało się przetworzyć żądania. Spróbuj ponownie."
        }
    }
}