package com.example.animap.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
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
import androidx.compose.ui.unit.dp
import com.example.animap.ui.theme.BrandOrange
import com.example.animap.ui.theme.BrandSand
import com.example.animap.ui.theme.InkBrown
import com.example.animap.ui.theme.InkBrownSoft

/** Height of the bar itself, without the system navigation inset or the Report button overhang. */
val BottomBarHeight = 68.dp

private val ReportOverhang = 28.dp

/**
 * Tab names match what MainActivity's onNavigateTab expects:
 * "Home", "Map", "My Tasks", "Profile".
 */
@Composable
fun AniMapBottomBar(
    selected: String,
    onNavigate: (String) -> Unit,
    onReport: () -> Unit,
    modifier: Modifier = Modifier,
    tasksBadge: Int = 0,
) {
    Box(modifier.fillMaxWidth()) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 12.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(top = ReportOverhang)
                .fillMaxWidth(),
        ) {
            Column(Modifier.navigationBarsPadding()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(BottomBarHeight)
                ) {
                    NavItem("Home", Icons.Outlined.Home, selected == "Home") { onNavigate("Home") }
                    NavItem("Map", Icons.Outlined.Map, selected == "Map") { onNavigate("Map") }

                    // Center slot: label only, the button floats above it
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        Text(
                            "Report",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = InkBrown,
                            modifier = Modifier.padding(bottom = 10.dp),
                        )
                    }

                    NavItem("My Tasks", Icons.Outlined.Checklist, selected == "My Tasks", tasksBadge) {
                        onNavigate("My Tasks")
                    }
                    NavItem("Profile", Icons.Outlined.Person, selected == "Profile") { onNavigate("Profile") }
                }
            }
        }

        Surface(
            onClick = onReport,
            shape = CircleShape,
            color = BrandOrange,
            shadowElevation = 6.dp,
            border = BorderStroke(5.dp, MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .size(68.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Filled.Add,
                    contentDescription = "Report an animal",
                    tint = InkBrown,
                    modifier = Modifier.size(34.dp),
                )
            }
        }
    }
}

@Composable
private fun RowScope.NavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    badge: Int = 0,
    onClick: () -> Unit,
) {
    Column(
        Modifier
            .weight(1f)
            .fillMaxHeight()
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier
                .width(56.dp)
                .height(32.dp)
                .clip(CircleShape)
                .background(if (selected) BrandSand.copy(alpha = 0.7f) else Color.Transparent),
            contentAlignment = Alignment.Center,
        ) {
            val tint = if (selected) InkBrown else InkBrownSoft
            if (badge > 0) {
                BadgedBox(
                    badge = {
                        Badge(containerColor = BrandOrange, contentColor = InkBrown) { Text("$badge") }
                    }
                ) { Icon(icon, contentDescription = label, tint = tint) }
            } else {
                Icon(icon, contentDescription = label, tint = tint)
            }
        }
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) InkBrown else InkBrownSoft,
        )
    }
}