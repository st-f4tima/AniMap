package com.example.animap.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.remember
import com.example.animap.data.model.Report
import com.example.animap.data.model.ReportFilter
import com.google.firebase.Timestamp
import java.util.Locale
import java.util.concurrent.TimeUnit

// Palette matched to your design mockups
private val CreamBg = Color(0xFFFAF4EB)
private val CardSurface = Color(0xFFFFFDF9)
private val CardBorder = Color(0xFFEBE0D0)
private val PrimaryOrange = Color(0xFFE87424)
private val SoftOrangePill = Color(0xFFFBE7D6)
private val PendingBannerBg = Color(0xFFFCECC9)
private val OfflineBarBg = Color(0xFF2B180A)
private val TextPrimary = Color(0xFF241A12)
private val TextSecondary = Color(0xFF7A6A5C)
private val CriticalRed = Color(0xFFA92B2B)
private val ModerateAmber = Color(0xFFF3C86A)
private val MissingPeach = Color(0xFFF3D5B5)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel = viewModel(),
    onOpenNotifications: () -> Unit = {},
    onOpenReportForm: () -> Unit = {},
    onSelectReport: (Report) -> Unit = {},
    onNavigateTab: (String) -> Unit = {}
) {
    val state by viewModel.uiState.collectAsState()

    Scaffold(
        containerColor = CreamBg,
        topBar = {
            if (state.isOffline) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(OfflineBarBg)
                        .statusBarsPadding()
                        .padding(vertical = 8.dp, horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "You're offline. Showing reports saved on this phone.",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        },
        bottomBar = {
            AnimapBottomBar(
                selectedTab = "Home",
                myTasksBadge = state.myTasksCount,
                onTabClick = onNavigateTab,
                onReportClick = onOpenReportForm
            )
        }
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { viewModel.refresh() },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .then(if (!state.isOffline) Modifier.statusBarsPadding() else Modifier)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 18.dp,
                    end = 18.dp,
                    top = 12.dp,
                    bottom = 28.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                item {
                    HomeHeader(
                        isRefreshing = state.isRefreshing,
                        lastUpdatedLabel = state.lastUpdatedLabel,
                        hasUnreadNotifications = state.unreadNotifications > 0,
                        onNotificationClick = onOpenNotifications,
                        onRefreshClick = { viewModel.refresh() }
                    )
                }

                // Pending Sync Banner (shown when offline reports await upload)
                if (state.pendingSyncCount > 0) {
                    item {
                        PendingSyncBanner(
                            count = state.pendingSyncCount,
                            onSyncNow = { viewModel.syncNow() }
                        )
                    }
                }

                // Filter Chips Row
                item {
                    FilterChipsRow(
                        allReports = state.allReports,
                        selectedFilter = state.selectedFilter,
                        onSelectFilter = { viewModel.selectFilter(it) }
                    )
                }

                // Feed Cards
                if (state.filteredReports.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No reports match this filter within 2 km.",
                                color = TextSecondary,
                                fontSize = 14.sp
                            )
                        }
                    }
                } else {
                    items(
                        items = state.filteredReports,
                        key = { it.id }
                    ) { report ->
                        ReportCard(
                            report = report,
                            isOwnReport = report.reporterId == state.currentUserId,
                            onClick = { onSelectReport(report) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeHeader(
    isRefreshing: Boolean,
    lastUpdatedLabel: String,
    hasUnreadNotifications: Boolean,
    onNotificationClick: () -> Unit,
    onRefreshClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Within 2 km of you",
                color = TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Nearby reports",
                color = TextPrimary,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { onRefreshClick() }
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Refresh",
                    tint = TextPrimary,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isRefreshing) "Refreshing..." else "$lastUpdatedLabel · pull down to refresh",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }
        }

        // Notification Bell Button
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(CardSurface)
                .border(1.dp, CardBorder, RoundedCornerShape(14.dp))
                .clickable { onNotificationClick() },
            contentAlignment = Alignment.Center
        ) {
            Box {
                Icon(
                    imageVector = Icons.Outlined.Notifications,
                    contentDescription = "Notifications",
                    tint = TextPrimary,
                    modifier = Modifier.size(22.dp)
                )
                if (hasUnreadNotifications) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .align(Alignment.TopEnd)
                            .background(CriticalRed, CircleShape)
                    )
                }
            }
        }
    }
}

