package com.example.animap.ui.home

import android.graphics.BitmapFactory
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.animap.R
import com.example.animap.data.model.Report
import com.example.animap.data.model.ReportFilter
import com.example.animap.ui.components.AniMapBottomBar
import com.example.animap.ui.components.AniMapIconButton
import com.example.animap.ui.onboarding.EnsureLocationReady
import com.example.animap.ui.theme.AniMapTheme
import com.example.animap.ui.theme.BrandAmber
import com.example.animap.ui.theme.BrandOrange
import com.example.animap.ui.theme.BrandSand
import com.example.animap.ui.theme.BrandTealDeep
import com.example.animap.ui.theme.BrandTealTint
import com.example.animap.ui.theme.Cream
import com.example.animap.ui.theme.ErrorRed
import com.example.animap.ui.theme.InkBrown
import com.example.animap.ui.theme.InkMuted
import com.example.animap.ui.theme.OutlineSoft
import com.example.animap.ui.theme.SurfaceWhite
import com.example.animap.ui.theme.WarningContainer
import com.google.firebase.Timestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel = viewModel(),
    onOpenNotifications: () -> Unit = {},
    onOpenReportForm: () -> Unit = {},
    onSelectReport: (Report) -> Unit = {},
    onNavigateTab: (String) -> Unit = {},
) {
    val state by viewModel.uiState.collectAsState()
    var showDiscardDialog by remember { mutableStateOf(false) }

    EnsureLocationReady(
        onLocationReady = { viewModel.refresh() }
    )

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            containerColor = SurfaceWhite,
            title = {
                Text(
                    text = if (state.failedSyncCount == 1) {
                        "Discard failed report?"
                    } else {
                        "Discard ${state.failedSyncCount} failed reports?"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = InkBrown,
                )
            },
            text = {
                Text(
                    text = "This removes the unsent report from your phone so you can move on. Reports already sent will not be affected.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkMuted,
                )
            },
            confirmButton = {
                Text(
                    text = "DISCARD",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = ErrorRed,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable {
                            showDiscardDialog = false
                            viewModel.discardFailedReports()
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                )
            },
            dismissButton = {
                Text(
                    text = "KEEP",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = InkMuted,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { showDiscardDialog = false }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                )
            },
        )
    }

    Scaffold(
        containerColor = Cream,
        topBar = {
            if (state.isOffline) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(InkBrown)
                        .statusBarsPadding()
                        .padding(vertical = 8.dp, horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "You're offline. Showing reports saved on this phone.",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = SurfaceWhite,
                    )
                }
            }
        },
        bottomBar = {
            AniMapBottomBar(
                selected = "Home",
                onNavigate = onNavigateTab,
                onReport = onOpenReportForm,
                tasksBadge = state.myTasksCount,
            )
        }
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { viewModel.refresh() },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .then(if (!state.isOffline) Modifier.statusBarsPadding() else Modifier),
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 18.dp,
                    end = 18.dp,
                    top = 12.dp,
                    bottom = 28.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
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
                        onRefreshClick = { viewModel.refresh() },
                    )
                }

                // Pending / Failed Sync Banner
                if (state.pendingSyncCount > 0 || state.failedSyncCount > 0) {
                    item {
                        PendingSyncBanner(
                            pendingCount = state.pendingSyncCount,
                            failedCount = state.failedSyncCount,
                            failedMessage = state.failedSyncMessage,
                            onSyncNow = { viewModel.syncNow() },
                            onDiscardFailed = { showDiscardDialog = true },
                        )
                    }
                }

                // Filter Chips Row
                item {
                    FilterChipsRow(
                        activeFilters = state.activeFilters,
                        onToggleFilter = { viewModel.toggleFilter(it) },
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
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = if (state.activeFilters.isNotEmpty()) {
                                    "No reports match these filters within 2 km."
                                } else {
                                    "No reports within 2 km of you."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkMuted,
                            )
                            if (state.activeFilters.isNotEmpty()) {
                                Text(
                                    text = "RESET FILTERS",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.5.sp,
                                    color = BrandTealDeep,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { viewModel.toggleFilter(ReportFilter.ALL) }
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                } else {
                    items(
                        items = state.filteredReports.distinctBy { it.id },
                        key = { it.id },
                    ) { report ->
                        ReportCard(
                            report = report,
                            isOwnReport = report.reporterId == state.currentUserId,
                            onClick = { onSelectReport(report) },
                            modifier = Modifier.animateItem(),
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
    onRefreshClick: () -> Unit,
) {
    val countLabel = if (reportCount == 1) "1 report" else "$reportCount reports"

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "WITHIN 2 KM · ${countLabel.uppercase(Locale.US)}",
                style = MaterialTheme.typography.labelMedium,
                fontFamily = FontFamily(Font(R.font.nunito_bold, FontWeight.Bold)),
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                color = InkMuted,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Nearby Reports",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = InkBrown,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable(onClick = onRefreshClick),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Refresh",
                    tint = BrandTealDeep,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isRefreshing) "Refreshing..." else "$lastUpdatedLabel · Pull down to refresh",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted,
                )
            }
        }

        AniMapIconButton(
            icon = Icons.Rounded.Notifications,
            contentDescription = "Notifications",
            shape = RoundedCornerShape(14.dp),
            showBadgeDot = hasUnreadNotifications,
            onClick = onNotificationClick,
        )
    }
}

