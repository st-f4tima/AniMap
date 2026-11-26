package com.example.animap.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

data class Report(
    @DocumentId val id: String = "",
    val animal: String = "CAT",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @get:PropertyName("approxLat") @set:PropertyName("approxLat") var lat: Double = 0.0,
    @get:PropertyName("approxLng") @set:PropertyName("approxLng") var lng: Double = 0.0,
    @get:PropertyName("reporterUid") @set:PropertyName("reporterUid") var reporterId: String = "",
    val status: String = "REPORTED",
    val title: String = "",
    val type: String = "STRAY",
    val photoUrl: String? = null,
    val condition: String = "",
    @get:PropertyName("factors") @set:PropertyName("factors") var observations: List<String> = emptyList(),
    val severity: String = "",
    val severityRank: Long = 0L,
    val description: String = "",
    val reporterFirstName: String? = null,
    @get:PropertyName("claimedBy") @set:PropertyName("claimedBy") var claimedById: String? = null,
    @get:PropertyName("claimedByName") @set:PropertyName("claimedByName") var claimedByName: String? = null,
    val claimedAt: Timestamp? = null,
    val shareFirstName: Boolean = false,
    val submittedAt: Timestamp? = null,
    @get:PropertyName("ignore_pending") val isPendingSync: Boolean = false,
    @get:PropertyName("ignore_distance") val distanceKm: Double? = null
) {
    val displayTitle: String
        get() = title.ifBlank {
            val cond = condition.lowercase().replaceFirstChar { it.uppercase() }
            val anim = animal.lowercase().replaceFirstChar { it.uppercase() }
            listOf(cond, anim).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "Animal report" }
        }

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
            status.equals("REPORTED", ignoreCase = true) ||
                    status.equals("WAITING", ignoreCase = true) ||
                    status.equals("UNCLAIMED", ignoreCase = true) -> "Unclaimed"
            status.equals("OPEN", ignoreCase = true) -> "Open"
            else -> status.lowercase().replaceFirstChar { it.uppercase() }
        }
}

enum class ReportFilter(val label: String) {
    ALL("All"),
    CRITICAL("Critical"),
    UNCLAIMED("Unclaimed"),
    UNDER_1KM("< 1 km"),
    YOURS("Yours")
}