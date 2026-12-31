package com.madebylisek.fleetpilot.feature.owner.fleet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.madebylisek.fleetpilot.data.model.Vehicle
import com.madebylisek.fleetpilot.data.model.VehicleStatus
import com.madebylisek.fleetpilot.data.repository.VehicleRepository
import java.text.Collator
import java.util.Locale
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class FleetSort(val label: String) {
    NAME_ASC("Nazwa A–Z"), NAME_DESC("Nazwa Z–A"),
    MILEAGE_ASC("Przebieg rosnąco"), MILEAGE_DESC("Przebieg malejąco"),
    YEAR_DESC("Najmłodsze"), YEAR_ASC("Najstarsze")
}

private fun nameOrder(): Comparator<String> {
    val collator = Collator.getInstance(Locale.forLanguageTag("pl-PL"))
    return Comparator(collator::compare)
}

data class FleetFilters(
    val status: VehicleStatus? = null,
    val brand: String? = null,
    val model: String? = null,
    val sort: FleetSort = FleetSort.NAME_ASC
) {
    val count: Int get() = listOfNotNull(status, brand, model).size

    fun apply(vehicles: List<Vehicle>): List<Vehicle> {
        val byName = compareBy<Vehicle, String>(nameOrder()) { it.data.name }
        val comparator = when (sort) {
            FleetSort.NAME_ASC -> byName
            FleetSort.NAME_DESC -> byName.reversed()
            FleetSort.MILEAGE_ASC -> compareBy { it.currentMileageKm }
            FleetSort.MILEAGE_DESC -> compareByDescending { it.currentMileageKm }
            FleetSort.YEAR_DESC -> compareByDescending { it.data.productionYear }
            FleetSort.YEAR_ASC -> compareBy { it.data.productionYear }
        }
        return vehicles.filter {
            (status == null || it.status == status) &&
                (brand == null || it.data.brand.equals(brand, ignoreCase = true)) &&
                (model == null || it.data.model.equals(model, ignoreCase = true))
        }.sortedWith(comparator.then(byName).thenBy { it.id })
    }
}

data class FleetUiState(
    val vehicles: List<Vehicle> = emptyList(),
    val archivedVehicles: List<Vehicle> = emptyList(),
    val loading: Boolean = true,
    val error: Boolean = false,
    val cards: Boolean = true,
    val filters: FleetFilters = FleetFilters()
) {
    val visibleVehicles get() = filters.apply(vehicles)
    val brands get() = filterOptions(vehicles.map { it.data.brand })

    fun models(brand: String?) = if (brand == null) emptyList() else filterOptions(
        vehicles.filter { it.data.brand.equals(brand, ignoreCase = true) }.map { it.data.model }
    )

    fun search(query: String) = FleetFilters().apply(vehicles.filter { it.matches(query) })

    private fun filterOptions(values: List<String>) =
        values.sortedWith(nameOrder()).distinctBy { it.lowercase(Locale.ROOT) }
}

class FleetViewModel(
    private val organizationId: String,
    private val repository: VehicleRepository = VehicleRepository()
) : ViewModel() {
    private val _state = MutableStateFlow(FleetUiState())
    val state = _state.asStateFlow()
    private var observation: Job? = null

    init {
        reload()
    }

    fun reload() {
        observation?.cancel()
        _state.update { it.copy(loading = true, error = false) }
        observation = viewModelScope.launch {
            repository.observeVehicles(organizationId)
                .catch {
                    _state.update {
                        it.copy(vehicles = emptyList(), archivedVehicles = emptyList(), loading = false, error = true)
                    }
                }
                .collect { vehicles ->
                    val (active, archived) = vehicles.partition { it.archivedAt == null }
                    _state.update {
                        it.copy(
                            vehicles = active,
                            archivedVehicles = archived.sortedByDescending(Vehicle::archivedAt),
                            loading = false,
                            error = false
                        )
                    }
                }
        }
    }

    fun showCards(cards: Boolean) = _state.update { it.copy(cards = cards) }
    fun setFilters(filters: FleetFilters) = _state.update { it.copy(filters = filters) }
}
