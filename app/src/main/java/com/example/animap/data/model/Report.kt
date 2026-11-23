package com.example.animap.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.PropertyName

data class Report(
    @DocumentId val id: String = "",
    val animal: String = "CAT",
    val createdAt: Timestamp? = null,
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val reporterId: String = "",
    val status: String = "WAITING",
    val title: String = "",
    val type: String = "STRAY",

    // Local UI-computed fields (ignored by Firestore serialization)
    @get:PropertyName("ignore_pending") val isPendingSync: Boolean = false,
    @get:PropertyName("ignore_distance") val distanceKm: Double? = null
) {
    val severityLabel: String
        get() = when (type.uppercase()) {
            "CRITICAL", "INJURED" -> "Critical"
            "MISSING" -> "Missing"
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
