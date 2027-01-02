package com.madebylisek.fleetpilot.feature.shared.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.madebylisek.fleetpilot.data.model.UserProfile
import com.madebylisek.fleetpilot.data.repository.UserRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileUiState(
    val profile: UserProfile? = null,
    val fullName: String = "",
    val phoneNumber: String = "",
    val fullNameError: String? = null,
    val phoneNumberError: String? = null,
    val loading: Boolean = true,
    val loadFailed: Boolean = false,
    val saving: Boolean = false,
    val saveFailed: Boolean = false,
    val saved: Boolean = false
) {
    val hasChanges: Boolean
        get() = profile?.let {
            fullName.trim() != it.fullName ||
                    phoneNumber.trim() != it.phoneNumber.orEmpty()
        } ?: false
}

class ProfileViewModel(
    private val uid: String,
    private val repository: UserRepository = UserRepository()
) : ViewModel() {

    private val _state = MutableStateFlow(ProfileUiState())
    val state = _state.asStateFlow()

    init {
        loadProfile()
    }

    fun loadProfile() {
        if (_state.value.saving) return

        _state.update {
            it.copy(
                loading = true,
                loadFailed = false
            )
        }

        viewModelScope.launch {
            try {
                val profile = requireNotNull(repository.getProfile(uid))

                _state.value = ProfileUiState(
                    profile = profile,
                    fullName = profile.fullName,
                    phoneNumber = profile.phoneNumber.orEmpty(),
                    loading = false
                )
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                _state.update {
                    it.copy(
                        loading = false,
                        loadFailed = true
                    )
                }
            }
        }
    }

    fun onFullNameChange(value: String) {
        if (_state.value.saving) return

        _state.update {
            it.copy(
                fullName = value.take(100),
                fullNameError = null,
                saveFailed = false,
                saved = false
            )
        }
    }

    fun onPhoneNumberChange(value: String) {
        if (_state.value.saving) return

        val sanitized = value.filter {
            it in '0'..'9' || it == '+' || it == ' ' || it == '-'
        }.take(30)

        _state.update {
            it.copy(
                phoneNumber = sanitized,
                phoneNumberError = null,
                saveFailed = false,
                saved = false
            )
        }
    }

    fun save() {
        val current = _state.value
        val profile = current.profile ?: return

        if (current.loading || current.saving || !current.hasChanges) return

        val fullName = current.fullName.trim()

        val phoneNumber = current.phoneNumber
            .filterNot { it.isWhitespace() || it == '-' }
            .takeIf { it.isNotEmpty() }

        val fullNameError = if (
            fullName.isBlank() || fullName.length > 100
        ) {
            "Wprowadź poprawne imię i nazwisko."
        } else {
            null
        }

        val phoneNumberError = if (
            phoneNumber != null &&
            !phoneNumber.matches(Regex("[+]?[0-9]{7,15}"))
        ) {
            "Wprowadź poprawny numer telefonu."
        } else {
            null
        }

        if (fullNameError != null || phoneNumberError != null) {
            _state.update {
                it.copy(
                    fullNameError = fullNameError,
                    phoneNumberError = phoneNumberError
                )
            }
            return
        }

        _state.update {
            it.copy(
                saving = true,
                saveFailed = false,
                saved = false
            )
        }

        viewModelScope.launch {
            try {
                repository.updatePersonalData(
                    uid = uid,
                    fullName = fullName,
                    phoneNumber = phoneNumber
                )

                _state.update {
                    it.copy(
                        profile = profile.copy(
                            fullName = fullName,
                            phoneNumber = phoneNumber
                        ),
                        fullName = fullName,
                        phoneNumber = phoneNumber.orEmpty(),
                        saving = false,
                        saved = true
                    )
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                _state.update {
                    it.copy(
                        saving = false,
                        saveFailed = true
                    )
                }
            }
        }
    }
}