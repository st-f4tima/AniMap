package com.example.animap.ui.report.flow

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Warning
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.animap.data.outbox.Condition
import com.example.animap.data.outbox.PendingReport
import com.example.animap.data.outbox.SyncState
import com.example.animap.ui.theme.BrandSand
import com.example.animap.ui.theme.BrandYellow
import com.example.animap.ui.theme.InkBrown
import com.example.animap.ui.theme.InkBrownSoft

private enum class Phase { QUEUED, SENDING, SENT, FAILED }

@Composable
internal fun ReportSavedScreen(
    vm: ReportFlowViewModel,
    reportId: String,
    online: Boolean,
    onViewTasks: () -> Unit,
    onReportAnother: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val report by remember(reportId) { vm.observeReport(reportId) }.collectAsStateWithLifecycle(initialValue = null)
    BackHandler(onBack = onClose)

    val r = report
    if (r == null) {
        Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
        return
    }

    val phase = when {
        r.state == SyncState.SYNCED -> Phase.SENT
        r.state == SyncState.FAILED -> Phase.FAILED
        online -> Phase.SENDING
        else -> Phase.QUEUED
    }
    val (title, body) = when (phase) {
        Phase.QUEUED -> "Saved. Will sync." to "You're offline, so your report is safe on this phone. We'll send it the moment you're connected. You can close the app."
        Phase.SENDING -> "Sending…" to "Hang tight. We're sending your report to nearby volunteers."
        Phase.SENT -> "Report sent!" to "Nearby volunteers can see it now. Follow updates in My Tasks."
        Phase.FAILED -> "Saved. Couldn't send yet." to "Your report is safe on this phone. We'll keep trying, or you can retry now."
    }
    val photo = remember(r.photoFileName) { vm.photoOf(r) }
    val injured = r.condition == Condition.INJURED

    Column(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        // Avatar with status badge
        Box(Modifier.size(200.dp)) {
            Box(Modifier.fillMaxSize().clip(CircleShape).background(Color(0xFFFCE9B8)).padding(8.dp)) {
                PhotoThumb(
                    file = photo, animal = r.animal, injured = injured,
                    background = severityPalette(r.severity).container,
                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                )
            }
            val badgeColor = when (phase) { Phase.SENT -> Color(0xFF2E7D4F); Phase.FAILED -> MaterialTheme.colorScheme.error; else -> BrandYellow }
            val badgeIcon = when (phase) { Phase.SENT -> Icons.Outlined.Check; Phase.FAILED -> Icons.Outlined.Warning; else -> Icons.Outlined.Sync }
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = (-2).dp, y = (-10).dp)
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(badgeColor)
                    .border(4.dp, MaterialTheme.colorScheme.background, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(badgeIcon, contentDescription = null, tint = if (phase == Phase.SENT || phase == Phase.FAILED) Color.White else InkBrown, modifier = Modifier.size(28.dp))
            }
        }

        Spacer(Modifier.height(20.dp))
        Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = InkBrown, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(body, style = MaterialTheme.typography.bodyLarge, color = InkBrownSoft, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 8.dp))
        Spacer(Modifier.height(20.dp))

        FlowCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PhotoThumb(
                    file = photo, animal = r.animal, injured = injured,
                    background = severityPalette(r.severity).container,
                    modifier = Modifier.size(56.dp).clip(RoundedCornerShape(14.dp)),
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        "${r.condition.label} ${r.animal.label.lowercase()} · ${r.severity.label}",
                        style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = InkBrown,
                    )
                    Text(metaLine(r, phase), style = MaterialTheme.typography.bodySmall, color = InkBrownSoft)
                    if (phase == Phase.SENT) {
                        Text(
                            "Server ID: #${r.id.take(8).uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E6B3E),
                        )
                    } else if (phase == Phase.FAILED && !r.lastError.isNullOrBlank()) {
                        Text(
                            r.lastError,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                StatusPill(phase)
            }
        }

        Spacer(Modifier.height(16.dp))
        ChunkyButton("View in My Tasks", onViewTasks, Modifier.fillMaxWidth())

        when (phase) {
            Phase.SENT -> Unit
            Phase.FAILED -> {
                Spacer(Modifier.height(12.dp))
                ChunkyButton("Retry now", { vm.retry(r.id) }, Modifier.fillMaxWidth(), color = BrandSand, edge = SandEdge, icon = Icons.Outlined.Sync, enabled = online)
            }
            else -> {
                Spacer(Modifier.height(12.dp))
                ChunkyButton(
                    text = if (online) "Sync now" else "Sync now (offline)",
                    onClick = vm::syncNow,
                    modifier = Modifier.fillMaxWidth(),
                    color = BrandSand, edge = SandEdge, icon = Icons.Outlined.Sync,
                    enabled = online,
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        LinkButton("Report another animal", onReportAnother)
    }
}

@Composable
private fun StatusPill(phase: Phase) {
    val (label, color) = when (phase) {
        Phase.QUEUED -> "Pending" to Color(0xFF6B5B1E)
        Phase.SENDING -> "Sending" to Color(0xFF6B5B1E)
        Phase.SENT -> "Sent" to Color(0xFF1E6B3E)
        Phase.FAILED -> "Retry needed" to MaterialTheme.colorScheme.error
    }
    Box(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .border(1.5.dp, color, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = color)
    }
}

private fun metaLine(r: PendingReport, phase: Phase): String {
    val minutes = (System.currentTimeMillis() - r.createdAt) / 60_000
    val ago = when {
        minutes < 1 -> "just now"
        minutes < 60 -> "$minutes min ago"
        else -> "${minutes / 60} h ago"
    }
    val verb = when (phase) { Phase.SENT -> "Sent"; Phase.SENDING -> "Sending"; else -> "Queued" }
    val size = if (r.photoBytes > 0) " · ${formatKb(r.photoBytes)}" else ""
    return "$verb $ago$size"
}