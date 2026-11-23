package com.example.animap.ui.onboarding

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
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
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material3.Icon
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
import androidx.compose.ui.unit.sp
import com.example.animap.ui.auth.Role

private data class Tip(val icon: ImageVector, val tile: Color, val title: String, val body: String)

private fun tipsFor(role: Role): List<Tip> = when (role) {
    Role.VOLUNTEER -> listOf(
        Tip(Icons.Outlined.Map, OnbColors.Teal, "Find cases near you",
            "Pins on the map show animals around you, most urgent first."),
        Tip(Icons.Outlined.FavoriteBorder, OnbColors.Amber, "Claim a case",
            "Tap Claim so others know you're on it. You can release it any time."),
        Tip(Icons.Outlined.Notifications, OnbColors.Orange, "Update as you go",
            "Mark en route, treated or rescued so reporters see progress."),
    )
    Role.REPORTER -> listOf(
        Tip(Icons.Outlined.PhotoCamera, OnbColors.Amber, "Report in seconds",
            "Snap a photo, confirm the spot and send. No signal? It saves and sends later."),
        Tip(Icons.Outlined.Map, OnbColors.Teal, "See what's nearby",
            "Pins on the map show animals around you by urgency."),
        Tip(Icons.Outlined.Notifications, OnbColors.Orange, "Follow your reports",
            "Get updates as volunteers claim and respond."),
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
        Modifier
            .fillMaxSize()
            .background(OnbColors.Cream)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            StepBar(activeStep = 2)
            Spacer(Modifier.height(24.dp))

            var shown by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) { shown = true }
            AnimatedVisibility(shown, enter = fadeIn() + scaleIn(initialScale = 0.85f)) { Hero() }

            Spacer(Modifier.height(16.dp))
            Text(
                "You're all set!",
                modifier = Modifier.semantics { heading() },
                color = OnbColors.Ink, fontSize = 32.sp, lineHeight = 38.sp,
                fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                subtitle,
                color = OnbColors.Muted, fontSize = 16.sp, lineHeight = 23.sp, textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))

            tips.forEach { tip ->
                TipRow(tip)
                Spacer(Modifier.height(12.dp))
            }
        }

        Column(Modifier.padding(horizontal = 16.dp, vertical = 16.dp)) {
            ChunkyButton("Let's go!", OnbColors.Teal, OnbColors.TealDark, onClick = onStart)
        }
    }
}

@Composable
private fun Hero() {
    val transition = rememberInfiniteTransition(label = "pulse")
    val ringScale by transition.animateFloat(
        initialValue = 1f, targetValue = 1.5f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearOutSlowInEasing), RepeatMode.Restart),
        label = "ringScale",
    )
    val ringAlpha by transition.animateFloat(
        initialValue = 0.35f, targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearOutSlowInEasing), RepeatMode.Restart),
        label = "ringAlpha",
    )

    Box(Modifier.size(232.dp), contentAlignment = Alignment.Center) {
        // Radar-style pulse
        Box(
            Modifier
                .size(150.dp)
                .graphicsLayer { scaleX = ringScale; scaleY = ringScale; alpha = ringAlpha }
                .clip(CircleShape)
                .background(OnbColors.Teal)
        )
        Box(Modifier.size(176.dp).clip(CircleShape).background(OnbColors.TealTint))
        Box(
            Modifier.size(124.dp).clip(CircleShape).background(OnbColors.Teal),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Outlined.Pets, contentDescription = null, tint = OnbColors.Ink, modifier = Modifier.size(64.dp)) }

        FloatingBadge(Icons.Outlined.Notifications, OnbColors.Orange, Modifier.align(Alignment.TopEnd).offset(x = (-8).dp, y = 16.dp))
        FloatingBadge(Icons.Outlined.LocationOn, OnbColors.Amber, Modifier.align(Alignment.BottomStart).offset(x = 8.dp, y = (-16).dp))
    }
}

@Composable
private fun FloatingBadge(icon: ImageVector, color: Color, modifier: Modifier) {
    Box(
        modifier.size(48.dp).clip(CircleShape).background(color).border(3.dp, OnbColors.Cream, CircleShape),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, contentDescription = null, tint = OnbColors.Ink, modifier = Modifier.size(24.dp)) }
}

@Composable
private fun TipRow(tip: Tip) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color.White)
            .border(1.dp, OnbColors.SandBorder, shape)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(tip.tile),
            contentAlignment = Alignment.Center,
        ) { Icon(tip.icon, contentDescription = null, tint = OnbColors.Ink, modifier = Modifier.size(22.dp)) }
        Column(Modifier.weight(1f)) {
            Text(tip.title, color = OnbColors.Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(2.dp))
            Text(tip.body, color = OnbColors.Muted, fontSize = 14.sp, lineHeight = 20.sp)
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 880)
@Composable
private fun ReadyReporterPreview() = ReadyScreen(role = Role.REPORTER, onStart = {})

@Preview(showBackground = true, widthDp = 412, heightDp = 880)
@Composable
private fun ReadyVolunteerPreview() = ReadyScreen(role = Role.VOLUNTEER, onStart = {})