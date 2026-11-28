package com.example.animap.ui.report.flow

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.animap.data.outbox.AnimalKind
import com.example.animap.data.outbox.Condition
import com.example.animap.data.outbox.Factor
import com.example.animap.data.outbox.Severity
import com.example.animap.ui.components.AniMapButton
import com.example.animap.ui.components.AniMapIconButton
import com.example.animap.ui.theme.AniMapTheme
import com.example.animap.ui.theme.BrandTeal
import com.example.animap.ui.theme.Cream
import com.example.animap.ui.theme.ErrorRed
import com.example.animap.ui.theme.InkBrown
import com.example.animap.ui.theme.InkBrownSoft
import com.example.animap.ui.theme.OutlineSoft
import com.example.animap.ui.theme.SurfaceWhite
import org.osmdroid.util.GeoPoint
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
        ReportFlowScaffold(
            state = state,
            onClose = onClose,
            onDiscard = vm::discard,
            onBack = vm::back,
            onNext = vm::next,
            onSubmit = vm::submit,
            onGoTo = vm::goTo,
            onPhoto = { uri: Uri, temp: File? -> vm.addPhoto(uri, temp) },
            onRemovePhoto = vm::removePhoto,
            onCenterChanged = vm::onPinMoved,
            onLocateMe = vm::recenterOnDevice,
            onAddressChange = vm::onAddressChanged,
            onPermissionResult = vm::fetchLocation,
            onAnimal = vm::setAnimal,
            onCondition = vm::setCondition,
            onFactor = vm::toggleFactor,
            onSeverity = vm::setSeverity,
            onDescription = vm::setDescription,
            onShareName = vm::setShareFirstName,
            modifier = modifier,
        )
    }
}

