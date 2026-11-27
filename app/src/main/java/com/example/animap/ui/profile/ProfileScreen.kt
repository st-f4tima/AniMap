package com.example.animap.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.animap.data.repository.ReportRepository
import com.example.animap.ui.components.AniMapBottomBar
import com.example.animap.ui.components.AniMapButton
import com.example.animap.ui.theme.*
import com.google.firebase.auth.FirebaseAuth
import java.util.Locale

enum class UserRole(val label: String) {
    REPORTER("Reporter"),
    VOLUNTEER("Volunteer")
}

data class ProfileUiState(
    val fullName: String = "",
    val email: String = "",
    val reportsCount: Int = 0,
    val rescuesCount: Int = 0,
    val activeTasksCount: Int = 0,
    val role: UserRole = UserRole.REPORTER,
    val alertRadiusKm: Int = ReportRepository.FIXED_ALERT_RADIUS_KM,
    val criticalAlertsOnly: Boolean = false,
    val updatesOnMyReports: Boolean = true,
    val approximateLocationPublic: Boolean = true,
    val pendingSyncCount: Int = 0,
    val lastSyncedLabel: String = "Up to date"
)

private val CompletedTaskStatuses = setOf("FED", "TREATED", "RESCUED", "RESOLVED")

@Composable
fun ProfileScreen(
    state: ProfileUiState = ProfileUiState(),
    onOpenEditProfile: () -> Unit = {},
    onOpenAlertsPrivacy: () -> Unit = {},
    onPreferencesLoaded: (ProfileUiState) -> Unit = {},
    onRoleChanged: (UserRole) -> Unit = {},
    onSyncNow: () -> Unit = {},
    onLogout: () -> Unit = {},
    onOpenReportForm: () -> Unit = {},
    onNavigateTab: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val repository = remember(context) { ReportRepository(context.applicationContext) }
    val currentUid = remember { FirebaseAuth.getInstance().currentUser?.uid.orEmpty() }

    val savedPrefs by remember(repository, currentUid) {
        repository.observeUserPreferences(currentUid)
    }.collectAsStateWithLifecycle(initialValue = null)

    val myReports by remember(repository, currentUid) {
        repository.observeMyReports(currentUid)
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val myTasks by remember(repository, currentUid) {
        repository.observeMyTasks(currentUid)
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    LaunchedEffect(savedPrefs) {
        val prefs = savedPrefs ?: return@LaunchedEffect
        val synced = state.copy(
            alertRadiusKm = ReportRepository.FIXED_ALERT_RADIUS_KM,
            criticalAlertsOnly = prefs.criticalAlertsOnly,
            updatesOnMyReports = prefs.updatesOnMyReports,
            approximateLocationPublic = prefs.approximateLocationPublic,
        )
        if (synced != state) {
            onPreferencesLoaded(synced)
        }
    }

    val effectiveApproxPin = savedPrefs?.approximateLocationPublic ?: state.approximateLocationPublic
    val reportsCount = if (currentUid.isNotBlank()) myReports.size else state.reportsCount
    val rescuesCount = if (currentUid.isNotBlank()) {
        myTasks.count { it.status.uppercase(Locale.US) in CompletedTaskStatuses }
    } else {
        state.rescuesCount
    }
    val activeTasksCount = if (currentUid.isNotBlank()) {
        myTasks.count { it.status.uppercase(Locale.US) !in CompletedTaskStatuses }
    } else {
        state.activeTasksCount
    }

    val displayName = state.fullName.ifBlank { "Community Member" }
    val displayEmail = state.email.ifBlank { "Guest account" }

    val initials = remember(displayName) {
        displayName
            .split(" ")
            .take(2)
            .mapNotNull { it.firstOrNull()?.uppercase() }
            .joinToString("")
            .ifEmpty { "AM" }
    }

    Scaffold(
        containerColor = Cream,
        bottomBar = {
            AniMapBottomBar(
                selected = "Profile",
                onNavigate = onNavigateTab,
                onReport = onOpenReportForm,
                tasksBadge = activeTasksCount
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Hero Identity Card -> Opens EditProfileScreen
            ProfileHeroCard(
                fullName = displayName,
                email = displayEmail,
                initials = initials,
                role = state.role,
                alertRadiusKm = ReportRepository.FIXED_ALERT_RADIUS_KM,
                onEditClick = onOpenEditProfile,
                onToggleRole = {
                    val nextRole = if (state.role == UserRole.VOLUNTEER) UserRole.REPORTER else UserRole.VOLUNTEER
                    onRoleChanged(nextRole)
                }
            )

            // 2. Bento Impact Stats Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BentoStatTile(
                    value = "$reportsCount",
                    label = "Reports",
                    icon = Icons.Outlined.Campaign,
                    accentBg = BrandYellow.copy(alpha = 0.28f),
                    accentTint = Color(0xFF8A5A00),
                    modifier = Modifier.weight(1f)
                )
                BentoStatTile(
                    value = "$rescuesCount",
                    label = "Rescues",
                    icon = Icons.Rounded.FavoriteBorder,
                    accentBg = BrandTeal.copy(alpha = 0.28f),
                    accentTint = Color(0xFF176661),
                    modifier = Modifier.weight(1f)
                )
                BentoStatTile(
                    value = "$activeTasksCount",
                    label = "Active",
                    icon = Icons.Rounded.Pets,
                    accentBg = BrandOrange.copy(alpha = 0.22f),
                    accentTint = LinkOrange,
                    modifier = Modifier.weight(1f)
                )
            }

            // 3. Compact Cloud Sync Strip
            Surface(
                color = Color(0xFFFFFDF9),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, OutlineSoft),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(
                                    if (state.pendingSyncCount > 0) BrandYellow else Success
                                )
                        )
                        Column {
                            Text(
                                text = when (state.pendingSyncCount) {
                                    0 -> "All reports synced"
                                    1 -> "1 report pending sync"
                                    else -> "${state.pendingSyncCount} reports pending"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = InkBrown
                            )
                            Text(
                                text = state.lastSyncedLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = InkBrownSoft
                            )
                        }
                    }

                    AniMapButton(
                        text = "Sync",
                        onClick = onSyncNow,
                        containerColor = BrandSand,
                        leadingIcon = Icons.Rounded.Refresh,
                        height = 38.dp,
                        lipDepth = 3.dp,
                        modifier = Modifier.width(104.dp)
                    )
                }
            }

            // 4. Alerts & Privacy Card -> Opens AlertsPrivacyScreen
            Surface(
                onClick = onOpenAlertsPrivacy,
                color = Color(0xFFFFFDF9),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, OutlineSoft),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(SurfaceMid),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = null,
                                tint = InkBrown,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Alerts & privacy",
                                style = MaterialTheme.typography.titleSmall,
                                color = InkBrown
                            )
                            Text(
                                text = "${ReportRepository.FIXED_ALERT_RADIUS_KM} km zone · ${if (effectiveApproxPin) "Approximate pin" else "Exact pin"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkBrownSoft
                            )
                        }
                    }

                    Icon(
                        imageVector = Icons.Outlined.ChevronRight,
                        contentDescription = "Open alerts and privacy settings",
                        tint = InkBrownSoft,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // 5. Subtle Log Out Action
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onLogout() }
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Logout,
                        contentDescription = null,
                        tint = Color(0xFFA92B2B),
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = "Log out",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFA92B2B)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun ProfileHeroCard(
    fullName: String,
    email: String,
    initials: String,
    role: UserRole,
    alertRadiusKm: Int,
    onEditClick: () -> Unit,
    onToggleRole: () -> Unit
) {
    Surface(
        onClick = onEditClick,
        color = Color(0xFFFFFDF9),
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(1.dp, OutlineSoft),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(86.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFFFFE5CC),
                                Color(0xFFD5F0ED)
                            )
                        )
                    )
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val pawTint = Color.White.copy(alpha = 0.42f)
                    drawCircle(pawTint, radius = 14.dp.toPx(), center = Offset(size.width * 0.16f, size.height * 0.55f))
                    drawCircle(pawTint, radius = 6.dp.toPx(), center = Offset(size.width * 0.12f, size.height * 0.30f))
                    drawCircle(pawTint, radius = 6.dp.toPx(), center = Offset(size.width * 0.16f, size.height * 0.24f))
                    drawCircle(pawTint, radius = 6.dp.toPx(), center = Offset(size.width * 0.20f, size.height * 0.30f))

                    drawCircle(pawTint, radius = 16.dp.toPx(), center = Offset(size.width * 0.84f, size.height * 0.48f))
                    drawCircle(pawTint, radius = 6.dp.toPx(), center = Offset(size.width * 0.80f, size.height * 0.22f))
                    drawCircle(pawTint, radius = 6.dp.toPx(), center = Offset(size.width * 0.84f, size.height * 0.16f))
                    drawCircle(pawTint, radius = 6.dp.toPx(), center = Offset(size.width * 0.88f, size.height * 0.22f))
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 42.dp, bottom = 20.dp, start = 20.dp, end = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFFFDF9))
                            .padding(4.dp)
                            .clip(CircleShape)
                            .background(BrandTeal),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = InkBrown
                        )
                    }

                    Surface(
                        onClick = onEditClick,
                        shape = CircleShape,
                        color = BrandOrange,
                        border = BorderStroke(2.dp, Color(0xFFFFFDF9)),
                        modifier = Modifier.size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = "Edit personal details",
                                tint = InkBrown,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = fullName,
                        style = MaterialTheme.typography.titleLarge,
                        color = InkBrown
                    )
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = null,
                        tint = Color(0xFF1E7E78),
                        modifier = Modifier.size(18.dp)
                    )
                }

                Text(
                    text = email,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = InkBrownSoft
                )

                Spacer(modifier = Modifier.height(2.dp))

                Surface(
                    onClick = onToggleRole,
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f),
                    shape = CircleShape
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (role == UserRole.VOLUNTEER) Icons.Rounded.FavoriteBorder else Icons.Outlined.PhotoCamera,
                            contentDescription = null,
                            tint = Color(0xFF176661),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${role.label} · $alertRadiusKm km zone",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF176661)
                        )
                        Icon(
                            imageVector = Icons.Rounded.SwapHoriz,
                            contentDescription = "Switch role",
                            tint = Color(0xFF176661),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BentoStatTile(
    value: String,
    label: String,
    icon: ImageVector,
    accentBg: Color,
    accentTint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color(0xFFFFFDF9),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, OutlineSoft),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accentBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentTint,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = InkBrown
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = InkBrownSoft
            )
        }
    }
}