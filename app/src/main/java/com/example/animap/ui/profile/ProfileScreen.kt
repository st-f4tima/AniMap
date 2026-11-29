package com.example.animap.ui.profile

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.animap.R
import com.example.animap.data.repository.ReportRepository
import com.example.animap.ui.components.AniMapBottomBar
import com.example.animap.ui.components.AniMapButton
import com.example.animap.ui.theme.AniMapTheme
import com.example.animap.ui.theme.BrandAmber
import com.example.animap.ui.theme.BrandTeal
import com.example.animap.ui.theme.BrandTealDeep
import com.example.animap.ui.theme.BrandTealTint
import com.example.animap.ui.theme.Cream
import com.example.animap.ui.theme.ErrorRed
import com.example.animap.ui.theme.InkBrown
import com.example.animap.ui.theme.InkBrownSoft
import com.example.animap.ui.theme.OutlineSoft
import com.example.animap.ui.theme.Success
import com.example.animap.ui.theme.SurfaceMid
import com.example.animap.ui.theme.SurfaceWhite
import com.example.animap.ui.theme.Warning
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.flowOf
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

@DrawableRes
private fun profileHeaderBackgroundRes(
    role: UserRole,
    isGuest: Boolean,
): Int = when {
    isGuest -> R.drawable.bg_profile_guest
    role == UserRole.VOLUNTEER -> R.drawable.bg_profile_volunteer
    else -> R.drawable.bg_profile_reporter
}

