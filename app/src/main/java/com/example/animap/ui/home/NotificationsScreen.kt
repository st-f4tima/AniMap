package com.example.animap.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.animap.ui.components.AniMapButton
import com.example.animap.ui.components.AniMapIconButton
import com.example.animap.ui.components.AniMapIconCircle
import com.example.animap.ui.theme.AniMapTheme
import com.example.animap.ui.theme.BrandTeal
import com.example.animap.ui.theme.BrandTealDark
import com.example.animap.ui.theme.BrandTealDeep
import com.example.animap.ui.theme.BrandTealTint
import com.example.animap.ui.theme.Cream
import com.example.animap.ui.theme.ErrorRed
import com.example.animap.ui.theme.ErrorRedTint
import com.example.animap.ui.theme.InkBrown
import com.example.animap.ui.theme.InkMuted
import com.example.animap.ui.theme.OutlineSoft
import com.example.animap.ui.theme.SuccessGreen
import com.example.animap.ui.theme.SuccessGreenTint
import com.example.animap.ui.theme.SurfaceLow
import com.example.animap.ui.theme.SurfaceWhite
import com.example.animap.ui.theme.Warning
import com.example.animap.ui.theme.WarningContainer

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
                    AniMapIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack,
                    )

                    Column {
                        Text(
                            text = "Notifications",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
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
                            color = InkMuted
                        )
                    }
                }

                if (unreadCount > 0) {
                    Surface(
                        onClick = onMarkAllRead,
                        shape = CircleShape,
                        color = BrandTealTint
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DoneAll,
                                contentDescription = null,
                                tint = BrandTealDeep,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Mark all read",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = BrandTealDeep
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
                            color = if (isSelected) BrandTealDeep else SurfaceWhite,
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
                                color = if (isSelected) SurfaceWhite else InkBrown,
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
        color = if (notification.isUnread) SurfaceLow else SurfaceWhite,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            width = if (notification.isUnread) 1.5.dp else 1.dp,
            color = if (notification.isUnread) BrandTealDark.copy(alpha = 0.65f) else OutlineSoft
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AniMapIconCircle(
                icon = iconVector,
                containerColor = iconBg,
                contentColor = iconTint,
                size = 44.dp,
                iconSize = 22.dp,
            )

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
                                .background(BrandTealDark)
                        )
                    }
                }

                Text(
                    text = notification.body,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = InkMuted,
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
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = InkMuted
                    )

                    if (notification.reportId != null) {
                        Text(
                            text = "· Tap to view report",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = BrandTealDeep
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
        color = SurfaceWhite,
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
            AniMapIconCircle(
                icon = Icons.Outlined.NotificationsNone,
                containerColor = BrandTealTint,
                contentColor = BrandTealDeep,
                size = 56.dp,
                iconSize = 28.dp,
            )

            Text(
                text = when (filter) {
                    NotificationFilter.ALL -> "No notifications yet"
                    NotificationFilter.UNREAD -> "No unread notifications"
                    NotificationFilter.MY_REPORTS -> "No updates on your reports yet"
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = InkBrown,
                textAlign = TextAlign.Center
            )

            Text(
                text = "When a volunteer claims your report, logs a rescue outcome, or a critical alert appears nearby, you'll see it here.",
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(4.dp))

            AniMapButton(
                text = "Back to nearby reports",
                onClick = onExploreNearby,
                containerColor = BrandTeal,
                height = 46.dp,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private fun notificationVisuals(category: NotificationCategory): Triple<Color, Color, ImageVector> {
    return when (category) {
        NotificationCategory.CLAIM_UPDATE -> Triple(
            BrandTealTint,
            BrandTealDeep,
            Icons.Rounded.FavoriteBorder
        )
        NotificationCategory.CRITICAL_NEARBY -> Triple(
            ErrorRedTint,
            ErrorRed,
            Icons.Rounded.WarningAmber
        )
        NotificationCategory.RESOLVED_OUTCOME -> Triple(
            SuccessGreenTint,
            SuccessGreen,
            Icons.Rounded.CheckCircle
        )
        NotificationCategory.SYNC_REMINDER -> Triple(
            WarningContainer,
            Warning,
            Icons.Outlined.CloudUpload
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun NotificationsBluePreview() {
    AniMapTheme {
        NotificationsScreen(
            notifications = listOf(
                AppNotification(
                    id = "1",
                    title = "Volunteer claimed your report",
                    body = "Maya is en route to help the injured tabby near San Pablo Plaza.",
                    timeLabel = "5 min ago",
                    category = NotificationCategory.CLAIM_UPDATE,
                    reportId = "rep_1",
                    isUnread = true,
                    isOwnReportUpdate = true
                ),
                AppNotification(
                    id = "2",
                    title = "Critical report 0.6 km away",
                    body = "Limping puppy spotted near the wet market entrance.",
                    timeLabel = "22 min ago",
                    category = NotificationCategory.CRITICAL_NEARBY,
                    reportId = "rep_2",
                    isUnread = true
                )
            )
        )
    }
}