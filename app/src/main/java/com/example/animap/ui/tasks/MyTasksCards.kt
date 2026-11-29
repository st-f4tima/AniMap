package com.example.animap.ui.tasks

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.animap.data.model.Report
import com.example.animap.data.repository.ExactReportLocation
import com.example.animap.data.repository.ReportRepository
import com.example.animap.ui.components.AniMapButton
import com.example.animap.ui.home.ReportThumbnail
import com.example.animap.ui.theme.AniMapTheme
import com.example.animap.ui.theme.BrandTeal
import com.example.animap.ui.theme.BrandTealDark
import com.example.animap.ui.theme.BrandTealDeep
import com.example.animap.ui.theme.BrandTealTint
import com.example.animap.ui.theme.Cream
import com.example.animap.ui.theme.ErrorRed
import com.example.animap.ui.theme.InkBrown
import com.example.animap.ui.theme.InkBrownSoft
import com.example.animap.ui.theme.OutlineSoft
import com.example.animap.ui.theme.Success
import com.example.animap.ui.theme.SuccessContainer
import com.example.animap.ui.theme.SurfaceMid
import com.example.animap.ui.theme.SurfaceWhite
import java.util.Locale

@Composable
internal fun ActiveTaskCard(
    report: Report,
    currentUserId: String,
    repository: ReportRepository?,
    onCardClick: () -> Unit,
    onNavigateClick: (ExactReportLocation?) -> Unit,
    onCompleteClick: () -> Unit,
    onReleaseClick: () -> Unit
) {
    var exactLocation by remember(report.id, currentUserId) {
        mutableStateOf<ExactReportLocation?>(null)
    }

    LaunchedEffect(report.id, report.claimedById, currentUserId, repository) {
        exactLocation = repository?.getExactLocationIfAuthorized(
            reportId = report.id,
            reporterUid = report.reporterId,
            claimedById = report.claimedById,
            currentUserUid = currentUserId,
        )
    }

    Surface(
        color = SurfaceWhite,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, OutlineSoft),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCardClick() }
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ReportThumbnail(
                    photoUrl = report.photoUrl,
                    animal = report.animal,
                    isInjured = report.severityLabel == "Critical",
                    modifier = Modifier.size(80.dp)
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val (sevBg, sevText) = severityColors(report.severityLabel)
                        TaskStatusBadge(
                            text = report.severityLabel,
                            containerColor = sevBg,
                            contentColor = sevText,
                        )

                        TaskStatusBadge(
                            text = "In progress · you",
                            containerColor = BrandTealTint,
                            contentColor = BrandTealDeep,
                        )
                    }

                    Text(
                        text = report.displayTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = InkBrown,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    val distLabel = report.distanceKm?.let {
                        if (it < 0.05) "Here" else String.format(Locale.US, "%.1f km away", it)
                    } ?: "Pinned location unlocked"

                    Text(
                        text = "$distLabel · Reported ${formatRelativeTime(report.createdAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkBrownSoft
                    )
                }
            }

            AniMapButton(
                text = "Log Outcome",
                onClick = onCompleteClick,
                containerColor = BrandTeal,
                leadingIcon = Icons.Rounded.CheckCircle,
                height = 40.dp,
                lipDepth = 3.dp,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AniMapButton(
                    text = "Release",
                    onClick = onReleaseClick,
                    containerColor = Cream,
                    shadowColor = ErrorRed,
                    contentColor = ErrorRed,
                    borderColor = ErrorRed,
                    leadingIcon = Icons.AutoMirrored.Rounded.ArrowBack,
                    height = 40.dp,
                    lipDepth = 3.dp,
                    modifier = Modifier.weight(1f)
                )

                AniMapButton(
                    text = "Navigate",
                    onClick = { onNavigateClick(exactLocation) },
                    containerColor = BrandTealTint,
                    shadowColor = BrandTealDark,
                    contentColor = BrandTealDeep,
                    leadingIcon = Icons.Rounded.NearMe,
                    height = 40.dp,
                    lipDepth = 3.dp,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
internal fun CompletedTaskCard(
    report: Report,
    onCardClick: () -> Unit
) {
    Surface(
        color = SurfaceWhite,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, OutlineSoft),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCardClick() }
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ReportThumbnail(
                photoUrl = report.photoUrl,
                animal = report.animal,
                isInjured = false,
                modifier = Modifier.size(75.dp)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = report.displayTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = InkBrown,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TaskStatusBadge(
                        text = report.statusLabel.replace('_', ' '),
                        containerColor = SuccessContainer,
                        contentColor = Success,
                        leadingIcon = Icons.Rounded.CheckCircle,
                    )

                    Text(
                        text = "· ${formatRelativeTime(report.createdAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkBrownSoft
                    )
                }
            }
        }
    }
}

