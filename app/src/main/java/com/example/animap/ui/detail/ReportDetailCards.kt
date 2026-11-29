package com.example.animap.ui.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.animap.ui.components.AniMapButton
import com.example.animap.ui.theme.AniMapTheme
import com.example.animap.ui.theme.BrandTeal
import com.example.animap.ui.theme.BrandTealDark
import com.example.animap.ui.theme.BrandTealDeep
import com.example.animap.ui.theme.BrandTealTint
import com.example.animap.ui.theme.Cream
import com.example.animap.ui.theme.ErrorRed
import com.example.animap.ui.theme.InkBrown
import com.example.animap.ui.theme.InkBrownSoft
import com.example.animap.ui.theme.OutlineSoft
import com.example.animap.ui.theme.Success
import com.example.animap.ui.theme.SuccessContainer
import com.example.animap.ui.theme.SurfaceLow
import com.example.animap.ui.theme.SurfaceMid
import com.example.animap.ui.theme.SurfaceWhite
import java.util.Locale

@Composable
internal fun VolunteerAssignedBanner(
    volunteerName: String,
    isCompleted: Boolean,
    statusLabel: String
) {
    val initials = volunteerName
        .split(" ")
        .take(2)
        .mapNotNull { it.firstOrNull()?.uppercase() }
        .joinToString("")

    Surface(
        color = BrandTealTint.copy(alpha = 0.55f),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, BrandTealDark.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(BrandTeal),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initials.ifEmpty { "VL" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = InkBrown
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isCompleted) {
                        "$volunteerName marked this report ${statusLabel.lowercase(Locale.US)}"
                    } else {
                        "$volunteerName is helping with this report"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = BrandTealDeep
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (isCompleted) {
                        "This rescue task has been completed."
                    } else {
                        "We'll notify you as progress updates happen."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = InkBrown
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ConditionDetailsCard(
    animal: String,
    condition: String,
    observations: List<String>,
    description: String
) {
    val badgeShape = RoundedCornerShape(6.dp)
    val allTags = remember(condition, observations) {
        buildList {
            if (condition.isNotBlank()) {
                add(condition.toTitleCase())
            }
            observations.forEach { obs ->
                val formatted = obs.toTitleCase()
                if (formatted !in this) add(formatted)
            }
        }
    }

    Surface(
        color = SurfaceWhite,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, OutlineSoft),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "CONDITION",
                style = MaterialTheme.typography.titleLarge,
                color = InkBrown
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val animalLabel = animal.toTitleCase()
                Surface(
                    color = InkBrown,
                    shape = badgeShape
                ) {
                    Text(
                        text = animalLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Cream,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                allTags.forEach { tag ->
                    val isSevere = tag.contains("Bleed", true) ||
                            tag.contains("Move", true) ||
                            tag.contains("Critical", true)
                    Surface(
                        color = if (isSevere) ErrorRed else SurfaceMid,
                        shape = badgeShape
                    ) {
                        Text(
                            text = tag,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isSevere) SurfaceWhite else InkBrown,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            if (description.isNotBlank()) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = InkBrown
                )
            }
        }
    }
}

@Composable
internal fun LocationPreviewCard(
    isUnlocked: Boolean,
    address: String,
    footerCaption: String,
    onNavigate: () -> Unit
) {
    Surface(
        color = SurfaceWhite,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, OutlineSoft),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isUnlocked) {
                Surface(
                    color = SuccessContainer,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LockOpen,
                            contentDescription = null,
                            tint = Success,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Exact Location Unlocked",
                            style = MaterialTheme.typography.labelMedium,
                            color = Success
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(116.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SurfaceLow),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val blockColor = Color(0xFFEBE0D0)
                    val parkColor = BrandTealTint
                    val gap = 10.dp.toPx()

                    drawRoundRect(
                        color = blockColor,
                        topLeft = Offset.Zero,
                        size = Size(size.width * 0.25f, size.height * 0.58f),
                        cornerRadius = CornerRadius(6.dp.toPx())
                    )
                    drawRoundRect(
                        color = blockColor,
                        topLeft = Offset(size.width * 0.25f + gap, 0f),
                        size = Size(size.width * 0.52f, size.height * 0.58f),
                        cornerRadius = CornerRadius(6.dp.toPx())
                    )
                    drawRoundRect(
                        color = blockColor,
                        topLeft = Offset(size.width * 0.77f + gap * 2, 0f),
                        size = Size(size.width * 0.22f, size.height * 0.58f),
                        cornerRadius = CornerRadius(6.dp.toPx())
                    )
                    drawRoundRect(
                        color = parkColor,
                        topLeft = Offset(0f, size.height * 0.58f + gap),
                        size = Size(size.width * 0.23f, size.height * 0.40f),
                        cornerRadius = CornerRadius(6.dp.toPx())
                    )
                    drawRoundRect(
                        color = blockColor,
                        topLeft = Offset(size.width * 0.25f + gap, size.height * 0.58f + gap),
                        size = Size(size.width * 0.52f, size.height * 0.40f),
                        cornerRadius = CornerRadius(6.dp.toPx())
                    )
                    drawRoundRect(
                        color = blockColor,
                        topLeft = Offset(size.width * 0.77f + gap * 2, size.height * 0.58f + gap),
                        size = Size(size.width * 0.22f, size.height * 0.40f),
                        cornerRadius = CornerRadius(6.dp.toPx())
                    )

                    if (!isUnlocked) {
                        val radius = size.minDimension * 0.36f
                        drawCircle(
                            color = BrandTeal.copy(alpha = 0.22f),
                            radius = radius,
                            center = center
                        )
                        drawCircle(
                            color = BrandTealDeep,
                            radius = radius,
                            center = center,
                            style = Stroke(
                                width = 2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                            )
                        )
                    }
                }

                if (isUnlocked) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = "Exact pin",
                        tint = ErrorRed,
                        modifier = Modifier
                            .size(44.dp)
                            .offset(y = (-8).dp)
                    )
                }
            }

            if (isUnlocked) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = address,
                        style = MaterialTheme.typography.titleSmall,
                        color = InkBrown,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    AniMapButton(
                        text = "Navigate",
                        onClick = onNavigate,
                        containerColor = BrandTeal,
                        contentColor = InkBrown,
                        leadingIcon = Icons.Rounded.NearMe,
                        height = 40.dp,
                        lipDepth = 3.dp,
                        modifier = Modifier.width(148.dp)
                    )
                }
            } else {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = InkBrownSoft,
                        modifier = Modifier
                            .size(16.dp)
                            .padding(top = 2.dp)
                    )
                    Text(
                        text = footerCaption,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = InkBrownSoft
                    )
                }
            }
        }
    }
}

