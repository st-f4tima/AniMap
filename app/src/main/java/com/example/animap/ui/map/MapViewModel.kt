package com.example.animap.ui.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import org.osmdroid.util.GeoPoint
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Neutral fallback used until a real location arrives (or if permission is denied). */
private val DefaultCenter = GeoPoint(14.5995, 120.9842)

/** Load a wider area than the circle so pins outside the radius still appear on the map. */
private const val LOAD_RADIUS_KM = 5.0

data class MapUiState(
    val center: GeoPoint = DefaultCenter,
    val located: Boolean = false,
    val filter: MapFilter = MapFilter.ALL,
    val radiusKm: Int = 2,
    val query: String = "",
    val allReports: List<MapReport> = emptyList(),
    val selectedId: String? = null,
) {
    /** Reports passing the chip filter + search text (shown as pins). */
    val visible: List<MapReport>
        get() = allReports.filter { r ->
            (filter.kind == null || r.kind == filter.kind) &&
                    (query.isBlank() || r.title.contains(query.trim(), ignoreCase = true))
        }

    /** Count shown in the "N reports in range" pill. */
    val inRangeCount: Int
        get() = visible.count { distanceKm(center, it.position) <= radiusKm }

    val selected: MapReport?
        get() = allReports.firstOrNull { it.id == selectedId }
}

class MapViewModel(
    private val source: MapReportsSource = FakeMapReportsSource(),
) : ViewModel() {

    private val _state = MutableStateFlow(MapUiState())
    val state: StateFlow<MapUiState> = _state.asStateFlow()

    private var loadJob: Job? = null

    init {
        load()
    }

    private fun load() {
        loadJob?.cancel() // avoid a stale default-center load overwriting the real one
        loadJob = viewModelScope.launch {
            val center = _state.value.center
            val reports = source.reportsAround(center, LOAD_RADIUS_KM)
            _state.update { it.copy(allReports = reports) }
        }
    }

    fun onLocation(latLng: GeoPoint) {
        _state.update { it.copy(center = latLng, located = true, selectedId = null) }
        load()
    }

    fun onFilter(filter: MapFilter) = _state.update { it.copy(filter = filter, selectedId = null) }
    fun onRadius(km: Int) = _state.update { it.copy(radiusKm = km) }
    fun onQuery(q: String) = _state.update { it.copy(query = q, selectedId = null) }
    fun select(id: String?) = _state.update { it.copy(selectedId = id) }
}