@Composable
internal fun ReportFlowScaffold(
    state: ReportFlowState,
    onClose: () -> Unit,
    onDiscard: () -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit,
    onSubmit: () -> Unit,
    onGoTo: (FlowStep) -> Unit,
    onPhoto: (Uri, File?) -> Unit,
    onRemovePhoto: () -> Unit,
    onCenterChanged: (GeoPoint) -> Unit,
    onLocateMe: () -> Unit,
    onAddressChange: (String) -> Unit,
    onPermissionResult: () -> Unit,
    onAnimal: (AnimalKind) -> Unit,
    onCondition: (Condition) -> Unit,
    onFactor: (Factor) -> Unit,
    onSeverity: (Severity?) -> Unit,
    onDescription: (String) -> Unit,
    onShareName: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var confirmDiscard by rememberSaveable { mutableStateOf(false) }

    fun requestClose() {
        if (state.hasUnsavedInput) confirmDiscard = true else {
            onDiscard()
            onClose()
        }
    }

    BackHandler { if (state.step == FlowStep.PHOTO) requestClose() else onBack() }

    Column(
        modifier
            .fillMaxSize()
            .background(Cream)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        FlowHeader(step = state.step, onClose = ::requestClose)
        StepProgress(step = state.step.ordinal, modifier = Modifier.padding(horizontal = 16.dp))
        Spacer(Modifier.height(12.dp))

        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (state.step) {
                FlowStep.PHOTO -> PhotoStep(
                    state = state,
                    onPhoto = onPhoto,
                    onRemovePhoto = onRemovePhoto,
                )
                FlowStep.LOCATION -> LocationStep(
                    state = state,
                    onCenterChanged = onCenterChanged,
                    onLocateMe = onLocateMe,
                    onAddressChange = onAddressChange,
                    onPermissionResult = onPermissionResult,
                )
                FlowStep.CONDITION -> ConditionStep(
                    state = state,
                    onAnimal = onAnimal,
                    onCondition = onCondition,
                    onFactor = onFactor,
                    onSeverity = onSeverity,
                )
                FlowStep.REVIEW -> ReviewStep(
                    state = state,
                    onDescription = onDescription,
                    onShareName = onShareName,
                    onEditCondition = { onGoTo(FlowStep.CONDITION) },
                )
            }
        }

        BottomBar(
            state = state,
            onSkip = onNext,
            onBack = onBack,
            onNext = onNext,
            onSubmit = onSubmit,
        )
    }

    if (confirmDiscard) {
        AlertDialog(
            onDismissRequest = { confirmDiscard = false },
            containerColor = SurfaceWhite,
            title = { Text("Discard this report?", fontWeight = FontWeight.Bold, color = InkBrown) },
            text = { Text("Your photo and details won't be saved.", color = InkBrownSoft) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDiscard = false
                    onDiscard()
                    onClose()
                }) {
                    Text("Discard", color = ErrorRed, fontWeight = FontWeight.Bold)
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
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        AniMapIconButton(
            icon = Icons.Outlined.Close,
            contentDescription = "Close",
            modifier = Modifier.align(Alignment.CenterStart),
            onClick = onClose,
        )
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
private fun BottomBar(
    state: ReportFlowState,
    onSkip: () -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit,
    onSubmit: () -> Unit,
) {
    Column(Modifier.background(Cream)) {
        HorizontalDivider(color = OutlineSoft)
        Row(
            Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            when (state.step) {
                FlowStep.PHOTO -> {
                    if (state.photo == null) LinkButton("Skip photo", onSkip)
                    AniMapButton(
                        text = "Next: Location",
                        onClick = onNext,
                        containerColor = BrandTeal,
                        enabled = !state.photoBusy,
                        modifier = Modifier.weight(1f),
                    )
                }
                FlowStep.LOCATION -> {
                    AniMapButton(
                        text = "Back",
                        onClick = onBack,
                        containerColor = SurfaceWhite,
                        shadowColor = OutlineSoft,
                        contentColor = InkBrown,
                        borderColor = OutlineSoft,
                        modifier = Modifier.width(112.dp),
                    )
                    AniMapButton(
                        text = "Next: Condition",
                        onClick = onNext,
                        containerColor = BrandTeal,
                        enabled = state.hasLocation,
                        modifier = Modifier.weight(1f),
                    )
                }
                FlowStep.CONDITION -> {
                    AniMapButton(
                        text = "Back",
                        onClick = onBack,
                        containerColor = SurfaceWhite,
                        shadowColor = OutlineSoft,
                        contentColor = InkBrown,
                        borderColor = OutlineSoft,
                        modifier = Modifier.width(112.dp),
                    )
                    AniMapButton(
                        text = "Next: Review",
                        onClick = onNext,
                        containerColor = BrandTeal,
                        modifier = Modifier.weight(1f),
                    )
                }
                FlowStep.REVIEW -> {
                    AniMapButton(
                        text = "Back",
                        onClick = onBack,
                        containerColor = SurfaceWhite,
                        shadowColor = OutlineSoft,
                        contentColor = InkBrown,
                        borderColor = OutlineSoft,
                        modifier = Modifier.width(112.dp),
                    )
                    AniMapButton(
                        text = if (state.submitting) "Saving…" else "Submit report",
                        onClick = onSubmit,
                        containerColor = BrandTeal,
                        enabled = !state.submitting,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ReportFlowScaffoldPreview() {
    AniMapTheme {
        ReportFlowScaffold(
            state = ReportFlowState(
                step = FlowStep.CONDITION,
                animal = AnimalKind.DOG,
                condition = Condition.INJURED,
            ),
            onClose = {},
            onDiscard = {},
            onBack = {},
            onNext = {},
            onSubmit = {},
            onGoTo = {},
            onPhoto = { _, _ -> },
            onRemovePhoto = {},
            onCenterChanged = {},
            onLocateMe = {},
            onAddressChange = {},
            onPermissionResult = {},
            onAnimal = {},
            onCondition = {},
            onFactor = {},
            onSeverity = {},
            onDescription = {},
            onShareName = {},
        )
    }
}