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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.animap.ui.components.AniMapButton
import com.example.animap.ui.theme.*

@Composable
fun AlertsPrivacyScreen(
    state: ProfileUiState,
    onBack: () -> Unit = {},
    onSave: (ProfileUiState) -> Unit = {}
) {
    var alertRadiusKm by remember(state.alertRadiusKm) { mutableIntStateOf(state.alertRadiusKm) }
    var criticalAlertsOnly by remember(state.criticalAlertsOnly) { mutableStateOf(state.criticalAlertsOnly) }
    var updatesOnMyReports by remember(state.updatesOnMyReports) { mutableStateOf(state.updatesOnMyReports) }
    var approximateLocationPublic by remember(state.approximateLocationPublic) {
        mutableStateOf(state.approximateLocationPublic)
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
                        text = "Alerts & privacy",
                        style = MaterialTheme.typography.headlineSmall,
                        color = InkBrown
                    )
                    Text(
                        text = "Notification zone & pin visibility",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = InkBrownSoft
                    )
                }
            }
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
                        text = "Save preferences",
                        onClick = {
                            onSave(
                                state.copy(
                                    alertRadiusKm = alertRadiusKm,
                                    criticalAlertsOnly = criticalAlertsOnly,
                                    updatesOnMyReports = updatesOnMyReports,
                                    approximateLocationPublic = approximateLocationPublic
                                )
                            )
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
            PreferencesCard(title = "Nearby alerts") {
                Text(
                    text = "Alert radius",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = InkBrownSoft
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(SurfaceMid)
                        .padding(4.dp)
                ) {
                    listOf(1, 2).forEach { km ->
                        val isSelected = alertRadiusKm == km
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) Color.White else Color.Transparent)
                                .clickable { alertRadiusKm = km },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$km km",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                color = InkBrown
                            )
                        }
                    }
                }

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
            PreferencesCard(title = "Location privacy") {
                PreferenceSwitchRow(
                    title = "Show approximate location publicly",
                    subtitle = "Public pins show an area, not a street address",
                    checked = approximateLocationPublic,
                    onCheckedChange = { approximateLocationPublic = it }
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
        }
    }
}

@Composable
private fun PreferencesCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        color = Color(0xFFFFFDF9),
        shape = RoundedCornerShape(20.dp),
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
                checkedThumbColor = Color.White,
                checkedTrackColor = Color(0xFF1E7E78),
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = OutlineSoft,
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}