@Composable
private fun PendingSyncBanner(
    pendingCount: Int,
    failedCount: Int,
    failedMessage: String?,
    onSyncNow: () -> Unit,
    onDiscardFailed: () -> Unit = {},
) {
    val hasFailures = failedCount > 0
    val total = pendingCount + failedCount

    Surface(
        color = if (hasFailures) ErrorRed.copy(alpha = 0.12f) else WarningContainer,
        border = if (hasFailures) BorderStroke(1.dp, ErrorRed.copy(alpha = 0.4f)) else null,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (hasFailures) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ErrorRed),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "!",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = SurfaceWhite,
                    )
                }
            } else {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = InkBrown,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when {
                        hasFailures && failedCount == 1 -> "1 report couldn't be sent"
                        hasFailures -> "$failedCount reports couldn't be sent"
                        total == 1 -> "1 report waiting to sync"
                        else -> "$total reports waiting to sync"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (hasFailures) ErrorRed else InkBrown,
                )
                Text(
                    text = if (hasFailures) {
                        failedMessage ?: "Tap Retry to try uploading again."
                    } else {
                        "Saved on your phone. Sends when you're online."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted,
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            if (hasFailures) {
                Text(
                    text = "DISCARD",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                    color = InkMuted,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onDiscardFailed)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                )
            }
            Text(
                text = if (hasFailures) "RETRY" else "SYNC NOW",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.5.sp,
                color = if (hasFailures) ErrorRed else BrandTealDeep,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onSyncNow)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun FilterChipsRow(
    activeFilters: Set<ReportFilter>,
    onToggleFilter: (ReportFilter) -> Unit,
) {
    val chipShape = RoundedCornerShape(6.dp)

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        items(ReportFilter.entries) { filter ->
            val isSelected = if (filter == ReportFilter.ALL) {
                activeFilters.isEmpty()
            } else {
                filter in activeFilters
            }

            Surface(
                color = if (isSelected) BrandTealDeep else SurfaceWhite,
                shape = chipShape,
                border = if (isSelected) null else BorderStroke(1.dp, OutlineSoft),
                modifier = Modifier
                    .clip(chipShape)
                    .clickable { onToggleFilter(filter) },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = SurfaceWhite,
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                        text = filter.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) SurfaceWhite else InkBrown,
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
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ReportCardContent(
        title = report.displayTitle,
        animal = report.animal,
        photoUrl = report.photoUrl,
        severityLabel = report.severityLabel,
        statusLabel = report.statusLabel,
        isPendingSync = report.isPendingSync,
        isOwnReport = isOwnReport,
        distanceKm = report.distanceKm,
        createdAt = report.createdAt,
        onClick = onClick,
        modifier = modifier,
    )
}

@Composable
private fun ReportCardContent(
    title: String,
    animal: String,
    photoUrl: String?,
    severityLabel: String,
    statusLabel: String,
    isPendingSync: Boolean,
    isOwnReport: Boolean,
    distanceKm: Double?,
    createdAt: Timestamp?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val badgeShape = RoundedCornerShape(6.dp)

    Surface(
        color = SurfaceWhite,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, OutlineSoft),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ReportThumbnail(
                photoUrl = photoUrl,
                animal = animal,
                isInjured = severityLabel == "Critical",
                modifier = Modifier.size(72.dp),
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = InkBrown,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Status, Severity & Ownership Badges
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val (badgeBg, badgeText) = when (severityLabel) {
                        "Critical" -> ErrorRed to SurfaceWhite
                        "High" -> BrandOrange to SurfaceWhite
                        "Low" -> BrandAmber to InkBrown
                        "Missing" -> BrandSand to InkBrown
                        else -> OutlineSoft to InkBrown
                    }

                    Box(
                        modifier = Modifier
                            .clip(badgeShape)
                            .background(badgeBg)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = severityLabel.toTitleCase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = badgeText,
                        )
                    }

                    val outlineColor = if (isPendingSync) BrandTealDeep else OutlineSoft
                    val statusTextColor = if (isPendingSync) BrandTealDeep else InkMuted

                    Box(
                        modifier = Modifier
                            .clip(badgeShape)
                            .border(BorderStroke(1.dp, outlineColor), badgeShape)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = statusLabel.toTitleCase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = statusTextColor,
                        )
                    }

                    if (isOwnReport) {
                        Box(
                            modifier = Modifier
                                .clip(badgeShape)
                                .background(BrandTealTint)
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = "Mine",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = BrandTealDeep,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                val distanceText = when {
                    distanceKm == null || distanceKm < 0.05 -> "Here"
                    else -> String.format(Locale.US, "%.1f km", distanceKm)
                }
                val timeText = formatRelativeTime(createdAt)

                Text(
                    text = "$distanceText · $timeText",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted,
                )
            }
        }
    }
}

private fun String.toTitleCase(): String =
    split(" ").joinToString(" ") { word ->
        word.lowercase(Locale.US).replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString()
        }
    }

