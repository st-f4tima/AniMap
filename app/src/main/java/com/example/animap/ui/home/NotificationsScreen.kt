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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.FabPosition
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.animap.R
import com.example.animap.ui.components.AniMapButton
import com.example.animap.ui.components.AniMapIconCircle
import com.example.animap.ui.theme.AniMapTheme
import com.example.animap.ui.theme.BrandSand
import com.example.animap.ui.theme.BrandTeal
import com.example.animap.ui.theme.BrandTealDark
import com.example.animap.ui.theme.BrandTealDeep
import com.example.animap.ui.theme.BrandTealTint
import com.example.animap.ui.theme.Cream
import com.example.animap.ui.theme.ErrorRed
import com.example.animap.ui.theme.ErrorRedTint
import com.example.animap.ui.theme.InkBrown
import com.example.animap.ui.theme.InkBrownSoft
import com.example.animap.ui.theme.InkMuted
import com.example.animap.ui.theme.OutlineSoft
import com.example.animap.ui.theme.SuccessGreen
import com.example.animap.ui.theme.SuccessGreenTint
import com.example.animap.ui.theme.SurfaceWhite
import com.example.animap.ui.theme.Warning
import com.example.animap.ui.theme.WarningContainer
import java.util.Locale

enum class NotificationCategory {
    CLAIM_UPDATE,
    CRITICAL_NEARBY,
    RESOLVED_OUTCOME,
    SYNC_REMINDER
}

