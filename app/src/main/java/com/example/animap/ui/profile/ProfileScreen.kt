package com.example.animap.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.animap.ui.components.AniMapBottomBar
import com.example.animap.ui.theme.*

enum class UserRole(val label: String) {
    REPORTER("Reporter"),
    VOLUNTEER("Volunteer")
}

data class ProfileUiState(
    val fullName: String = "Ana Reyes",
    val email: String = "ana@example.com",
    val reportsCount: Int = 12,
    val rescuesCount: Int = 5,
    val activeTasksCount: Int = 2,
    val role: UserRole = UserRole.VOLUNTEER,
    val alertRadiusKm: Int = 2,
    val criticalAlertsOnly: Boolean = false,
    val updatesOnMyReports: Boolean = true,
    val approximateLocationPublic: Boolean = true,
    val pendingSyncCount: Int = 1,
    val lastSyncedLabel: String = "Last synced 2 minutes ago"
)

@Composable
fun ProfileScreen(
    state: ProfileUiState = ProfileUiState(),
    onEditProfile: () -> Unit = {},
    onRoleChanged: (UserRole) -> Unit = {},
    onAlertRadiusChanged: (Int) -> Unit = {},
    onCriticalAlertsToggled: (Boolean) -> Unit = {},
    onUpdatesOnReportsToggled: (Boolean) -> Unit = {},
    onApproximateLocationToggled: (Boolean) -> Unit = {},
    onSyncNow: () -> Unit = {},
    onLogout: () -> Unit = {},
    onOpenReportForm: () -> Unit = {},
    onNavigateTab: (String) -> Unit = {}
) {
    val initials = remember(state.fullName) {
        state.fullName
            .split(" ")
            .take(2)
            .mapNotNull { it.firstOrNull()?.uppercase() }
            .joinToString("")
            .ifEmpty { "AR" }
    }

    Scaffold(
        containerColor = Cream,
        bottomBar = {
            AniMapBottomBar(
                selected = "Profile",
                onNavigate = onNavigateTab,
                onReport = onOpenReportForm,
                tasksBadge = state.activeTasksCount
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. User Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(BrandTeal),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initials,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = InkBrown
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = state.fullName,
                        style = MaterialTheme.typography.titleLarge,
                        color = InkBrown
                    )
                    Text(
                        text = state.email,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = InkBrownSoft
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FavoriteBorder,
                                contentDescription = null,
                                tint = Color(0xFF176661),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = state.role.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFF176661)
                            )
                        }
                    }
                }

                Surface(
                    onClick = onEditProfile,
                    shape = CircleShape,
                    color = Color(0xFFFFFDF9),
                    border = BorderStroke(1.dp, OutlineSoft),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Edit profile",
                            tint = InkBrown,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // 2. Stats Row (Reports, Rescues, Active tasks)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatCard(
                    value = "${state.reportsCount}",
                    label = "Reports",
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    value = "${state.rescuesCount}",
                    label = "Rescues",
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    value = "${state.activeTasksCount}",
                    label = "Active tasks",
                    modifier = Modifier.weight(1f)
                )
            }

            // 3. My Role Card
            ProfileSectionCard(title = "My role") {
                SegmentedPillSelector(
                    options = listOf("Reporter", "Volunteer"),
                    selectedIndex = if (state.role == UserRole.REPORTER) 0 else 1,
                    onSelect = { idx ->
                        onRoleChanged(if (idx == 0) UserRole.REPORTER else UserRole.VOLUNTEER)
                    }
                )
                Text(
                    text = if (state.role == UserRole.VOLUNTEER) {
                        "Volunteers can claim tasks and update their status."
                    } else {
                        "Reporters can submit animal sightings and track updates."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = InkBrownSoft
                )
            }

            // 4. Alerts Card
            ProfileSectionCard(title = "Alerts") {
                Text(
                    text = "Alert radius",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = InkBrownSoft
                )
                SegmentedPillSelector(
                    options = listOf("1 km", "2 km"),
                    selectedIndex = if (state.alertRadiusKm == 1) 0 else 1,
                    onSelect = { idx -> onAlertRadiusChanged(if (idx == 0) 1 else 2) }
                )

                SwitchPreferenceRow(
                    title = "Critical alerts only",
                    subtitle = "Skip moderate and stable reports",
                    checked = state.criticalAlertsOnly,
                    onCheckedChange = onCriticalAlertsToggled
                )

                HorizontalDivider(color = OutlineSoft)

                SwitchPreferenceRow(
                    title = "Updates on my reports",
                    subtitle = "Claimed, en route, resolved",
                    checked = state.updatesOnMyReports,
                    onCheckedChange = onUpdatesOnReportsToggled
                )
            }

            // 5. Location Privacy Card
            ProfileSectionCard(title = "Location privacy") {
                SwitchPreferenceRow(
                    title = "Show approximate location publicly",
                    subtitle = "Public pins show an area, not a street address",
                    checked = state.approximateLocationPublic,
                    onCheckedChange = onApproximateLocationToggled
                )

                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Shield,
                            contentDescription = null,
                            tint = Color(0xFF176661),
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Your exact location is only shared with the volunteer who claims your report.",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = InkBrown
                        )
                    }
                }
            }

            // 6. Sync Card
            ProfileSectionCard(title = "Sync") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(
                                    if (state.pendingSyncCount > 0) BrandYellow else Success
                                )
                        )
                        Column {
                            Text(
                                text = when (state.pendingSyncCount) {
                                    0 -> "All reports synced"
                                    1 -> "1 report pending"
                                    else -> "${state.pendingSyncCount} reports pending"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = InkBrown
                            )
                            Text(
                                text = state.lastSyncedLabel,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = InkBrownSoft
                            )
                        }
                    }

                    Surface(
                        onClick = onSyncNow,
                        shape = CircleShape,
                        color = BrandSand.copy(alpha = 0.75f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = InkBrown,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Sync now",
                                style = MaterialTheme.typography.labelLarge,
                                color = InkBrown
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 7. Log out Button
            OutlinedButton(
                onClick = onLogout,
                shape = CircleShape,
                border = BorderStroke(1.5.dp, Color(0xFFA92B2B)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    text = "Log out",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFFA92B2B)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun StatCard(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color(0xFFFFFDF9),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, OutlineSoft),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = InkBrown
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = InkBrownSoft
            )
        }
    }
}

@Composable
private fun ProfileSectionCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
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
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = InkBrown
            )
            content()
        }
    }
}

@Composable
private fun SegmentedPillSelector(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(SurfaceMid)
            .padding(4.dp)
    ) {
        options.forEachIndexed { index, label ->
            val isSelected = index == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) Color.White else Color.Transparent)
                    .clickable { onSelect(index) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                    color = InkBrown
                )
            }
        }
    }
}

@Composable
private fun SwitchPreferenceRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = InkBrown
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = InkBrownSoft
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Color(0xFF1E7E78),
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = OutlineSoft,
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}