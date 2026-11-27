package com.example.animap.data.repository

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import com.example.animap.data.model.Report
import com.example.animap.data.outbox.ReportOutbox
import com.example.animap.data.outbox.SyncState
import com.example.animap.ui.detail.ResolutionAction
import com.example.animap.ui.home.AppNotification
import com.example.animap.ui.home.NotificationCategory
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.tasks.await
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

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

    /** Fetches a single report by ID (used when opening details from MapScreen or Notifications outside the 2 km home feed). */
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
     * Sets `claimedBy`, `claimedByName`, `claimedAt`, `status`, appends a `history` entry,
     * and notifies the reporter + enqueues FCM push fanout.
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
            dispatchUserNotification(
                targetUid = reporterUidToNotify,
                title = "$resolvedName claimed your report",
                body = "$resolvedName is helping with \"$reportTitle\".",
                category = "CLAIM_UPDATE",
                reportId = reportId,
                isOwnReportUpdate = true,
            )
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

        var reporterUidToNotify = ""
        var reportTitle = "Animal report"

        firestore.runTransaction { tx ->
            val snap = tx.get(reportRef)
            check(snap.exists()) { "Report no longer exists." }
            check(snap.getString("claimedBy") == volunteerUid) { "Only the assigned volunteer can release this report." }

            reporterUidToNotify = snap.getString("reporterUid").orEmpty()
            reportTitle = snap.getString("title")?.takeIf { it.isNotBlank() }
                ?: listOfNotNull(snap.getString("condition"), snap.getString("animal"))
                    .joinToString(" ")
                    .ifBlank { "Animal report" }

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

        if (reporterUidToNotify.isNotBlank() && reporterUidToNotify != volunteerUid) {
            dispatchUserNotification(
                targetUid = reporterUidToNotify,
                title = "$resolvedName released your report",
                body = "\"$reportTitle\" is back in the unclaimed queue for another volunteer.",
                category = "CLAIM_UPDATE",
                reportId = reportId,
                isOwnReportUpdate = true,
            )
        }
    }

    /** Atomic status update (Fed / Treated / Rescued) + history log + reporter notification + FCM push. */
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
                    "note" to cleanNote.ifEmpty { "Marked ${action.label} by $resolvedName" },
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
        }.await()

        if (reporterUidToNotify.isNotBlank() && reporterUidToNotify != actorUid) {
            dispatchUserNotification(
                targetUid = reporterUidToNotify,
                title = "Your report was marked ${action.label.lowercase()}",
                body = cleanNote.ifEmpty { "$resolvedName updated \"$reportTitle\" to ${action.label}." },
                category = "RESOLVED_OUTCOME",
                reportId = reportId,
                isOwnReportUpdate = true,
            )
        }
    }

    /** Real-time notifications from `notifications/{uid}/items`. */
    fun observeNotifications(uid: String): Flow<List<AppNotification>> = callbackFlow {
        if (uid.isBlank() || uid == "demo_user") {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val reg = firestore.collection("notifications")
            .document(uid)
            .collection("items")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, error ->
                if (error != null || snap == null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap.documents.map { doc ->
                    val cat = when (doc.getString("category")) {
                        "CLAIM_UPDATE" -> NotificationCategory.CLAIM_UPDATE
                        "CRITICAL_NEARBY" -> NotificationCategory.CRITICAL_NEARBY
                        "RESOLVED_OUTCOME" -> NotificationCategory.RESOLVED_OUTCOME
                        else -> NotificationCategory.CLAIM_UPDATE
                    }
                    AppNotification(
                        id = doc.id,
                        title = doc.getString("title") ?: "Report update",
                        body = doc.getString("body") ?: "",
                        timeLabel = formatRelativeTimestamp(doc.getTimestamp("createdAt")),
                        category = cat,
                        reportId = doc.getString("reportId"),
                        isUnread = !(doc.getBoolean("read") ?: false),
                        isOwnReportUpdate = doc.getBoolean("isOwnReportUpdate") ?: false,
                    )
                }
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    /** Persists read receipt on a single notification document. */
    suspend fun markNotificationRead(uid: String, notificationId: String) {
        if (uid.isBlank() || notificationId.isBlank()) return
        runCatching {
            firestore.collection("notifications")
                .document(uid)
                .collection("items")
                .document(notificationId)
                .update(
                    mapOf(
                        "read" to true,
                        "readAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
        }
    }

    /** Persists read receipts on all unread notifications for the user. */
    suspend fun markAllNotificationsRead(uid: String, unreadIds: List<String>) {
        if (uid.isBlank() || unreadIds.isEmpty()) return
        runCatching {
            val batch = firestore.batch()
            unreadIds.forEach { id ->
                val ref = firestore.collection("notifications")
                    .document(uid)
                    .collection("items")
                    .document(id)
                batch.update(
                    ref,
                    mapOf(
                        "read" to true,
                        "readAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()
        }
    }

    /** Stores user's latest coordinates so nearby critical reports can notify users within their radius. */
    suspend fun updateUserLastLocation(uid: String, lat: Double, lng: Double) {
        if (uid.isBlank() || uid == "demo_user") return
        runCatching {
            usersCollection.document(uid)
                .set(
                    mapOf(
                        "lastLat" to lat,
                        "lastLng" to lng,
                        "lastLocationUpdatedAt" to FieldValue.serverTimestamp(),
                    ),
                    SetOptions.merge()
                )
                .await()
        }
    }

    /** Creates in-app notification + FCM push outbox entry for a target user. */
    suspend fun dispatchUserNotification(
        targetUid: String,
        title: String,
        body: String,
        category: String,
        reportId: String,
        isOwnReportUpdate: Boolean,
    ) {
        if (targetUid.isBlank()) return
        runCatching {
            val itemRef = firestore.collection("notifications")
                .document(targetUid)
                .collection("items")
                .document()

            val payload = mapOf(
                "title" to title,
                "body" to body,
                "category" to category,
                "reportId" to reportId,
                "read" to false,
                "isOwnReportUpdate" to isOwnReportUpdate,
                "createdAt" to FieldValue.serverTimestamp(),
            )
            itemRef.set(payload).await()

            val userSnap = usersCollection.document(targetUid).get().await()
            val fcmToken = userSnap.getString("fcmToken")
            if (!fcmToken.isNullOrBlank()) {
                firestore.collection("pushOutbox")
                    .document(itemRef.id)
                    .set(
                        mapOf(
                            "targetUid" to targetUid,
                            "fcmToken" to fcmToken,
                            "notificationId" to itemRef.id,
                            "reportId" to reportId,
                            "category" to category,
                            "title" to title,
                            "body" to body,
                            "createdAt" to FieldValue.serverTimestamp(),
                        )
                    )
                    .await()
            }
        }
    }

    /** Fans out CRITICAL_NEARBY notifications to nearby users within their configured radius (default 2 km). */
    suspend fun notifyNearbyUsersOfCriticalReport(
        reportId: String,
        reporterUid: String,
        reportTitle: String,
        approxLat: Double,
        approxLng: Double,
    ) {
        runCatching {
            val usersSnap = usersCollection.get().await()
            for (userDoc in usersSnap.documents) {
                val targetUid = userDoc.id
                if (targetUid == reporterUid) continue
                val uLat = userDoc.getDouble("lastLat") ?: continue
                val uLng = userDoc.getDouble("lastLng") ?: continue

                val prefSnap = usersCollection.document(targetUid)
                    .collection("preferences")
                    .document("settings")
                    .get()
                    .await()
                val radiusKm = (prefSnap.getLong("alertRadiusKm") ?: 2L).toDouble()

                val distKm = calculateDistanceKm(uLat, uLng, approxLat, approxLng)
                if (distKm <= radiusKm) {
                    val distLabel = String.format(Locale.US, "%.1f km away", distKm)
                    dispatchUserNotification(
                        targetUid = targetUid,
                        title = "Critical alert $distLabel",
                        body = "$reportTitle needs urgent assistance.",
                        category = "CRITICAL_NEARBY",
                        reportId = reportId,
                        isOwnReportUpdate = false,
                    )
                }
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

    private fun formatRelativeTimestamp(timestamp: Timestamp?): String {
        if (timestamp == null) return "Just now"
        val diffMillis = System.currentTimeMillis() - timestamp.toDate().time
        if (diffMillis < 60_000L) return "Just now"
        val minutes = TimeUnit.MILLISECONDS.toMinutes(diffMillis)
        if (minutes < 60) return "$minutes min ago"
        val hours = TimeUnit.MILLISECONDS.toHours(diffMillis)
        if (hours < 24) return "$hours h ago"
        val days = TimeUnit.MILLISECONDS.toDays(diffMillis)
        return "$days d ago"
    }
}