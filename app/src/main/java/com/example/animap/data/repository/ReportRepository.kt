package com.example.animap.data.repository

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import com.example.animap.data.model.Report
import com.example.animap.data.outbox.ReportOutbox
import com.example.animap.data.outbox.SyncState
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.tasks.await
import java.util.Date

class ReportRepository(
    context: Context,
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
    private val reportsCollection = firestore.collection("reports")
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
                            val factors = (doc.get("factors") as? List<*>)
                                ?.mapNotNull { it as? String }
                                ?: (doc.get("observations") as? List<*>)
                                    ?.mapNotNull { it as? String }
                                ?: emptyList()

                            Report(
                                id = doc.id,
                                animal = doc.getString("animal") ?: "CAT",
                                createdAt = doc.getTimestamp("createdAt"),
                                lat = doc.getDouble("approxLat") ?: doc.getDouble("lat") ?: 0.0,
                                lng = doc.getDouble("approxLng") ?: doc.getDouble("lng") ?: 0.0,
                                reporterId = doc.getString("reporterUid") ?: doc.getString("reporterId") ?: "",
                                status = doc.getString("status") ?: "REPORTED",
                                title = doc.getString("title") ?: "",
                                type = doc.getString("type") ?: "STRAY",
                                photoUrl = doc.getString("photoUrl"),
                                condition = doc.getString("condition") ?: "",
                                observations = factors,
                                severity = doc.getString("severity") ?: "",
                                description = doc.getString("description") ?: "",
                                reporterFirstName = doc.getString("reporterFirstName"),
                                claimedById = doc.getString("claimedBy") ?: doc.getString("claimedById"),
                                isPendingSync = doc.metadata.hasPendingWrites()
                            )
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