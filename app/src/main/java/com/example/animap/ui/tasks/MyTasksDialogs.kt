package com.example.animap.ui.tasks

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.animap.data.model.Report
import com.example.animap.ui.components.AniMapButton
import com.example.animap.ui.components.AniMapIconCircle
import com.example.animap.ui.detail.ResolutionAction
import com.example.animap.ui.theme.BrandTeal
import com.example.animap.ui.theme.BrandTealDeep
import com.example.animap.ui.theme.BrandTealTint
import com.example.animap.ui.theme.Cream
import com.example.animap.ui.theme.InkBrown
import com.example.animap.ui.theme.InkBrownSoft
import com.example.animap.ui.theme.OutlineSoft
import com.example.animap.ui.theme.SurfaceWhite

@Composable
internal fun EmptyTasksState(
    tab: TaskTab,
    onExploreNearby: () -> Unit,
    onCreateReport: () -> Unit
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
                icon = when (tab) {
                    TaskTab.ACTIVE -> Icons.Rounded.FavoriteBorder
                    TaskTab.COMPLETED -> Icons.Rounded.CheckCircle
                    TaskTab.MY_REPORTS -> Icons.Outlined.Pets
                },
                containerColor = BrandTealTint,
                contentColor = BrandTealDeep,
                size = 56.dp,
                iconSize = 28.dp,
            )

            Text(
                text = when (tab) {
                    TaskTab.ACTIVE -> "No active tasks right now"
                    TaskTab.COMPLETED -> "No completed rescues yet"
                    TaskTab.MY_REPORTS -> "You haven't submitted any reports"
                },
                style = MaterialTheme.typography.titleMedium,
                color = InkBrown,
                textAlign = TextAlign.Center
            )

            Text(
                text = when (tab) {
                    TaskTab.ACTIVE -> "Claim an unclaimed animal report from Nearby reports or the Map to unlock its exact location and start helping."
                    TaskTab.COMPLETED -> "Once you mark an active task as Fed, Treated, or Rescued, it will appear here in your rescue log."
                    TaskTab.MY_REPORTS -> "Spot an animal in need? Tap the + button below to alert nearby volunteers."
                },
                style = MaterialTheme.typography.bodySmall,
                color = InkBrownSoft,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(4.dp))

            AniMapButton(
                text = if (tab == TaskTab.MY_REPORTS) "Report an animal" else "Browse nearby reports",
                onClick = if (tab == TaskTab.MY_REPORTS) onCreateReport else onExploreNearby,
                containerColor = BrandTeal,
                height = 46.dp,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
internal fun QuickCompleteDialog(
    report: Report,
    onDismiss: () -> Unit,
    onConfirm: (ResolutionAction) -> Unit
) {
    var selected by remember { mutableStateOf(ResolutionAction.FED) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Cream,
        title = {
            Text(
                text = "Log outcome",
                style = MaterialTheme.typography.titleLarge,
                color = InkBrown
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "How did you help ${report.displayTitle.lowercase()}?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkBrownSoft
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ResolutionAction.entries.forEach { action ->
                        val isSelected = action == selected
                        Surface(
                            onClick = { selected = action },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) BrandTealTint else SurfaceWhite,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) BrandTealDeep else OutlineSoft
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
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
            }
        },
        confirmButton = {
            AniMapButton(
                text = "Save status",
                onClick = { onConfirm(selected) },
                containerColor = BrandTeal,
                height = 40.dp,
                lipDepth = 3.dp,
                modifier = Modifier.width(126.dp)
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = InkBrownSoft)
            }
        }
    )
}