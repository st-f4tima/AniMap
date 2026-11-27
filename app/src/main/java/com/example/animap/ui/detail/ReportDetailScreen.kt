package com.example.animap.ui.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.animap.data.model.Report
import com.example.animap.data.repository.ReportHistoryEntry
import com.example.animap.ui.components.AniMapButton
import com.example.animap.ui.home.ReportThumbnail
import com.example.animap.ui.theme.*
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
                            color = Color(0xFFA92B2B),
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

@Composable
private fun HeroHeaderSection(
    report: Report,
    isOwnReport: Boolean,
    showShareButton: Boolean,
    onBack: () -> Unit,
    onShare: () -> Unit
) {
    val heroBg = if (report.animal.equals("CAT", ignoreCase = true)) {
        Color(0xFFF6E7D8)
    } else {
        Color(0xFFF5DFD6)
    }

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
            Surface(
                onClick = onBack,
                shape = CircleShape,
                color = Cream.copy(alpha = 0.92f),
                shadowElevation = 2.dp,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = InkBrown,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            if (showShareButton) {
                Surface(
                    onClick = onShare,
                    shape = CircleShape,
                    color = Cream.copy(alpha = 0.92f),
                    shadowElevation = 2.dp,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = "Share report",
                            tint = InkBrown,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        if (isOwnReport) {
            Surface(
                color = BrandSand,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(14.dp)
            ) {
                Text(
                    text = "Your report",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = InkBrown,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun StatusAndTitleHeader(
    report: Report,
    isCompleted: Boolean,
    isClaimedByYou: Boolean,
    isClaimedByOther: Boolean,
    isOwnReport: Boolean,
    reporterName: String,
    reportedAtLabel: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val (sevBg, sevText) = when (report.severityLabel) {
                "Critical" -> Color(0xFFA92B2B) to Color.White
                "High" -> BrandOrange to Color.White
                "Low" -> BrandYellow to InkBrown
                else -> SurfaceHigh to InkBrown
            }

            Surface(color = sevBg, shape = RoundedCornerShape(8.dp)) {
                Text(
                    text = report.severityLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = sevText,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }

            when {
                isCompleted -> {
                    Surface(color = SuccessContainer, shape = RoundedCornerShape(8.dp)) {
                        Text(
                            text = report.statusLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Success,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
                isClaimedByYou -> {
                    Surface(color = BrandTeal, shape = RoundedCornerShape(8.dp)) {
                        Text(
                            text = "In progress · you",
                            style = MaterialTheme.typography.labelMedium,
                            color = InkBrown,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
                isClaimedByOther -> {
                    Surface(color = BrandTeal, shape = RoundedCornerShape(8.dp)) {
                        Text(
                            text = "In progress",
                            style = MaterialTheme.typography.labelMedium,
                            color = InkBrown,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
                else -> {
                    Surface(
                        color = Cream,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, OutlineSoft)
                    ) {
                        Text(
                            text = report.statusLabel,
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
                                imageVector = Icons.Outlined.LocationOn,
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
                            .background(BrandTeal),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials.ifEmpty { "CM" },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = InkBrown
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

@Composable
private fun VolunteerAssignedBanner(
    volunteerName: String,
    isCompleted: Boolean,
    statusLabel: String
) {
    val initials = volunteerName
        .split(" ")
        .take(2)
        .mapNotNull { it.firstOrNull()?.uppercase() }
        .joinToString("")

    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(BrandTeal),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initials.ifEmpty { "VL" },
                    style = MaterialTheme.typography.titleSmall,
                    color = InkBrown
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isCompleted) {
                        "$volunteerName marked this report ${statusLabel.lowercase(Locale.US)}"
                    } else {
                        "$volunteerName is helping with this report"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = Color(0xFF176661)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (isCompleted) {
                        "This rescue task has been completed."
                    } else {
                        "We'll notify you as progress updates happen."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = InkBrown
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConditionDetailsCard(
    animal: String,
    condition: String,
    observations: List<String>,
    description: String
) {
    val allTags = remember(condition, observations) {
        buildList {
            if (condition.isNotBlank()) {
                add(condition.lowercase().replaceFirstChar { it.uppercase() })
            }
            observations.forEach { obs ->
                val formatted = obs.lowercase().replaceFirstChar { it.uppercase() }
                if (formatted !in this) add(formatted)
            }
        }
    }

    Surface(
        color = Color(0xFFFFFDF9),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, OutlineSoft),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Condition",
                style = MaterialTheme.typography.titleSmall,
                color = InkBrown
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val animalLabel = animal.lowercase().replaceFirstChar { it.uppercase() }
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = animalLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF176661),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                allTags.forEach { tag ->
                    val isSevere = tag.contains("Bleed", true) ||
                            tag.contains("move", true) ||
                            tag.contains("Critical", true)
                    Surface(
                        color = if (isSevere) Color(0xFFA92B2B) else BrandSand.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = tag,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSevere) Color.White else Color(0xFF8A4B14),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            if (description.isNotBlank()) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = InkBrown
                )
            }
        }
    }
}

@Composable
private fun LocationPreviewCard(
    isUnlocked: Boolean,
    address: String,
    footerCaption: String,
    onNavigate: () -> Unit
) {
    Surface(
        color = Color(0xFFFFFDF9),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, OutlineSoft),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isUnlocked) {
                Surface(
                    color = SuccessContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LockOpen,
                            contentDescription = null,
                            tint = Success,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Exact location unlocked for you",
                            style = MaterialTheme.typography.labelMedium,
                            color = Success
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(116.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFFAF4EB)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val blockColor = Color(0xFFEBE0D0)
                    val parkColor = Color(0xFFD5E9E6)
                    val gap = 10.dp.toPx()

                    drawRoundRect(
                        color = blockColor,
                        topLeft = Offset.Zero,
                        size = Size(size.width * 0.25f, size.height * 0.58f),
                        cornerRadius = CornerRadius(6.dp.toPx())
                    )
                    drawRoundRect(
                        color = blockColor,
                        topLeft = Offset(size.width * 0.25f + gap, 0f),
                        size = Size(size.width * 0.52f, size.height * 0.58f),
                        cornerRadius = CornerRadius(6.dp.toPx())
                    )
                    drawRoundRect(
                        color = blockColor,
                        topLeft = Offset(size.width * 0.77f + gap * 2, 0f),
                        size = Size(size.width * 0.22f, size.height * 0.58f),
                        cornerRadius = CornerRadius(6.dp.toPx())
                    )
                    drawRoundRect(
                        color = parkColor,
                        topLeft = Offset(0f, size.height * 0.58f + gap),
                        size = Size(size.width * 0.23f, size.height * 0.40f),
                        cornerRadius = CornerRadius(6.dp.toPx())
                    )
                    drawRoundRect(
                        color = blockColor,
                        topLeft = Offset(size.width * 0.25f + gap, size.height * 0.58f + gap),
                        size = Size(size.width * 0.52f, size.height * 0.40f),
                        cornerRadius = CornerRadius(6.dp.toPx())
                    )
                    drawRoundRect(
                        color = blockColor,
                        topLeft = Offset(size.width * 0.77f + gap * 2, size.height * 0.58f + gap),
                        size = Size(size.width * 0.22f, size.height * 0.40f),
                        cornerRadius = CornerRadius(6.dp.toPx())
                    )

                    if (!isUnlocked) {
                        val radius = size.minDimension * 0.36f
                        drawCircle(
                            color = BrandTeal.copy(alpha = 0.22f),
                            radius = radius,
                            center = center
                        )
                        drawCircle(
                            color = Color(0xFF1E7E78),
                            radius = radius,
                            center = center,
                            style = Stroke(
                                width = 2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                            )
                        )
                    }
                }

                if (isUnlocked) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = "Exact pin",
                        tint = Color(0xFFA92B2B),
                        modifier = Modifier
                            .size(44.dp)
                            .offset(y = (-8).dp)
                    )
                }
            }

            if (isUnlocked) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = address,
                        style = MaterialTheme.typography.titleSmall,
                        color = InkBrown,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    AniMapButton(
                        text = "Navigate",
                        onClick = onNavigate,
                        containerColor = BrandSand,
                        leadingIcon = Icons.Rounded.NearMe,
                        height = 40.dp,
                        lipDepth = 3.dp,
                        modifier = Modifier.width(128.dp)
                    )
                }
            } else {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = InkBrownSoft,
                        modifier = Modifier
                            .size(16.dp)
                            .padding(top = 2.dp)
                    )
                    Text(
                        text = footerCaption,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = InkBrownSoft
                    )
                }
            }
        }
    }
}

@Composable
private fun ProgressTimelineSection(steps: List<TimelineStep>) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Progress",
            style = MaterialTheme.typography.titleLarge,
            color = InkBrown
        )

        Column {
            steps.forEachIndexed { index, step ->
                val isLast = index == steps.lastIndex
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        when {
                            step.isCompleted -> {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF1E7E78)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            step.isCurrent -> {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                        .border(2.dp, BrandOrange, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(BrandOrange)
                                    )
                                }
                            }
                            else -> {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(Cream)
                                        .border(1.5.dp, OutlineSoft, CircleShape)
                                )
                            }
                        }

                        if (!isLast) {
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .height(30.dp)
                                    .background(
                                        if (step.isCompleted) Color(0xFF1E7E78) else OutlineSoft
                                    )
                            )
                        }
                    }

                    Column(modifier = Modifier.padding(top = 2.dp)) {
                        Text(
                            text = step.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (step.isCompleted || step.isCurrent) InkBrown else InkBrownSoft
                        )
                        Text(
                            text = step.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = InkBrownSoft
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdateStatusCard(
    reporterFirstName: String,
    selectedAction: ResolutionAction,
    onSelectAction: (ResolutionAction) -> Unit,
    note: String,
    onNoteChange: (String) -> Unit
) {
    Surface(
        color = Color(0xFFFFFDF9),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, OutlineSoft),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Update status",
                style = MaterialTheme.typography.titleSmall,
                color = InkBrown
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ResolutionAction.entries.forEach { action ->
                    val isSelected = action == selectedAction
                    Surface(
                        onClick = { onSelectAction(action) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f) else Color.White,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) BrandOrange else OutlineSoft
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = action.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = InkBrown
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = onNoteChange,
                singleLine = true,
                placeholder = {
                    Text(
                        text = "Add a note for $reporterFirstName (optional)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkBrownSoft
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = null,
                        tint = InkBrownSoft,
                        modifier = Modifier.size(18.dp)
                    )
                },
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = OutlineSoft,
                    focusedBorderColor = BrandOrange,
                    unfocusedContainerColor = Color.White,
                    focusedContainerColor = Color.White
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun DetailBottomBar(
    isCompleted: Boolean,
    completedStatusLabel: String,
    isOwnReport: Boolean,
    isClaimedByYou: Boolean,
    isClaimedByOther: Boolean,
    claimedByName: String,
    onClaimTask: () -> Unit,
    onReleaseTask: () -> Unit,
    onUpdateStatus: () -> Unit
) {
    Surface(
        color = Cream,
        shadowElevation = 8.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            when {
                isCompleted -> {
                    AniMapButton(
                        text = "Marked $completedStatusLabel · Completed",
                        onClick = {},
                        enabled = false,
                        leadingIcon = Icons.Rounded.CheckCircle,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "This report has already been resolved.",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = InkBrownSoft
                    )
                }

                isClaimedByYou -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AniMapButton(
                            text = "Release",
                            onClick = onReleaseTask,
                            containerColor = Cream,
                            shadowColor = Color(0xFFA92B2B),
                            contentColor = Color(0xFFA92B2B),
                            borderColor = Color(0xFFA92B2B),
                            leadingIcon = Icons.AutoMirrored.Filled.ArrowBack,
                            modifier = Modifier.weight(0.40f)
                        )

                        AniMapButton(
                            text = "Update status",
                            onClick = onUpdateStatus,
                            containerColor = BrandTeal,
                            modifier = Modifier.weight(0.60f)
                        )
                    }
                }

                isClaimedByOther -> {
                    AniMapButton(
                        text = "Already claimed by $claimedByName",
                        onClick = {},
                        enabled = false,
                        leadingIcon = Icons.Outlined.CheckCircle,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Claiming is disabled once a volunteer takes the task.",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = InkBrownSoft
                    )
                }

                isOwnReport -> {
                    AniMapButton(
                        text = "Your report · awaiting volunteer",
                        onClick = {},
                        enabled = false,
                        leadingIcon = Icons.Outlined.Schedule,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "You cannot claim a report that you submitted.",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = InkBrownSoft
                    )
                }

                else -> {
                    AniMapButton(
                        text = "Claim this task",
                        onClick = onClaimTask,
                        containerColor = BrandOrange,
                        leadingIcon = Icons.Rounded.FavoriteBorder,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "You can release it anytime if you can't make it.",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = InkBrownSoft
                    )
                }
            }
        }
    }
}

private fun buildTimelineFromHistory(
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

private fun formatClockTime(timestamp: Timestamp?): String {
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

private fun formatRelativeTime(timestamp: Timestamp?): String {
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