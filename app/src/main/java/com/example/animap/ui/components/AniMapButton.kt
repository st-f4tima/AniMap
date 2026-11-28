package com.example.animap.ui.components

import android.os.SystemClock
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.animap.ui.theme.BrandAmber
import com.example.animap.ui.theme.BrandAmberDark
import com.example.animap.ui.theme.BrandOrange
import com.example.animap.ui.theme.BrandOrangeDark
import com.example.animap.ui.theme.BrandSand
import com.example.animap.ui.theme.BrandSandDark
import com.example.animap.ui.theme.BrandTeal
import com.example.animap.ui.theme.BrandTealDark
import com.example.animap.ui.theme.InkBrown
import com.example.animap.ui.theme.OutlineSoft
import com.example.animap.ui.theme.SurfaceHigh
import kotlinx.coroutines.delay

@Composable
fun AniMapButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = BrandTeal,
    shadowColor: Color = defaultLipColor(containerColor),
    contentColor: Color = InkBrown,
    borderColor: Color? = shadowColor,
    leadingIcon: ImageVector? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    fullWidth: Boolean = true,
    height: Dp = 52.dp,
    lipDepth: Dp = 4.dp,
    textStyle: TextStyle = MaterialTheme.typography.titleMedium
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isInteractive = enabled && !loading
    val haptics = LocalHapticFeedback.current

    var visuallyPressed by remember { mutableStateOf(false) }
    var pressStartedAt by remember { mutableLongStateOf(0L) }

    LaunchedEffect(isPressed, isInteractive) {
        if (!isInteractive) {
            visuallyPressed = false
        } else if (isPressed) {
            pressStartedAt = SystemClock.uptimeMillis()
            if (!visuallyPressed) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            visuallyPressed = true
        } else if (visuallyPressed) {
            val remaining = 95L - (SystemClock.uptimeMillis() - pressStartedAt)
            if (remaining > 0L) delay(remaining)
            visuallyPressed = false
        }
    }

    val effectiveContainer = if (enabled) containerColor else SurfaceHigh
    val effectiveShadow = if (enabled) shadowColor else BrandSandDark
    val effectiveBorder = if (enabled) borderColor else BrandSandDark
    val effectiveContent = if (enabled) contentColor else InkBrown.copy(alpha = 0.55f)
    val widthModifier = if (fullWidth) Modifier.fillMaxWidth() else Modifier

    val topOffset by animateDpAsState(
        targetValue = if (visuallyPressed) lipDepth else 0.dp,
        animationSpec = if (visuallyPressed) {
            tween(durationMillis = 55, easing = FastOutSlowInEasing)
        } else {
            spring(
                dampingRatio = 0.78f,
                stiffness = 650f
            )
        },
        label = "buttonPressOffset"
    )

    Box(
        modifier = modifier
            .then(widthModifier)
            .height(height + lipDepth)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = isInteractive,
                onClick = onClick
            )
    ) {
        // Bottom 3D lip layer
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(top = lipDepth)
                .clip(CircleShape)
                .background(effectiveShadow)
        )

        // Top button face
        Row(
            modifier = Modifier
                .graphicsLayer { translationY = topOffset.toPx() }
                .then(widthModifier)
                .height(height)
                .clip(CircleShape)
                .background(effectiveContainer)
                .then(
                    if (effectiveBorder != null) {
                        Modifier.border(BorderStroke(2.dp, effectiveBorder), CircleShape)
                    } else {
                        Modifier
                    }
                )
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = effectiveContent,
                    strokeWidth = 2.5.dp
                )
            } else {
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
                    style = textStyle,
                    fontWeight = FontWeight.ExtraBold,
                    color = effectiveContent,
                    maxLines = 1
                )
            }
        }
    }
}

private fun defaultLipColor(containerColor: Color): Color = when {
    containerColor == BrandTeal -> BrandTealDark
    containerColor == BrandSand -> BrandSandDark
    containerColor == BrandOrange -> BrandOrangeDark
    containerColor == BrandAmber -> BrandAmberDark
    containerColor.luminance() > 0.85f -> OutlineSoft
    else -> lerp(containerColor, InkBrown, 0.24f)
}