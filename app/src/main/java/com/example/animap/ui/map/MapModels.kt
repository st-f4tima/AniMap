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

/** What a pin represents on the map. Drives color + glyph. */
enum class PinKind(val label: String) {
    CRITICAL("Critical"),
    URGENT("Urgent"),
    MODERATE("Moderate"),
    UNVERIFIED("Unverified"),
    RESOLVED("Resolved"),
}

/** Top filter chips. `kind == null` means no filtering. */
enum class MapFilter(val label: String, val kind: PinKind?) {
    ALL("All", null),
    CRITICAL("Critical", PinKind.CRITICAL),
    URGENT("Urgent", PinKind.URGENT),
    MODERATE("Moderate", PinKind.MODERATE),
}

/**
 * Map-only model. When your real Report model / Ktor API is ready, write a mapper
 * Report -> MapReport instead of changing the map UI.
 */
data class MapReport(
    val id: String,
    val title: String,
    val kind: PinKind,
    val position: GeoPoint,
    val status: String,
    val createdAtMillis: Long,
    val photoUrl: String? = null,
    val animal: String = "dog",
)
// ---------- Clustering (simple grid, no extra library) ----------

sealed interface MapNode {
    val position: GeoPoint
}

data class SingleNode(val report: MapReport) : MapNode {
    override val position: GeoPoint get() = report.position
}

data class ClusterNode(val reports: List<MapReport>, override val position: GeoPoint) : MapNode

/**
 * Groups reports that would land within [cellDp] of each other on screen at [zoom].
 * Works because the map uses dpi-scaled tiles, so one world pixel at 256 * 2^zoom is one dp.
 */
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
            ClusterNode(
                reports = g,
                position = GeoPoint(
                    g.map { it.position.latitude }.average(),
                    g.map { it.position.longitude }.average(),
                ),
            )
        }
    }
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

// ---------- Data source ----------

interface MapReportsSource {
    suspend fun reportsAround(center: GeoPoint, radiusKm: Double): List<MapReport>
}

/**
 * Sample data placed relative to [center], so pins show up wherever the emulator/phone is.
 * Replace with a real implementation later.
 */
class FakeMapReportsSource : MapReportsSource {

    private data class Seed(
        val dxMeters: Double,
        val dyMeters: Double,
        val kind: PinKind,
        val title: String,
        val minutesAgo: Int,
    )

    override suspend fun reportsAround(center: GeoPoint, radiusKm: Double): List<MapReport> {
        val now = System.currentTimeMillis()

        val seeds = buildList {
            add(Seed(-650.0, 950.0, PinKind.CRITICAL, "Injured dog, limping and bleeding", 6))
            add(Seed(250.0, 450.0, PinKind.URGENT, "Stray cat with kittens near the market", 25))
            add(Seed(950.0, -150.0, PinKind.MODERATE, "Lost puppy wearing a red collar", 70))
            add(Seed(-300.0, -1050.0, PinKind.RESOLVED, "Dog rescued and taken to a clinic", 180))
            add(Seed(1050.0, 1300.0, PinKind.UNVERIFIED, "Possible stray near the school", 12))
            add(Seed(-1400.0, 900.0, PinKind.MODERATE, "Thin dog roaming near the chapel", 95))
            // Group of 4 (west) - spaced so they separate when zoomed in
            repeat(4) { i ->
                add(Seed(-1250.0 + i * 45, -60.0 + i * 25, PinKind.URGENT, "Stray dogs near the corner store", 30 + i))
            }
            // Group of 7 (south-east)
            repeat(7) { i ->
                add(Seed(1500.0 + i * 45, -1450.0 + i * 20, PinKind.MODERATE, "Cats gathering behind the market", 50 + i))
            }
        }

        val metersPerDegLat = 111_320.0
        val metersPerDegLng = metersPerDegLat * cos(Math.toRadians(center.latitude))

        return seeds.mapIndexed { index, s ->
            MapReport(
                id = "fake-$index",
                title = s.title,
                kind = s.kind,
                position = GeoPoint(
                    center.latitude + s.dyMeters / metersPerDegLat,
                    center.longitude + s.dxMeters / metersPerDegLng,
                ),
                status = if (s.kind == PinKind.RESOLVED) "Resolved" else "Unclaimed",
                createdAtMillis = now - s.minutesAgo * 60_000L,
            )
        }
    }
}