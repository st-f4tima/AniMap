package com.example.animap.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.animap.ui.theme.AniMapTheme
import com.example.animap.ui.theme.BrandOrange
import com.example.animap.ui.theme.BrandOrangeDark
import com.example.animap.ui.theme.BrandTealDeep
import com.example.animap.ui.theme.BrandTealTint
import com.example.animap.ui.theme.InkBrown
import com.example.animap.ui.theme.InkMuted
import com.example.animap.ui.theme.OutlineSoft
import com.example.animap.ui.theme.SurfaceWhite
import java.util.Locale

/** Height of the bar itself, without the system navigation inset or the Report button overhang. */
val BottomBarHeight = 68.dp

private val ReportOverhang = 24.dp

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
    val surfaceColor = MaterialTheme.colorScheme.surface

    Box(modifier.fillMaxWidth()) {
        Surface(
            color = surfaceColor,
            shadowElevation = 10.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(top = ReportOverhang)
                .fillMaxWidth(),
        ) {
            Column(Modifier.navigationBarsPadding()) {
                HorizontalDivider(thickness = 1.dp, color = OutlineSoft)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(BottomBarHeight)
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NavItem(
                        label = "Home",
                        icon = Icons.Outlined.Home,
                        selected = selected == "Home",
                        onClick = { onNavigate("Home") },
                    )
                    NavItem(
                        label = "Map",
                        icon = Icons.Outlined.Map,
                        selected = selected == "Map",
                        onClick = { onNavigate("Map") },
                    )

                    // Center slot: mirrors NavItem's vertical spacing so REPORT aligns with the other labels
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(horizontal = 3.dp, vertical = 6.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(role = Role.Button, onClick = onReport),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Spacer(Modifier.height(22.dp))
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = "REPORT",
                                fontSize = 10.sp,
                                lineHeight = 12.sp,
                                letterSpacing = 0.4.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = InkBrown,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }

                    NavItem(
                        label = "Tasks",
                        icon = Icons.Outlined.Checklist,
                        selected = selected == "My Tasks",
                        badge = tasksBadge,
                        onClick = { onNavigate("My Tasks") },
                    )
                    NavItem(
                        label = "Profile",
                        icon = Icons.Outlined.Person,
                        selected = selected == "Profile",
                        onClick = { onNavigate("Profile") },
                    )
                }
            }
        }

        FloatingReportButton(
            onClick = onReport,
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }
}

@Composable
private fun FloatingReportButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val buttonSize = 58.dp
    val buttonShape = RoundedCornerShape(18.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        label = "reportButtonPressScale",
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .size(buttonSize)
            .clip(buttonShape)
            .background(BrandOrange)
            .border(BorderStroke(2.dp, BrandOrangeDark), buttonShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Filled.Add,
            contentDescription = "Report an animal",
            tint = InkBrown,
            modifier = Modifier.size(30.dp),
        )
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
    val tileShape = RoundedCornerShape(18.dp)
    val contentColor = if (selected) BrandTealDeep else InkMuted

    Box(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .padding(horizontal = 3.dp, vertical = 6.dp)
            .clip(tileShape)
            .background(if (selected) BrandTealTint else Color.Transparent)
            .clickable(role = Role.Tab, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 2.dp),
        ) {
            if (badge > 0) {
                BadgedBox(
                    badge = {
                        Badge(
                            containerColor = BrandTealDeep,
                            contentColor = SurfaceWhite,
                        ) {
                            Text("$badge")
                        }
                    }
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(22.dp),
                    )
                }
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = label.uppercase(Locale.US),
                fontSize = 10.sp,
                lineHeight = 12.sp,
                letterSpacing = 0.4.sp,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold,
                color = contentColor,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun AniMapBottomBarPreview() {
    AniMapTheme {
        Box(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.background)
                .padding(top = 16.dp)
        ) {
            AniMapBottomBar(
                selected = "Home",
                tasksBadge = 0,
                onNavigate = {},
                onReport = {},
            )
        }
    }
}