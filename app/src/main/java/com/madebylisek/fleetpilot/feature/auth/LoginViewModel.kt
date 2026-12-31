package com.madebylisek.fleetpilot.feature.auth

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import com.madebylisek.fleetpilot.data.repository.AuthRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class LoginViewModel(
    private val authRepository: AuthRepository = AuthRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState = _uiState.asStateFlow()

    private val _loginSuccessful = MutableStateFlow(false)
    val loginSuccessful = _loginSuccessful.asStateFlow()

    fun resetAfterSignOut() {
        _loginSuccessful.value = false
        _uiState.value = LoginUiState()
    }

    fun onEmailChange(value: String) {
        _uiState.update {
            it.copy(
                email = value,
                emailError = null,
                loginError = null
            )
        }
    }

    fun onPasswordChange(value: String) {
        _uiState.update {
            it.copy(
                password = value,
                passwordError = null,
                loginError = null
            )
        }
    }

    fun login() {
        val state = _uiState.value

        if (state.isLoading || _loginSuccessful.value) return

        val email = state.email.trim()
        val password = state.password

        val emailError = when {
            email.isBlank() ->
                "Wprowadź adres e-mail."

            !Patterns.EMAIL_ADDRESS.matcher(email).matches() ->
                "Wprowadź poprawny adres e-mail."

            else -> null
        }

        val passwordError = if (password.isEmpty()) {
            "Wprowadź hasło."
        } else {
            null
        }

        if (emailError != null || passwordError != null) {
            _uiState.update {
                it.copy(
                    emailError = emailError,
                    passwordError = passwordError
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                isLoading = true,
                loginError = null
            )
        }

        viewModelScope.launch {
            try {
                authRepository.signIn(email, password)

                _uiState.update {
                    it.copy(
                        password = "",
                        isLoading = false
                    )
                }

                _loginSuccessful.value = true

            } catch (exception: CancellationException) {
                throw exception

            } catch (exception: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        loginError = mapLoginError(exception)
                    )
                }
            }
        }
    }

    private fun mapLoginError(exception: Exception): String {
        return when (exception) {
            is FirebaseNetworkException ->
                "Brak połączenia z internetem. Spróbuj ponownie."

            is FirebaseTooManyRequestsException ->
                "Zbyt wiele prób logowania. Spróbuj ponownie później."

            is FirebaseAuthException -> when (exception.errorCode) {
                "ERROR_INVALID_CREDENTIAL",
                "ERROR_INVALID_LOGIN_CREDENTIALS",
                "ERROR_WRONG_PASSWORD",
                "ERROR_USER_NOT_FOUND" ->
                    "Nieprawidłowy adres e-mail lub hasło."

                "ERROR_USER_DISABLED" ->
                    "To konto zostało zablokowane."

                else ->
                    "Nie udało się zalogować. Spróbuj ponownie."
            }

            else ->
                "Wystąpił nieoczekiwany błąd. Spróbuj ponownie."
        }
    }
}
