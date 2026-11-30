package com.example.animap.ui.report.flow

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.animap.R
import com.example.animap.data.outbox.AnimalKind
import com.example.animap.data.outbox.Condition
import com.example.animap.data.outbox.PendingReport
import com.example.animap.data.outbox.Severity
import com.example.animap.data.outbox.SyncState
import com.example.animap.ui.components.AniMapButton
import com.example.animap.ui.theme.AniMapTheme
import com.example.animap.ui.theme.BrandAmber
import com.example.animap.ui.theme.BrandTeal
import com.example.animap.ui.theme.BrandTealDark
import com.example.animap.ui.theme.BrandTealDeep
import com.example.animap.ui.theme.BrandTealTint
import com.example.animap.ui.theme.Cream
import com.example.animap.ui.theme.ErrorRed
import com.example.animap.ui.theme.InkBrown
import com.example.animap.ui.theme.InkBrownSoft
import com.example.animap.ui.theme.Success
import com.example.animap.ui.theme.SurfaceWhite
import java.io.File
import java.util.Locale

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
        Box(modifier.fillMaxSize().background(Cream))
        return
    }

    val photo = remember(r.photoFileName) {
        if (r.photoFileName.isNullOrBlank()) null else vm.photoOf(r)?.takeIf { it.exists() }
    }
    ReportSavedContent(
        report = r,
        photo = photo,
        online = online,
        onViewTasks = onViewTasks,
        onRetry = { vm.retry(r.id) },
        onSyncNow = vm::syncNow,
        onReportAnother = onReportAnother,
        modifier = modifier,
    )
}

