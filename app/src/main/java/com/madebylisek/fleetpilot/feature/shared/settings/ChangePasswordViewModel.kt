package com.madebylisek.fleetpilot.feature.shared.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.madebylisek.fleetpilot.data.repository.AuthRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ChangePasswordUiState(
    val currentPassword: String = "",
    val newPassword: String = "",
    val confirmPassword: String = "",
    val currentPasswordError: String? = null,
    val newPasswordError: String? = null,
    val confirmPasswordError: String? = null,
    val requestError: String? = null,
    val saving: Boolean = false,
    val saved: Boolean = false
) {
    val hasChanges: Boolean
        get() = currentPassword.isNotEmpty() ||
                newPassword.isNotEmpty() ||
                confirmPassword.isNotEmpty()

    val canSubmit: Boolean
        get() = currentPassword.isNotEmpty() &&
                newPassword.isNotEmpty() &&
                confirmPassword.isNotEmpty() &&
                !saving &&
                !saved
}

class ChangePasswordViewModel(
    private val uid: String,
    private val repository: AuthRepository = AuthRepository()
) : ViewModel() {

    private val _state = MutableStateFlow(ChangePasswordUiState())
    val state = _state.asStateFlow()

    fun onCurrentPasswordChange(value: String) {
        if (_state.value.saving) return

        _state.update {
            it.copy(
                currentPassword = value,
                currentPasswordError = null,
                requestError = null
            )
        }
    }

    fun onNewPasswordChange(value: String) {
        if (_state.value.saving) return

        _state.update {
            it.copy(
                newPassword = value,
                newPasswordError = null,
                confirmPasswordError = null,
                requestError = null
            )
        }
    }

    fun onConfirmPasswordChange(value: String) {
        if (_state.value.saving) return

        _state.update {
            it.copy(
                confirmPassword = value,
                confirmPasswordError = null,
                requestError = null
            )
        }
    }

    fun submit() {
        val current = _state.value

        if (current.saving || current.saved) return

        val validated = current.copy(
            currentPasswordError = if (
                current.currentPassword.isEmpty()
            ) {
                "Wprowadź aktualne hasło."
            } else {
                null
            },
            newPasswordError = when {
                current.newPassword.codePointCount(
                    0,
                    current.newPassword.length
                ) < 12 ->
                    "Hasło musi mieć co najmniej 12 znaków."

                current.newPassword == current.currentPassword ->
                    "Nowe hasło musi różnić się od aktualnego."

                else -> null
            },
            confirmPasswordError = if (
                current.confirmPassword != current.newPassword
            ) {
                "Podane hasła nie są identyczne."
            } else {
                null
            },
            requestError = null
        )

        _state.value = validated

        if (
            validated.currentPasswordError != null ||
            validated.newPasswordError != null ||
            validated.confirmPasswordError != null
        ) {
            return
        }

        _state.update { it.copy(saving = true) }

        viewModelScope.launch {
            try {
                repository.changePassword(
                    uid = uid,
                    currentPassword = current.currentPassword,
                    newPassword = current.newPassword
                )

                _state.value = ChangePasswordUiState(
                    saved = true
                )
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _state.update {
                    when (exception) {
                        is FirebaseAuthInvalidCredentialsException ->
                            it.copy(
                                saving = false,
                                currentPasswordError =
                                    "Nie udało się potwierdzić aktualnego hasła."
                            )

                        is FirebaseAuthWeakPasswordException ->
                            it.copy(
                                saving = false,
                                newPasswordError =
                                    "Wybierz silniejsze hasło."
                            )

                        else -> it.copy(
                            saving = false,
                            requestError = requestError(exception)
                        )
                    }
                }
            }
        }
    }

    private fun requestError(exception: Exception): String =
        when (exception) {
            is FirebaseNetworkException ->
                "Brak połączenia z internetem. Spróbuj ponownie."

            is FirebaseTooManyRequestsException ->
                "Zbyt wiele prób. Spróbuj ponownie później."

            is FirebaseAuthInvalidUserException ->
                "Sesja wygasła. Zaloguj się ponownie."

            else ->
                "Nie udało się zmienić hasła. Spróbuj ponownie."
        }

    override fun onCleared() {
        _state.value = ChangePasswordUiState()
        super.onCleared()
    }
}