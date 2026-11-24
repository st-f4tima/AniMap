package com.example.animap.ui.report.flow

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.animap.ui.theme.InkBrown
import com.example.animap.ui.theme.InkBrownSoft
import java.io.File

@Composable
fun ReportFlowScreen(
    onClose: () -> Unit,
    onViewTasks: () -> Unit,
    modifier: Modifier = Modifier,
    vm: ReportFlowViewModel = viewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val submittedId = state.submittedId

    if (submittedId != null) {
        ReportSavedScreen(
            vm = vm,
            reportId = submittedId,
            online = state.online,
            onViewTasks = { vm.startNew(); onViewTasks() },
            onReportAnother = vm::startNew,
            onClose = { vm.startNew(); onClose() },
            modifier = modifier,
        )
    } else {
        FlowContent(state = state, vm = vm, onClose = onClose, modifier = modifier)
    }
}

@Composable
private fun FlowContent(
    state: ReportFlowState,
    vm: ReportFlowViewModel,
    onClose: () -> Unit,
    modifier: Modifier,
) {
    var confirmDiscard by rememberSaveable { mutableStateOf(false) }

    fun requestClose() {
        if (state.hasUnsavedInput) confirmDiscard = true else { vm.discard(); onClose() }
    }

    BackHandler { if (state.step == FlowStep.PHOTO) requestClose() else vm.back() }

    Column(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        FlowHeader(step = state.step, onClose = ::requestClose)
        StepProgress(step = state.step.ordinal, modifier = Modifier.padding(horizontal = 16.dp))
        Spacer(Modifier.height(12.dp))

        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (state.step) {
                FlowStep.PHOTO -> PhotoStep(
                    state = state,
                    onPhoto = { uri: Uri, temp: File? -> vm.addPhoto(uri, temp) },
                    onRemovePhoto = vm::removePhoto,
                )
                FlowStep.LOCATION -> LocationStep(
                    state = state,
                    onCenterChanged = vm::onPinMoved,
                    onLocateMe = vm::recenterOnDevice,
                    onAddressChange = vm::onAddressChanged,
                    onPermissionResult = vm::fetchLocation,
                )
                FlowStep.CONDITION -> ConditionStep(
                    state = state,
                    onAnimal = vm::setAnimal,
                    onCondition = vm::setCondition,
                    onFactor = vm::toggleFactor,
                    onSeverity = vm::setSeverity,
                )
                FlowStep.REVIEW -> ReviewStep(
                    state = state,
                    onDescription = vm::setDescription,
                    onShareName = vm::setShareFirstName,
                    onEditCondition = { vm.goTo(FlowStep.CONDITION) },
                )
            }
        }

        BottomBar(
            state = state,
            onSkip = vm::next,
            onBack = vm::back,
            onNext = vm::next,
            onSubmit = vm::submit,
        )
    }

    if (confirmDiscard) {
        AlertDialog(
            onDismissRequest = { confirmDiscard = false },
            containerColor = Color.White,
            title = { Text("Discard this report?", fontWeight = FontWeight.Bold, color = InkBrown) },
            text = { Text("Your photo and details won't be saved.", color = InkBrownSoft) },
            confirmButton = {
                TextButton(onClick = { confirmDiscard = false; vm.discard(); onClose() }) {
                    Text("Discard", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDiscard = false }) {
                    Text("Keep editing", color = InkBrown, fontWeight = FontWeight.Bold)
                }
            },
        )
    }
}

@Composable
private fun FlowHeader(step: FlowStep, onClose: () -> Unit) {
    val title = when (step) {
        FlowStep.PHOTO -> "Take a photo"
        FlowStep.LOCATION -> "Where is the animal?"
        FlowStep.CONDITION -> "What's the situation?"
        FlowStep.REVIEW -> "Add details and send"
    }
    Box(Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)) {
        RoundIconButtonFlat(onClose, Modifier.align(Alignment.CenterStart))
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "Step ${step.ordinal + 1} of 4",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = InkBrownSoft,
            )
            Text(
                title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = InkBrown,
            )
        }
    }
}

@Composable
private fun RoundIconButtonFlat(onClick: () -> Unit, modifier: Modifier) {
    Box(
        modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClickLabel = "Close", onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Outlined.Close, contentDescription = "Close", tint = InkBrown)
    }
}

@Composable
private fun BottomBar(
    state: ReportFlowState,
    onSkip: () -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit,
    onSubmit: () -> Unit,
) {
    Column(Modifier.background(MaterialTheme.colorScheme.background)) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            when (state.step) {
                FlowStep.PHOTO -> {
                    if (state.photo == null) LinkButton("Skip photo", onSkip)
                    ChunkyButton("Next: Location", onNext, Modifier.weight(1f), enabled = !state.photoBusy)
                }
                FlowStep.LOCATION -> {
                    OutlinedPillButton("Back", onBack, Modifier.width(112.dp))
                    ChunkyButton("Next: Condition", onNext, Modifier.weight(1f), enabled = state.hasLocation)
                }
                FlowStep.CONDITION -> {
                    OutlinedPillButton("Back", onBack, Modifier.width(112.dp))
                    ChunkyButton("Next: Review", onNext, Modifier.weight(1f))
                }
                FlowStep.REVIEW -> {
                    OutlinedPillButton("Back", onBack, Modifier.width(112.dp))
                    ChunkyButton(
                        text = if (state.submitting) "Saving…" else "Submit report",
                        onClick = onSubmit,
                        modifier = Modifier.weight(1f),
                        loading = state.submitting,
                    )
                }
            }
        }
    }
}