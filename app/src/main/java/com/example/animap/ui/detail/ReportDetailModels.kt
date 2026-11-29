package com.example.animap.ui.detail

import com.example.animap.data.model.Report
import com.example.animap.data.repository.ReportHistoryEntry
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

enum class ResolutionAction(val label: String) {
    FED("Fed"),
    TREATED("Treated"),
    RESCUED("Rescued")
}

data class TimelineStep(
    val title: String,
    val subtitle: String,
    val isCompleted: Boolean,
    val isCurrent: Boolean
)

internal fun buildTimelineFromHistory(
    report: Report,
    history: List<ReportHistoryEntry>,
    reporterName: String,
    volunteerName: String,
    isUnclaimed: Boolean
): List<TimelineStep> {
    val reportedTime = formatClockTime(report.createdAt)
    val statusUpper = report.status.uppercase(Locale.US)
    val isResolved = statusUpper == "RESOLVED"
    val isActionDone = statusUpper in setOf("FED", "TREATED", "RESCUED", "RESOLVED")

    if (history.isEmpty()) {
        return if (isUnclaimed) {
            listOf(
                TimelineStep("Reported", "$reportedTime · $reporterName", isCompleted = true, isCurrent = false),
                TimelineStep("Claimed", "Waiting for a volunteer to claim", isCompleted = false, isCurrent = true),
                TimelineStep("In progress", "Not yet", isCompleted = false, isCurrent = false),
                TimelineStep("Fed / Treated / Rescued", "Not yet", isCompleted = false, isCurrent = false),
                TimelineStep("Resolved", "Not yet", isCompleted = false, isCurrent = false)
            )
        } else {
            listOf(
                TimelineStep("Reported", "$reportedTime · $reporterName", isCompleted = true, isCurrent = false),
                TimelineStep("Claimed", "Claimed by $volunteerName", isCompleted = true, isCurrent = false),
                TimelineStep(
                    title = "In progress",
                    subtitle = if (isActionDone) "Completed" else "Volunteer is helping",
                    isCompleted = isActionDone,
                    isCurrent = !isActionDone
                ),
                TimelineStep(
                    title = "Fed / Treated / Rescued",
                    subtitle = if (isActionDone) report.statusLabel else "Not yet",
                    isCompleted = isResolved,
                    isCurrent = isActionDone && !isResolved
                ),
                TimelineStep(
                    title = "Resolved",
                    subtitle = if (isResolved) "Completed" else "Not yet",
                    isCompleted = isResolved,
                    isCurrent = false
                )
            )
        }
    }

    val steps = mutableListOf<TimelineStep>()
    val hasReportedEvent = history.any { it.action.equals("REPORTED", ignoreCase = true) }
    if (!hasReportedEvent) {
        steps += TimelineStep("Reported", "$reportedTime · $reporterName", isCompleted = true, isCurrent = false)
    }

    history.forEach { entry ->
        val timeStr = formatClockTime(entry.createdAt)
        val actor = entry.actorName?.takeIf { it.isNotBlank() } ?: volunteerName
        val title = when (entry.action.uppercase(Locale.US)) {
            "REPORTED" -> "Reported"
            "CLAIMED" -> "Claimed"
            "RELEASED" -> "Released"
            "FED" -> "Fed"
            "TREATED" -> "Treated"
            "RESCUED" -> "Rescued"
            "RESOLVED" -> "Resolved"
            else -> entry.action.lowercase().replaceFirstChar { it.uppercase() }
        }
        val detail = entry.note.ifBlank { "$timeStr · $actor" }
        val subtitle = if (entry.note.isNotBlank() && entry.createdAt != null) {
            "$timeStr · ${entry.note}"
        } else {
            detail
        }
        steps += TimelineStep(title = title, subtitle = subtitle, isCompleted = true, isCurrent = false)
    }

    if (isUnclaimed && !isActionDone) {
        steps += TimelineStep("Waiting for volunteer", "Unclaimed", isCompleted = false, isCurrent = true)
    } else if (!isActionDone) {
        steps += TimelineStep("In progress", "$volunteerName is helping", isCompleted = false, isCurrent = true)
    }

    return steps
}

internal fun formatClockTime(timestamp: Timestamp?): String {
    if (timestamp == null) return "Today"
    val date = timestamp.toDate()
    val now = Calendar.getInstance()
    val target = Calendar.getInstance().apply { time = date }
    val isSameDay = now.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
            now.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR)

    return if (isSameDay) {
        val sdf = SimpleDateFormat("h:mm a", Locale.US)
        "Today, ${sdf.format(date)}"
    } else {
        val sdf = SimpleDateFormat("MMM d, h:mm a", Locale.US)
        sdf.format(date)
    }
}

internal fun formatRelativeTime(timestamp: Timestamp?): String {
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