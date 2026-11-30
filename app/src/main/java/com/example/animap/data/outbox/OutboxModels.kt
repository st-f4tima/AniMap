package com.example.animap.data.outbox

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.floor

enum class AnimalKind(val label: String) { DOG("Dog"), CAT("Cat"), BIRD("Bird"), OTHER("Other") }

enum class Condition(val label: String) { INJURED("Injured"), HEALTHY("Healthy"), MISSING("Missing") }

enum class Severity(val label: String, val rank: Int) {
    LOW("LOW", 0), MEDIUM("MEDIUM", 1), HIGH("HIGH", 2), CRITICAL("CRITICAL", 3);

    fun atLeast(other: Severity): Severity = if (rank >= other.rank) this else other
    fun raised(): Severity = entries.firstOrNull { it.rank == rank + 1 } ?: this
}

enum class Factor(val label: String, val phrase: String) {
    BLEEDING("Bleeding", "bleeding"),
    CANT_MOVE("Can't Move", "unable to move"),
    AGGRESSIVE("Aggressive", "aggressive"),
    YOUNG("Young/Baby", "very young"),
    HAS_COLLAR("Has Collar", "wearing a collar"),
    TRAFFIC("Near Traffic", "in traffic danger"),
}

enum class SyncState { PENDING, SYNCING, SYNCED, FAILED }

data class SeveritySuggestion(val severity: Severity, val summary: String)

fun suggestSeverity(condition: Condition, factors: Set<Factor>): SeveritySuggestion {
    var level = when (condition) {
        Condition.INJURED -> Severity.HIGH
        Condition.MISSING -> Severity.MEDIUM
        Condition.HEALTHY -> Severity.LOW
    }
    val reasons = mutableListOf<String>()
    if (Factor.BLEEDING in factors) { level = Severity.CRITICAL; reasons += Factor.BLEEDING.phrase }
    if (Factor.CANT_MOVE in factors) { level = Severity.CRITICAL; reasons += Factor.CANT_MOVE.phrase }
    if (Factor.TRAFFIC in factors) { level = level.atLeast(Severity.HIGH); reasons += Factor.TRAFFIC.phrase }
    if (Factor.YOUNG in factors && condition != Condition.HEALTHY) { level = level.raised(); reasons += Factor.YOUNG.phrase }

    val first = when {
        reasons.isNotEmpty() -> joinNatural(reasons).replaceFirstChar { it.uppercase() } + "."
        condition == Condition.INJURED -> "Injured, with no urgent signs checked."
        condition == Condition.MISSING -> "Reported as missing."
        else -> "Looks healthy for now."
    }
    val alert = when (level) {
        Severity.CRITICAL -> "Volunteers within 2 km get an alert right away."
        Severity.HIGH -> "Nearby volunteers are alerted soon."
        Severity.MEDIUM -> "It shows on the map for volunteers to pick up."
        Severity.LOW -> "It shows on the map as a lower-priority report."
    }
    val notes = buildList {
        if (Factor.AGGRESSIVE in factors) add("Volunteers will be warned it may be aggressive.")
        if (Factor.HAS_COLLAR in factors && condition == Condition.MISSING) add("The collar may help find the owner.")
    }
    return SeveritySuggestion(level, (listOf(first, alert) + notes).joinToString(" "))
}

private fun joinNatural(items: List<String>): String = when (items.size) {
    0 -> ""
    1 -> items[0]
    else -> items.dropLast(1).joinToString(", ") + " and " + items.last()
}

fun approximate(lat: Double, lng: Double, cell: Double = 0.003): Pair<Double, Double> {
    fun snap(v: Double) = Math.round((floor(v / cell) * cell + cell / 2) * 1_000_000) / 1_000_000.0
    return snap(lat) to snap(lng)
}

data class PendingReport(
    val id: String,
    val createdAt: Long,
    val reporterUid: String?,
    val reporterFirstName: String?,
    val animal: AnimalKind,
    val condition: Condition,
    val factors: Set<Factor>,
    val severity: Severity,
    val suggestedSeverity: Severity,
    val description: String,
    val lat: Double,
    val lng: Double,
    val accuracyM: Float?,
    val addressNote: String,
    val shareFirstName: Boolean,
    val photoFileName: String?,
    val photoBytes: Long,
    val photoUrl: String?,
    val state: SyncState,
    val attempts: Int,
    val lastError: String?,
    val syncedAt: Long?,
    val syncingStartedAt: Long? = null,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id); put("createdAt", createdAt)
        reporterUid?.let { put("reporterUid", it) }
        reporterFirstName?.let { put("reporterFirstName", it) }
        put("animal", animal.name); put("condition", condition.name)
        put("factors", JSONArray(factors.map { it.name }))
        put("severity", severity.name); put("suggestedSeverity", suggestedSeverity.name)
        put("description", description); put("lat", lat); put("lng", lng)
        accuracyM?.let { put("accuracyM", it.toDouble()) }
        put("addressNote", addressNote); put("shareFirstName", shareFirstName)
        photoFileName?.let { put("photoFileName", it) }
        put("photoBytes", photoBytes)
        photoUrl?.let { put("photoUrl", it) }
        put("state", state.name); put("attempts", attempts)
        lastError?.let { put("lastError", it) }
        syncedAt?.let { put("syncedAt", it) }
        syncingStartedAt?.let { put("syncingStartedAt", it) }
    }

    companion object {
        private fun JSONObject.str(k: String): String? = if (has(k) && !isNull(k)) getString(k) else null

        private inline fun <reified E : Enum<E>> JSONObject.enumOr(k: String, default: E): E =
            str(k)?.let { s -> runCatching { enumValueOf<E>(s) }.getOrNull() } ?: default

        fun fromJson(o: JSONObject): PendingReport {
            val factorArray = o.optJSONArray("factors") ?: JSONArray()
            val factors = (0 until factorArray.length()).mapNotNull { i ->
                runCatching { Factor.valueOf(factorArray.getString(i)) }.getOrNull()
            }.toSet()
            return PendingReport(
                id = o.getString("id"),
                createdAt = o.getLong("createdAt"),
                reporterUid = o.str("reporterUid"),
                reporterFirstName = o.str("reporterFirstName"),
                animal = o.enumOr("animal", AnimalKind.OTHER),
                condition = o.enumOr("condition", Condition.INJURED),
                factors = factors,
                severity = o.enumOr("severity", Severity.HIGH),
                suggestedSeverity = o.enumOr("suggestedSeverity", Severity.HIGH),
                description = o.optString("description", ""),
                lat = o.getDouble("lat"),
                lng = o.getDouble("lng"),
                accuracyM = if (o.has("accuracyM")) o.getDouble("accuracyM").toFloat() else null,
                addressNote = o.optString("addressNote", ""),
                shareFirstName = o.optBoolean("shareFirstName", false),
                photoFileName = o.str("photoFileName"),
                photoBytes = o.optLong("photoBytes", 0L),
                photoUrl = o.str("photoUrl"),
                state = o.enumOr("state", SyncState.PENDING),
                attempts = o.optInt("attempts", 0),
                lastError = o.str("lastError"),
                syncedAt = if (o.has("syncedAt")) o.getLong("syncedAt") else null,
                syncingStartedAt = if (o.has("syncingStartedAt")) o.getLong("syncingStartedAt") else null,
            )
        }
    }
}