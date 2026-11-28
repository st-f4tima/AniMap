package com.example.animap.ui.tasks

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material3.Icon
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
import androidx.compose.ui.unit.dp
import com.example.animap.data.model.Report
import com.example.animap.data.repository.ExactReportLocation
import com.example.animap.data.repository.ReportRepository
import com.example.animap.ui.components.AniMapButton
import com.example.animap.ui.home.ReportThumbnail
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

    val displayLat = exactLocation?.lat ?: report.lat
    val displayLng = exactLocation?.lng ?: report.lng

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
                    modifier = Modifier.size(68.dp)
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

            Surface(
                color = SuccessContainer.copy(alpha = 0.65f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LockOpen,
                            contentDescription = null,
                            tint = Success,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = String.format(Locale.US, "%.4f, %.4f", displayLat, displayLng),
                            style = MaterialTheme.typography.labelMedium,
                            color = Success,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    AniMapButton(
                        text = "Navigate",
                        onClick = { onNavigateClick(exactLocation) },
                        containerColor = BrandTealTint,
                        shadowColor = BrandTealDark,
                        contentColor = BrandTealDeep,
                        leadingIcon = Icons.Rounded.NearMe,
                        height = 34.dp,
                        lipDepth = 3.dp,
                        modifier = Modifier.width(116.dp)
                    )
                }
            }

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
                    leadingIcon = Icons.AutoMirrored.Filled.ArrowBack,
                    height = 40.dp,
                    lipDepth = 3.dp,
                    modifier = Modifier.weight(0.38f)
                )

                AniMapButton(
                    text = "Log outcome",
                    onClick = onCompleteClick,
                    containerColor = BrandTeal,
                    leadingIcon = Icons.Rounded.CheckCircle,
                    height = 40.dp,
                    lipDepth = 3.dp,
                    modifier = Modifier.weight(0.62f)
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
                modifier = Modifier.size(64.dp)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = report.displayTitle,
                    style = MaterialTheme.typography.titleSmall,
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
                modifier = Modifier.size(64.dp)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = report.displayTitle,
                    style = MaterialTheme.typography.titleSmall,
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