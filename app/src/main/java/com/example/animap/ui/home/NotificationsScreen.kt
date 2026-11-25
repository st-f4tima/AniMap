package com.example.animap.ui.home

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
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.animap.data.model.Report
import com.example.animap.ui.components.AniMapButton
import com.example.animap.ui.theme.*
import com.google.firebase.Timestamp
import java.util.Locale
import java.util.concurrent.TimeUnit

enum class NotificationCategory {
    CLAIM_UPDATE,
    CRITICAL_NEARBY,
    RESOLVED_OUTCOME,
    SYNC_REMINDER
}

enum class NotificationFilter(val label: String) {
    ALL("All"),
    UNREAD("Unread"),
    MY_REPORTS("My reports")
}

data class AppNotification(
    val id: String,
    val title: String,
    val body: String,
    val timeLabel: String,
    val category: NotificationCategory,
    val reportId: String? = null,
    val isUnread: Boolean = true,
    val isOwnReportUpdate: Boolean = false
)

@Composable
fun NotificationsScreen(
    notifications: List<AppNotification>,
    onBack: () -> Unit = {},
    onNotificationClick: (AppNotification) -> Unit = {},
    onMarkAllRead: () -> Unit = {},
    onExploreNearby: () -> Unit = {}
) {
    var selectedFilter by remember { mutableStateOf(NotificationFilter.ALL) }

    val unreadCount = remember(notifications) {
        notifications.count { it.isUnread }
    }

    val filteredNotifications = remember(notifications, selectedFilter) {
        when (selectedFilter) {
            NotificationFilter.ALL -> notifications
            NotificationFilter.UNREAD -> notifications.filter { it.isUnread }
            NotificationFilter.MY_REPORTS -> notifications.filter { it.isOwnReportUpdate }
        }
    }

    Scaffold(
        containerColor = Cream,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        onClick = onBack,
                        shape = CircleShape,
                        color = Color(0xFFFFFDF9),
                        border = BorderStroke(1.dp, OutlineSoft),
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

                    Column {
                        Text(
                            text = "Notifications",
                            style = MaterialTheme.typography.headlineSmall,
                            color = InkBrown
                        )
                        Text(
                            text = if (unreadCount == 0) {
                                "All caught up"
                            } else {
                                "$unreadCount unread"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = InkBrownSoft
                        )
                    }
                }

                if (unreadCount > 0) {
                    Surface(
                        onClick = onMarkAllRead,
                        shape = CircleShape,
                        color = BrandSand.copy(alpha = 0.7f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DoneAll,
                                contentDescription = null,
                                tint = InkBrown,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Mark all read",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = InkBrown
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 4.dp,
                bottom = 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Filter Chips Row
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    NotificationFilter.entries.forEach { filter ->
                        val isSelected = filter == selectedFilter
                        Surface(
                            onClick = { selectedFilter = filter },
                            shape = CircleShape,
                            color = if (isSelected) BrandOrange else Color(0xFFFFFDF9),
                            border = if (isSelected) null else BorderStroke(1.dp, OutlineSoft)
                        ) {
                            Text(
                                text = if (filter == NotificationFilter.UNREAD && unreadCount > 0) {
                                    "${filter.label} ($unreadCount)"
                                } else {
                                    filter.label
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (isSelected) Color.White else InkBrown,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            if (filteredNotifications.isEmpty()) {
                item {
                    EmptyNotificationsCard(
                        filter = selectedFilter,
                        onExploreNearby = onExploreNearby
                    )
                }
            } else {
                items(
                    items = filteredNotifications,
                    key = { it.id }
                ) { item ->
                    NotificationItemCard(
                        notification = item,
                        onClick = { onNotificationClick(item) }
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationItemCard(
    notification: AppNotification,
    onClick: () -> Unit
) {
    val (iconBg, iconTint, iconVector) = notificationVisuals(notification.category)

    Surface(
        color = if (notification.isUnread) Color(0xFFFFFBF4) else Color(0xFFFFFDF9),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            width = if (notification.isUnread) 1.5.dp else 1.dp,
            color = if (notification.isUnread) BrandOrange.copy(alpha = 0.55f) else OutlineSoft
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = iconVector,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = notification.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (notification.isUnread) FontWeight.Bold else FontWeight.SemiBold,
                        color = InkBrown,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    if (notification.isUnread) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(BrandOrange)
                        )
                    }
                }

                Text(
                    text = notification.body,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = InkBrownSoft,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    Text(
                        text = notification.timeLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = InkBrownSoft
                    )

                    if (notification.reportId != null) {
                        Text(
                            text = "· Tap to view report",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = LinkOrange
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyNotificationsCard(
    filter: NotificationFilter,
    onExploreNearby: () -> Unit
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
                    imageVector = Icons.Outlined.NotificationsNone,
                    contentDescription = null,
                    tint = Color(0xFF176661),
                    modifier = Modifier.size(28.dp)
                )
            }

            Text(
                text = when (filter) {
                    NotificationFilter.ALL -> "No notifications yet"
                    NotificationFilter.UNREAD -> "No unread notifications"
                    NotificationFilter.MY_REPORTS -> "No updates on your reports yet"
                },
                style = MaterialTheme.typography.titleMedium,
                color = InkBrown,
                textAlign = TextAlign.Center
            )

            Text(
                text = "When a volunteer claims your report, logs a rescue outcome, or a critical alert appears nearby, you'll see it here.",
                style = MaterialTheme.typography.bodySmall,
                color = InkBrownSoft,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(4.dp))

            AniMapButton(
                text = "Back to nearby reports",
                onClick = onExploreNearby,
                containerColor = BrandOrange,
                height = 46.dp,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private fun notificationVisuals(category: NotificationCategory): Triple<Color, Color, ImageVector> {
    return when (category) {
        NotificationCategory.CLAIM_UPDATE -> Triple(
            Color(0xFFCBEFEC),
            Color(0xFF176661),
            Icons.Rounded.FavoriteBorder
        )
        NotificationCategory.CRITICAL_NEARBY -> Triple(
            ErrorContainer,
            Color(0xFFA92B2B),
            Icons.Rounded.WarningAmber
        )
        NotificationCategory.RESOLVED_OUTCOME -> Triple(
            SuccessContainer,
            Success,
            Icons.Rounded.CheckCircle
        )
        NotificationCategory.SYNC_REMINDER -> Triple(
            WarningContainer,
            Warning,
            Icons.Outlined.CloudUpload
        )
    }
}

/**
 * Builds live notifications directly from your HomeViewModel reports,
 * with sensible fallback examples if the feed hasn't generated any yet.
 */
fun buildNotificationsFromReports(
    allReports: List<Report>,
    currentUserId: String,
    pendingSyncCount: Int
): List<AppNotification> {
    val generated = mutableListOf<AppNotification>()

    if (pendingSyncCount > 0) {
        generated.add(
            AppNotification(
                id = "sync_pending",
                title = if (pendingSyncCount == 1) "1 report waiting to sync" else "$pendingSyncCount reports waiting to sync",
                body = "Saved on your phone. It will upload automatically once your connection stabilizes.",
                timeLabel = "Just now",
                category = NotificationCategory.SYNC_REMINDER,
                isUnread = true
            )
        )
    }

    allReports.forEach { report ->
        val statusUpper = report.status.uppercase(Locale.US)
        val isOwn = report.reporterId == currentUserId
        val isClaimedByOther = !report.claimedById.isNullOrBlank() && report.claimedById != currentUserId
        val isCompleted = statusUpper in setOf("FED", "TREATED", "RESCUED", "RESOLVED")

        when {
            isOwn && isCompleted -> {
                generated.add(
                    AppNotification(
                        id = "notif_resolved_${report.id}",
                        title = "Your report was marked ${report.statusLabel.lowercase()}",
                        body = "A volunteer updated \"${report.displayTitle}\" to ${report.statusLabel}.",
                        timeLabel = formatNotifRelativeTime(report.createdAt),
                        category = NotificationCategory.RESOLVED_OUTCOME,
                        reportId = report.id,
                        isUnread = true,
                        isOwnReportUpdate = true
                    )
                )
            }

            isOwn && isClaimedByOther -> {
                generated.add(
                    AppNotification(
                        id = "notif_claimed_${report.id}",
                        title = "A volunteer claimed your report",
                        body = "Someone is now helping with \"${report.displayTitle}\". Your exact pin was shared with them.",
                        timeLabel = formatNotifRelativeTime(report.createdAt),
                        category = NotificationCategory.CLAIM_UPDATE,
                        reportId = report.id,
                        isUnread = true,
                        isOwnReportUpdate = true
                    )
                )
            }

            !isOwn && report.claimedById.isNullOrBlank() && report.severityLabel == "Critical" -> {
                val dist = report.distanceKm?.let {
                    String.format(Locale.US, "%.1f km away", it)
                } ?: "nearby"
                generated.add(
                    AppNotification(
                        id = "notif_crit_${report.id}",
                        title = "Critical alert $dist",
                        body = "${report.displayTitle} needs urgent assistance.",
                        timeLabel = formatNotifRelativeTime(report.createdAt),
                        category = NotificationCategory.CRITICAL_NEARBY,
                        reportId = report.id,
                        isUnread = true,
                        isOwnReportUpdate = false
                    )
                )
            }
        }
    }

    if (generated.isNotEmpty()) return generated

    // Default starter notifications if Firestore has no matching events yet
    return listOf(
        AppNotification(
            id = "sample_1",
            title = "Marco D. claimed your report",
            body = "Marco is helping with \"Injured dog, limping and bleeding\". Exact location unlocked for Marco.",
            timeLabel = "6 min ago",
            category = NotificationCategory.CLAIM_UPDATE,
            reportId = allReports.firstOrNull()?.id,
            isUnread = true,
            isOwnReportUpdate = true
        ),
        AppNotification(
            id = "sample_2",
            title = "Critical alert 0.4 km away",
            body = "Injured dog near Oak Lane bus stop needs urgent help.",
            timeLabel = "14 min ago",
            category = NotificationCategory.CRITICAL_NEARBY,
            reportId = allReports.getOrNull(1)?.id,
            isUnread = false,
            isOwnReportUpdate = false
        ),
        AppNotification(
            id = "sample_3",
            title = "Stray cat report marked Fed",
            body = "Thank you for reporting! A local volunteer fed and checked on the orange tabby.",
            timeLabel = "2 h ago",
            category = NotificationCategory.RESOLVED_OUTCOME,
            reportId = allReports.getOrNull(2)?.id,
            isUnread = false,
            isOwnReportUpdate = true
        )
    )
}

private fun formatNotifRelativeTime(timestamp: Timestamp?): String {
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