package com.madebylisek.fleetpilot.feature.owner.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.madebylisek.fleetpilot.data.repository.UserRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class OwnerSearchCategory(val label: String) {
    ALL("Wszystko"),
    VEHICLES("Pojazdy"),
    DRIVERS("Kierowcy"),
    DEADLINES("Terminy")
}

data class OwnerDashboardUiState(
    val fullName: String? = null,
    val profileUnavailable: Boolean = false,
    val query: String = "",
    val searchCategory: OwnerSearchCategory = OwnerSearchCategory.ALL,
    val email: String? = null
)

class OwnerDashboardViewModel(
    private val users: UserRepository = UserRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(OwnerDashboardUiState())
    val uiState = _uiState.asStateFlow()

    private var profileRequested = false

    fun loadProfile(uid: String, force: Boolean = false) {
        if (profileRequested && !force) return
        profileRequested = true

        _uiState.update {
            it.copy(profileUnavailable = false)
        }

        viewModelScope.launch {
            try {
                val profile = users.getProfile(uid)
                val name = profile?.fullName?.takeIf {
                    it.isNotBlank()
                }

                _uiState.update {
                    it.copy(
                        fullName = name,
                        email = profile?.email,
                        profileUnavailable = name == null
                    )
                }

                profileRequested = name != null
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                profileRequested = false

                _uiState.update {
                    it.copy(profileUnavailable = true)
                }
            }
        }
    }

    fun onQueryChange(query: String) {
        _uiState.update { it.copy(query = query) }
    }

    fun onSearchCategoryChange(category: OwnerSearchCategory) {
        _uiState.update { it.copy(searchCategory = category) }
    }
}