@Composable
internal fun ProgressTimelineSection(steps: List<TimelineStep>) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "PROGRESS",
            style = MaterialTheme.typography.titleLarge,
            color = InkBrown
        )

        Column {
            steps.forEachIndexed { index, step ->
                val isLast = index == steps.lastIndex
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        when {
                            step.isCompleted -> {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(BrandTealDeep),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = SurfaceWhite,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            step.isCurrent -> {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(SurfaceWhite)
                                        .border(2.dp, BrandTealDark, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(BrandTealDeep)
                                    )
                                }
                            }
                            else -> {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(Cream)
                                        .border(1.5.dp, OutlineSoft, CircleShape)
                                )
                            }
                        }

                        if (!isLast) {
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .height(30.dp)
                                    .background(
                                        if (step.isCompleted) BrandTealDeep else OutlineSoft
                                    )
                            )
                        }
                    }

                    Column(modifier = Modifier.padding(top = 2.dp)) {
                        Text(
                            text = step.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (step.isCompleted || step.isCurrent) InkBrown else InkBrownSoft
                        )
                        Text(
                            text = step.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = InkBrownSoft
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "1. Volunteer Banner & Condition")
@Composable
private fun VolunteerAndConditionPreview() {
    AniMapTheme {
        Column(
            modifier = Modifier
                .background(Cream)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            VolunteerAssignedBanner(
                volunteerName = "Carlos Mendoza",
                isCompleted = false,
                statusLabel = "In progress"
            )
            VolunteerAssignedBanner(
                volunteerName = "Carlos Mendoza",
                isCompleted = true,
                statusLabel = "Fed"
            )
            ConditionDetailsCard(
                animal = "DOG",
                condition = "INJURED",
                observations = listOf("Bleeding", "Unable to move"),
                description = "Found near the market gate limping on front right paw."
            )
            ConditionDetailsCard(
                animal = "CAT",
                condition = "HUNGRY",
                observations = listOf("Shy"),
                description = ""
            )
        }
    }
}

@Preview(showBackground = true, name = "2. Location Preview Cards")
@Composable
private fun LocationPreviewCardsPreview() {
    AniMapTheme {
        Column(
            modifier = Modifier
                .background(Cream)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LocationPreviewCard(
                isUnlocked = false,
                address = "",
                footerCaption = "Approximate area only. The exact location unlocks when you claim this task.",
                onNavigate = {}
            )
            LocationPreviewCard(
                isUnlocked = true,
                address = "Rizal Avenue, near San Pablo City Plaza",
                footerCaption = "",
                onNavigate = {}
            )
        }
    }
}

@Preview(showBackground = true, name = "3. Progress Timeline")
@Composable
private fun ProgressTimelinePreview() {
    AniMapTheme {
        Column(
            modifier = Modifier
                .background(Cream)
                .padding(16.dp)
        ) {
            ProgressTimelineSection(
                steps = listOf(
                    TimelineStep(
                        title = "Reported by Maya",
                        subtitle = "25 min ago",
                        isCompleted = true,
                        isCurrent = false
                    ),
                    TimelineStep(
                        title = "Claimed by You",
                        subtitle = "10 min ago · en route",
                        isCompleted = false,
                        isCurrent = true
                    ),
                    TimelineStep(
                        title = "Outcome Logged",
                        subtitle = "Pending rescue update",
                        isCompleted = false,
                        isCurrent = false
                    )
                )
            )
        }
    }
}