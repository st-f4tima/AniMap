package com.example.animap.ui.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.animap.ui.components.AniMapButton
import com.example.animap.ui.theme.AniMapTheme
import com.example.animap.ui.theme.BrandOrange
import com.example.animap.ui.theme.BrandTeal
import com.example.animap.ui.theme.BrandTealDeep
import com.example.animap.ui.theme.BrandTealTint
import com.example.animap.ui.theme.Cream
import com.example.animap.ui.theme.ErrorRed
import com.example.animap.ui.theme.InkBrown
import com.example.animap.ui.theme.InkBrownSoft
import com.example.animap.ui.theme.OutlineSoft
import com.example.animap.ui.theme.SurfaceHigh
import com.example.animap.ui.theme.SurfaceWhite

@Composable
internal fun UpdateStatusCard(
    reporterFirstName: String,
    selectedAction: ResolutionAction,
    onSelectAction: (ResolutionAction) -> Unit,
    note: String,
    onNoteChange: (String) -> Unit
) {
    Surface(
        color = SurfaceWhite,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, OutlineSoft),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Update status",
                style = MaterialTheme.typography.titleSmall,
                color = InkBrown
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ResolutionAction.entries.forEach { action ->
                    val isSelected = action == selectedAction
                    Surface(
                        onClick = { onSelectAction(action) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) BrandTealTint else SurfaceWhite,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) BrandTealDeep else OutlineSoft
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = action.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) BrandTealDeep else InkBrown
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = onNoteChange,
                singleLine = true,
                placeholder = {
                    Text(
                        text = "Add a note for $reporterFirstName (optional)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkBrownSoft
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null,
                        tint = InkBrownSoft,
                        modifier = Modifier.size(18.dp)
                    )
                },
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = OutlineSoft,
                    focusedBorderColor = BrandTealDeep,
                    cursorColor = BrandTealDeep,
                    unfocusedContainerColor = SurfaceWhite,
                    focusedContainerColor = SurfaceWhite
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
internal fun DetailBottomBar(
    isCompleted: Boolean,
    completedStatusLabel: String,
    isOwnReport: Boolean,
    isClaimedByYou: Boolean,
    isClaimedByOther: Boolean,
    claimedByName: String,
    onClaimTask: () -> Unit,
    onReleaseTask: () -> Unit,
    onUpdateStatus: () -> Unit
) {
    Surface(
        color = Cream,
        shadowElevation = 8.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            when {
                isCompleted -> {
                    AniMapButton(
                        text = "Marked $completedStatusLabel · Completed",
                        onClick = {},
                        enabled = false,
                        leadingIcon = Icons.Rounded.CheckCircle,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "This report has already been resolved.",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = InkBrownSoft
                    )
                }

                isClaimedByYou -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AniMapButton(
                            text = "Release",
                            onClick = onReleaseTask,
                            containerColor = Cream,
                            shadowColor = ErrorRed,
                            contentColor = ErrorRed,
                            borderColor = ErrorRed,
                            leadingIcon = Icons.AutoMirrored.Rounded.ArrowBack,
                            modifier = Modifier.weight(1f)
                        )

                        AniMapButton(
                            text = "Update",
                            onClick = onUpdateStatus,
                            containerColor = BrandTeal,
                            leadingIcon = Icons.Rounded.CheckCircle,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                isClaimedByOther -> {
                    AniMapButton(
                        text = "Already claimed by $claimedByName",
                        onClick = {},
                        enabled = false,
                        leadingIcon = Icons.Rounded.CheckCircle,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Claiming is disabled once a volunteer takes the task.",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = InkBrownSoft
                    )
                }

                isOwnReport -> {
                    AniMapButton(
                        text = "Your report · awaiting volunteer",
                        onClick = {},
                        enabled = false,
                        leadingIcon = Icons.Rounded.Schedule,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "You cannot claim a report that you submitted.",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = InkBrownSoft
                    )
                }

                else -> {
                    AniMapButton(
                        text = "Claim Task!",
                        onClick = onClaimTask,
                        containerColor = BrandTeal,
                        leadingIcon = Icons.Rounded.FavoriteBorder,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "You can release it anytime if you can't make it.",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = InkBrownSoft
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "1. Update Status Card")
@Composable
private fun UpdateStatusCardPreview() {
    AniMapTheme {
        Column(
            modifier = Modifier
                .background(Cream)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            UpdateStatusCard(
                reporterFirstName = "Maya",
                selectedAction = ResolutionAction.FED,
                onSelectAction = {},
                note = "",
                onNoteChange = {},
            )
            UpdateStatusCard(
                reporterFirstName = "Maya",
                selectedAction = ResolutionAction.entries.last(),
                onSelectAction = {},
                note = "Left fresh water and kibble by the shaded bench.",
                onNoteChange = {},
            )
        }
    }
}

@Preview(showBackground = true, name = "2. Detail Bottom Bars")
@Composable
private fun DetailBottomBarPreview() {
    AniMapTheme {
        Column(
            modifier = Modifier
                .background(SurfaceHigh)
                .padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DetailBottomBar(
                isCompleted = false,
                completedStatusLabel = "",
                isOwnReport = false,
                isClaimedByYou = false,
                isClaimedByOther = false,
                claimedByName = "",
                onClaimTask = {},
                onReleaseTask = {},
                onUpdateStatus = {},
            )
            DetailBottomBar(
                isCompleted = false,
                completedStatusLabel = "",
                isOwnReport = false,
                isClaimedByYou = true,
                isClaimedByOther = false,
                claimedByName = "",
                onClaimTask = {},
                onReleaseTask = {},
                onUpdateStatus = {},
            )
            DetailBottomBar(
                isCompleted = false,
                completedStatusLabel = "",
                isOwnReport = false,
                isClaimedByYou = false,
                isClaimedByOther = true,
                claimedByName = "Carlos",
                onClaimTask = {},
                onReleaseTask = {},
                onUpdateStatus = {},
            )
            DetailBottomBar(
                isCompleted = false,
                completedStatusLabel = "",
                isOwnReport = true,
                isClaimedByYou = false,
                isClaimedByOther = false,
                claimedByName = "",
                onClaimTask = {},
                onReleaseTask = {},
                onUpdateStatus = {},
            )
            DetailBottomBar(
                isCompleted = true,
                completedStatusLabel = "Fed",
                isOwnReport = false,
                isClaimedByYou = true,
                isClaimedByOther = false,
                claimedByName = "",
                onClaimTask = {},
                onReleaseTask = {},
                onUpdateStatus = {},
            )
        }
    }
}