package com.example.animap.ui.map

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.animap.data.model.Report
import com.example.animap.data.repository.ReportRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.osmdroid.util.GeoPoint
import java.util.Locale

// Lucena City fallback

private val DefaultCenter = GeoPoint(13.9414, 121.6234)
private val COMPLETED_STATUSES = setOf("FED", "TREATED", "RESCUED", "RESOLVED", "CLOSED")

data class MapUiState(
    val center: GeoPoint = DefaultCenter,
    val located: Boolean = false,
    val filter: MapFilter = MapFilter.ALL,
    val radiusKm: Int = 2,
    val query: String = "",
    val allReports: List<MapReport> = emptyList(),
    val selectedId: String? = null,
    val selectedExactPoint: GeoPoint? = null,
    val myTasksCount: Int = 0,
) {
    /** Reports within the active radius passing chip filter + search text. */
    val visible: List<MapReport>
        get() {
            val trimmedQuery = query.trim()
            return allReports.filter { r ->
                val inRadius = distanceKm(center, r.position) <= radiusKm
                val matchesFilter = when (filter) {
                    MapFilter.ALL -> r.kind != PinKind.RESOLVED
                    else -> r.kind == filter.kind
                }
                val matchesQuery = trimmedQuery.isEmpty() ||
                        r.searchableText.contains(trimmedQuery, ignoreCase = true)
                inRadius && matchesFilter && matchesQuery
            }
        }

    /** Count shown in the "N reports in range" pill. */
    val inRangeCount: Int
        get() = visible.size

    val selected: MapReport?
        get() = allReports.firstOrNull { it.id == selectedId }
}

@OptIn(ExperimentalCoroutinesApi::class)
class MapViewModel(
    app: Application,
) : AndroidViewModel(app) {

    private val repository = ReportRepository(app)
    private val firebaseAuth = FirebaseAuth.getInstance()

    private val _state = MutableStateFlow(MapUiState())
    val state: StateFlow<MapUiState> = _state.asStateFlow()

    private val centerFlow = MutableStateFlow(_state.value.center)

    private val authUidFlow = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            trySend(auth.currentUser?.uid.orEmpty())
        }
        firebaseAuth.addAuthStateListener(listener)
        awaitClose { firebaseAuth.removeAuthStateListener(listener) }
    }.distinctUntilChanged()

    init {
        centerFlow
            .flatMapLatest { center ->
                repository.observeReportsInRadius(
                    centerLat = center.latitude,
                    centerLng = center.longitude,
                )
            }
            .onEach { reports ->
                val mapped = reports
                    .filter { it.lat != 0.0 || it.lng != 0.0 }
                    .map { it.toMapReport() }
                _state.update { it.copy(allReports = mapped) }
            }
            .launchIn(viewModelScope)

        authUidFlow
            .flatMapLatest { uid ->
                if (uid.isBlank()) flowOf(emptyList())
                else repository.observeMyTasks(uid)
            }
            .onEach { tasks ->
                val activeTasks = tasks.count {
                    it.status.uppercase(Locale.US) !in COMPLETED_STATUSES
                }
                _state.update { it.copy(myTasksCount = activeTasks) }
            }
            .launchIn(viewModelScope)
    }

    fun onLocation(latLng: GeoPoint) {
        val wasLocated = _state.value.located
        if (!wasLocated || distanceKm(centerFlow.value, latLng) >= 0.1) {
            centerFlow.value = latLng
        }
        _state.update { it.copy(center = latLng, located = true) }
    }

    fun onFilter(filter: MapFilter) = _state.update {
        it.copy(filter = filter, selectedId = null, selectedExactPoint = null)
    }

    fun onRadius(km: Int) = _state.update { it.copy(radiusKm = km.coerceIn(1, 2)) }

    fun onQuery(q: String) = _state.update {
        it.copy(query = q, selectedId = null, selectedExactPoint = null)
    }

    fun select(id: String?) {
        _state.update { it.copy(selectedId = id, selectedExactPoint = null) }
        if (id.isNullOrBlank()) return

        val report = _state.value.allReports.firstOrNull { it.id == id } ?: return
        val uid = firebaseAuth.currentUser?.uid.orEmpty()
        if (uid.isBlank()) return

        viewModelScope.launch {
            val exact = repository.getExactLocationIfAuthorized(
                reportId = report.id,
                reporterUid = report.reporterId,
                claimedById = report.claimedById,
                currentUserUid = uid,
            )
            if (exact != null && _state.value.selectedId == id) {
                _state.update {
                    it.copy(selectedExactPoint = GeoPoint(exact.lat, exact.lng))
                }
            }
        }
    }
}

private fun Report.toMapReport(): MapReport {
    val point = GeoPoint(lat, lng)
    val statusUpper = status.uppercase(Locale.US)
    val pinKind = when {
        statusUpper in COMPLETED_STATUSES -> PinKind.RESOLVED
        severity.equals("CRITICAL", ignoreCase = true) -> PinKind.CRITICAL
        severity.equals("HIGH", ignoreCase = true) ||
                severity.equals("URGENT", ignoreCase = true) -> PinKind.URGENT
        severity.equals("LOW", ignoreCase = true) ||
                severity.equals("MODERATE", ignoreCase = true) -> PinKind.MODERATE
        else -> PinKind.UNVERIFIED
    }
    val createdMillis = createdAt?.toDate()?.time ?: System.currentTimeMillis()
    val cleanStatus = statusLabel.replace('_', ' ')
    val searchCorpus = listOf(
        displayTitle,
        animal,
        condition,
        description,
        cleanStatus,
        pinKind.label,
    ).filter { it.isNotBlank() }.joinToString(" ")

    return MapReport(
        id = id,
        title = displayTitle,
        kind = pinKind,
        position = point,
        status = cleanStatus,
        createdAtMillis = createdMillis,
        photoUrl = photoUrl,
        animal = animal,
        reporterId = reporterId,
        claimedById = claimedById,
        searchableText = searchCorpus,
    )
}