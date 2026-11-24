package com.example.animap.ui.report.flow

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.animap.data.outbox.AnimalKind
import com.example.animap.data.outbox.Condition
import com.example.animap.data.outbox.Factor
import com.example.animap.data.outbox.Severity
import com.example.animap.ui.theme.BrandOrange
import com.example.animap.ui.theme.InkBrown
import com.example.animap.ui.theme.InkBrownSoft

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
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        FieldLabel("Animal")
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AnimalKind.entries.forEach { a ->
                AnimalCard(a.label, state.animal == a, { onAnimal(a) }, Modifier.weight(1f))
            }
        }

        Spacer(Modifier.height(16.dp))
        FieldLabel("Condition")
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(SegmentTrack)
                .padding(4.dp)
                .selectableGroup(),
        ) {
            Condition.entries.forEach { c ->
                val selected = c == state.condition
                Box(
                    Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (selected) Color.White else Color.Transparent)
                        .selectable(selected = selected, role = Role.RadioButton, onClick = { onCondition(c) }),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(c.label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = InkBrown)
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        FieldLabel("What do you see? Check all that apply")
        Factor.entries.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { f -> FactorItem(f.label, f in state.factors, { onFactor(f) }, Modifier.weight(1f)) }
            }
        }

        Spacer(Modifier.height(8.dp))
        SeverityCard(state, onChange = { showSeverityDialog = true })
        Spacer(Modifier.height(16.dp))
    }

    if (showSeverityDialog) {
        AlertDialog(
            onDismissRequest = { showSeverityDialog = false },
            containerColor = Color.White,
            title = { Text("Change severity", fontWeight = FontWeight.Bold, color = InkBrown) },
            text = {
                Column(Modifier.selectableGroup()) {
                    listOf(
                        Severity.CRITICAL to "Needs help right now",
                        Severity.HIGH to "Needs help soon",
                        Severity.MEDIUM to "Can wait a little",
                        Severity.LOW to "Not urgent",
                    ).forEach { (sev, hint) ->
                        val selected = sev == state.severity
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .selectable(selected = selected, role = Role.RadioButton, onClick = { onSeverity(sev) }),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            RadioButton(selected = selected, onClick = null, colors = RadioButtonDefaults.colors(selectedColor = BrandOrange))
                            Column {
                                Text(sev.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = InkBrown)
                                Text(hint, style = MaterialTheme.typography.bodySmall, color = InkBrownSoft)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSeverityDialog = false }) { Text("Done", color = InkBrown, fontWeight = FontWeight.Bold) } },
            dismissButton = {
                if (state.severityOverride != null) {
                    TextButton(onClick = { onSeverity(null) }) { Text("Use suggestion", color = LinkOrange, fontWeight = FontWeight.Bold) }
                }
            },
        )
    }
}

@Composable
private fun AnimalCard(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier
            .heightIn(min = 84.dp)
            .clip(shape)
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.White)
            .border(if (selected) 2.dp else 1.5.dp, if (selected) BrandOrange else MaterialTheme.colorScheme.outlineVariant, shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(Icons.Outlined.Pets, contentDescription = null, tint = InkBrown, modifier = Modifier.size(28.dp))
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = InkBrown)
    }
}

@Composable
private fun FactorItem(label: String, checked: Boolean, onToggle: () -> Unit, modifier: Modifier) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier
            .heightIn(min = 56.dp)
            .clip(shape)
            .background(if (checked) MaterialTheme.colorScheme.primaryContainer else Color.White)
            .border(if (checked) 2.dp else 1.5.dp, if (checked) BrandOrange else MaterialTheme.colorScheme.outlineVariant, shape)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = { onToggle() })
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier
                .size(24.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(if (checked) InkBrown else Color.Transparent)
                .border(2.dp, InkBrown, RoundedCornerShape(7.dp)),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) Icon(Icons.Outlined.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
        }
        Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = InkBrown)
    }
}

@Composable
private fun SeverityCard(state: ReportFlowState, onChange: () -> Unit) {
    val severity = state.severity
    val palette = severityPalette(severity)
    val changed = state.severityOverride != null
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(palette.container).padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Outlined.Warning, contentDescription = null, tint = palette.headline, modifier = Modifier.size(24.dp))
            Text(
                if (changed) "Severity: ${severity.label}" else "Suggested severity: ${severity.label}",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = palette.headline,
            )
            LinkButton("Change", onChange)
        }
        Text(
            if (changed) "You changed this from ${state.suggestion.severity.label}. Volunteers will see ${severity.label}."
            else state.suggestion.summary,
            style = MaterialTheme.typography.bodyMedium, color = InkBrown,
            modifier = Modifier.padding(bottom = 8.dp),
        )
    }
}