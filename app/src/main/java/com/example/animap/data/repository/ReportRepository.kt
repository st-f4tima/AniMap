package com.example.animap.data.repository

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import com.example.animap.data.model.Report
import com.example.animap.data.outbox.ReportOutbox
import com.example.animap.data.outbox.SyncState
import com.example.animap.ui.detail.ResolutionAction
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.tasks.await
import java.util.Date

data class ReportHistoryEntry(
    val id: String,
    val action: String,
    val actorUid: String,
    val actorName: String? = null,
    val note: String = "",
    val createdAt: Timestamp? = null,
)

data class ExactReportLocation(
    val lat: Double,
    val lng: Double,
    val addressNote: String? = null,
)

class ReportRepository(
    context: Context,
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
    private val reportsCollection = firestore.collection("reports")
    private val usersCollection = firestore.collection("users")
    private val outbox = ReportOutbox.get(context)

    fun observeReports(): Flow<List<Report>> = combine(
        observeRemoteReports(),
        outbox.items
    ) { remoteReports, localOutbox ->
        val remoteIds = remoteReports.map { it.id }.toSet()

        val pendingLocal = localOutbox
            .filter { it.state != SyncState.SYNCED || it.id !in remoteIds }
            .sortedByDescending { it.createdAt }
            .map { p ->
                Report(
                    id = p.id,
                    animal = p.animal.name,
                    createdAt = Timestamp(Date(p.createdAt)),
                    lat = p.lat,
                    lng = p.lng,
                    reporterId = p.reporterUid.orEmpty(),
                    status = "REPORTED",
                    condition = p.condition.name,
                    observations = p.factors.map { it.name },
                    severity = p.severity.name,
                    description = p.description,
                    reporterFirstName = p.reporterFirstName,
                    photoUrl = p.photoUrl,
                    isPendingSync = p.state != SyncState.SYNCED
                )
            }

        pendingLocal + remoteReports
    }

    private fun observeRemoteReports(): Flow<List<Report>> = callbackFlow {
        val registration = reportsCollection
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null) {
                    android.util.Log.e("ReportRepository", "Firestore listen failed", error)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val items = snapshot.documents.mapNotNull { doc ->
                        try {
                            doc.toReport(isPendingSync = doc.metadata.hasPendingWrites())
                        } catch (e: Exception) {
                            android.util.Log.e("ReportRepository", "Parse error on ${doc.id}", e)
                            null
                        }
                    }
                    trySend(items)
                }
            }
        awaitClose { registration.remove() }
    }

    private fun DocumentSnapshot.toReport(isPendingSync: Boolean = false): Report {
        val factors = (get("factors") as? List<*>)
            ?.mapNotNull { it as? String }
            ?: (get("observations") as? List<*>)
                ?.mapNotNull { it as? String }
            ?: emptyList()

        return Report(
            id = id,
            animal = getString("animal") ?: "CAT",
            createdAt = getTimestamp("createdAt"),
            lat = getDouble("approxLat") ?: getDouble("lat") ?: 0.0,
            lng = getDouble("approxLng") ?: getDouble("lng") ?: 0.0,
            reporterId = getString("reporterUid") ?: getString("reporterId") ?: "",
            status = getString("status") ?: "REPORTED",
            title = getString("title") ?: "",
            type = getString("type") ?: "STRAY",
            photoUrl = getString("photoUrl"),
            condition = getString("condition") ?: "",
            observations = factors,
            severity = getString("severity") ?: "",
            description = getString("description") ?: "",
            reporterFirstName = getString("reporterFirstName"),
            claimedById = getString("claimedBy") ?: getString("claimedById"),
            claimedByName = getString("claimedByName"),
            claimedAt = getTimestamp("claimedAt"),
            isPendingSync = isPendingSync
        )
    }

    /** Real-time timeline events from `reports/{reportId}/history`. */
    fun observeReportHistory(reportId: String): Flow<List<ReportHistoryEntry>> = callbackFlow {
        if (reportId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val reg = reportsCollection.document(reportId)
            .collection("history")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val entries = snap?.documents?.map { doc ->
                    ReportHistoryEntry(
                        id = doc.id,
                        action = doc.getString("action") ?: "UPDATED",
                        actorUid = doc.getString("actorUid") ?: "",
                        actorName = doc.getString("actorName"),
                        note = doc.getString("note") ?: "",
                        createdAt = doc.getTimestamp("createdAt"),
                    )
                }.orEmpty()
                trySend(entries)
            }
        awaitClose { reg.remove() }
    }

    /** Resolves a user's display name from `users/{uid}` for volunteer badges & timeline labels. */
    suspend fun getUserDisplayName(uid: String?): String? {
        if (uid.isNullOrBlank()) return null
        return runCatching {
            val snap = usersCollection.document(uid).get().await()
            snap.getString("displayName")?.takeIf { it.isNotBlank() }
                ?: snap.getString("fullName")?.takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    /** Fetches a single report by ID (used when opening details from MapScreen outside the 2 km home feed). */
    suspend fun getReportById(reportId: String): Report? {
        if (reportId.isBlank()) return null
        return runCatching {
            val doc = reportsCollection.document(reportId).get().await()
            if (!doc.exists()) return@runCatching null
            doc.toReport(isPendingSync = false)
        }.getOrNull()
    }

    /** Reads `reports/{reportId}/private/exact` only when the current user is the reporter or assigned volunteer. */
    suspend fun getExactLocationIfAuthorized(
        reportId: String,
        reporterUid: String,
        claimedById: String?,
        currentUserUid: String,
    ): ExactReportLocation? {
        if (reportId.isBlank() || currentUserUid.isBlank()) return null
        val isAuthorized = currentUserUid == reporterUid || currentUserUid == claimedById
        if (!isAuthorized) return null

        return runCatching {
            val snap = reportsCollection.document(reportId)
                .collection("private")
                .document("exact")
                .get()
                .await()
            val lat = snap.getDouble("lat") ?: return@runCatching null
            val lng = snap.getDouble("lng") ?: return@runCatching null
            ExactReportLocation(
                lat = lat,
                lng = lng,
                addressNote = snap.getString("addressNote"),
            )
        }.getOrNull()
    }

    /**
     * Atomic claim via Firestore transaction so two volunteers cannot claim the same report.
     * Sets `claimedBy`, `claimedByName`, `claimedAt`, `status`, and appends a `history` entry.
     */
    suspend fun claimReport(
        reportId: String,
        volunteerUid: String,
        volunteerName: String,
    ): Result<Unit> = runCatching {
        require(reportId.isNotBlank() && volunteerUid.isNotBlank()) { "Invalid report or user." }
        val reportRef = reportsCollection.document(reportId)
        val historyRef = reportRef.collection("history").document()
        val resolvedName = volunteerName.ifBlank { getUserDisplayName(volunteerUid) ?: "Volunteer" }

        var reporterUidToNotify = ""
        var reportTitle = "Animal report"

        firestore.runTransaction { tx ->
            val snap = tx.get(reportRef)
            check(snap.exists()) { "Report no longer exists." }

            val currentClaimedBy = snap.getString("claimedBy")
            val reporterUid = snap.getString("reporterUid").orEmpty()
            check(reporterUid != volunteerUid) { "You cannot claim your own report." }
            check(currentClaimedBy.isNullOrBlank()) { "This report was already claimed by another volunteer." }

            reporterUidToNotify = reporterUid
            reportTitle = snap.getString("title")?.takeIf { it.isNotBlank() }
                ?: listOfNotNull(snap.getString("condition"), snap.getString("animal"))
                    .joinToString(" ")
                    .ifBlank { "Animal report" }

            tx.update(
                reportRef,
                mapOf(
                    "claimedBy" to volunteerUid,
                    "claimedByName" to resolvedName,
                    "claimedAt" to FieldValue.serverTimestamp(),
                    "status" to "IN_PROGRESS",
                )
            )
            tx.set(
                historyRef,
                mapOf(
                    "action" to "CLAIMED",
                    "actorUid" to volunteerUid,
                    "actorName" to resolvedName,
                    "note" to "Claimed by $resolvedName",
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
        }.await()

        if (reporterUidToNotify.isNotBlank() && reporterUidToNotify != volunteerUid) {
            runCatching {
                firestore.collection("notifications")
                    .document(reporterUidToNotify)
                    .collection("items")
                    .document()
                    .set(
                        mapOf(
                            "title" to "$resolvedName claimed your report",
                            "body" to "$resolvedName is helping with \"$reportTitle\".",
                            "category" to "CLAIM_UPDATE",
                            "reportId" to reportId,
                            "read" to false,
                            "isOwnReportUpdate" to true,
                            "createdAt" to FieldValue.serverTimestamp(),
                        )
                    )
                    .await()
            }
        }
    }

    /** Atomic release: only the currently assigned volunteer can release the task back to REPORTED. */
    suspend fun releaseReport(
        reportId: String,
        volunteerUid: String,
        volunteerName: String,
    ): Result<Unit> = runCatching {
        require(reportId.isNotBlank() && volunteerUid.isNotBlank()) { "Invalid report or user." }
        val reportRef = reportsCollection.document(reportId)
        val historyRef = reportRef.collection("history").document()
        val resolvedName = volunteerName.ifBlank { getUserDisplayName(volunteerUid) ?: "Volunteer" }

        firestore.runTransaction { tx ->
            val snap = tx.get(reportRef)
            check(snap.exists()) { "Report no longer exists." }
            check(snap.getString("claimedBy") == volunteerUid) { "Only the assigned volunteer can release this report." }

            tx.update(
                reportRef,
                mapOf(
                    "claimedBy" to null,
                    "claimedByName" to null,
                    "claimedAt" to null,
                    "status" to "REPORTED",
                )
            )
            tx.set(
                historyRef,
                mapOf(
                    "action" to "RELEASED",
                    "actorUid" to volunteerUid,
                    "actorName" to resolvedName,
                    "note" to "Released by $resolvedName",
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
        }.await()
    }

    /** Atomic status update (Fed / Treated / Rescued) + history log + reporter notification. */
    suspend fun updateReportStatus(
        reportId: String,
        actorUid: String,
        actorName: String,
        action: ResolutionAction,
        note: String = "",
    ): Result<Unit> = runCatching {
        require(reportId.isNotBlank() && actorUid.isNotBlank()) { "Invalid report or user." }
        val reportRef = reportsCollection.document(reportId)
        val historyRef = reportRef.collection("history").document()
        val resolvedName = actorName.ifBlank { getUserDisplayName(actorUid) ?: "Volunteer" }
        val cleanNote = note.trim()

        var reporterUidToNotify = ""
        var reportTitle = "Animal report"

        firestore.runTransaction { tx ->
            val snap = tx.get(reportRef)
            check(snap.exists()) { "Report no longer exists." }
            val claimedBy = snap.getString("claimedBy")
            val reporterUid = snap.getString("reporterUid").orEmpty()
            check(claimedBy == actorUid || reporterUid == actorUid) {
                "Not authorized to update this report."
            }

            reporterUidToNotify = reporterUid
            reportTitle = snap.getString("title")?.takeIf { it.isNotBlank() }
                ?: listOfNotNull(snap.getString("condition"), snap.getString("animal"))
                    .joinToString(" ")
                    .ifBlank { "Animal report" }

            val updates = mutableMapOf<String, Any>(
                "status" to action.name,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (cleanNote.isNotEmpty()) {
                updates["resolutionNote"] = cleanNote
            }

            tx.update(reportRef, updates)
            tx.set(
                historyRef,
                mapOf(
                    "action" to action.name,
                    "actorUid" to actorUid,
                    "actorName" to resolvedName,
                    "note" to cleanNote.ifEmpty { "Marked ${action.label} by$resolvedName" },
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
        }.await()

        if (reporterUidToNotify.isNotBlank() && reporterUidToNotify != actorUid) {
            runCatching {
                firestore.collection("notifications")
                    .document(reporterUidToNotify)
                    .collection("items")
                    .document()
                    .set(
                        mapOf(
                            "title" to "Your report was marked ${action.label.lowercase()}",
                            "body" to cleanNote.ifEmpty { "$resolvedName updated \"$reportTitle\" to ${action.label}." },
                            "category" to "RESOLVED_OUTCOME",
                            "reportId" to reportId,
                            "read" to false,
                            "isOwnReportUpdate" to true,
                            "createdAt" to FieldValue.serverTimestamp(),
                        )
                    )
                    .await()
            }
        }
    }

    fun syncPendingWrites() {
        outbox.syncNow()
    }

    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(): Pair<Double, Double>? {
        return try {
            val lastLoc = fusedLocationClient.lastLocation.await()
            if (lastLoc != null) {
                lastLoc.latitude to lastLoc.longitude
            } else {
                val freshLoc = fusedLocationClient
                    .getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
                    .await()
                freshLoc?.let { it.latitude to it.longitude }
            }
        } catch (_: Exception) {
            null
        }
    }

    fun calculateDistanceKm(
        userLat: Double,
        userLng: Double,
        reportLat: Double,
        reportLng: Double
    ): Double {
        val results = FloatArray(1)
        Location.distanceBetween(userLat, userLng, reportLat, reportLng, results)
        return (results[0] / 1000.0)
    }
}