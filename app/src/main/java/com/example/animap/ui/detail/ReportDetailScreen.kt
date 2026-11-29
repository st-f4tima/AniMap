package com.example.animap.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.animap.data.model.Report
import com.example.animap.data.repository.ReportHistoryEntry
import com.example.animap.ui.theme.AniMapTheme
import com.example.animap.ui.theme.Cream
import com.example.animap.ui.theme.ErrorContainer
import com.example.animap.ui.theme.ErrorRed
import java.util.Locale

@Composable
fun ReportDetailScreen(
    report: Report,
    currentUserId: String,
    claimedByName: String? = null,
    exactAddress: String? = null,
    history: List<ReportHistoryEntry> = emptyList(),
    actionError: String? = null,
    onBack: () -> Unit = {},
    onShare: () -> Unit = {},
    onClaimTask: (Report) -> Unit = {},
    onReleaseTask: (Report) -> Unit = {},
    onUpdateStatus: (Report, ResolutionAction, String) -> Unit = { _, _, _ -> },
    onNavigateToLocation: (Report) -> Unit = {}
) {
    val isOwnReport = report.reporterId == currentUserId
    val isClaimedByYou = !report.claimedById.isNullOrBlank() && report.claimedById == currentUserId && !isOwnReport
    val isClaimedByOther = !report.claimedById.isNullOrBlank() && report.claimedById != currentUserId
    val isUnclaimed = report.claimedById.isNullOrBlank()
    val isCompleted = remember(report.status) {
        report.status.uppercase(Locale.US) in setOf("FED", "TREATED", "RESCUED", "RESOLVED")
    }

    val reporterDisplayName = remember(report.reporterFirstName, report.shareFirstName, isOwnReport) {
        when {
            isOwnReport -> "You"
            report.shareFirstName && !report.reporterFirstName.isNullOrBlank() -> report.reporterFirstName
            !report.reporterFirstName.isNullOrBlank() -> report.reporterFirstName
            else -> "Community member"
        }
    }

    val reportedRelativeTime = remember(report.createdAt) {
        formatRelativeTime(report.createdAt)
    }

    val resolvedAddress = remember(exactAddress, report.lat, report.lng) {
        exactAddress?.takeIf { it.isNotBlank() }
            ?: String.format(Locale.US, "Approximate area (%.4f, %.4f)", report.lat, report.lng)
    }

    var selectedAction by remember { mutableStateOf(ResolutionAction.FED) }
    var noteInput by remember { mutableStateOf("") }

    val timelineSteps = remember(
        report,
        history,
        isClaimedByYou,
        isClaimedByOther,
        isUnclaimed,
        reporterDisplayName,
        claimedByName
    ) {
        buildTimelineFromHistory(
            report = report,
            history = history,
            reporterName = reporterDisplayName,
            volunteerName = if (isClaimedByYou) "You" else (claimedByName ?: "Volunteer"),
            isUnclaimed = isUnclaimed
        )
    }

    Scaffold(
        containerColor = Cream,
        bottomBar = {
            DetailBottomBar(
                isCompleted = isCompleted,
                completedStatusLabel = report.statusLabel,
                isOwnReport = isOwnReport,
                isClaimedByYou = isClaimedByYou,
                isClaimedByOther = isClaimedByOther,
                claimedByName = claimedByName ?: "another volunteer",
                onClaimTask = { onClaimTask(report) },
                onReleaseTask = { onReleaseTask(report) },
                onUpdateStatus = { onUpdateStatus(report, selectedAction, noteInput) }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
        ) {
            HeroHeaderSection(
                report = report,
                isOwnReport = isOwnReport,
                showShareButton = !isClaimedByOther,
                onBack = onBack,
                onShare = onShare
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                StatusAndTitleHeader(
                    report = report,
                    isCompleted = isCompleted,
                    isClaimedByYou = isClaimedByYou,
                    isClaimedByOther = isClaimedByOther,
                    isOwnReport = isOwnReport,
                    reporterName = reporterDisplayName,
                    reportedAtLabel = reportedRelativeTime
                )

                if (!actionError.isNullOrBlank()) {
                    Surface(
                        color = ErrorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = actionError,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = ErrorRed,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                when {
                    isClaimedByOther -> {
                        val volunteerLabel = claimedByName ?: "A volunteer"
                        VolunteerAssignedBanner(
                            volunteerName = volunteerLabel,
                            isCompleted = isCompleted,
                            statusLabel = report.statusLabel
                        )
                        if (isOwnReport) {
                            ConditionDetailsCard(
                                animal = report.animal,
                                condition = report.condition,
                                observations = report.observations,
                                description = report.description
                            )
                        }
                        LocationPreviewCard(
                            isUnlocked = isOwnReport,
                            address = resolvedAddress,
                            footerCaption = if (isOwnReport) {
                                "Only an approximate area is public. Your exact pin is shared with ${volunteerLabel.substringBefore(" ")} only."
                            } else {
                                "Approximate area only. Exact coordinates are restricted to the reporter and assigned volunteer."
                            },
                            onNavigate = { onNavigateToLocation(report) }
                        )
                    }

                    isUnclaimed -> {
                        ConditionDetailsCard(
                            animal = report.animal,
                            condition = report.condition,
                            observations = report.observations,
                            description = report.description
                        )
                        LocationPreviewCard(
                            isUnlocked = isOwnReport,
                            address = resolvedAddress,
                            footerCaption = if (isOwnReport) {
                                ""
                            } else {
                                "Approximate area only. The exact location unlocks when you claim this task."
                            },
                            onNavigate = { onNavigateToLocation(report) }
                        )
                    }

                    isClaimedByYou -> {
                        ConditionDetailsCard(
                            animal = report.animal,
                            condition = report.condition,
                            observations = report.observations,
                            description = report.description
                        )
                        LocationPreviewCard(
                            isUnlocked = true,
                            address = resolvedAddress,
                            footerCaption = "",
                            onNavigate = { onNavigateToLocation(report) }
                        )
                    }
                }

                ProgressTimelineSection(steps = timelineSteps)

                if (isClaimedByYou && !isCompleted) {
                    UpdateStatusCard(
                        reporterFirstName = reporterDisplayName.substringBefore(" "),
                        selectedAction = selectedAction,
                        onSelectAction = { selectedAction = it },
                        note = noteInput,
                        onNoteChange = { noteInput = it }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

private fun previewDetailReport(
    status: String = "NEEDS_HELP",
    reporterId: String = "user_other",
    claimedById: String? = null,
): Report = Report(
    id = "rep_detail_1",
    animal = "DOG",
    condition = "INJURED",
    severity = "CRITICAL",
    status = status,
    lat = 14.0682,
    lng = 121.3256,
    reporterId = reporterId,
    claimedById = claimedById,
    reporterFirstName = "Maya",
    shareFirstName = true,
    distanceKm = 0.6,
)

@Preview(showBackground = true, name = "1. Unclaimed Report")
@Composable
private fun ReportDetailUnclaimedPreview() {
    AniMapTheme {
        ReportDetailScreen(
            report = previewDetailReport(),
            currentUserId = "user_me",
        )
    }
}

@Preview(showBackground = true, name = "2. Claimed by You")
@Composable
private fun ReportDetailClaimedByYouPreview() {
    AniMapTheme {
        ReportDetailScreen(
            report = previewDetailReport(
                status = "IN_PROGRESS",
                claimedById = "user_me",
            ),
            currentUserId = "user_me",
            exactAddress = "Rizal Avenue, near San Pablo City Plaza",
        )
    }
}

@Preview(showBackground = true, name = "3. Claimed by Other (Own)")
@Composable
private fun ReportDetailClaimedByOtherPreview() {
    AniMapTheme {
        ReportDetailScreen(
            report = previewDetailReport(
                status = "IN_PROGRESS",
                reporterId = "user_me",
                claimedById = "user_volunteer",
            ),
            currentUserId = "user_me",
            claimedByName = "Carlos Mendoza",
            exactAddress = "Rizal Avenue, near San Pablo City Plaza",
        )
    }
}

@Preview(showBackground = true, name = "4. Completed Rescue")
@Composable
private fun ReportDetailCompletedPreview() {
    AniMapTheme {
        ReportDetailScreen(
            report = previewDetailReport(
                status = "FED",
                claimedById = "user_me",
            ),
            currentUserId = "user_me",
            exactAddress = "Rizal Avenue, near San Pablo City Plaza",
        )
    }
}