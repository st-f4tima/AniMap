package com.example.animap.ui.tasks

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.animap.data.model.Report
import com.example.animap.ui.components.AniMapBottomBar
import com.example.animap.ui.detail.ResolutionAction
import com.example.animap.ui.home.ReportThumbnail
import com.example.animap.ui.theme.*
import com.google.firebase.Timestamp
import java.util.Locale
import java.util.concurrent.TimeUnit

enum class TaskTab(val label: String) {
    ACTIVE("Active"),
    COMPLETED("Completed"),
    MY_REPORTS("My Reports")
}

private val CompletedStatuses = setOf("FED", "TREATED", "RESCUED", "RESOLVED")

@Composable
fun MyTasksScreen(
    allReports: List<Report>,
    currentUserId: String,
    onSelectReport: (Report) -> Unit = {},
    onQuickUpdateStatus: (Report, ResolutionAction) -> Unit = { _, _ -> },
    onReleaseTask: (Report) -> Unit = {},
    onNavigateToLocation: (Report) -> Unit = {},
    onExploreNearby: () -> Unit = {},
    onOpenReportForm: () -> Unit = {},
    onNavigateTab: (String) -> Unit = {}
) {
    var selectedTab by remember { mutableStateOf(TaskTab.ACTIVE) }
    var reportToUpdate by remember { mutableStateOf<Report?>(null) }

    // Partition reports from your live feed
    val activeClaimedTasks = remember(allReports, currentUserId) {
        allReports.filter { report ->
            report.claimedById == currentUserId &&
                    report.status.uppercase(Locale.US) !in CompletedStatuses
        }
    }

    val completedTasks = remember(allReports, currentUserId) {
        allReports.filter { report ->
            report.claimedById == currentUserId &&
                    report.status.uppercase(Locale.US) in CompletedStatuses
        }
    }

    val submittedReports = remember(allReports, currentUserId) {
        allReports.filter { report ->
            report.reporterId == currentUserId
        }
    }

    val displayedList = when (selectedTab) {
        TaskTab.ACTIVE -> activeClaimedTasks
        TaskTab.COMPLETED -> completedTasks
        TaskTab.MY_REPORTS -> submittedReports
    }

    // Quick status dialog when tapping "Complete" on an active task card
    reportToUpdate?.let { targetReport ->
        QuickCompleteDialog(
            report = targetReport,
            onDismiss = { reportToUpdate = null },
            onConfirm = { action ->
                onQuickUpdateStatus(targetReport, action)
                reportToUpdate = null
            }
        )
    }

    Scaffold(
        containerColor = Cream,
        bottomBar = {
            AniMapBottomBar(
                selected = "My Tasks",
                onNavigate = onNavigateTab,
                onReport = onOpenReportForm,
                tasksBadge = activeClaimedTasks.size
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 16.dp,
                bottom = 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Screen Header
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (activeClaimedTasks.size == 1) {
                            "1 active rescue in progress"
                        } else {
                            "${activeClaimedTasks.size} active rescues in progress"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = InkBrownSoft
                    )
                    Text(
                        text = "My tasks",
                        style = MaterialTheme.typography.headlineMedium,
                        color = InkBrown
                    )
                }
            }

            // 2. Segmented Tab Switcher (Active / Completed / My Reports)
            item {
                TasksTabBar(
                    selectedTab = selectedTab,
                    activeCount = activeClaimedTasks.size,
                    completedCount = completedTasks.size,
                    myReportsCount = submittedReports.size,
                    onSelectTab = { selectedTab = it }
                )
            }

            // 3. Task Cards or Empty State
            if (displayedList.isEmpty()) {
                item {
                    EmptyTasksState(
                        tab = selectedTab,
                        onExploreNearby = onExploreNearby,
                        onCreateReport = onOpenReportForm
                    )
                }
            } else {
                items(
                    items = displayedList,
                    key = { "${selectedTab.name}_${it.id}" }
                ) { report ->
                    when (selectedTab) {
                        TaskTab.ACTIVE -> ActiveTaskCard(
                            report = report,
                            onCardClick = { onSelectReport(report) },
                            onNavigateClick = { onNavigateToLocation(report) },
                            onCompleteClick = { reportToUpdate = report },
                            onReleaseClick = { onReleaseTask(report) }
                        )

                        TaskTab.COMPLETED -> CompletedTaskCard(
                            report = report,
                            onCardClick = { onSelectReport(report) }
                        )

                        TaskTab.MY_REPORTS -> SubmittedReportCard(
                            report = report,
                            onCardClick = { onSelectReport(report) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TasksTabBar(
    selectedTab: TaskTab,
    activeCount: Int,
    completedCount: Int,
    myReportsCount: Int,
    onSelectTab: (TaskTab) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(SurfaceMid)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        TaskTab.entries.forEach { tab ->
            val isSelected = tab == selectedTab
            val count = when (tab) {
                TaskTab.ACTIVE -> activeCount
                TaskTab.COMPLETED -> completedCount
                TaskTab.MY_REPORTS -> myReportsCount
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) Color.White else Color.Transparent)
                    .clickable { onSelectTab(tab) }
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tab.label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (isSelected) InkBrown else InkBrownSoft,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (count > 0) {
                    Spacer(modifier = Modifier.width(5.dp))
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (isSelected && tab == TaskTab.ACTIVE) BrandOrange
                                else SurfaceHigh
                            )
                            .padding(horizontal = 6.dp, vertical = 1.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$count",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected && tab == TaskTab.ACTIVE) Color.White else InkBrown
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveTaskCard(
    report: Report,
    onCardClick: () -> Unit,
    onNavigateClick: () -> Unit,
    onCompleteClick: () -> Unit,
    onReleaseClick: () -> Unit
) {
    Surface(
        color = Color(0xFFFFFDF9),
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
            // Top Row: Thumbnail + Title + Badges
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
                        Surface(color = sevBg, shape = RoundedCornerShape(6.dp)) {
                            Text(
                                text = report.severityLabel,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = sevText,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }

                        Surface(color = BrandTeal, shape = RoundedCornerShape(6.dp)) {
                            Text(
                                text = "In progress · you",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = InkBrown,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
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

            // Unlocked Location Strip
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
                            text = String.format(Locale.US, "%.4f, %.4f", report.lat, report.lng),
                            style = MaterialTheme.typography.labelMedium,
                            color = Success,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Surface(
                        onClick = onNavigateClick,
                        shape = CircleShape,
                        color = BrandSand
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NearMe,
                                contentDescription = null,
                                tint = InkBrown,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Navigate",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = InkBrown
                            )
                        }
                    }
                }
            }

            // Quick Action Buttons (Release / Update Status)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onReleaseClick,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, Color(0xFFA92B2B)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(0.36f)
                        .height(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                        tint = Color(0xFFA92B2B),
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Release",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFA92B2B)
                    )
                }

                Button(
                    onClick = onCompleteClick,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrandTeal,
                        contentColor = InkBrown
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(0.64f)
                        .height(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = InkBrown,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Log outcome",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun CompletedTaskCard(
    report: Report,
    onCardClick: () -> Unit
) {
    Surface(
        color = Color(0xFFFFFDF9),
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
                    Surface(
                        color = SuccessContainer,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = Success,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = report.statusLabel,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Success
                            )
                        }
                    }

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
private fun SubmittedReportCard(
    report: Report,
    onCardClick: () -> Unit
) {
    val isClaimed = !report.claimedById.isNullOrBlank()
    val isResolved = report.status.uppercase(Locale.US) in CompletedStatuses

    Surface(
        color = Color(0xFFFFFDF9),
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
                    Surface(color = sevBg, shape = RoundedCornerShape(6.dp)) {
                        Text(
                            text = report.severityLabel,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = sevText,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }

                    val (statusBg, statusFg, statusText) = when {
                        isResolved -> Triple(SuccessContainer, Success, report.statusLabel)
                        isClaimed -> Triple(
                            MaterialTheme.colorScheme.secondaryContainer,
                            Color(0xFF176661),
                            "Volunteer helping"
                        )
                        else -> Triple(SurfaceMid, InkBrownSoft, "Awaiting volunteer")
                    }

                    Surface(color = statusBg, shape = RoundedCornerShape(6.dp)) {
                        Text(
                            text = statusText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = statusFg,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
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

@Composable
private fun EmptyTasksState(
    tab: TaskTab,
    onExploreNearby: () -> Unit,
    onCreateReport: () -> Unit
) {
    Surface(
        color = Color(0xFFFFFDF9),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, OutlineSoft),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (tab) {
                        TaskTab.ACTIVE -> Icons.Rounded.FavoriteBorder
                        TaskTab.COMPLETED -> Icons.Rounded.CheckCircle
                        TaskTab.MY_REPORTS -> Icons.Outlined.Pets
                    },
                    contentDescription = null,
                    tint = Color(0xFF176661),
                    modifier = Modifier.size(28.dp)
                )
            }

            Text(
                text = when (tab) {
                    TaskTab.ACTIVE -> "No active tasks right now"
                    TaskTab.COMPLETED -> "No completed rescues yet"
                    TaskTab.MY_REPORTS -> "You haven't submitted any reports"
                },
                style = MaterialTheme.typography.titleMedium,
                color = InkBrown,
                textAlign = TextAlign.Center
            )

            Text(
                text = when (tab) {
                    TaskTab.ACTIVE -> "Claim an unclaimed animal report from Nearby reports or the Map to unlock its exact location and start helping."
                    TaskTab.COMPLETED -> "Once you mark an active task as Fed, Treated, or Rescued, it will appear here in your rescue log."
                    TaskTab.MY_REPORTS -> "Spot an animal in need? Tap the + button below to alert nearby volunteers."
                },
                style = MaterialTheme.typography.bodySmall,
                color = InkBrownSoft,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = if (tab == TaskTab.MY_REPORTS) onCreateReport else onExploreNearby,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrandOrange,
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = if (tab == TaskTab.MY_REPORTS) "Report an animal" else "Browse nearby reports",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun QuickCompleteDialog(
    report: Report,
    onDismiss: () -> Unit,
    onConfirm: (ResolutionAction) -> Unit
) {
    var selected by remember { mutableStateOf(ResolutionAction.FED) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Cream,
        title = {
            Text(
                text = "Log outcome",
                style = MaterialTheme.typography.titleLarge,
                color = InkBrown
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "How did you help ${report.displayTitle.lowercase()}?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkBrownSoft
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ResolutionAction.entries.forEach { action ->
                        val isSelected = action == selected
                        Surface(
                            onClick = { selected = action },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) BrandOrange.copy(alpha = 0.18f) else Color.White,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) BrandOrange else OutlineSoft
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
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
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selected) },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrandTeal,
                    contentColor = InkBrown
                )
            ) {
                Text("Save status", style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = InkBrownSoft)
            }
        }
    )
}

private fun severityColors(severityLabel: String): Pair<Color, Color> {
    return when (severityLabel) {
        "Critical" -> Color(0xFFA92B2B) to Color.White
        "High" -> BrandOrange to Color.White
        "Low" -> BrandYellow to InkBrown
        "Missing" -> BrandSand to InkBrown
        else -> SurfaceHigh to InkBrown
    }
}

private fun formatRelativeTime(timestamp: Timestamp?): String {
    if (timestamp == null) return "just now"
    val diffMillis = System.currentTimeMillis() - timestamp.toDate().time
    if (diffMillis < 60_000L) return "just now"
    val minutes = TimeUnit.MILLISECONDS.toMinutes(diffMillis)
    if (minutes < 60) return "$minutes min ago"
    val hours = TimeUnit.MILLISECONDS.toHours(diffMillis)
    if (hours < 24) return "$hours h ago"
    val days = TimeUnit.MILLISECONDS.toDays(diffMillis)
    return "$days d ago"
}