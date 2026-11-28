package com.example.animap.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.animap.ui.theme.AniMapTheme
import com.example.animap.ui.theme.BrandTeal
import com.example.animap.ui.theme.BrandTealDeep
import com.example.animap.ui.theme.BrandTealTint
import com.example.animap.ui.theme.Cream
import com.example.animap.ui.theme.ErrorRed
import com.example.animap.ui.theme.InkBrown
import com.example.animap.ui.theme.OutlineSoft
import com.example.animap.ui.theme.SurfaceWhite

/**
 * Rounded-square icon container (e.g., feature cards, tips, profile settings rows).
 */
@Composable
fun AniMapIconTile(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    containerColor: Color = BrandTealTint,
    contentColor: Color = InkBrown,
    border: BorderStroke? = null,
    size: Dp = 44.dp,
    cornerRadius: Dp = 14.dp,
    iconSize: Dp = size * 0.5f,
    contentDescription: String? = null,
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(containerColor)
            .then(if (border != null) Modifier.border(border, shape) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = contentColor,
            modifier = Modifier.size(iconSize),
        )
    }
}

/**
 * Circular icon badge (e.g., notification avatars, empty-state icons, floating map/hero pins).
 */
@Composable
fun AniMapIconCircle(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    containerColor: Color = BrandTealTint,
    contentColor: Color = BrandTealDeep,
    border: BorderStroke? = null,
    size: Dp = 44.dp,
    iconSize: Dp = size * 0.5f,
    contentDescription: String? = null,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(containerColor)
            .then(if (border != null) Modifier.border(border, CircleShape) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = contentColor,
            modifier = Modifier.size(iconSize),
        )
    }
}

/**
 * Interactive icon button inside a shape (e.g., top-bar back button, notification bell, share button).
 */
@Composable
fun AniMapIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = CircleShape,
    containerColor: Color = SurfaceWhite,
    contentColor: Color = InkBrown,
    border: BorderStroke? = BorderStroke(1.dp, OutlineSoft),
    size: Dp = 44.dp,
    iconSize: Dp = 22.dp,
    showBadgeDot: Boolean = false,
    badgeDotColor: Color = ErrorRed,
) {
    Surface(
        onClick = onClick,
        shape = shape,
        color = containerColor,
        border = border,
        modifier = modifier.size(size),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = contentColor,
                    modifier = Modifier.size(iconSize),
                )
                if (showBadgeDot) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .align(Alignment.TopEnd)
                            .clip(CircleShape)
                            .background(badgeDotColor),
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AniMapIconComponentsPreview() {
    AniMapTheme {
        Row(
            modifier = Modifier
                .background(Cream)
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AniMapIconTile(icon = Icons.Outlined.LocationOn, containerColor = BrandTeal)
            AniMapIconCircle(icon = Icons.Rounded.FavoriteBorder)
            AniMapIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                onClick = {},
            )
            AniMapIconButton(
                icon = Icons.Outlined.Notifications,
                contentDescription = "Notifications",
                shape = RoundedCornerShape(14.dp),
                showBadgeDot = true,
                onClick = {},
            )
        }
    }
}