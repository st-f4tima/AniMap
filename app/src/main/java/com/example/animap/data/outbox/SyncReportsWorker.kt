package com.example.animap.data.outbox

import android.content.Context
import android.net.Uri
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreException.Code
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageException
import com.google.firebase.storage.StorageMetadata
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import java.io.IOException
import java.util.Date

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
                retryLater = true
                outbox.update(report.id) { it.copy(state = SyncState.PENDING, lastError = "Slow connection. Will retry.") }
            } catch (e: CancellationException) {
                outbox.update(report.id) { it.copy(state = SyncState.PENDING) }
                throw e
            } catch (e: Exception) {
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

        // 1) Photo (skipped if a previous attempt already uploaded it)
        var photoUrl = r.photoUrl
        val photo = outbox.photoFile(r)
        if (photoUrl == null && photo != null) {
            val ref = FirebaseStorage.getInstance().reference.child("reports/$uid/${r.id}.jpg")
            val meta = StorageMetadata.Builder().setContentType("image/jpeg").build()
            ref.putFile(Uri.fromFile(photo), meta).await()
            photoUrl = ref.downloadUrl.await().toString()
            outbox.update(r.id) { it.copy(photoUrl = photoUrl) }
        }

        // 2) Report: public doc has an approximate spot, the exact pin lives in a private subdoc.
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
        db.batch()
            .set(reportRef, publicDoc)
            .set(reportRef.collection("private").document("exact"), privateDoc)
            .commit()
            .await()
    }

    private fun isRetryable(e: Exception): Boolean = when (e) {
        is FirebaseNetworkException, is IOException -> true
        is FirebaseFirestoreException -> e.code in RETRYABLE_FIRESTORE
        is StorageException -> e.errorCode == StorageException.ERROR_RETRY_LIMIT_EXCEEDED || e.cause is IOException
        else -> false
    }

    private fun friendly(e: Exception): String = when {
        e is IllegalStateException && e.message == NOT_SIGNED_IN -> "Sign in again to send this report."
        e is FirebaseFirestoreException && e.code == Code.PERMISSION_DENIED -> "This report isn't allowed to be sent."
        isRetryable(e) -> "No connection. Will retry."
        else -> e.localizedMessage ?: "Couldn't send the report."
    }

    private companion object {
        const val NOT_SIGNED_IN = "NOT_SIGNED_IN"
        const val UPLOAD_TIMEOUT_MS = 90_000L
        const val MAX_ATTEMPTS = 8
        val RETRYABLE_FIRESTORE = setOf(
            Code.UNAVAILABLE, Code.DEADLINE_EXCEEDED, Code.ABORTED,
            Code.RESOURCE_EXHAUSTED, Code.INTERNAL, Code.UNKNOWN,
        )
    }
}