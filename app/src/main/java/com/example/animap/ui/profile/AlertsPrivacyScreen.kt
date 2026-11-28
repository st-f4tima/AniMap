package com.example.animap.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.animap.data.repository.ReportRepository
import com.example.animap.data.repository.UserPreferences
import com.example.animap.ui.components.AniMapButton
import com.example.animap.ui.components.AniMapIconCircle
import com.example.animap.ui.theme.AniMapTheme
import com.example.animap.ui.theme.BrandTeal
import com.example.animap.ui.theme.BrandTealDark
import com.example.animap.ui.theme.BrandTealDeep
import com.example.animap.ui.theme.BrandTealTint
import com.example.animap.ui.theme.Cream
import com.example.animap.ui.theme.InkBrown
import com.example.animap.ui.theme.InkBrownSoft
import com.example.animap.ui.theme.OutlineSoft
import com.example.animap.ui.theme.SurfaceWhite
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

@Composable
fun AlertsPrivacyScreen(
    state: ProfileUiState,
    onBack: () -> Unit = {},
    onSave: (ProfileUiState) -> Unit = {}
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val scope = rememberCoroutineScope()
    val repository = remember(context, isPreview) {
        if (isPreview) null else ReportRepository(context.applicationContext)
    }
    val currentUid = remember(isPreview) {
        if (isPreview) "" else runCatching { FirebaseAuth.getInstance().currentUser?.uid.orEmpty() }.getOrDefault("")
    }

    var criticalAlertsOnly by remember(state.criticalAlertsOnly) { mutableStateOf(state.criticalAlertsOnly) }
    var updatesOnMyReports by remember(state.updatesOnMyReports) { mutableStateOf(state.updatesOnMyReports) }
    var approximateLocationPublic by remember(state.approximateLocationPublic) {
        mutableStateOf(state.approximateLocationPublic)
    }
    var isSaving by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Cream,
        topBar = {
            ProfileTopBar(
                title = "Alerts & privacy",
                subtitle = "Notification preferences & pin visibility",
                onBack = onBack,
            )
        },
        bottomBar = {
            Surface(
                color = Cream,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    AniMapButton(
                        text = if (isSaving) "Saving..." else "Save preferences",
                        onClick = {
                            if (isSaving) return@AniMapButton
                            val updatedState = state.copy(
                                alertRadiusKm = ReportRepository.FIXED_ALERT_RADIUS_KM,
                                criticalAlertsOnly = criticalAlertsOnly,
                                updatesOnMyReports = updatesOnMyReports,
                                approximateLocationPublic = approximateLocationPublic
                            )
                            scope.launch {
                                isSaving = true
                                if (currentUid.isNotBlank() && repository != null) {
                                    repository.saveUserPreferences(
                                        uid = currentUid,
                                        prefs = UserPreferences(
                                            alertRadiusKm = ReportRepository.FIXED_ALERT_RADIUS_KM,
                                            criticalAlertsOnly = criticalAlertsOnly,
                                            updatesOnMyReports = updatesOnMyReports,
                                            approximateLocationPublic = approximateLocationPublic,
                                        )
                                    )
                                }
                                isSaving = false
                                onSave(updatedState)
                            }
                        },
                        containerColor = BrandTeal,
                        leadingIcon = Icons.Rounded.Check,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Alerts Card
            ProfileSectionCard(title = "Nearby alerts") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Alert radius",
                            style = MaterialTheme.typography.titleSmall,
                            color = InkBrown
                        )
                        Text(
                            text = "Fixed neighborhood coverage zone",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = InkBrownSoft
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = BrandTealTint,
                        border = BorderStroke(1.dp, BrandTealDark.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = BrandTealDeep,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "${ReportRepository.FIXED_ALERT_RADIUS_KM} km",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = BrandTealDeep
                            )
                        }
                    }
                }

                HorizontalDivider(color = OutlineSoft)

                PreferenceSwitchRow(
                    title = "Critical alerts only",
                    subtitle = "Skip moderate and stable reports",
                    checked = criticalAlertsOnly,
                    onCheckedChange = { criticalAlertsOnly = it }
                )

                HorizontalDivider(color = OutlineSoft)

                PreferenceSwitchRow(
                    title = "Updates on my reports",
                    subtitle = "Claimed, in progress, resolved",
                    checked = updatesOnMyReports,
                    onCheckedChange = { updatesOnMyReports = it }
                )
            }

            // 2. Location Privacy Card
            ProfileSectionCard(title = "Location privacy") {
                PreferenceSwitchRow(
                    title = "Show approximate location publicly",
                    subtitle = "Public pins show an area, not a street address",
                    checked = approximateLocationPublic,
                    onCheckedChange = { approximateLocationPublic = it }
                )

                Surface(
                    color = BrandTealTint.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BrandTealDark.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AniMapIconCircle(
                            icon = Icons.Outlined.Shield,
                            containerColor = SurfaceWhite,
                            contentColor = BrandTealDeep,
                            size = 34.dp,
                            iconSize = 18.dp,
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
        }
    }
}

@Composable
private fun PreferenceSwitchRow(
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
                checkedThumbColor = SurfaceWhite,
                checkedTrackColor = BrandTealDeep,
                uncheckedThumbColor = SurfaceWhite,
                uncheckedTrackColor = OutlineSoft,
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun AlertsPrivacyScreenPreview() {
    AniMapTheme {
        AlertsPrivacyScreen(
            state = ProfileUiState(
                criticalAlertsOnly = false,
                updatesOnMyReports = true,
                approximateLocationPublic = true,
            )
        )
    }
}