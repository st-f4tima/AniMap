package com.example.animap.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

data class Report(
    @DocumentId val id: String = "",
    val animal: String = "CAT",
    @ServerTimestamp val createdAt: Timestamp? = null,
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val reporterId: String = "",
    val status: String = "WAITING",
    val title: String = "",
    val type: String = "STRAY",

    // --- Step 1: Supabase Storage Photo ---
    val photoUrl: String? = null,
    val photoStoragePath: String? = null,

    // --- Step 2: Exact Location & Address Label ---
    val exactLat: Double = 0.0,
    val exactLng: Double = 0.0,
    val locationLabel: String = "",
    val gpsAccuracyMeters: Float? = null,

    // --- Step 3: Condition, Observations & Severity ---
    val condition: String = "",          // "Injured", "Healthy", "Missing"
    val observations: List<String> = emptyList(), // e.g., ["Bleeding", "Can't move"]
    val severity: String = "",           // "Critical", "High", "Moderate", "Low"

    // --- Step 4: Review Details & Claiming ---
    val description: String = "",
    val reporterFirstName: String? = null,
    val claimedById: String? = null,

    // Local UI-computed fields (ignored by Firestore serialization)
    @get:PropertyName("ignore_pending") val isPendingSync: Boolean = false,
    @get:PropertyName("ignore_distance") val distanceKm: Double? = null
) {
    val severityLabel: String
        get() = when {
            severity.isNotBlank() -> severity.lowercase().replaceFirstChar { it.uppercase() }
            type.equals("CRITICAL", ignoreCase = true) ||
                    type.equals("INJURED", ignoreCase = true) -> "Critical"
            type.equals("MISSING", ignoreCase = true) -> "Missing"
            else -> "Moderate"
        }

    val statusLabel: String
        get() = when {
            isPendingSync -> "Pending sync"
            status.equals("WAITING", ignoreCase = true) ||
                    status.equals("UNCLAIMED", ignoreCase = true) -> "Unclaimed"
            status.equals("OPEN", ignoreCase = true) -> "Open"
            else -> status.lowercase().replaceFirstChar { it.uppercase() }
        }
}

enum class ReportFilter(val label: String) {
    ALL("All"),
    CRITICAL("Critical"),
    NEARBY("Nearby"),
    UNCLAIMED("Unclaimed")
}