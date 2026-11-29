package com.example.animap.ui.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.animap.data.model.Report
import com.example.animap.ui.components.AniMapIconButton
import com.example.animap.ui.home.ReportThumbnail
import com.example.animap.ui.theme.AniMapTheme
import com.example.animap.ui.theme.BrandAmber
import com.example.animap.ui.theme.BrandOrange
import com.example.animap.ui.theme.BrandTealDeep
import com.example.animap.ui.theme.BrandTealTint
import com.example.animap.ui.theme.Cream
import com.example.animap.ui.theme.ErrorRed
import com.example.animap.ui.theme.InkBrown
import com.example.animap.ui.theme.InkBrownSoft
import com.example.animap.ui.theme.OutlineSoft
import com.example.animap.ui.theme.Success
import com.example.animap.ui.theme.SuccessContainer
import com.example.animap.ui.theme.SurfaceHigh
import com.example.animap.ui.theme.SurfaceLow
import com.example.animap.ui.theme.SurfaceMid
import com.example.animap.ui.theme.SurfaceWhite
import java.util.Locale

@Composable
internal fun HeroHeaderSection(
    report: Report,
    isOwnReport: Boolean,
    showShareButton: Boolean,
    onBack: () -> Unit,
    onShare: () -> Unit
) {
    val heroBg = if (report.animal.equals("CAT", ignoreCase = true)) SurfaceLow else SurfaceMid
    val badgeShape = RoundedCornerShape(6.dp)
    val buttonShape = RoundedCornerShape(14.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(250.dp)
            .background(heroBg)
    ) {
        ReportThumbnail(
            photoUrl = report.photoUrl,
            animal = report.animal,
            isInjured = report.severityLabel == "Critical",
            shape = RectangleShape,
            showBorder = false,
            modifier = Modifier.fillMaxSize()
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AniMapIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                shape = buttonShape,
                containerColor = Cream.copy(alpha = 0.94f),
                border = BorderStroke(1.5.dp, OutlineSoft),
                modifier = Modifier.shadow(2.dp, buttonShape),
                onClick = onBack,
            )

            if (showShareButton) {
                AniMapIconButton(
                    icon = Icons.Rounded.Share,
                    contentDescription = "Share report",
                    shape = buttonShape,
                    containerColor = Cream.copy(alpha = 0.94f),
                    iconSize = 20.dp,
                    border = BorderStroke(1.5.dp, OutlineSoft),
                    modifier = Modifier.shadow(2.dp, buttonShape),
                    onClick = onShare,
                )
            }
        }

        if (isOwnReport) {
            Surface(
                color = BrandTealTint,
                shape = badgeShape,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(14.dp)
            ) {
                Text(
                    text = "Your Report",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = BrandTealDeep,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
internal fun StatusAndTitleHeader(
    report: Report,
    isCompleted: Boolean,
    isClaimedByYou: Boolean,
    isClaimedByOther: Boolean,
    isOwnReport: Boolean,
    reporterName: String,
    reportedAtLabel: String
) {
    val badgeShape = RoundedCornerShape(6.dp)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val (sevBg, sevText) = when (report.severityLabel) {
                "Critical" -> ErrorRed to SurfaceWhite
                "High" -> BrandOrange to SurfaceWhite
                "Low" -> BrandAmber to InkBrown
                else -> SurfaceHigh to InkBrown
            }

            Surface(color = sevBg, shape = badgeShape) {
                Text(
                    text = report.severityLabel.toTitleCase(),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = sevText,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }

            when {
                isCompleted -> {
                    Surface(color = SuccessContainer, shape = badgeShape) {
                        Text(
                            text = report.statusLabel.toTitleCase(),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Success,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
                isClaimedByYou -> {
                    Surface(color = BrandTealTint, shape = badgeShape) {
                        Text(
                            text = "In Progress · You",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = BrandTealDeep,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
                isClaimedByOther -> {
                    Surface(color = BrandTealTint, shape = badgeShape) {
                        Text(
                            text = "In Progress",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = BrandTealDeep,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
                else -> {
                    Surface(
                        color = SurfaceWhite,
                        shape = badgeShape,
                        border = BorderStroke(1.dp, OutlineSoft)
                    ) {
                        Text(
                            text = report.statusLabel.toTitleCase(),
                            style = MaterialTheme.typography.labelMedium,
                            color = InkBrownSoft,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }

                    val dist = when {
                        report.distanceKm == null -> null
                        report.distanceKm < 0.05 -> "Here"
                        else -> String.format(Locale.US, "%.1f km away", report.distanceKm)
                    }

                    if (dist != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = InkBrownSoft,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = dist,
                                style = MaterialTheme.typography.labelMedium,
                                color = InkBrownSoft
                            )
                        }
                    }
                }
            }
        }

        Text(
            text = report.displayTitle,
            style = MaterialTheme.typography.headlineMedium,
            color = InkBrown
        )

        when {
            isClaimedByYou -> {
                Text(
                    text = "Reported by $reporterName · claimed by you",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = InkBrownSoft
                )
            }
            isOwnReport -> {
                Text(
                    text = "You reported this $reportedAtLabel",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = InkBrownSoft
                )
            }
            else -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val initials = reporterName
                        .split(" ")
                        .take(2)
                        .mapNotNull { it.firstOrNull()?.uppercase() }
                        .joinToString("")
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(BrandTealTint),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials.ifEmpty { "CM" },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = BrandTealDeep
                        )
                    }
                    Text(
                        text = "Reported by $reporterName · $reportedAtLabel",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = InkBrownSoft
                    )
                }
            }
        }
    }
}

fun String.toTitleCase(): String =
    split(" ").joinToString(" ") { word ->
        word.lowercase(Locale.US).replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString()
        }
    }

private fun previewHeaderReport(
    animal: String = "CAT",
    severity: String = "CRITICAL",
    status: String = "NEEDS_HELP",
    distanceKm: Double? = 0.6,
): Report = Report(
    id = "rep_header_1",
    animal = animal,
    condition = "INJURED",
    severity = severity,
    status = status,
    lat = 14.0682,
    lng = 121.3256,
    reporterId = "user_maya",
    reporterFirstName = "Maya",
    shareFirstName = true,
    distanceKm = distanceKm,
)

@Preview(showBackground = true, name = "1. Hero Header Section")
@Composable
private fun HeroHeaderSectionPreview() {
    AniMapTheme {
        Column(
            modifier = Modifier.background(Cream),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            HeroHeaderSection(
                report = previewHeaderReport(animal = "CAT"),
                isOwnReport = true,
                showShareButton = true,
                onBack = {},
                onShare = {},
            )
            HeroHeaderSection(
                report = previewHeaderReport(animal = "DOG"),
                isOwnReport = false,
                showShareButton = false,
                onBack = {},
                onShare = {},
            )
        }
    }
}

@Preview(showBackground = true, name = "2. Status & Title Headers")
@Composable
private fun StatusAndTitleHeaderPreview() {
    AniMapTheme {
        Column(
            modifier = Modifier
                .background(Cream)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            StatusAndTitleHeader(
                report = previewHeaderReport(severity = "CRITICAL", status = "NEEDS_HELP", distanceKm = 0.6),
                isCompleted = false,
                isClaimedByYou = false,
                isClaimedByOther = false,
                isOwnReport = false,
                reporterName = "Maya Santos",
                reportedAtLabel = "15 min ago",
            )
            StatusAndTitleHeader(
                report = previewHeaderReport(animal = "DOG", severity = "HIGH", status = "IN_PROGRESS"),
                isCompleted = false,
                isClaimedByYou = true,
                isClaimedByOther = false,
                isOwnReport = false,
                reporterName = "Maya",
                reportedAtLabel = "25 min ago",
            )
            StatusAndTitleHeader(
                report = previewHeaderReport(animal = "BIRD", severity = "LOW", status = "NEEDS_HELP", distanceKm = 0.02),
                isCompleted = false,
                isClaimedByYou = false,
                isClaimedByOther = false,
                isOwnReport = true,
                reporterName = "You",
                reportedAtLabel = "5 min ago",
            )
            StatusAndTitleHeader(
                report = previewHeaderReport(severity = "MEDIUM", status = "FED"),
                isCompleted = true,
                isClaimedByYou = false,
                isClaimedByOther = false,
                isOwnReport = false,
                reporterName = "Carlos Mendoza",
                reportedAtLabel = "2 h ago",
            )
        }
    }
}