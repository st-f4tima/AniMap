package com.example.animap.data.repository

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import com.example.animap.data.model.Report
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class ReportRepository(
    context: Context,
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
    private val reportsCollection = firestore.collection("reports")

    /**
     * Streams real-time reports from Firestore (including local offline cache & pending writes).
     */
    fun observeReports(): Flow<List<Report>> = callbackFlow {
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
                            doc.toObject(Report::class.java)?.copy(
                                id = doc.id,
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

    /**
     * Forces Firestore to wait for pending offline writes to flush to the server.
     */
    suspend fun syncPendingWrites() {
        firestore.waitForPendingWrites().await()
    }

    /**
     * Gets the user's current coordinates (assumes location permission was granted in onboarding).
     */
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