@Composable
private fun PendingSyncBanner(
    count: Int,
    onSyncNow: () -> Unit
) {
    Surface(
        color = PendingBannerBg,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (count == 1) "1 report waiting to sync" else "$count reports waiting to sync",
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Saved on your phone. Sends when you're online.",
                    color = TextSecondary,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Sync now",
                color = TextPrimary,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onSyncNow() }
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun FilterChipsRow(
    allReports: List<Report>,
    selectedFilter: ReportFilter,
    onSelectFilter: (ReportFilter) -> Unit
) {
    val counts = mapOf(
        ReportFilter.ALL to allReports.size,
        ReportFilter.CRITICAL to allReports.count { it.severityLabel == "Critical" },
        ReportFilter.NEARBY to allReports.count { (it.distanceKm ?: 99.0) <= 0.8 },
        ReportFilter.UNCLAIMED to allReports.count { it.statusLabel == "Unclaimed" }
    )

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        items(ReportFilter.entries) { filter ->
            val isSelected = filter == selectedFilter
            val count = counts[filter] ?: 0

            Surface(
                color = if (isSelected) PrimaryOrange else CardSurface,
                shape = CircleShape,
                border = if (isSelected) null else BorderStroke(1.dp, CardBorder),
                modifier = Modifier.clickable { onSelectFilter(filter) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                        text = "${filter.label} $count",
                        color = if (isSelected) Color.White else TextPrimary,
                        fontSize = 12.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun ReportCard(
    report: Report,
    isOwnReport: Boolean,
    onClick: () -> Unit
) {
    val displayTitle = if (isOwnReport && !report.title.contains("(your report)")) {
        "${report.title} (your report)"
    } else {
        report.title
    }

    Surface(
        color = CardSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, CardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimalAvatarIllustration(
                animal = report.animal,
                isInjured = report.severityLabel == "Critical",
                modifier = Modifier.size(72.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayTitle,
                    color = TextPrimary,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 19.sp
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Status & Severity Badges
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val (badgeBg, badgeText) = when (report.severityLabel) {
                        "Critical" -> CriticalRed to Color.White
                        "Missing" -> MissingPeach to TextPrimary
                        else -> ModerateAmber to TextPrimary
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(badgeBg)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = report.severityLabel,
                            color = badgeText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    val outlineColor = if (report.isPendingSync) PrimaryOrange else CardBorder
                    val statusTextColor = if (report.isPendingSync) PrimaryOrange else TextSecondary

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .border(1.dp, outlineColor, RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = report.statusLabel,
                            color = statusTextColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Distance & Relative Timestamp
                val distanceText = when {
                    report.distanceKm == null || report.distanceKm < 0.05 -> "Here"
                    else -> String.format(Locale.US, "%.1f km", report.distanceKm)
                }
                val timeText = formatRelativeTime(report.createdAt)

                Text(
                    text = "$distanceText · $timeText",
                    color = TextSecondary,
                    fontSize = 11.5.sp
                )
            }
        }
    }
}

@Composable
private fun AnimalAvatarIllustration(
    animal: String,
    isInjured: Boolean,
    modifier: Modifier = Modifier
) {
    val isCat = animal.equals("CAT", ignoreCase = true)
    val bgTint = if (isCat) Color(0xFFF6E7D8) else Color(0xFFF5DFD6)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bgTint),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h * 0.56f

            if (isCat) {
                val orangeFur = Color(0xFFE88D38)
                val creamMuzzle = Color(0xFFFCE8D2)
                val stripeBrown = Color(0xFFA85418)

                // Pointed Ears
                val leftEar = Path().apply {
                    moveTo(cx - w * 0.28f, cy - h * 0.12f)
                    lineTo(cx - w * 0.24f, cy - h * 0.36f)
                    lineTo(cx - w * 0.06f, cy - h * 0.22f)
                    close()
                }
                val rightEar = Path().apply {
                    moveTo(cx + w * 0.28f, cy - h * 0.12f)
                    lineTo(cx + w * 0.24f, cy - h * 0.36f)
                    lineTo(cx + w * 0.06f, cy - h * 0.22f)
                    close()
                }
                drawPath(leftEar, orangeFur)
                drawPath(rightEar, orangeFur)

                // Head
                drawCircle(orangeFur, radius = w * 0.28f, center = Offset(cx, cy))

                // Forehead stripes
                for (dx in listOf(-0.07f, 0f, 0.07f)) {
                    drawLine(
                        color = stripeBrown,
                        start = Offset(cx + w * dx, cy - h * 0.23f),
                        end = Offset(cx + w * dx, cy - h * 0.13f),
                        strokeWidth = 3.5f
                    )
                }

                // Muzzle & Eyes
                drawCircle(creamMuzzle, radius = w * 0.11f, center = Offset(cx, cy + h * 0.07f))
                drawCircle(TextPrimary, radius = 4.5f, center = Offset(cx - w * 0.11f, cy - h * 0.02f))
                drawCircle(TextPrimary, radius = 4.5f, center = Offset(cx + w * 0.11f, cy - h * 0.02f))
                drawCircle(Color(0xFFD96B6B), radius = 4f, center = Offset(cx, cy + h * 0.04f))
            } else {
                val brownFur = Color(0xFF9C6644)
                val earDark = Color(0xFF6F452B)
                val creamMuzzle = Color(0xFFF6E3CE)

                // Floppy Ears
                drawRoundRect(
                    color = earDark,
                    topLeft = Offset(cx - w * 0.36f, cy - h * 0.12f),
                    size = Size(w * 0.16f, h * 0.34f),
                    cornerRadius = CornerRadius(14f, 14f)
                )
                drawRoundRect(
                    color = earDark,
                    topLeft = Offset(cx + w * 0.20f, cy - h * 0.12f),
                    size = Size(w * 0.16f, h * 0.34f),
                    cornerRadius = CornerRadius(14f, 14f)
                )

                // Head
                drawCircle(brownFur, radius = w * 0.27f, center = Offset(cx, cy))

                // Muzzle & Nose
                drawCircle(creamMuzzle, radius = w * 0.13f, center = Offset(cx, cy + h * 0.08f))
                drawCircle(TextPrimary, radius = 4.5f, center = Offset(cx - w * 0.10f, cy - h * 0.02f))
                drawCircle(TextPrimary, radius = 4.5f, center = Offset(cx + w * 0.10f, cy - h * 0.02f))
                drawCircle(TextPrimary, radius = 5.5f, center = Offset(cx, cy + h * 0.04f))
            }

            // Medical First-Aid Bandage Badge if Critical/Injured
            if (isInjured) {
                val badgeCenter = Offset(cx + w * 0.14f, cy - h * 0.22f)
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(badgeCenter.x - 16f, badgeCenter.y - 11f),
                    size = Size(32f, 22f),
                    cornerRadius = CornerRadius(6f, 6f)
                )
                drawRect(
                    color = CriticalRed,
                    topLeft = Offset(badgeCenter.x - 2.5f, badgeCenter.y - 7f),
                    size = Size(5f, 14f)
                )
                drawRect(
                    color = CriticalRed,
                    topLeft = Offset(badgeCenter.x - 7f, badgeCenter.y - 2.5f),
                    size = Size(14f, 5f)
                )
            }
        }
    }
}

@Composable
private fun AnimapBottomBar(
    selectedTab: String,
    myTasksBadge: Int,
    onTabClick: (String) -> Unit,
    onReportClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(CardSurface)
            .navigationBarsPadding()
    ) {
        HorizontalDivider(color = CardBorder, thickness = 1.dp)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomNavItem(
                label = "Home",
                icon = Icons.Outlined.Home,
                isSelected = selectedTab == "Home",
                onClick = { onTabClick("Home") }
            )
            BottomNavItem(
                label = "Map",
                icon = Icons.Outlined.Map,
                isSelected = selectedTab == "Map",
                onClick = { onTabClick("Map") }
            )

            // Center Elevated Report Button (circular hover & ripple only)
            val reportInteractionSource = remember { MutableInteractionSource() }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .wrapContentHeight(unbounded = true)
                    .offset(y = (-10).dp)
                    .clickable(
                        interactionSource = reportInteractionSource,
                        indication = null,
                        onClick = onReportClick
                    )
                    .padding(horizontal = 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(PrimaryOrange)
                        .indication(reportInteractionSource, LocalIndication.current),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Report",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Report",
                    color = TextPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }

            BottomNavItem(
                label = "My Tasks",
                icon = Icons.Outlined.CheckBox,
                isSelected = selectedTab == "My Tasks",
                badgeCount = myTasksBadge,
                onClick = { onTabClick("My Tasks") }
            )
            BottomNavItem(
                label = "Profile",
                icon = Icons.Outlined.PersonOutline,
                isSelected = selectedTab == "Profile",
                onClick = { onTabClick("Profile") }
            )
        }
    }
}

@Composable
private fun BottomNavItem(
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    badgeCount: Int = 0,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (isSelected) SoftOrangePill else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        BadgedBox(
            badge = {
                if (badgeCount > 0) {
                    Badge(
                        containerColor = PrimaryOrange,
                        contentColor = Color.White
                    ) {
                        Text(text = badgeCount.toString(), fontSize = 9.sp)
                    }
                }
            }
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (isSelected) TextPrimary else TextSecondary,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            color = if (isSelected) TextPrimary else TextSecondary,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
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