package com.example.animap.ui.map

import org.osmdroid.util.GeoPoint
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

enum class PinKind(val label: String) {
    CRITICAL("Critical"),
    URGENT("Urgent"),
    MODERATE("Moderate"),
    UNVERIFIED("Unverified"),
    RESOLVED("Resolved"),
}

enum class MapFilter(val label: String, val kind: PinKind?) {
    ALL("All", null),
    CRITICAL("Critical", PinKind.CRITICAL),
    URGENT("Urgent", PinKind.URGENT),
    MODERATE("Moderate", PinKind.MODERATE),
    RESOLVED("Resolved", PinKind.RESOLVED),
}

data class MapReport(
    val id: String,
    val title: String,
    val kind: PinKind,
    val position: GeoPoint,
    val status: String,
    val createdAtMillis: Long,
    val photoUrl: String? = null,
    val animal: String = "dog",
    val reporterId: String = "",
    val claimedById: String? = null,
    val searchableText: String = "",
)

// ---------- Clustering (simple grid, no extra library) ----------

sealed interface MapNode {
    val position: GeoPoint
}

data class SingleNode(val report: MapReport) : MapNode {
    override val position: GeoPoint get() = report.position
}

data class ClusterNode(
    val reports: List<MapReport>,
    override val position: GeoPoint,
    val highestKind: PinKind,
) : MapNode


fun clusterReports(reports: List<MapReport>, zoom: Double, cellDp: Double = 56.0): List<MapNode> {
    val worldSize = 256.0 * 2.0.pow(zoom)
    val groups = HashMap<Pair<Long, Long>, MutableList<MapReport>>()

    for (r in reports) {
        val x = (r.position.longitude + 180.0) / 360.0 * worldSize
        val latRad = Math.toRadians(r.position.latitude.coerceIn(-85.0, 85.0))
        val y = (1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * worldSize
        val key = floor(x / cellDp).toLong() to floor(y / cellDp).toLong()
        groups.getOrPut(key) { mutableListOf() }.add(r)
    }

    return groups.values.map { g ->
        if (g.size == 1) {
            SingleNode(g[0])
        } else {
            val topKind = g.minByOrNull { it.kind.priorityRank() }?.kind ?: PinKind.MODERATE
            ClusterNode(
                reports = g.sortedBy { it.kind.priorityRank() },
                position = GeoPoint(
                    g.map { it.position.latitude }.average(),
                    g.map { it.position.longitude }.average(),
                ),
                highestKind = topKind,
            )
        }
    }
}

fun PinKind.priorityRank(): Int = when (this) {
    PinKind.CRITICAL -> 0
    PinKind.URGENT -> 1
    PinKind.MODERATE -> 2
    PinKind.UNVERIFIED -> 3
    PinKind.RESOLVED -> 4
}

// ---------- Helpers ----------

fun distanceKm(a: GeoPoint, b: GeoPoint): Double {
    val earthRadiusKm = 6371.0
    val dLat = Math.toRadians(b.latitude - a.latitude)
    val dLng = Math.toRadians(b.longitude - a.longitude)
    val h = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(a.latitude)) * cos(Math.toRadians(b.latitude)) * sin(dLng / 2).pow(2)
    return 2 * earthRadiusKm * asin(sqrt(h))
}

fun timeAgo(createdAtMillis: Long, now: Long = System.currentTimeMillis()): String {
    val minutes = ((now - createdAtMillis) / 60_000).coerceAtLeast(0)
    return when {
        minutes < 1 -> "Just now"
        minutes < 60 -> "$minutes min ago"
        minutes < 1440 -> "${minutes / 60} hr ago"
        else -> "${minutes / 1440} d ago"
    }
}