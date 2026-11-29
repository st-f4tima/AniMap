package com.example.animap.ui.report.flow

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.animap.R
import com.example.animap.data.outbox.AnimalKind
import com.example.animap.data.outbox.Condition
import com.example.animap.data.outbox.Factor
import com.example.animap.data.outbox.Severity
import com.example.animap.ui.theme.AniMapTheme
import com.example.animap.ui.theme.BrandAmber
import com.example.animap.ui.theme.BrandOrange
import com.example.animap.ui.theme.BrandSand
import com.example.animap.ui.theme.BrandTealDeep
import com.example.animap.ui.theme.BrandTealTint
import com.example.animap.ui.theme.Cream
import com.example.animap.ui.theme.ErrorRed
import com.example.animap.ui.theme.InkBrown
import com.example.animap.ui.theme.InkBrownSoft
import com.example.animap.ui.theme.InkMuted
import com.example.animap.ui.theme.OutlineSoft
import com.example.animap.ui.theme.SurfaceLow
import com.example.animap.ui.theme.SurfaceMid
import com.example.animap.ui.theme.SurfaceWhite
import java.util.Locale

@Composable
internal fun ConditionStep(
    state: ReportFlowState,
    onAnimal: (AnimalKind) -> Unit,
    onCondition: (Condition) -> Unit,
    onFactor: (Factor) -> Unit,
    onSeverity: (Severity?) -> Unit,
) {
    var showSeverityDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 1. Animal Selection Card
        SectionCard(
            eyebrow = "SELECT ONE",
            title = "Animal",
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AnimalKind.entries.forEach { kind ->
                    AnimalCard(
                        kind = kind,
                        selected = state.animal == kind,
                        onClick = { onAnimal(kind) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // 2. Condition Selection Card
        SectionCard(
            eyebrow = "CURRENT STATE",
            title = "Condition",
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(SurfaceLow)
                    .border(1.dp, OutlineSoft, RoundedCornerShape(12.dp))
                    .padding(4.dp)
                    .selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Condition.entries.forEach { c ->
                    val selected = c == state.condition
                    val tabShape = RoundedCornerShape(9.dp)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 33.dp)
                            .clip(tabShape)
                            .background(if (selected) BrandTealTint else Color.Transparent)
                            .then(
                                if (selected) {
                                    Modifier.border(1.5.dp, BrandTealDeep, tabShape)
                                } else {
                                    Modifier
                                }
                            )
                            .selectable(
                                selected = selected,
                                role = Role.RadioButton,
                                onClick = { onCondition(c) },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = c.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                            color = if (selected) BrandTealDeep else InkBrownSoft,
                        )
                    }
                }
            }
        }

        // 3. Observations Card
        SectionCard(
            eyebrow = "CHECK ALL THAT APPLY",
            title = "What do you see?",
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Factor.entries.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        pair.forEach { f ->
                            FactorItem(
                                label = f.label,
                                checked = f in state.factors,
                                onToggle = { onFactor(f) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        // 4. Severity Card
        SeverityCard(state = state, onChange = { showSeverityDialog = true })

        Spacer(Modifier.height(8.dp))
    }

    if (showSeverityDialog) {
        AlertDialog(
            onDismissRequest = { showSeverityDialog = false },
            containerColor = SurfaceWhite,
            shape = RoundedCornerShape(20.dp),
            title = {
                Text(
                    text = "Change severity",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = InkBrown,
                )
            },
            text = {
                Column(
                    modifier = Modifier.selectableGroup(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        Severity.CRITICAL to "Needs help right now",
                        Severity.HIGH to "Needs help soon",
                        Severity.MEDIUM to "Can wait a little",
                        Severity.LOW to "Not urgent",
                    ).forEach { (sev, hint) ->
                        val selected = sev == state.severity
                        val itemShape = RoundedCornerShape(12.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .clip(itemShape)
                                .background(if (selected) BrandTealTint else SurfaceLow)
                                .border(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) BrandTealDeep else OutlineSoft,
                                    shape = itemShape,
                                )
                                .selectable(
                                    selected = selected,
                                    role = Role.RadioButton,
                                    onClick = { onSeverity(sev) },
                                )
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = null,
                                colors = RadioButtonDefaults.colors(selectedColor = BrandTealDeep),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                SeverityBadge(severity = sev)
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = hint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkBrownSoft,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSeverityDialog = false }) {
                    Text("Done", color = InkBrown, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                if (state.severityOverride != null) {
                    TextButton(onClick = { onSeverity(null) }) {
                        Text("Use suggestion", color = BrandTealDeep, fontWeight = FontWeight.Bold)
                    }
                }
            },
        )
    }
}

@Composable
private fun SectionCard(
    title: String,
    eyebrow: String? = null,
    content: @Composable () -> Unit,
) {
    Surface(
        color = SurfaceWhite,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, OutlineSoft),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (eyebrow != null) {
                    Text(
                        text = eyebrow,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        color = InkMuted,
                        textAlign = TextAlign.Center,
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = InkBrown,
                    textAlign = TextAlign.Center,
                )
            }
            content()
        }
    }
}

@Composable
private fun AnimalCard(
    kind: AnimalKind,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardShape = RoundedCornerShape(14.dp)
    val iconRes = when (kind.name.uppercase(Locale.US)) {
        "CAT" -> R.drawable.ic_animal_cat
        "DOG" -> R.drawable.ic_animal_dog
        "BIRD" -> R.drawable.ic_animal_bird
        else -> R.drawable.ic_animal_other
    }
    val iconTint = if (selected) BrandTealDeep else InkBrown

    Column(
        modifier = modifier
            .heightIn(min = 104.dp)
            .clip(cardShape)
            .background(if (selected) BrandTealTint else SurfaceLow)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) BrandTealDeep else OutlineSoft,
                shape = cardShape,
            )
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(if (selected) SurfaceWhite else SurfaceMid)
                .border(
                    width = 1.dp,
                    color = if (selected) BrandTealDeep.copy(alpha = 0.25f) else OutlineSoft,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(id = iconRes),
                contentDescription = kind.label,
                contentScale = ContentScale.Fit,
                colorFilter = ColorFilter.tint(iconTint),
                modifier = Modifier.size(38.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = kind.label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold,
            color = if (selected) BrandTealDeep else InkBrown,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun FactorItem(
    label: String,
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(12.dp)
    val checkboxShape = RoundedCornerShape(6.dp)

    Row(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(shape)
            .background(if (checked) BrandTealTint else SurfaceLow)
            .border(
                width = if (checked) 1.5.dp else 1.dp,
                color = if (checked) BrandTealDeep else OutlineSoft,
                shape = shape,
            )
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = { onToggle() })
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(checkboxShape)
                .background(if (checked) BrandTealDeep else SurfaceWhite)
                .border(
                    width = 1.5.dp,
                    color = if (checked) BrandTealDeep else OutlineSoft,
                    shape = checkboxShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = SurfaceWhite,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = if (checked) BrandTealDeep else InkBrown,
        )
    }
}

@Composable
private fun SeverityCard(state: ReportFlowState, onChange: () -> Unit) {
    val severity = state.severity
    val palette = severityPalette(severity)
    val changed = state.severityOverride != null
    val cardShape = RoundedCornerShape(18.dp)
    val tagShape = RoundedCornerShape(6.dp)

    Surface(
        color = palette.container,
        shape = cardShape,
        border = BorderStroke(1.dp, palette.headline.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Tier 1 & 2: Left-aligned eyebrow above, Change button in line with severity title
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = if (changed) "CUSTOM SEVERITY" else "SUGGESTED SEVERITY",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp,
                    color = palette.headline,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = palette.headline,
                            modifier = Modifier.size(30.dp),
                        )
                        Text(
                            text = severity.label,
                            style = MaterialTheme.typography.headlineLarge.copy(lineHeight = 34.sp),
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.headline,
                        )
                        Box(
                            modifier = Modifier
                                .clip(tagShape)
                                .background(palette.headline.copy(alpha = 0.14f))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = if (changed) "Edited" else "Auto",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = palette.headline,
                            )
                        }
                    }
                    LinkButton("Change", onChange)
                }
            }

            HorizontalDivider(
                thickness = 1.dp,
                color = palette.headline.copy(alpha = 0.15f),
            )

            // Tier 3: Supporting explanation
            Text(
                text = if (changed) {
                    "Changed from ${state.suggestion.severity.label}. Volunteers will see ${severity.label}."
                } else {
                    state.suggestion.summary
                },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = InkBrown,
            )
        }
    }
}

@Composable
private fun SeverityBadge(severity: Severity) {
    val badgeShape = RoundedCornerShape(6.dp)
    val (badgeBg, badgeText) = when (severity) {
        Severity.CRITICAL -> ErrorRed to SurfaceWhite
        Severity.HIGH -> BrandOrange to SurfaceWhite
        Severity.MEDIUM -> BrandSand to InkBrown
        Severity.LOW -> BrandAmber to InkBrown
    }

    Box(
        modifier = Modifier
            .clip(badgeShape)
            .background(badgeBg)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text = severity.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = badgeText,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ConditionStepPreview() {
    AniMapTheme {
        Box(Modifier.background(Cream)) {
            ConditionStep(
                state = ReportFlowState(
                    animal = AnimalKind.CAT,
                    condition = Condition.INJURED,
                    factors = setOf(Factor.entries.first()),
                ),
                onAnimal = {},
                onCondition = {},
                onFactor = {},
                onSeverity = {},
            )
        }
    }
}