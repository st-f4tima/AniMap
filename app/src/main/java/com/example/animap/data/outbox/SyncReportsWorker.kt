package com.example.animap.data.outbox

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.animap.data.remote.SupabaseProvider
import com.example.animap.data.repository.ReportRepository
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreException.Code
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.storage.storage
import io.ktor.http.ContentType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import java.io.IOException
import java.util.Date
import java.util.Locale

class SyncReportsWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val outbox = ReportOutbox.get(applicationContext)
        val seen = mutableSetOf<String>()
        var retryLater = false

        while (true) {
            val report = outbox.nextPending(seen) ?: break
            seen += report.id
            val attempts = report.attempts + 1
            outbox.update(report.id) { it.copy(state = SyncState.SYNCING, attempts = attempts, lastError = null) }

            try {
                withTimeout(UPLOAD_TIMEOUT_MS) { upload(outbox, report) }
                outbox.update(report.id) {
                    it.copy(state = SyncState.SYNCED, syncedAt = System.currentTimeMillis(), lastError = null)
                }
            } catch (e: TimeoutCancellationException) {
                Log.w("SyncReportsWorker", "Upload timed out on attempt $attempts for ${report.id}")
                val retry = attempts < MAX_ATTEMPTS
                if (retry) retryLater = true
                outbox.update(report.id) {
                    it.copy(
                        state = if (retry) SyncState.PENDING else SyncState.FAILED,
                        lastError = "Photo upload timed out. Check connection and tap Retry."
                    )
                }
            } catch (e: CancellationException) {
                outbox.update(report.id) { it.copy(state = SyncState.PENDING) }
                throw e
            } catch (e: Exception) {
                Log.e("SyncReportsWorker", "Upload failed (${e::class.simpleName}): ${e.message}", e)
                val retry = isRetryable(e) && attempts < MAX_ATTEMPTS
                if (retry) retryLater = true
                outbox.update(report.id) {
                    it.copy(state = if (retry) SyncState.PENDING else SyncState.FAILED, lastError = friendly(e))
                }
            }
        }
        return if (retryLater) Result.retry() else Result.success()
    }

    private suspend fun upload(outbox: ReportOutbox, r: PendingReport) {
        val uid = r.reporterUid ?: FirebaseAuth.getInstance().currentUser?.uid
        ?: throw IllegalStateException(NOT_SIGNED_IN)

        var photoUrl = r.photoUrl
        val photo = outbox.photoFile(r)?.takeIf { it.exists() && it.length() > 0L }
        if (photoUrl == null && photo != null) {
            val storagePath = "$uid/${r.id}.jpg"
            val bucket = SupabaseProvider.client.storage.from("report-photos")
            bucket.upload(path = storagePath, data = photo.readBytes()) {
                contentType = ContentType.Image.JPEG
                upsert = true
            }
            photoUrl = bucket.publicUrl(storagePath)
            outbox.update(r.id) { it.copy(photoUrl = photoUrl) }
        }

        val (approxLat, approxLng) = approximate(r.lat, r.lng)
        val db = FirebaseFirestore.getInstance()
        val reportRef = db.collection("reports").document(r.id)

        val publicDoc = hashMapOf<String, Any?>(
            "id" to r.id,
            "reporterUid" to uid,
            "animal" to r.animal.name,
            "condition" to r.condition.name,
            "severity" to r.severity.name,
            "severityRank" to r.severity.rank,
            "factors" to r.factors.map { it.name },
            "description" to r.description,
            "approxLat" to approxLat,
            "approxLng" to approxLng,
            "photoUrl" to photoUrl,
            "status" to "REPORTED",
            "claimedBy" to null,
            "claimedByName" to null,
            "claimedAt" to null,
            "shareFirstName" to r.shareFirstName,
            "reporterFirstName" to if (r.shareFirstName) r.reporterFirstName else null,
            "createdAt" to Timestamp(Date(r.createdAt)),
            "submittedAt" to FieldValue.serverTimestamp(),
        )
        val privateDoc = hashMapOf<String, Any?>(
            "reporterUid" to uid,
            "lat" to r.lat,
            "lng" to r.lng,
            "accuracyM" to r.accuracyM?.toDouble(),
            "addressNote" to r.addressNote,
        )
        val historyDoc = hashMapOf<String, Any?>(
            "action" to "REPORTED",
            "actorUid" to uid,
            "actorName" to if (r.shareFirstName) r.reporterFirstName else null,
            "note" to "Report submitted",
            "createdAt" to Timestamp(Date(r.createdAt)),
        )
        db.batch()
            .set(reportRef, publicDoc)
            .set(reportRef.collection("private").document("exact"), privateDoc)
            .set(reportRef.collection("history").document("initial"), historyDoc)
            .commit()
            .await()

        if (r.severity.name.equals("CRITICAL", ignoreCase = true)) {
            val condLabel = r.condition.name.lowercase(Locale.US).replaceFirstChar { it.uppercase() }
            val animalLabel = r.animal.name.lowercase(Locale.US).replaceFirstChar { it.uppercase() }
            val title = listOf(condLabel, animalLabel).filter { it.isNotBlank() }.joinToString(" ")
                .ifBlank { "Critical animal report" }

            ReportRepository(applicationContext, db).notifyNearbyUsersOfCriticalReport(
                reportId = r.id,
                reporterUid = uid,
                reportTitle = title,
                approxLat = approxLat,
                approxLng = approxLng,
            )
        }
    }

    private fun isRetryable(e: Exception): Boolean = when (e) {
        is FirebaseNetworkException, is HttpRequestException, is IOException -> true
        is FirebaseFirestoreException -> e.code in RETRYABLE_FIRESTORE
        is RestException -> e.statusCode >= 500 || e.statusCode == 408 || e.statusCode == 429
        else -> false
    }

    private fun friendly(e: Exception): String = when {
        e is IllegalStateException && e.message == NOT_SIGNED_IN -> "Sign in again to send this report."
        e is FirebaseFirestoreException && e.code == Code.PERMISSION_DENIED -> "This report isn't allowed to be sent."
        e is RestException && (e.statusCode == 401 || e.statusCode == 403) -> "Photo upload denied (${e.statusCode}). Check storage policy."
        e is RestException -> "Photo upload failed (HTTP ${e.statusCode})."
        isRetryable(e) -> "No connection. Will retry."
        else -> e.localizedMessage ?: "Couldn't send the report."
    }

    private companion object {
        const val NOT_SIGNED_IN = "NOT_SIGNED_IN"
        const val UPLOAD_TIMEOUT_MS = 45_000L
        const val MAX_ATTEMPTS = 4
        val RETRYABLE_FIRESTORE = setOf(
            Code.UNAVAILABLE, Code.DEADLINE_EXCEEDED, Code.ABORTED,
            Code.RESOURCE_EXHAUSTED, Code.INTERNAL, Code.UNKNOWN,
        )
    }
}