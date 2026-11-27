package com.example.animap.ui.home

import android.graphics.BitmapFactory
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.animap.data.model.Report
import com.example.animap.data.model.ReportFilter
import com.example.animap.ui.components.AniMapBottomBar
import com.example.animap.ui.onboarding.EnsureLocationReady
import com.google.firebase.Timestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.TimeUnit

// Palette matched to your design mockups
private val CreamBg = Color(0xFFFAF4EB)
private val CardSurface = Color(0xFFFFFDF9)
private val CardBorder = Color(0xFFEBE0D0)
private val PrimaryOrange = Color(0xFFE87424)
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

    EnsureLocationReady(
        onLocationReady = { viewModel.refresh() }
    )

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
            AniMapBottomBar(
                selected = "Home",
                onNavigate = onNavigateTab,
                onReport = onOpenReportForm,
                tasksBadge = state.myTasksCount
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
                    val activeNearbyCount = state.allReports.count {
                        it.status.uppercase(Locale.US) !in setOf("FED", "TREATED", "RESCUED", "RESOLVED")
                    }
                    HomeHeader(
                        reportCount = activeNearbyCount,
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
                        activeFilters = state.activeFilters,
                        onToggleFilter = { viewModel.toggleFilter(it) }
                    )
                }

                // Feed Cards
                if (state.filteredReports.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (state.activeFilters.isNotEmpty()) {
                                    "No reports match these filters within 2 km."
                                } else {
                                    "No reports within 2 km of you."
                                },
                                color = TextSecondary,
                                fontSize = 14.sp
                            )
                            if (state.activeFilters.isNotEmpty()) {
                                Text(
                                    text = "Reset filters",
                                    color = PrimaryOrange,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { viewModel.toggleFilter(ReportFilter.ALL) }
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                } else {
                    items(
                        items = state.filteredReports.distinctBy { it.id },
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
    reportCount: Int,
    isRefreshing: Boolean,
    lastUpdatedLabel: String,
    hasUnreadNotifications: Boolean,
    onNotificationClick: () -> Unit,
    onRefreshClick: () -> Unit
) {
    val countLabel = if (reportCount == 1) "1 report" else "$reportCount reports"

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Within 2 km · $countLabel",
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
    activeFilters: Set<ReportFilter>,
    onToggleFilter: (ReportFilter) -> Unit
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        items(ReportFilter.entries) { filter ->
            val isSelected = if (filter == ReportFilter.ALL) {
                activeFilters.isEmpty()
            } else {
                filter in activeFilters
            }

            Surface(
                color = if (isSelected) PrimaryOrange else CardSurface,
                shape = CircleShape,
                border = if (isSelected) null else BorderStroke(1.dp, CardBorder),
                modifier = Modifier.clickable { onToggleFilter(filter) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                        text = filter.label,
                        color = if (isSelected) Color.White else TextPrimary,
                        fontSize = 12.sp,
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
            ReportThumbnail(
                photoUrl = report.photoUrl,
                animal = report.animal,
                isInjured = report.severityLabel == "Critical",
                modifier = Modifier.size(72.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = report.displayTitle,
                    color = TextPrimary,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 19.sp
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Status, Severity & Ownership Badges
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val (badgeBg, badgeText) = when (report.severityLabel) {
                        "Critical" -> CriticalRed to Color.White
                        "High" -> PrimaryOrange to Color.White
                        "Low" -> ModerateAmber to TextPrimary
                        "Missing" -> MissingPeach to TextPrimary
                        else -> CardBorder to TextPrimary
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

                    if (isOwnReport) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFFFDE6D4))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "Yours",
                                color = Color(0xFFB4501A),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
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
fun ReportThumbnail(
    photoUrl: String?,
    animal: String,
    isInjured: Boolean,
    modifier: Modifier = Modifier
) {
    val bitmap by produceState<ImageBitmap?>(initialValue = null, photoUrl) {
        value = if (photoUrl.isNullOrBlank() || !photoUrl.startsWith("http")) {
            null
        } else {
            withContext(Dispatchers.IO) {
                runCatching {
                    val conn = (URL(photoUrl).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 10_000
                        readTimeout = 10_000
                        instanceFollowRedirects = true
                    }
                    try {
                        if (conn.responseCode in 200..299) {
                            val bytes = conn.inputStream.use { it.readBytes() }
                            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                        } else {
                            Log.e("ReportThumbnail", "Supabase image HTTP ${conn.responseCode}: $photoUrl")
                            null
                        }
                    } finally {
                        conn.disconnect()
                    }
                }.onFailure {
                    Log.e("ReportThumbnail", "Failed loading Supabase image: $photoUrl", it)
                }.getOrNull()
            }
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, CardBorder, RoundedCornerShape(14.dp))
    ) {
        val img = bitmap
        if (img != null) {
            Image(
                bitmap = img,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            AnimalAvatarIllustration(
                animal = animal,
                isInjured = isInjured,
                modifier = Modifier.fillMaxSize()
            )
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
                        strokeWidth = 1.5.dp.toPx()
                    )
                }

                // Muzzle & Eyes
                drawCircle(creamMuzzle, radius = w * 0.11f, center = Offset(cx, cy + h * 0.07f))
                drawCircle(TextPrimary, radius = 2.5.dp.toPx(), center = Offset(cx - w * 0.11f, cy - h * 0.02f))
                drawCircle(TextPrimary, radius = 2.5.dp.toPx(), center = Offset(cx + w * 0.11f, cy - h * 0.02f))
                drawCircle(Color(0xFFD96B6B), radius = 2.dp.toPx(), center = Offset(cx, cy + h * 0.04f))
            } else {
                val brownFur = Color(0xFF9C6644)
                val earDark = Color(0xFF6F452B)
                val creamMuzzle = Color(0xFFF6E3CE)

                // Floppy Ears
                drawRoundRect(
                    color = earDark,
                    topLeft = Offset(cx - w * 0.36f, cy - h * 0.12f),
                    size = Size(w * 0.16f, h * 0.34f),
                    cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
                )
                drawRoundRect(
                    color = earDark,
                    topLeft = Offset(cx + w * 0.20f, cy - h * 0.12f),
                    size = Size(w * 0.16f, h * 0.34f),
                    cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
                )

                // Head
                drawCircle(brownFur, radius = w * 0.27f, center = Offset(cx, cy))

                // Muzzle & Nose
                drawCircle(creamMuzzle, radius = w * 0.13f, center = Offset(cx, cy + h * 0.08f))
                drawCircle(TextPrimary, radius = 2.5.dp.toPx(), center = Offset(cx - w * 0.10f, cy - h * 0.02f))
                drawCircle(TextPrimary, radius = 2.5.dp.toPx(), center = Offset(cx + w * 0.10f, cy - h * 0.02f))
                drawCircle(TextPrimary, radius = 3.dp.toPx(), center = Offset(cx, cy + h * 0.04f))
            }

            // Medical First-Aid Bandage Badge if Critical/Injured
            if (isInjured) {
                val badgeCenter = Offset(cx + w * 0.14f, cy - h * 0.22f)
                val badgeW = w * 0.14f
                val badgeH = w * 0.10f
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(badgeCenter.x - badgeW / 2f, badgeCenter.y - badgeH / 2f),
                    size = Size(badgeW, badgeH),
                    cornerRadius = CornerRadius(w * 0.026f, w * 0.026f)
                )
                drawRect(
                    color = CriticalRed,
                    topLeft = Offset(badgeCenter.x - w * 0.011f, badgeCenter.y - w * 0.031f),
                    size = Size(w * 0.022f, w * 0.062f)
                )
                drawRect(
                    color = CriticalRed,
                    topLeft = Offset(badgeCenter.x - w * 0.031f, badgeCenter.y - w * 0.011f),
                    size = Size(w * 0.062f, w * 0.022f)
                )
            }
        }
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