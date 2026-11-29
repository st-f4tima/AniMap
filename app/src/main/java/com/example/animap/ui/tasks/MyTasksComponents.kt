package com.example.animap.ui.tasks

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.animap.R
import com.example.animap.ui.theme.AniMapTheme
import com.example.animap.ui.theme.BrandAmber
import com.example.animap.ui.theme.BrandOrange
import com.example.animap.ui.theme.BrandSand
import com.example.animap.ui.theme.BrandTealDeep
import com.example.animap.ui.theme.Cream
import com.example.animap.ui.theme.ErrorRed
import com.example.animap.ui.theme.InkBrown
import com.example.animap.ui.theme.InkBrownSoft
import com.example.animap.ui.theme.InkMuted
import com.example.animap.ui.theme.Success
import com.example.animap.ui.theme.SuccessContainer
import com.example.animap.ui.theme.SurfaceWhite
import com.google.firebase.Timestamp
import java.util.Locale
import java.util.concurrent.TimeUnit

private val NunitoTabFont = FontFamily(
    Font(R.font.nunito_semi_bold, FontWeight.SemiBold),
    Font(R.font.nunito_bold, FontWeight.Bold),
)

@Composable
internal fun TasksTabBar(
    selectedTab: TaskTab,
    activeCount: Int,
    completedCount: Int,
    myReportsCount: Int,
    onSelectTab: (TaskTab) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(BrandSand.copy(alpha = 0.45f))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        TaskTab.entries.forEach { tab ->
            val isSelected = tab == selectedTab
            val count = when (tab) {
                TaskTab.ACTIVE -> activeCount
                TaskTab.COMPLETED -> completedCount
                TaskTab.MY_REPORTS -> myReportsCount
            }
            val tabShape = RoundedCornerShape(14.dp)

            Surface(
                color = if (isSelected) SurfaceWhite else Color.Transparent,
                shape = tabShape,
                shadowElevation = if (isSelected) 2.dp else 0.dp,
                modifier = Modifier
                    .weight(1f)
                    .clip(tabShape)
                    .clickable { onSelectTab(tab) }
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
                        text = tab.label.uppercase(Locale.US),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = NunitoTabFont,
                            fontSize = 11.sp,
                            letterSpacing = 0.6.sp,
                        ),
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.ExtraBold,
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
internal fun TaskStatusBadge(
    text: String,
    containerColor: Color,
    contentColor: Color,
    leadingIcon: ImageVector? = null,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(6.dp),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(12.dp),
                )
            }
            Text(
                text = text,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = contentColor,
            )
        }
    }
}

internal fun severityColors(severityLabel: String): Pair<Color, Color> {
    return when (severityLabel) {
        "Critical" -> ErrorRed to SurfaceWhite
        "High" -> BrandOrange to SurfaceWhite
        "Medium" -> BrandAmber to InkBrown
        "Low" -> BrandSand to InkBrown
        "Missing" -> BrandTealDeep to SurfaceWhite
        else -> BrandSand to InkBrown
    }
}

internal fun formatRelativeTime(timestamp: Timestamp?): String {
    if (timestamp == null) return "just now"
    val diffMillis = System.currentTimeMillis() - timestamp.toDate().time
    if (diffMillis < 60_000L) return "just now"
    val minutes = TimeUnit.MILLISECONDS.toMinutes(diffMillis)
    if (minutes < 60) return "$minutes min ago"
    val hours = TimeUnit.MILLISECONDS.toHours(diffMillis)
    if (hours < 24) return "$hours h ago"
    val days = TimeUnit.MILLISECONDS.toDays(diffMillis)
    return "$days d ago"
}

@Preview(showBackground = true, name = "1. Tasks Tab Bar")
@Composable
private fun TasksTabBarPreview() {
    AniMapTheme {
        Column(
            modifier = Modifier
                .background(Cream)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TasksTabBar(
                selectedTab = TaskTab.ACTIVE,
                activeCount = 2,
                completedCount = 5,
                myReportsCount = 1,
                onSelectTab = {},
            )
            TasksTabBar(
                selectedTab = TaskTab.MY_REPORTS,
                activeCount = 0,
                completedCount = 0,
                myReportsCount = 0,
                onSelectTab = {},
            )
        }
    }
}

@Preview(showBackground = true, name = "2. Task Status Badges")
@Composable
private fun TaskStatusBadgesPreview() {
    AniMapTheme {
        Column(
            modifier = Modifier
                .background(Cream)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Critical", "High", "Medium", "Low").forEach { label ->
                    val (bg, fg) = severityColors(label)
                    TaskStatusBadge(
                        text = label,
                        containerColor = bg,
                        contentColor = fg,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val (missingBg, missingFg) = severityColors("Missing")
                TaskStatusBadge(
                    text = "Missing",
                    containerColor = missingBg,
                    contentColor = missingFg,
                )
                TaskStatusBadge(
                    text = "Fed",
                    containerColor = SuccessContainer,
                    contentColor = Success,
                    leadingIcon = Icons.Rounded.CheckCircle,
                )
            }
        }
    }
}