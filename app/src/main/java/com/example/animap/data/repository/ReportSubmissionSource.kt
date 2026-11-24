package com.example.animap.data.repository

import android.net.Uri
import com.example.animap.data.model.Report
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.delay
import java.util.UUID

data class ReportDraft(
    val animal: String = "CAT",
    val type: String = "STRAY",
    val title: String = "",
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val imageUri: Uri? = null,
)

interface ReportSubmissionSource {
    suspend fun submitDraft(draft: ReportDraft): Result<Report>
}

class LocalReportSubmissionSource : ReportSubmissionSource {
    private val savedDrafts = mutableListOf<Report>()

    fun currentDrafts(): List<Report> = savedDrafts.toList()

    override suspend fun submitDraft(draft: ReportDraft): Result<Report> {
        return try {
            delay(500)
            val uid = FirebaseAuth.getInstance().currentUser?.uid ?: "local-user"
            val report = Report(
                id = "draft-${UUID.randomUUID().toString().take(8)}",
                animal = draft.animal.trim().uppercase(),
                createdAt = Timestamp.now(),
                lat = draft.lat,
                lng = draft.lng,
                reporterId = uid,
                status = "WAITING",
                title = draft.title.trim(),
                type = draft.type.trim().uppercase(),
                isPendingSync = true,
            )
            savedDrafts.add(0, report)
            Result.success(report)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}