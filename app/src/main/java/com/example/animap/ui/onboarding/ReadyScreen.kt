package com.example.animap.ui.onboarding

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.animap.ui.auth.Role
import com.example.animap.ui.components.AniMapButton
import com.example.animap.ui.components.OnboardingStepBar
import com.example.animap.ui.theme.AniMapTheme
import com.example.animap.ui.theme.BrandAmber
import com.example.animap.ui.theme.BrandOrange
import com.example.animap.ui.theme.BrandTeal
import com.example.animap.ui.theme.BrandTealTint
import com.example.animap.ui.theme.Cream
import com.example.animap.ui.theme.InkBrown
import com.example.animap.ui.theme.InkMuted
import com.example.animap.ui.theme.OutlineSoft
import com.example.animap.ui.theme.SurfaceWhite

private data class Tip(
    val icon: ImageVector,
    val tileColor: Color,
    val title: String,
    val body: String,
)

private fun tipsFor(role: Role): List<Tip> = when (role) {
    Role.VOLUNTEER -> listOf(
        Tip(
            icon = Icons.Outlined.Map,
            tileColor = BrandTeal,
            title = "Find cases near you",
            body = "Pins on the map show animals around you, most urgent first.",
        ),
        Tip(
            icon = Icons.Outlined.FavoriteBorder,
            tileColor = BrandAmber,
            title = "Claim a case",
            body = "Tap Claim so others know you're on it. You can release it any time.",
        ),
        Tip(
            icon = Icons.Outlined.Notifications,
            tileColor = BrandOrange,
            title = "Update as you go",
            body = "Mark en route, treated or rescued so reporters see progress.",
        ),
    )
    Role.REPORTER -> listOf(
        Tip(
            icon = Icons.Outlined.PhotoCamera,
            tileColor = BrandAmber,
            title = "Report in seconds",
            body = "Snap a photo, confirm the spot and send. No signal? It saves and sends later.",
        ),
        Tip(
            icon = Icons.Outlined.Map,
            tileColor = BrandTeal,
            title = "See what's nearby",
            body = "Pins on the map show animals around you by urgency.",
        ),
        Tip(
            icon = Icons.Outlined.Notifications,
            tileColor = BrandOrange,
            title = "Follow your reports",
            body = "Get updates as volunteers claim and respond.",
        ),
    )
}

@Composable
fun ReadyScreen(
    role: Role,
    onStart: () -> Unit,
) {
    val tips = remember(role) { tipsFor(role) }
    val subtitle = if (role == Role.VOLUNTEER) {
        "Thanks for stepping up. Animals nearby need people like you."
    } else {
        "Thanks for joining. When you spot an animal in need, help is one tap away."
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            OnboardingStepBar(activeStep = 2)
            Spacer(Modifier.height(24.dp))

            var shown by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) { shown = true }
            AnimatedVisibility(
                visible = shown,
                enter = fadeIn() + scaleIn(initialScale = 0.85f),
            ) {
                Hero()
            }

            Spacer(Modifier.height(16.dp))
            Text(
                text = "You're all set!",
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.ExtraBold,
                color = InkBrown,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = InkMuted,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))

            tips.forEach { tip ->
                TipRow(tip)
                Spacer(Modifier.height(12.dp))
            }
        }

        Column(Modifier.padding(horizontal = 16.dp, vertical = 16.dp)) {
            AniMapButton(
                text = "Let's go!",
                containerColor = BrandTeal,
                height = 54.dp,
                onClick = onStart,
            )
        }
    }
}

@Composable
private fun Hero() {
    val transition = rememberInfiniteTransition(label = "pulse")
    val ringScale by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "ringScale",
    )
    val ringAlpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "ringAlpha",
    )

    Box(
        modifier = Modifier.size(232.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Radar-style pulse
        Box(
            modifier = Modifier
                .size(150.dp)
                .graphicsLayer {
                    scaleX = ringScale
                    scaleY = ringScale
                    alpha = ringAlpha
                }
                .clip(CircleShape)
                .background(BrandTeal)
        )
        Box(
            modifier = Modifier
                .size(176.dp)
                .clip(CircleShape)
                .background(BrandTealTint)
        )
        Box(
            modifier = Modifier
                .size(124.dp)
                .clip(CircleShape)
                .background(BrandTeal),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Pets,
                contentDescription = null,
                tint = InkBrown,
                modifier = Modifier.size(64.dp),
            )
        }

        FloatingBadge(
            icon = Icons.Outlined.Notifications,
            color = BrandOrange,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = (-8).dp, y = 16.dp),
        )
        FloatingBadge(
            icon = Icons.Outlined.LocationOn,
            color = BrandAmber,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = 8.dp, y = (-16).dp),
        )
    }
}

@Composable
private fun FloatingBadge(
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(color)
            .border(BorderStroke(3.dp, Cream), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = InkBrown,
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
private fun TipRow(tip: Tip) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(SurfaceWhite)
            .border(BorderStroke(1.dp, OutlineSoft), shape)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tip.tileColor),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = tip.icon,
                contentDescription = null,
                tint = InkBrown,
                modifier = Modifier.size(22.dp),
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = tip.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = InkBrown,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = tip.body,
                style = MaterialTheme.typography.bodyMedium,
                color = InkMuted,
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 880)
@Composable
private fun ReadyReporterPreview() {
    AniMapTheme {
        ReadyScreen(role = Role.REPORTER, onStart = {})
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 880)
@Composable
private fun ReadyVolunteerPreview() {
    AniMapTheme {
        ReadyScreen(role = Role.VOLUNTEER, onStart = {})
    }
}