@Composable
internal fun ReportSavedContent(
    report: PendingReport,
    photo: File?,
    online: Boolean,
    onViewTasks: () -> Unit,
    onRetry: () -> Unit,
    onSyncNow: () -> Unit,
    onReportAnother: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val phase = when {
        report.state == SyncState.SYNCED -> Phase.SENT
        report.state == SyncState.FAILED -> Phase.FAILED
        online -> Phase.SENDING
        else -> Phase.QUEUED
    }
    val (title, body) = when (phase) {
        Phase.QUEUED -> "Saved. Will sync." to "You're offline, so your report is safe on this phone. We'll send it the moment you're connected. You can close the app."
        Phase.SENDING -> "Sending…" to "Hang tight. We're sending your report to nearby volunteers."
        Phase.SENT -> "Report sent!" to "Nearby volunteers can see it now.\nFollow updates in My Tasks."
        Phase.FAILED -> "Saved. Couldn't send yet." to "Your report is safe on this phone.\nWe'll keep trying, or you can retry now."
    }
    val injured = report.condition == Condition.INJURED
    val palette = severityPalette(report.severity)
    val validPhoto = photo?.takeIf { it.exists() }

    Column(
        modifier
            .fillMaxSize()
            .background(Cream)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        // Avatar circle: shows captured photo or placeholder_<animal> drawable
        Box(Modifier.size(200.dp)) {
            Box(
                Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(BrandTealTint)
                    .padding(8.dp)
            ) {
                if (validPhoto != null) {
                    PhotoThumb(
                        file = validPhoto,
                        animal = report.animal,
                        injured = injured,
                        background = palette.container,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape),
                    )
                } else {
                    Image(
                        painter = painterResource(id = animalPlaceholderRes(report.animal)),
                        contentDescription = report.animal.label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape),
                    )
                }
            }
            val badgeColor = when (phase) {
                Phase.SENT -> Success
                Phase.FAILED -> ErrorRed
                else -> BrandAmber
            }
            val badgeIcon = when (phase) {
                Phase.SENT -> Icons.Rounded.Check
                Phase.FAILED -> Icons.Rounded.Warning
                else -> Icons.Rounded.Sync
            }
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = (-2).dp, y = (-10).dp)
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(badgeColor)
                    .border(4.dp, Cream, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    badgeIcon,
                    contentDescription = null,
                    tint = if (phase == Phase.SENT || phase == Phase.FAILED) SurfaceWhite else InkBrown,
                    modifier = Modifier.size(28.dp),
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        Text(
            title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            color = InkBrown,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            body,
            style = MaterialTheme.typography.bodyLarge,
            color = InkBrownSoft,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
        Spacer(Modifier.height(20.dp))

        // Report summary bar: uses captured photo if available, or tinted ic_animal_* icon if not
        FlowCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val thumbShape = RoundedCornerShape(14.dp)
                if (validPhoto != null) {
                    PhotoThumb(
                        file = validPhoto,
                        animal = report.animal,
                        injured = injured,
                        background = palette.container,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(thumbShape),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(thumbShape)
                            .background(palette.container)
                            .border(1.dp, palette.headline.copy(alpha = 0.25f), thumbShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(id = animalIconRes(report.animal)),
                            contentDescription = report.animal.label,
                            contentScale = ContentScale.Fit,
                            colorFilter = ColorFilter.tint(palette.headline),
                            modifier = Modifier.size(34.dp),
                        )
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        "${report.condition.label} ${report.animal.label.lowercase()} · ${report.severity.label}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = InkBrown,
                    )
                    Text(metaLine(report, phase), style = MaterialTheme.typography.bodySmall, color = InkBrownSoft)
                    if (phase == Phase.SENT) {
                        Text(
                            "Server ID: #${report.id.take(8).uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Success,
                        )
                    } else if (phase == Phase.FAILED && !report.lastError.isNullOrBlank()) {
                        Text(
                            report.lastError,
                            style = MaterialTheme.typography.labelSmall,
                            color = ErrorRed,
                        )
                    }
                }
                StatusPill(phase)
            }
        }

        Spacer(Modifier.height(16.dp))
        AniMapButton(
            text = "View in My Tasks",
            onClick = onViewTasks,
            containerColor = BrandTeal,
            modifier = Modifier.fillMaxWidth(),
        )

        when (phase) {
            Phase.SENT -> Unit
            Phase.FAILED -> {
                Spacer(Modifier.height(12.dp))
                AniMapButton(
                    text = "Retry",
                    onClick = onRetry,
                    containerColor = BrandTealTint,
                    shadowColor = BrandTealDark,
                    contentColor = BrandTealDeep,
                    leadingIcon = Icons.Rounded.Sync,
                    enabled = online,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            else -> {
                Spacer(Modifier.height(12.dp))
                AniMapButton(
                    text = if (online) "Sync" else "Sync (Offline)",
                    onClick = onSyncNow,
                    containerColor = BrandTealTint,
                    shadowColor = BrandTealDark,
                    contentColor = BrandTealDeep,
                    leadingIcon = Icons.Rounded.Sync,
                    enabled = online,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        LinkButton("Report another animal", onReportAnother)
    }
}

@DrawableRes
private fun animalPlaceholderRes(kind: AnimalKind): Int = when (kind.name.uppercase(Locale.US)) {
    "CAT" -> R.drawable.placeholder_cat
    "DOG" -> R.drawable.placeholder_dog
    "BIRD" -> R.drawable.placeholder_bird
    else -> R.drawable.placeholder_other
}

@DrawableRes
private fun animalIconRes(kind: AnimalKind): Int = when (kind.name.uppercase(Locale.US)) {
    "CAT" -> R.drawable.ic_animal_cat
    "DOG" -> R.drawable.ic_animal_dog
    "BIRD" -> R.drawable.ic_animal_bird
    else -> R.drawable.ic_animal_other
}

@Composable
private fun StatusPill(phase: Phase) {
    val (label, color) = when (phase) {
        Phase.QUEUED -> "PENDING" to BrandTealDeep
        Phase.SENDING -> "SENDING" to BrandTealDeep
        Phase.SENT -> "SENT" to Success
        Phase.FAILED -> "RETRY" to ErrorRed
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
        minutes < 60 -> "$minutes mins ago"
        else -> "${minutes / 60} hrs ago"
    }
    val verb = when (phase) {
        Phase.SENT -> "Sent"
        Phase.SENDING -> "Sending"
        else -> "Queued"
    }
    val size = if (r.photoBytes > 0) " · ${formatKb(r.photoBytes)}" else ""
    return "$verb $ago$size"
}

private fun previewPendingReport(
    state: SyncState,
    animal: AnimalKind = AnimalKind.DOG,
    severity: Severity = Severity.HIGH,
    lastError: String? = null,
) = PendingReport(
    id = "a1b2c3d4-preview",
    createdAt = System.currentTimeMillis() - 120_000L,
    reporterUid = "user_preview",
    reporterFirstName = "Maya",
    animal = animal,
    condition = Condition.INJURED,
    factors = emptySet(),
    severity = severity,
    suggestedSeverity = severity,
    description = "Limping near the plaza",
    lat = 14.0682,
    lng = 121.3256,
    accuracyM = 12f,
    addressNote = "Rizal Ave",
    shareFirstName = true,
    photoFileName = null,
    photoBytes = 215_040L,
    photoUrl = null,
    state = state,
    attempts = if (state == SyncState.FAILED) 2 else 0,
    lastError = lastError,
    syncedAt = if (state == SyncState.SYNCED) System.currentTimeMillis() else null,
)

@Preview(showBackground = true, name = "1. Report Sent")
@Composable
private fun ReportSavedSentPreview() {
    AniMapTheme {
        ReportSavedContent(
            report = previewPendingReport(
                state = SyncState.SYNCED,
                animal = AnimalKind.DOG,
                severity = Severity.HIGH,
            ),
            photo = null,
            online = true,
            onViewTasks = {},
            onRetry = {},
            onSyncNow = {},
            onReportAnother = {},
        )
    }
}

@Preview(showBackground = true, name = "2. Offline Queued")
@Composable
private fun ReportSavedQueuedPreview() {
    AniMapTheme {
        ReportSavedContent(
            report = previewPendingReport(
                state = SyncState.PENDING,
                animal = AnimalKind.CAT,
                severity = Severity.CRITICAL,
            ),
            photo = null,
            online = false,
            onViewTasks = {},
            onRetry = {},
            onSyncNow = {},
            onReportAnother = {},
        )
    }
}

@Preview(showBackground = true, name = "3. Sending Online")
@Composable
private fun ReportSavedSendingPreview() {
    AniMapTheme {
        ReportSavedContent(
            report = previewPendingReport(
                state = SyncState.PENDING,
                animal = AnimalKind.DOG,
                severity = Severity.MEDIUM,
            ),
            photo = null,
            online = true,
            onViewTasks = {},
            onRetry = {},
            onSyncNow = {},
            onReportAnother = {},
        )
    }
}

@Preview(showBackground = true, name = "4. Failed (Online)")
@Composable
private fun ReportSavedFailedOnlinePreview() {
    AniMapTheme {
        ReportSavedContent(
            report = previewPendingReport(
                state = SyncState.FAILED,
                animal = AnimalKind.CAT,
                severity = Severity.CRITICAL,
                lastError = "Upload timed out. Check connection and retry.",
            ),
            photo = null,
            online = true,
            onViewTasks = {},
            onRetry = {},
            onSyncNow = {},
            onReportAnother = {},
        )
    }
}

@Preview(showBackground = true, name = "5. Failed (Offline)")
@Composable
private fun ReportSavedFailedOfflinePreview() {
    AniMapTheme {
        ReportSavedContent(
            report = previewPendingReport(
                state = SyncState.FAILED,
                animal = AnimalKind.DOG,
                severity = Severity.LOW,
                lastError = "No internet connection.",
            ),
            photo = null,
            online = false,
            onViewTasks = {},
            onRetry = {},
            onSyncNow = {},
            onReportAnother = {},
        )
    }
}