@Suppress("UNUSED_PARAMETER")
@Composable
fun ProfileScreen(
    state: ProfileUiState = ProfileUiState(),
    roleTitleSize: TextUnit = 15.sp,
    roleTitleWeight: FontWeight = FontWeight.Black,
    zoneLabelSize: TextUnit = 11.sp,
    zoneLabelWeight: FontWeight = FontWeight.Bold,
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
    val isPreview = LocalInspectionMode.current
    val repository = remember(context, isPreview) {
        if (isPreview) null else ReportRepository(context.applicationContext)
    }
    val currentUid = remember(isPreview) {
        if (isPreview) "" else runCatching { FirebaseAuth.getInstance().currentUser?.uid.orEmpty() }.getOrDefault("")
    }

    val savedPrefs by remember(repository, currentUid) {
        repository?.observeUserPreferences(currentUid) ?: flowOf(null)
    }.collectAsStateWithLifecycle(initialValue = null)

    val myReports by remember(repository, currentUid) {
        repository?.observeMyReports(currentUid) ?: flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val myTasks by remember(repository, currentUid) {
        repository?.observeMyTasks(currentUid) ?: flowOf(emptyList())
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

    val isGuest = state.email.isBlank()
    val displayName = state.fullName.ifBlank { "Community Member" }

    val initials = remember(displayName) {
        displayName
            .split(" ")
            .take(2)
            .mapNotNull { it.firstOrNull()?.uppercase() }
            .joinToString("")
            .ifEmpty { "AM" }
    }

    val statsOverlap = 16.dp
    val exitButtonFill = ErrorRed.copy(alpha = 0.14f).compositeOver(SurfaceWhite)

    Scaffold(
        containerColor = Cream,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            AniMapBottomBar(
                selected = "Profile",
                onNavigate = onNavigateTab,
                onReport = onOpenReportForm,
                tasksBadge = activeTasksCount
            )
        }
    ) { innerPadding ->
        HeroSheetColumn(
            overlap = statsOverlap,
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
                .verticalScroll(rememberScrollState())
        ) {
            // 1. Edge-to-edge illustrated hero area reaching the top of the screen
            ProfileHeroHeader(
                fullName = displayName,
                initials = initials,
                role = state.role,
                isGuest = isGuest,
                alertRadiusKm = ReportRepository.FIXED_ALERT_RADIUS_KM,
                roleTitleSize = roleTitleSize,
                roleTitleWeight = roleTitleWeight,
                zoneLabelSize = zoneLabelSize,
                zoneLabelWeight = zoneLabelWeight,
            )

            // 2. Flat-top lower info area with stat squares slightly overlaying the hero background
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawBehind {
                        val overlapPx = statsOverlap.toPx()
                        drawRect(
                            color = Cream,
                            topLeft = Offset(0f, overlapPx),
                            size = Size(size.width, (size.height - overlapPx).coerceAtLeast(0f)),
                        )
                    }
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Pastel Bento Impact Stats Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CuteStatTile(
                        value = "$reportsCount",
                        label = "Reports",
                        icon = Icons.Rounded.Campaign,
                        cardBg = BrandAmber.copy(alpha = 0.16f),
                        cardBorder = BrandAmber.copy(alpha = 0.42f),
                        accentTint = Warning,
                        modifier = Modifier.weight(1f)
                    )
                    CuteStatTile(
                        value = "$rescuesCount",
                        label = "Rescues",
                        icon = Icons.Rounded.Favorite,
                        cardBg = BrandTealTint.copy(alpha = 0.65f),
                        cardBorder = BrandTeal.copy(alpha = 0.42f),
                        accentTint = BrandTealDeep,
                        modifier = Modifier.weight(1f)
                    )
                    CuteStatTile(
                        value = "$activeTasksCount",
                        label = "Active",
                        icon = Icons.Rounded.Pets,
                        cardBg = SurfaceMid.copy(alpha = 0.72f),
                        cardBorder = OutlineSoft,
                        accentTint = InkBrown,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Compact Cloud Sync Strip with understated Sync pill
                Surface(
                    color = SurfaceWhite,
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
                                        if (state.pendingSyncCount > 0) BrandAmber else Success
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

                        Surface(
                            onClick = onSyncNow,
                            shape = CircleShape,
                            color = Cream,
                            border = BorderStroke(1.dp, OutlineSoft),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    tint = InkBrownSoft,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "SYNC",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = InkBrownSoft
                                )
                            }
                        }
                    }
                }

                // Evenly spaced AniMapButton Action Row: Edit · Settings · Exit
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AniMapButton(
                        text = "Edit",
                        onClick = onOpenEditProfile,
                        containerColor = BrandTealTint,
                        contentColor = InkBrown,
                        leadingIcon = Icons.Rounded.Edit,
                        height = 40.dp,
                        lipDepth = 3.dp,
                        modifier = Modifier.weight(1f)
                    )
                    AniMapButton(
                        text = "Alerts",
                        onClick = onOpenAlertsPrivacy,
                        containerColor = SurfaceMid,
                        contentColor = InkBrown,
                        leadingIcon = Icons.Rounded.Notifications,
                        height = 40.dp,
                        lipDepth = 3.dp,
                        modifier = Modifier.weight(1f)
                    )
                    AniMapButton(
                        text = "Exit",
                        onClick = onLogout,
                        containerColor = exitButtonFill,
                        contentColor = ErrorRed,
                        leadingIcon = Icons.AutoMirrored.Rounded.Logout,
                        height = 40.dp,
                        lipDepth = 3.dp,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }
}

@Composable
private fun HeroSheetColumn(
    overlap: Dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Layout(
        content = content,
        modifier = modifier,
    ) { measurables, constraints ->
        val overlapPx = overlap.roundToPx()
        val placeables = measurables.map { it.measure(constraints.copy(minHeight = 0)) }
        val totalHeight = if (placeables.isEmpty()) {
            0
        } else {
            placeables.sumOf { it.height } - overlapPx * (placeables.size - 1)
        }.coerceAtLeast(0)
        val layoutHeight = totalHeight.coerceIn(constraints.minHeight, constraints.maxHeight)

        layout(constraints.maxWidth, layoutHeight) {
            var y = 0
            placeables.forEachIndexed { index, placeable ->
                placeable.placeRelative(0, y)
                y += placeable.height - if (index < placeables.lastIndex) overlapPx else 0
            }
        }
    }
}

@Composable
private fun ProfileHeroHeader(
    fullName: String,
    initials: String,
    role: UserRole,
    isGuest: Boolean,
    alertRadiusKm: Int,
    roleTitleSize: TextUnit,
    roleTitleWeight: FontWeight,
    zoneLabelSize: TextUnit,
    zoneLabelWeight: FontWeight,
) {
    val backgroundRes = profileHeaderBackgroundRes(role = role, isGuest = isGuest)
    val badgeLabel = (if (isGuest) "Guest" else role.label).uppercase(Locale.US)

    // Winky Sans for initials (inherited from titleLarge)
    val initialsStyle = MaterialTheme.typography.titleLarge.copy(
        fontSize = 28.sp,
        fontWeight = FontWeight.ExtraBold,
    )
    // Otomanopee for full name (inherited from headlineSmall)
    val nameStyle = MaterialTheme.typography.headlineSmall.copy(
        fontSize = 21.sp,
    )
    val roleTitleStyle = MaterialTheme.typography.bodyMedium.copy(
        fontSize = roleTitleSize,
        fontWeight = roleTitleWeight,
        letterSpacing = 1.2.sp,
    )
    val zoneLabelStyle = MaterialTheme.typography.bodySmall.copy(
        fontSize = zoneLabelSize,
        fontWeight = zoneLabelWeight,
        letterSpacing = 0.9.sp,
        fontFeatureSettings = "tnum",
    )

    Box(modifier = Modifier.fillMaxWidth()) {
        Image(
            painter = painterResource(id = backgroundRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(
                    top = 20.dp,
                    bottom = 34.dp,
                    start = 20.dp,
                    end = 20.dp,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Translucent avatar circle letting the hero background show softly through
            Box(
                modifier = Modifier
                    .size(86.dp)
                    .clip(CircleShape)
                    .background(SurfaceWhite.copy(alpha = 0.48f))
                    .background(BrandTeal.copy(alpha = 0.22f))
                    .border(2.dp, SurfaceWhite.copy(alpha = 0.85f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initials,
                    style = initialsStyle,
                    color = InkBrown
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            // 1. Name (Otomanopee)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = fullName,
                    style = nameStyle,
                    color = InkBrown
                )
                if (!isGuest) {
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = null,
                        tint = InkBrownSoft,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // 2. Role title directly under name (uppercase Nunito, prominent badge)
            Surface(
                color = Cream,
                shape = CircleShape,
            ) {
                Text(
                    text = badgeLabel,
                    style = roleTitleStyle,
                    color = BrandTealDeep,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
                )
            }

            // 3. 2 KM ZONE directly under role title (uppercase Nunito, subtle)
            Text(
                text = "$alertRadiusKm KM ZONE",
                style = zoneLabelStyle,
                color = InkBrownSoft,
            )
        }
    }
}

@Composable
private fun CuteStatTile(
    value: String,
    label: String,
    icon: ImageVector,
    cardBg: Color,
    cardBorder: Color,
    accentTint: Color,
    modifier: Modifier = Modifier
) {
    val countStyle = MaterialTheme.typography.bodyLarge.copy(
        fontSize = 22.sp,
        fontWeight = FontWeight.ExtraBold,
        fontFeatureSettings = "tnum",
    )
    val labelStyle = MaterialTheme.typography.bodySmall.copy(
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.8.sp,
    )

    Surface(
        color = SurfaceWhite,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, cardBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(cardBg)
                .padding(vertical = 14.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Icon container background matches the stat card's outline color
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(cardBorder),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentTint,
                    modifier = Modifier.size(19.dp)
                )
            }

            Text(
                text = value,
                style = countStyle,
                color = InkBrown
            )

            Text(
                text = label.uppercase(Locale.US),
                style = labelStyle,
                color = InkBrownSoft
            )
        }
    }
}

@Preview(showBackground = true, name = "1. Volunteer Profile")
@Composable
private fun VolunteerProfileScreenPreview() {
    AniMapTheme {
        ProfileScreen(
            state = ProfileUiState(
                fullName = "Maya Santos",
                email = "maya.santos@example.com",
                reportsCount = 5,
                rescuesCount = 3,
                activeTasksCount = 1,
                role = UserRole.VOLUNTEER,
                pendingSyncCount = 0,
                lastSyncedLabel = "Synced 2 min ago",
            )
        )
    }
}

@Preview(showBackground = true, name = "2. Reporter Profile")
@Composable
private fun ReporterProfileScreenPreview() {
    AniMapTheme {
        ProfileScreen(
            state = ProfileUiState(
                fullName = "Leo Cruz",
                email = "leo.cruz@example.com",
                reportsCount = 8,
                rescuesCount = 0,
                activeTasksCount = 2,
                role = UserRole.REPORTER,
                pendingSyncCount = 1,
                lastSyncedLabel = "Just now",
            )
        )
    }
}

@Preview(showBackground = true, name = "3. Guest Profile")
@Composable
private fun GuestProfileScreenPreview() {
    AniMapTheme {
        ProfileScreen(
            state = ProfileUiState()
        )
    }
}