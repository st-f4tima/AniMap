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

data class HomeUiState(
    val allReports: List<Report> = emptyList(),
    val filteredReports: List<Report> = emptyList(),
    val selectedFilter: ReportFilter = ReportFilter.ALL,
    val isOffline: Boolean = false,
    val isRefreshing: Boolean = false,
    val pendingSyncCount: Int = 0,
    val currentUserId: String = "demo_user",
    val unreadNotifications: Int = 1,
    val myTasksCount: Int = 2,
    val lastUpdatedLabel: String = "Updated just now"
)

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ReportRepository(application)
    private val currentUid = FirebaseAuth.getInstance().currentUser?.uid ?: "demo_user"

    private val _selectedFilter = MutableStateFlow(ReportFilter.ALL)
    private val _isOffline = MutableStateFlow(!checkIsOnline(application))
    private val _isRefreshing = MutableStateFlow(false)
    private val _userCoords = MutableStateFlow<Pair<Double, Double>?>(null)
    private val _lastUpdatedLabel = MutableStateFlow("Updated just now")

    val uiState: StateFlow<HomeUiState> = combine(
        repository.observeReports(),
        _selectedFilter,
        _isOffline,
        _isRefreshing,
        _userCoords
    ) { rawReports, filter, offline, refreshing, coords ->
        // Fallback to seed coordinates (Lucena area) if emulator GPS isn't mocked yet
        val (uLat, uLng) = coords ?: (13.9498 to 121.6290)

        val enriched = rawReports.map { report ->
            val dist = if (report.lat != 0.0 && report.lng != 0.0) {
                repository.calculateDistanceKm(uLat, uLng, report.lat, report.lng)
            } else null
            report.copy(distanceKm = dist)
        }

        // Keep reports within 2 km (or pending local reports)
        val nearbyRadiusReports = enriched.filter {
            it.isPendingSync || (it.distanceKm ?: 0.0) <= 2.0
        }

        val filtered = when (filter) {
            ReportFilter.ALL -> nearbyRadiusReports
            ReportFilter.CRITICAL -> nearbyRadiusReports.filter { it.severityLabel == "Critical" }
            ReportFilter.NEARBY -> nearbyRadiusReports.filter { (it.distanceKm ?: 99.0) <= 0.8 }
            ReportFilter.UNCLAIMED -> nearbyRadiusReports.filter { it.statusLabel == "Unclaimed" }
        }

        HomeUiState(
            allReports = nearbyRadiusReports,
            filteredReports = filtered,
            selectedFilter = filter,
            isOffline = offline,
            isRefreshing = refreshing,
            pendingSyncCount = nearbyRadiusReports.count { it.isPendingSync },
            currentUserId = currentUid,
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

    fun selectFilter(filter: ReportFilter) {
        _selectedFilter.value = filter
    }

    fun refresh() {
        viewModelScope.launch {
            _isRefreshing.value = true
            refreshLocation()
            delay(600) // Smooth pull-to-refresh feedback
            _lastUpdatedLabel.value = "Updated just now"
            _isRefreshing.value = false
        }
    }

    fun syncNow() {
        viewModelScope.launch {
            _isRefreshing.value = true
            try {
                repository.syncPendingWrites()
            } catch (_: Exception) {
                // Will auto-retry once connection stabilizes
            } finally {
                _isRefreshing.value = false
            }
        }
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