enum class NotificationFilter(val label: String) {
    ALL("ALL"),
    UNREAD("UNREAD"),
    MY_REPORTS("MY REPORTS")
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

private data class NotificationVisuals(
    val containerColor: Color,
    val contentColor: Color,
    val icon: ImageVector
)

private val NunitoLabelFont = FontFamily(
    Font(R.font.nunito_semi_bold, FontWeight.SemiBold),
    Font(R.font.nunito_bold, FontWeight.Bold),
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

    val myReportsCount = remember(notifications) {
        notifications.count { it.isOwnReportUpdate }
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
            NotificationsTopBar(onBack = onBack)
        },
        floatingActionButtonPosition = FabPosition.Center,
        floatingActionButton = {
            if (unreadCount > 0) {
                AniMapButton(
                    text = "Mark All Read",
                    onClick = onMarkAllRead,
                    containerColor = BrandTeal,
                    leadingIcon = Icons.Rounded.DoneAll,
                    height = 44.dp,
                    lipDepth = 3.dp,
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                        .widthIn(min = 176.dp, max = 220.dp)
                )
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
                bottom = if (unreadCount > 0) 88.dp else 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                NotificationsTabBar(
                    selectedFilter = selectedFilter,
                    allCount = notifications.size,
                    unreadCount = unreadCount,
                    myReportsCount = myReportsCount,
                    onSelectFilter = { selectedFilter = it }
                )
            }

            if (filteredNotifications.isEmpty()) {
                item {
                    EmptyNotificationsState(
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
private fun NotificationsTopBar(
    onBack: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            onClick = onBack,
            shape = RoundedCornerShape(12.dp),
            color = SurfaceWhite,
            border = BorderStroke(1.dp, OutlineSoft),
            modifier = Modifier.size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = InkBrown,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Text(
            text = "Notifications",
            style = MaterialTheme.typography.headlineLarge,
            color = InkBrown
        )
    }
}

@Composable
private fun NotificationsTabBar(
    selectedFilter: NotificationFilter,
    allCount: Int,
    unreadCount: Int,
    myReportsCount: Int,
    onSelectFilter: (NotificationFilter) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(BrandSand.copy(alpha = 0.45f))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        NotificationFilter.entries.forEach { filter ->
            val isSelected = filter == selectedFilter
            val count = when (filter) {
                NotificationFilter.ALL -> allCount
                NotificationFilter.UNREAD -> unreadCount
                NotificationFilter.MY_REPORTS -> myReportsCount
            }
            val tabShape = RoundedCornerShape(14.dp)

            Surface(
                color = if (isSelected) SurfaceWhite else Color.Transparent,
                shape = tabShape,
                shadowElevation = if (isSelected) 2.dp else 0.dp,
                modifier = Modifier
                    .weight(1f)
                    .clip(tabShape)
                    .clickable { onSelectFilter(filter) }
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "$count",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = when {
                            isSelected -> BrandTealDeep
                            count > 0 -> InkBrownSoft
                            else -> InkMuted
                        },
                        maxLines = 1
                    )
                    Text(
                        text = filter.label.uppercase(Locale.US),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = NunitoLabelFont,
                            fontSize = 11.sp,
                            letterSpacing = 0.6.sp,
                        ),
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (isSelected) InkBrown else InkBrownSoft,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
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
    val visuals = notification.category.visuals()
    val formattedTime = remember(notification.timeLabel) {
        val trimmed = notification.timeLabel.trim()
        when {
            trimmed.equals("just now", ignoreCase = true) -> trimmed
            trimmed.endsWith("ago", ignoreCase = true) -> trimmed
            else -> "$trimmed ago"
        }
    }

    Surface(
        color = SurfaceWhite,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            width = if (notification.isUnread) 1.5.dp else 1.dp,
            color = if (notification.isUnread) BrandTealDark.copy(alpha = 0.7f) else OutlineSoft
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AniMapIconCircle(
                icon = visuals.icon,
                containerColor = visuals.containerColor,
                contentColor = visuals.contentColor,
                size = 44.dp,
                iconSize = 22.dp,
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (notification.isUnread) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(BrandTealDeep)
                        )
                    }

                    Text(
                        text = notification.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = InkBrown,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    Text(
                        text = "· $formattedTime",
                        style = MaterialTheme.typography.labelMedium
                        ,
                        color = InkMuted,
                        maxLines = 1
                    )
                }

                Text(
                    text = notification.body,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkBrownSoft,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (notification.reportId != null) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "View report",
                    tint = InkMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun EmptyNotificationsState(
    filter: NotificationFilter,
    onExploreNearby: () -> Unit,
    modifier: Modifier = Modifier
) {
    val adaptiveMinHeight = (LocalConfiguration.current.screenHeightDp * 0.56f).dp

    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = adaptiveMinHeight)
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
    ) {
        AniMapIconCircle(
            icon = Icons.Rounded.NotificationsNone,
            containerColor = BrandTealTint,
            contentColor = BrandTealDeep,
            size = 56.dp,
            iconSize = 28.dp,
        )

        Text(
            text = when (filter) {
                NotificationFilter.ALL -> "You're all caught up!"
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
            text = "Browse Nearby Reports",
            onClick = onExploreNearby,
            containerColor = BrandTeal,
            height = 46.dp,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

private fun NotificationCategory.visuals(): NotificationVisuals = when (this) {
    NotificationCategory.CLAIM_UPDATE -> NotificationVisuals(
        containerColor = BrandTealTint,
        contentColor = BrandTealDeep,
        icon = Icons.Rounded.FavoriteBorder
    )
    NotificationCategory.CRITICAL_NEARBY -> NotificationVisuals(
        containerColor = ErrorRedTint,
        contentColor = ErrorRed,
        icon = Icons.Rounded.WarningAmber
    )
    NotificationCategory.RESOLVED_OUTCOME -> NotificationVisuals(
        containerColor = SuccessGreenTint,
        contentColor = SuccessGreen,
        icon = Icons.Rounded.CheckCircle
    )
    NotificationCategory.SYNC_REMINDER -> NotificationVisuals(
        containerColor = WarningContainer,
        contentColor = Warning,
        icon = Icons.Rounded.CloudUpload
    )
}

private fun previewNotificationsList(): List<AppNotification> = listOf(
    AppNotification(
        id = "1",
        title = "Volunteer claimed your report",
        body = "Maya is en route to help the injured tabby near San Pablo Plaza.",
        timeLabel = "5m ago",
        category = NotificationCategory.CLAIM_UPDATE,
        reportId = "rep_1",
        isUnread = true,
        isOwnReportUpdate = true
    ),
    AppNotification(
        id = "2",
        title = "Critical report 0.6 km away",
        body = "Limping puppy spotted near the wet market entrance.",
        timeLabel = "22m ago",
        category = NotificationCategory.CRITICAL_NEARBY,
        reportId = "rep_2",
        isUnread = true
    ),
    AppNotification(
        id = "3",
        title = "Rescue outcome logged",
        body = "Stray cat near Maharlika Highway was marked as Fed.",
        timeLabel = "3h ago",
        category = NotificationCategory.RESOLVED_OUTCOME,
        reportId = "rep_3",
        isUnread = false,
        isOwnReportUpdate = true
    )
)

@Preview(showBackground = true, name = "1. Populated Notifications")
@Composable
private fun NotificationsPopulatedPreview() {
    AniMapTheme {
        NotificationsScreen(notifications = previewNotificationsList())
    }
}

@Preview(showBackground = true, name = "2. Empty Notifications")
@Composable
private fun NotificationsEmptyPreview() {
    AniMapTheme {
        NotificationsScreen(notifications = emptyList())
    }
}