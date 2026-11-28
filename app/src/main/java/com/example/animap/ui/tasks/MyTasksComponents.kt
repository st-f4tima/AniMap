package com.example.animap.ui.tasks

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.animap.ui.theme.BrandAmber
import com.example.animap.ui.theme.BrandOrange
import com.example.animap.ui.theme.BrandTealDeep
import com.example.animap.ui.theme.BrandTealTint
import com.example.animap.ui.theme.ErrorRed
import com.example.animap.ui.theme.InkBrown
import com.example.animap.ui.theme.InkBrownSoft
import com.example.animap.ui.theme.SurfaceHigh
import com.example.animap.ui.theme.SurfaceMid
import com.example.animap.ui.theme.SurfaceWhite
import com.google.firebase.Timestamp
import java.util.concurrent.TimeUnit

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
            .clip(CircleShape)
            .background(SurfaceMid)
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

            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) SurfaceWhite else Color.Transparent)
                    .clickable { onSelectTab(tab) }
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tab.label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (isSelected) InkBrown else InkBrownSoft,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (count > 0) {
                    Spacer(modifier = Modifier.width(5.dp))
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (isSelected) BrandTealDeep else SurfaceHigh
                            )
                            .padding(horizontal = 6.dp, vertical = 1.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$count",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) SurfaceWhite else InkBrown
                        )
                    }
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
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
            )
        }
    }
}

internal fun severityColors(severityLabel: String): Pair<Color, Color> {
    return when (severityLabel) {
        "Critical" -> ErrorRed to SurfaceWhite
        "High" -> BrandOrange to SurfaceWhite
        "Low" -> BrandAmber to InkBrown
        "Missing" -> BrandTealTint to BrandTealDeep
        else -> SurfaceHigh to InkBrown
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