@Composable
fun ReportThumbnail(
    photoUrl: String?,
    animal: String,
    isInjured: Boolean = false,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp),
    showBorder: Boolean = true,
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

    val placeholderRes = when (animal.trim().uppercase(Locale.US)) {
        "CAT" -> R.drawable.placeholder_cat
        "DOG" -> R.drawable.placeholder_dog
        "BIRD" -> R.drawable.placeholder_bird
        else -> R.drawable.placeholder_other
    }

    Box(
        modifier = modifier
            .clip(shape)
            .then(
                if (showBorder) {
                    Modifier.border(BorderStroke(1.dp, OutlineSoft), shape)
                } else {
                    Modifier
                }
            ),
    ) {
        val img = bitmap
        if (img != null) {
            Image(
                bitmap = img,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Image(
                painter = painterResource(id = placeholderRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

private fun formatRelativeTime(timestamp: Timestamp?): String {
    if (timestamp == null) return "Just now"
    val diffMillis = System.currentTimeMillis() - timestamp.toDate().time
    if (diffMillis < 60_000L) return "Just now"

    val minutes = diffMillis / 60_000L
    if (minutes < 60) return "$minutes minutes ago"

    val hours = diffMillis / 3_600_000L
    if (hours < 24) return "$hours hours ago"

    val days = diffMillis / 86_400_000L
    return "$days days ago"
}

@Preview(showBackground = true, name = "1. Header & Sync Banners")
@Composable
private fun HomeHeaderAndBannersPreview() {
    AniMapTheme {
        Column(
            modifier = Modifier
                .background(Cream)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            HomeHeader(
                reportCount = 3,
                isRefreshing = false,
                lastUpdatedLabel = "Updated just now",
                hasUnreadNotifications = true,
                onNotificationClick = {},
                onRefreshClick = {},
            )
            HomeHeader(
                reportCount = 0,
                isRefreshing = true,
                lastUpdatedLabel = "Updated 2m ago",
                hasUnreadNotifications = false,
                onNotificationClick = {},
                onRefreshClick = {},
            )
            PendingSyncBanner(
                pendingCount = 2,
                failedCount = 0,
                failedMessage = null,
                onSyncNow = {},
            )
            PendingSyncBanner(
                pendingCount = 0,
                failedCount = 1,
                failedMessage = "Network timeout while uploading photo.",
                onSyncNow = {},
                onDiscardFailed = {},
            )
        }
    }
}

@Preview(showBackground = true, name = "2. Filter Chips")
@Composable
private fun FilterChipsPreview() {
    AniMapTheme {
        Column(
            modifier = Modifier
                .background(Cream)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FilterChipsRow(
                activeFilters = emptySet(),
                onToggleFilter = {},
            )
            FilterChipsRow(
                activeFilters = ReportFilter.entries
                    .filter { it != ReportFilter.ALL }
                    .take(2)
                    .toSet(),
                onToggleFilter = {},
            )
        }
    }
}

@Preview(showBackground = true, name = "3. Report Cards")
@Composable
private fun ReportCardsPreview() {
    AniMapTheme {
        Column(
            modifier = Modifier
                .background(Cream)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ReportCardContent(
                title = "Limping orange tabby near bakery",
                animal = "CAT",
                photoUrl = null,
                severityLabel = "Critical",
                statusLabel = "Needs help",
                isPendingSync = false,
                isOwnReport = true,
                distanceKm = 0.4,
                createdAt = null,
                onClick = {},
            )
            ReportCardContent(
                title = "Injured stray puppy by market gate",
                animal = "DOG",
                photoUrl = null,
                severityLabel = "High",
                statusLabel = "In progress",
                isPendingSync = true,
                isOwnReport = false,
                distanceKm = 0.02,
                createdAt = null,
                onClick = {},
            )
            ReportCardContent(
                title = "Grounded dove with hurt wing",
                animal = "BIRD",
                photoUrl = null,
                severityLabel = "Low",
                statusLabel = "Needs help",
                isPendingSync = false,
                isOwnReport = false,
                distanceKm = 1.3,
                createdAt = null,
                onClick = {},
            )
            ReportCardContent(
                title = "Lost rabbit spotted near park",
                animal = "OTHER",
                photoUrl = null,
                severityLabel = "Missing",
                statusLabel = "Needs help",
                isPendingSync = false,
                isOwnReport = false,
                distanceKm = 1.8,
                createdAt = null,
                onClick = {},
            )
        }
    }
}