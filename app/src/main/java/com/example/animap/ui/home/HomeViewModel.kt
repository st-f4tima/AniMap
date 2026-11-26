package com.example.animap.ui.home

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.animap.data.model.Report
import com.example.animap.data.model.ReportFilter
import com.example.animap.data.repository.ReportRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Locale

data class HomeUiState(
    val allReports: List<Report> = emptyList(),
    val filteredReports: List<Report> = emptyList(),
    val activeFilters: Set<ReportFilter> = emptySet(), // empty = ALL
    val isOffline: Boolean = false,
    val isRefreshing: Boolean = false,
    val pendingSyncCount: Int = 0,
    val currentUserId: String = "demo_user",
    val unreadNotifications: Int = 0,
    val myTasksCount: Int = 0,
    val lastUpdatedLabel: String = "Updated just now"
)

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        private const val MAX_RADIUS_KM = 2.0
        private val COMPLETED_STATUSES = setOf("FED", "TREATED", "RESCUED", "RESOLVED")
    }

    private val repository = ReportRepository(application)

    private val _activeFilters = MutableStateFlow<Set<ReportFilter>>(emptySet())
    private val _isOffline = MutableStateFlow(!checkIsOnline(application))
    private val _isRefreshing = MutableStateFlow(false)
    private val _userCoords = MutableStateFlow<Pair<Double, Double>?>(null)
    private val _lastUpdatedLabel = MutableStateFlow("Updated just now")
    private val _currentUid = MutableStateFlow(
        FirebaseAuth.getInstance().currentUser?.uid ?: "demo_user"
    )

    val uiState: StateFlow<HomeUiState> = combine(
        repository.observeReports(),
        _activeFilters,
        _isOffline,
        _isRefreshing,
        _userCoords,
        _currentUid
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val rawReports = values[0] as List<Report>
        @Suppress("UNCHECKED_CAST")
        val filters = values[1] as Set<ReportFilter>
        val offline = values[2] as Boolean
        val refreshing = values[3] as Boolean
        @Suppress("UNCHECKED_CAST")
        val coords = values[4] as Pair<Double, Double>?
        val uid = values[5] as String

        val (uLat, uLng) = coords ?: (13.9498 to 121.6290)

        val enriched = rawReports.map { report ->
            val dist = if (report.lat != 0.0 && report.lng != 0.0) {
                repository.calculateDistanceKm(uLat, uLng, report.lat, report.lng)
            } else null
            report.copy(distanceKm = dist)
        }

        val withinRadius = enriched
            .filter { report ->
                report.isPendingSync ||
                        (report.distanceKm != null && report.distanceKm <= MAX_RADIUS_KM)
            }
            .sortedWith(
                compareByDescending<Report> { it.isPendingSync }
                    .thenByDescending { it.severityLabel == "Critical" }
                    .thenBy { it.distanceKm ?: Double.MAX_VALUE }
            )

        val showCompleted = ReportFilter.YOURS in filters
        val baseNearby = if (showCompleted) {
            withinRadius
        } else {
            withinRadius.filter { it.status.uppercase(Locale.US) !in COMPLETED_STATUSES }
        }

        val filtered = if (filters.isEmpty()) {
            baseNearby
        } else {
            baseNearby.filter { report ->
                filters.all { filter ->
                    when (filter) {
                        ReportFilter.ALL -> true
                        ReportFilter.CRITICAL -> report.severityLabel == "Critical"
                        ReportFilter.UNCLAIMED -> report.statusLabel == "Unclaimed"
                        ReportFilter.UNDER_1KM -> (report.distanceKm ?: 99.0) <= 1.0
                        ReportFilter.YOURS -> report.reporterId == uid
                    }
                }
            }
        }

        val activeClaimedCount = enriched.count {
            it.claimedById == uid && it.status.uppercase(Locale.US) !in COMPLETED_STATUSES
        }

        HomeUiState(
            allReports = withinRadius,
            filteredReports = filtered,
            activeFilters = filters,
            isOffline = offline,
            isRefreshing = refreshing,
            pendingSyncCount = withinRadius.count { it.isPendingSync },
            currentUserId = uid,
            myTasksCount = activeClaimedCount,
            lastUpdatedLabel = _lastUpdatedLabel.value
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    init {
        observeNetworkConnectivity(application)
        refreshLocation()
    }

    fun toggleFilter(filter: ReportFilter) {
        if (filter == ReportFilter.ALL) {
            _activeFilters.value = emptySet()
            return
        }
        _activeFilters.update { current ->
            if (filter in current) current - filter else current + filter
        }
    }

    fun refresh() {
        _currentUid.value = FirebaseAuth.getInstance().currentUser?.uid ?: "demo_user"
        viewModelScope.launch {
            _isRefreshing.value = true
            refreshLocation()
            delay(600)
            _lastUpdatedLabel.value = "Updated just now"
            _isRefreshing.value = false
        }
    }

    fun syncNow() {
        repository.syncPendingWrites()
    }

    private fun refreshLocation() {
        viewModelScope.launch {
            _userCoords.value = repository.getCurrentLocation()
        }
    }

    private fun observeNetworkConnectivity(context: Context) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()

        cm.registerNetworkCallback(request, object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                _isOffline.value = false
            }

            override fun onLost(network: Network) {
                _isOffline.value = true
            }
        })
    }

    private fun checkIsOnline(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}