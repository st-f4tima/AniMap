package com.example.animap.ui.report.flow

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.animap.R
import com.example.animap.data.outbox.AnimalKind
import com.example.animap.data.outbox.Condition
import com.example.animap.ui.theme.AniMapTheme
import com.example.animap.ui.theme.BrandOrange
import com.example.animap.ui.theme.BrandSand
import com.example.animap.ui.theme.Cream
import com.example.animap.ui.theme.InkBrown
import com.example.animap.ui.theme.InkBrownSoft
import com.example.animap.ui.theme.InkMuted
import java.util.Locale

@Composable
internal fun ReviewStep(
    state: ReportFlowState,
    onDescription: (String) -> Unit,
    onShareName: (Boolean) -> Unit,
    onEditCondition: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val palette = severityPalette(state.severity)
    val photoFile = state.photo?.file

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        FlowCard {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "OPTIONAL BUT RECOMMENDED",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp,
                    color = InkMuted,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "DESCRIPTION",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = InkBrown,
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = state.description,
                onValueChange = onDescription,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 128.dp),
                minLines = 3,
                shape = RoundedCornerShape(24.dp),
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = InkBrown,
                ),
                placeholder = {
                    Text(
                        "Anything that helps a volunteer find or approach the animal",
                        color = InkBrownSoft.copy(alpha = 0.6f),
                    )
                },
                supportingText = {
                    Text(
                        "${state.description.length} / 300",
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.End,
                        color = InkBrownSoft,
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedBorderColor = BrandOrange,
                    unfocusedBorderColor = colors.outlineVariant,
                    cursorColor = BrandOrange,
                ),
            )
        }

        Spacer(Modifier.height(12.dp))

        FlowCard {
            Text(
                text = "REVIEW",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = InkBrown,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (photoFile != null) {
                    PhotoThumb(
                        file = photoFile,
                        animal = state.animal,
                        injured = state.condition == Condition.INJURED,
                        background = palette.container,
                        modifier = Modifier
                            .size(68.dp)
                            .clip(RoundedCornerShape(16.dp)),
                    )
                } else {
                    val thumbShape = RoundedCornerShape(16.dp)
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(thumbShape)
                            .background(palette.container)
                            .border(1.dp, palette.headline.copy(alpha = 0.25f), thumbShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(id = animalIconRes(state.animal)),
                            contentDescription = state.animal.label,
                            contentScale = ContentScale.Fit,
                            colorFilter = ColorFilter.tint(palette.headline),
                            modifier = Modifier.size(42.dp),
                        )
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "${state.animal.label} · ${state.condition.label}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = InkBrown,
                    )
                    SeverityPill(state.severity)
                }
                LinkButton("Edit", onEditCondition)
            }

            HorizontalDivider(Modifier.padding(vertical = 12.dp), color = colors.outlineVariant)

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = InkBrown, modifier = Modifier.size(32.dp))
                Column {
                    Text(
                        state.addressNote.ifBlank {
                            String.format(Locale.US, "Pinned at %.4f, %.4f", state.pin.latitude, state.pin.longitude)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = InkBrown,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text("Public map shows an approximate area", style = MaterialTheme.typography.bodySmall, color = InkBrownSoft)
                }
            }

            HorizontalDivider(Modifier.padding(vertical = 12.dp), color = colors.outlineVariant)

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Person, contentDescription = null, tint = InkBrown, modifier = Modifier.size(32.dp))
                Text(
                    "Share my first name with the volunteer",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = InkBrown,
                )
                Switch(
                    checked = state.shareFirstName,
                    onCheckedChange = onShareName,
                    colors = SwitchDefaults.colors(
                        checkedTrackColor = Color(0xFF1F6A66),
                        checkedThumbColor = Color.White,
                        uncheckedTrackColor = Color(0xFFF1E4D4),
                        uncheckedThumbColor = colors.outline,
                        uncheckedBorderColor = colors.outline,
                    ),
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(BrandSand.copy(alpha = 0.45f))
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.WifiOff, contentDescription = null, tint = InkBrownSoft, modifier = Modifier.size(28.dp))
            Text(
                if (state.online) "No signal? We'll save the report on your phone and send it as soon as you're connected."
                else "You're offline. We'll save the report on your phone and send it as soon as you're connected.",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = InkBrownSoft,
            )
        }

        if (state.error != null) {
            Spacer(Modifier.height(12.dp))
            Text(state.error, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = colors.error)
        }
        Spacer(Modifier.height(16.dp))
    }
}

private fun animalIconRes(kind: AnimalKind): Int = when (kind.name.uppercase(Locale.US)) {
    "CAT" -> R.drawable.ic_animal_cat
    "DOG" -> R.drawable.ic_animal_dog
    "BIRD" -> R.drawable.ic_animal_bird
    else -> R.drawable.ic_animal_other
}

@Preview(showBackground = true, name = "1. Review Step - Default")
@Composable
private fun ReviewStepPreview() {
    AniMapTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Cream)
                .padding(top = 12.dp),
        ) {
            ReviewStep(
                state = ReportFlowState(
                    animal = AnimalKind.DOG,
                    condition = Condition.INJURED,
                    description = "Limping near the corner gate, friendly when approached slowly.",
                    addressNote = "P. Burgos St, Poblacion, Batangas City",
                    shareFirstName = true,
                    online = true,
                ),
                onDescription = {},
                onShareName = {},
                onEditCondition = {},
            )
        }
    }
}

@Preview(showBackground = true, name = "2. Review Step - Offline & Error")
@Composable
private fun ReviewStepOfflineErrorPreview() {
    AniMapTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Cream)
                .padding(top = 12.dp),
        ) {
            ReviewStep(
                state = ReportFlowState(
                    animal = AnimalKind.CAT,
                    condition = Condition.INJURED,
                    description = "",
                    addressNote = "",
                    shareFirstName = false,
                    online = false,
                    error = "Could not upload report. Saved to outbox.",
                ),
                onDescription = {},
                onShareName = {},
                onEditCondition = {},
            )
        }
    }
}