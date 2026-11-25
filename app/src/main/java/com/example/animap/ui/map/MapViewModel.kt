package com.example.animap.ui.map

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.animap.data.model.Report
import com.example.animap.data.repository.ReportRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import org.osmdroid.util.GeoPoint

/** Lucena City fallback used until a real location arrives (or if permission is denied). */
private val DefaultCenter = GeoPoint(13.9414, 121.6234)

data class MapUiState(
    val center: GeoPoint = DefaultCenter,
    val located: Boolean = false,
    val filter: MapFilter = MapFilter.ALL,
    val radiusKm: Int = 2,
    val query: String = "",
    val allReports: List<MapReport> = emptyList(),
    val selectedId: String? = null,
) {
    /** Reports within the active radius passing chip filter + search text. */
    val visible: List<MapReport>
        get() = allReports.filter { r ->
            distanceKm(center, r.position) <= radiusKm &&
                    (filter.kind == null || r.kind == filter.kind) &&
                    (query.isBlank() || r.title.contains(query.trim(), ignoreCase = true))
        }

    /** Count shown in the "N reports in range" pill. */
    val inRangeCount: Int
        get() = visible.size

    val selected: MapReport?
        get() = allReports.firstOrNull { it.id == selectedId }
}

class MapViewModel(
    app: Application,
) : AndroidViewModel(app) {

    private val repository = ReportRepository(app)
    private val rawReports = MutableStateFlow<List<Report>>(emptyList())
    private val centerFlow = MutableStateFlow(DefaultCenter)

    private val _state = MutableStateFlow(MapUiState())
    val state: StateFlow<MapUiState> = _state.asStateFlow()

    init {
        repository.observeReports()
            .onEach { reports -> rawReports.value = reports }
            .launchIn(viewModelScope)

        combine(rawReports, centerFlow) { reports, center ->
            reports
                .filter { it.lat != 0.0 || it.lng != 0.0 }
                .map { it.toMapReport(center) }
        }.onEach { mapped ->
            _state.update { it.copy(allReports = mapped) }
        }.launchIn(viewModelScope)
    }

    fun onLocation(latLng: GeoPoint) {
        centerFlow.value = latLng
        _state.update { it.copy(center = latLng, located = true, selectedId = null) }
    }

    fun onFilter(filter: MapFilter) = _state.update { it.copy(filter = filter, selectedId = null) }
    fun onRadius(km: Int) = _state.update { it.copy(radiusKm = km.coerceIn(1, 2)) }
    fun onQuery(q: String) = _state.update { it.copy(query = q, selectedId = null) }
    fun select(id: String?) = _state.update { it.copy(selectedId = id) }
}

private fun Report.toMapReport(origin: GeoPoint): MapReport {
    val point = GeoPoint(lat, lng)
    val pinKind = when {
        status.equals("RESOLVED", ignoreCase = true) ||
                status.equals("CLOSED", ignoreCase = true) -> PinKind.RESOLVED
        severity.equals("CRITICAL", ignoreCase = true) -> PinKind.CRITICAL
        severity.equals("HIGH", ignoreCase = true) ||
                severity.equals("URGENT", ignoreCase = true) -> PinKind.URGENT
        severity.equals("LOW", ignoreCase = true) ||
                severity.equals("MODERATE", ignoreCase = true) -> PinKind.MODERATE
        else -> PinKind.UNVERIFIED
    }
    val createdMillis = createdAt?.toDate()?.time ?: System.currentTimeMillis()
    val dist = distanceKm(origin, point)

    return MapReport(
        id = id,
        title = "$displayTitle (${String.format("%.1f km", dist)})",
        kind = pinKind,
        position = point,
        status = statusLabel,
        createdAtMillis = createdMillis,
        photoUrl = photoUrl,
        animal = animal,
    )
}