@Composable
internal fun SubmittedReportCard(
    report: Report,
    onCardClick: () -> Unit
) {
    val isClaimed = !report.claimedById.isNullOrBlank()
    val isResolved = report.status.uppercase(Locale.US) in setOf("FED", "TREATED", "RESCUED", "RESOLVED")

    Surface(
        color = SurfaceWhite,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, OutlineSoft),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCardClick() }
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ReportThumbnail(
                photoUrl = report.photoUrl,
                animal = report.animal,
                isInjured = report.severityLabel == "Critical",
                modifier = Modifier.size(75.dp)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = report.displayTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = InkBrown,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val (sevBg, sevText) = severityColors(report.severityLabel)
                    TaskStatusBadge(
                        text = report.severityLabel,
                        containerColor = sevBg,
                        contentColor = sevText,
                    )

                    val (statusBg, statusFg, statusText) = when {
                        isResolved -> Triple(SuccessContainer, Success, report.statusLabel.replace('_', ' '))
                        isClaimed -> Triple(
                            BrandTealTint,
                            BrandTealDeep,
                            "Volunteer helping"
                        )
                        else -> Triple(SurfaceMid, InkBrownSoft, "Awaiting volunteer")
                    }

                    TaskStatusBadge(
                        text = statusText,
                        containerColor = statusBg,
                        contentColor = statusFg,
                    )
                }

                Text(
                    text = "Submitted ${formatRelativeTime(report.createdAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkBrownSoft
                )
            }
        }
    }
}

@Preview(showBackground = true, name = "1. Active Task Card")
@Composable
private fun ActiveTaskCardPreview() {
    AniMapTheme {
        Box(
            modifier = Modifier
                .background(Cream)
                .padding(16.dp)
        ) {
            ActiveTaskCard(
                report = Report(
                    id = "task_active_1",
                    animal = "DOG",
                    condition = "INJURED",
                    severity = "CRITICAL",
                    status = "IN_PROGRESS",
                    lat = 14.0682,
                    lng = 121.3256,
                    reporterId = "user_other",
                    claimedById = "user_me",
                    distanceKm = 0.6,
                ),
                currentUserId = "user_me",
                repository = null,
                onCardClick = {},
                onNavigateClick = {},
                onCompleteClick = {},
                onReleaseClick = {},
            )
        }
    }
}

@Preview(showBackground = true, name = "2. Completed Task Card")
@Composable
private fun CompletedTaskCardPreview() {
    AniMapTheme {
        Box(
            modifier = Modifier
                .background(Cream)
                .padding(16.dp)
        ) {
            CompletedTaskCard(
                report = Report(
                    id = "task_done_1",
                    animal = "CAT",
                    condition = "HUNGRY",
                    severity = "LOW",
                    status = "FED",
                    lat = 14.0701,
                    lng = 121.3210,
                    reporterId = "user_other",
                    claimedById = "user_me",
                    distanceKm = 1.1,
                ),
                onCardClick = {},
            )
        }
    }
}

@Preview(showBackground = true, name = "3. Submitted Report Card")
@Composable
private fun SubmittedReportCardPreview() {
    AniMapTheme {
        Box(
            modifier = Modifier
                .background(Cream)
                .padding(16.dp)
        ) {
            SubmittedReportCard(
                report = Report(
                    id = "report_mine_1",
                    animal = "DOG",
                    condition = "LOST",
                    severity = "HIGH",
                    status = "NEEDS_HELP",
                    lat = 14.0660,
                    lng = 121.3280,
                    reporterId = "user_me",
                    claimedById = null,
                    distanceKm = 0.2,
                ),
                onCardClick = {},
            )
        }
    }
}