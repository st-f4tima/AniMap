package com.example.animap.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.animap.ui.theme.BrandOrange
import com.example.animap.ui.theme.InkBrown
import com.example.animap.ui.theme.OutlineSoft
import com.example.animap.ui.theme.SurfaceHigh

@Composable
fun AniMapButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = BrandOrange,
    shadowColor: Color = darkenColor(containerColor, 0.28f),
    contentColor: Color = InkBrown,
    borderColor: Color? = null,
    leadingIcon: ImageVector? = null,
    enabled: Boolean = true,
    height: Dp = 50.dp,
    lipDepth: Dp = 4.dp
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val effectiveContainer = if (enabled) containerColor else SurfaceHigh
    val effectiveShadow = if (enabled) shadowColor else darkenColor(SurfaceHigh, 0.14f)
    val effectiveContent = if (enabled) contentColor else InkBrown.copy(alpha = 0.55f)

    // Depresses physically onto the 3D lip when pressed
    val topOffset by animateDpAsState(
        targetValue = if (isPressed && enabled) lipDepth else 0.dp,
        label = "buttonPressOffset"
    )

    Box(
        modifier = modifier
            .height(height + lipDepth)
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
    ) {
        // Bottom 3D lip layer
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(height)
                .clip(CircleShape)
                .background(effectiveShadow)
        )

        // Top button face
        Row(
            modifier = Modifier
                .offset(y = topOffset)
                .fillMaxWidth()
                .height(height)
                .clip(CircleShape)
                .background(effectiveContainer)
                .then(
                    if (borderColor != null) {
                        Modifier.border(BorderStroke(1.5.dp, borderColor), CircleShape)
                    } else {
                        Modifier
                    }
                )
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = effectiveContent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = effectiveContent,
                maxLines = 1
            )
        }
    }
}

private fun darkenColor(color: Color, factor: Float): Color {
    return Color(
        red = (color.red * (1f - factor)).coerceIn(0f, 1f),
        green = (color.green * (1f - factor)).coerceIn(0f, 1f),
        blue = (color.blue * (1f - factor)).coerceIn(0f, 1f),
        alpha = color.alpha
    )
}