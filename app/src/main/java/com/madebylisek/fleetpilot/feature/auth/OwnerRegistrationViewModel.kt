package com.madebylisek.fleetpilot.feature.auth

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.madebylisek.fleetpilot.data.model.UserRole
import com.madebylisek.fleetpilot.data.repository.AuthRepository
import com.madebylisek.fleetpilot.data.repository.UserRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class OwnerRegistrationViewModel(
    private val authRepository: AuthRepository = AuthRepository(),
    private val userRepository: UserRepository = UserRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(OwnerRegistrationUiState())
    val uiState = _uiState.asStateFlow()

    private var profileUid: String? = null

    init {
        authRepository.currentUser?.let(::checkProfile)
    }

    fun onFullNameChange(value: String) {
        _uiState.update { it.copy(fullName = value, fullNameError = null) }
    }

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, emailError = null, requestError = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, passwordError = null, requestError = null) }
    }

    fun onTermsChange(accepted: Boolean) {
        _uiState.update { it.copy(termsAccepted = accepted, termsError = null) }
    }

    fun submit() {
        val state = _uiState.value
        if (state.isLoading) return

        when (state.step) {
            OwnerRegistrationStep.CHECK_PROFILE -> {
                val user = authRepository.currentUser
                if (user == null || user.uid != profileUid) showSessionChanged()
                else checkProfile(user)
            }

            OwnerRegistrationStep.CREATE_ACCOUNT -> {
                val user = authRepository.currentUser
                if (user == null) submitForm(state, createAccount = true) else checkProfile(user)
            }

            OwnerRegistrationStep.SAVE_PROFILE -> submitForm(state, createAccount = false)
            OwnerRegistrationStep.COMPLETE,
            OwnerRegistrationStep.ROLE_CONFLICT,
            OwnerRegistrationStep.SESSION_CHANGED -> Unit
        }
    }

    private fun checkProfile(user: FirebaseUser) {
        profileUid = user.uid
        _uiState.value = OwnerRegistrationUiState(
            step = OwnerRegistrationStep.CHECK_PROFILE,
            email = user.email.orEmpty(),
            isLoading = true
        )

        viewModelScope.launch {
            try {
                val profile = userRepository.getProfile(user.uid)
                if (authRepository.currentUser?.uid != user.uid) {
                    showSessionChanged()
                } else if (profile == null) {
                    _uiState.update {
                        it.copy(step = OwnerRegistrationStep.SAVE_PROFILE, isLoading = false)
                    }
                } else {
                    showProfileResult(user.uid, profile.role, profileCreated = false)
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        requestError = "Nie udało się sprawdzić profilu. Spróbuj ponownie."
                    )
                }
            }
        }
    }

    private fun submitForm(state: OwnerRegistrationUiState, createAccount: Boolean) {
        val fullName = state.fullName.trim()
        val email = state.email.trim()
        val validated = state.copy(
            fullNameError = when {
                fullName.isEmpty() -> "Wprowadź imię i nazwisko."
                fullName.codePointCount(0, fullName.length) > 100 ->
                    "Imię i nazwisko może mieć najwyżej 100 znaków."
                else -> null
            },
            emailError = when {
                !createAccount -> null
                email.isEmpty() -> "Wprowadź adres e-mail."
                !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> "Wprowadź poprawny adres e-mail."
                else -> null
            },
            passwordError = if (createAccount && state.password.codePointCount(0, state.password.length) < 12) {
                "Hasło musi mieć co najmniej 12 znaków."
            } else {
                null
            },
            termsError = if (state.termsAccepted) null else
                "Zaakceptuj regulamin i potwierdź zapoznanie się z polityką prywatności.",
            requestError = null
        )
        if (validated.fullNameError != null || validated.emailError != null ||
            validated.passwordError != null || validated.termsError != null
        ) {
            _uiState.value = validated
            return
        }

        _uiState.value = validated.copy(fullName = fullName, email = email, isLoading = true)
        viewModelScope.launch {
            if (createAccount) {
                createAccountAndProfile(fullName, email, state.password)
            } else {
                val user = authRepository.currentUser
                if (user == null || user.uid != profileUid) showSessionChanged()
                else saveProfile(user, fullName)
            }
        }
    }

    private suspend fun createAccountAndProfile(fullName: String, email: String, password: String) {
        val user = try {
            authRepository.createAccount(email, password)
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            _uiState.update {
                it.copy(isLoading = false, requestError = accountError(exception))
            }
            return
        }

        profileUid = user.uid
        _uiState.update {
            it.copy(
                step = OwnerRegistrationStep.SAVE_PROFILE,
                email = user.email.orEmpty(),
                password = ""
            )
        }
        saveProfile(user, fullName)
    }

    private suspend fun saveProfile(user: FirebaseUser, fullName: String) {
        try {
            val result = userRepository.createOwnerProfileIfMissing(
                uid = user.uid,
                fullName = fullName,
                email = requireNotNull(user.email)
            )
            if (authRepository.currentUser?.uid == user.uid) {
                showProfileResult(user.uid, result.role, result.created)
            } else {
                showSessionChanged()
            }
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    requestError = "Konto zostało utworzone. Zapis profilu nie został potwierdzony. Spróbuj ponownie."
                )
            }
        }
    }

    private fun showProfileResult(uid: String, role: UserRole, profileCreated: Boolean) {
        val step = when (role) {
            UserRole.OWNER -> OwnerRegistrationStep.COMPLETE
            UserRole.DRIVER -> OwnerRegistrationStep.ROLE_CONFLICT
        }
        val verification = if (role == UserRole.OWNER) {
            OwnerVerificationEntry(uid, sendAutomatically = profileCreated)
        } else {
            null
        }
        _uiState.update {
            it.copy(
                step = step,
                password = "",
                isLoading = false,
                requestError = null,
                verification = verification
            )
        }
    }

    private fun showSessionChanged() {
        profileUid = null
        _uiState.value = OwnerRegistrationUiState(
            step = OwnerRegistrationStep.SESSION_CHANGED,
            requestError = "Sesja się zmieniła. Wróć do logowania, aby dokończyć rejestrację."
        )
    }

    private fun accountError(exception: Exception): String = when (exception) {
        is FirebaseNetworkException -> "Brak połączenia z internetem. Spróbuj ponownie."
        is FirebaseTooManyRequestsException -> "Zbyt wiele prób. Spróbuj ponownie później."
        is FirebaseAuthWeakPasswordException -> "Wybierz silniejsze hasło."
        else -> "Nie udało się utworzyć konta. Sprawdź dane i spróbuj ponownie."
    }
}
