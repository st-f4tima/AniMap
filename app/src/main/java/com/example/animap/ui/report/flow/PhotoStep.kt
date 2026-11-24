package com.example.animap.ui.report.flow

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FlashAuto
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.FlipCameraAndroid
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.animap.ui.theme.BrandOrange
import com.example.animap.ui.theme.BrandSand
import com.example.animap.ui.theme.InkBrown
import com.example.animap.ui.theme.InkBrownSoft
import java.io.File

@Composable
internal fun PhotoStep(
    state: ReportFlowState,
    onPhoto: (Uri, File?) -> Unit,
    onRemovePhoto: () -> Unit,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val lifecycleOwner = LocalLifecycleOwner.current

    fun cameraAllowed() =
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

    var cameraGranted by remember { mutableStateOf(cameraAllowed()) }
    var cameraBlocked by rememberSaveable { mutableStateOf(false) }
    var captureError by remember { mutableStateOf<String?>(null) }
    var flashMode by remember { mutableIntStateOf(ImageCapture.FLASH_MODE_AUTO) }
    var backLens by remember { mutableStateOf(true) }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        cameraGranted = ok
        if (!ok && activity != null) {
            cameraBlocked = !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA)
        }
    }
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) { captureError = null; onPhoto(uri, null) }
    }

    // Picks up a permission the user just granted in system Settings.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) cameraGranted = cameraAllowed() }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val controller = remember {
        LifecycleCameraController(context).apply {
            setEnabledUseCases(CameraController.IMAGE_CAPTURE)
            imageCaptureFlashMode = ImageCapture.FLASH_MODE_AUTO
        }
    }
    DisposableEffect(cameraGranted, lifecycleOwner) {
        if (cameraGranted) controller.bindToLifecycle(lifecycleOwner)
        onDispose { controller.unbind() }
    }

    fun capture() {
        if (state.photoBusy) return
        captureError = null
        val file = File(context.cacheDir, "capture_${System.currentTimeMillis()}.jpg")
        controller.takePicture(
            ImageCapture.OutputFileOptions.Builder(file).build(),
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) { onPhoto(Uri.fromFile(file), file) }
                override fun onError(exception: ImageCaptureException) {
                    file.delete()
                    captureError = "Couldn't take the photo. Try again."
                }
            },
        )
    }

    fun cycleFlash() {
        flashMode = when (flashMode) {
            ImageCapture.FLASH_MODE_AUTO -> ImageCapture.FLASH_MODE_ON
            ImageCapture.FLASH_MODE_ON -> ImageCapture.FLASH_MODE_OFF
            else -> ImageCapture.FLASH_MODE_AUTO
        }
        controller.imageCaptureFlashMode = flashMode
    }

    fun flipLens() {
        val target = if (backLens) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
        if (controller.hasCamera(target)) {
            controller.cameraSelector = target
            backLens = !backLens
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(0.92f)
                .clip(RoundedCornerShape(28.dp))
                .background(BrandSand.copy(alpha = 0.5f)),
        ) {
            if (cameraGranted) {
                val previewController = controller
                AndroidView(
                    factory = { ctx ->
                        PreviewView(ctx).apply {
                            this.controller = previewController
                            scaleType = PreviewView.ScaleType.FILL_CENTER
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
                FocusBrackets(Modifier.fillMaxSize())

                val (flashIcon, flashLabel) = when (flashMode) {
                    ImageCapture.FLASH_MODE_ON -> Icons.Outlined.FlashOn to "Flash on"
                    ImageCapture.FLASH_MODE_OFF -> Icons.Outlined.FlashOff to "Flash off"
                    else -> Icons.Outlined.FlashAuto to "Flash auto"
                }
                Row(
                    Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                        .clip(CircleShape)
                        .background(Color(0xCC2B1D14))
                        .clickable(role = Role.Button, onClickLabel = "Change flash mode") { cycleFlash() }
                        .heightIn(min = 40.dp)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(flashIcon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Text(flashLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Color.White)
                }

                Row(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RoundIconButton(Icons.Outlined.Image, "Choose from gallery", {
                        galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    })
                    Shutter(busy = state.photoBusy, onClick = { capture() })
                    RoundIconButton(Icons.Outlined.FlipCameraAndroid, "Switch camera", { flipLens() })
                }
            } else {
                Column(
                    Modifier.fillMaxSize().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text("Camera is off", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = InkBrown)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (cameraBlocked) "Allow it in Settings, or pick a photo from your gallery."
                        else "Allow the camera to take a photo, or pick one from your gallery.",
                        style = MaterialTheme.typography.bodyMedium, color = InkBrownSoft, textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(16.dp))
                    ChunkyButton(
                        text = if (cameraBlocked) "Open settings" else "Allow camera",
                        onClick = { if (cameraBlocked) context.openAppSettings() else cameraLauncher.launch(Manifest.permission.CAMERA) },
                        color = BrandSand, edge = SandEdge,
                    )
                    Spacer(Modifier.height(12.dp))
                    ChunkyButton(
                        text = "Choose from gallery",
                        onClick = { galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        icon = Icons.Outlined.Image, color = Color.White, edge = SandEdge,
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        when {
            state.photoBusy -> FlowCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator(color = BrandOrange, strokeWidth = 2.5.dp, modifier = Modifier.size(24.dp))
                    Text("Shrinking photo…", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = InkBrown)
                }
            }
            state.photo != null -> FlowCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PhotoThumb(
                        file = state.photo.file, animal = state.animal, injured = true,
                        modifier = Modifier.size(56.dp).clip(RoundedCornerShape(14.dp)),
                    )
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = GreenText, modifier = Modifier.size(20.dp))
                            Text("1 photo added", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = GreenText)
                        }
                        Text(
                            "Shrunk to ${formatKb(state.photo.bytes)} on your phone",
                            style = MaterialTheme.typography.bodySmall, color = InkBrownSoft,
                        )
                    }
                    LinkButton("Retake", onRemovePhoto)
                }
            }
        }

        val error = state.photoError ?: captureError
        if (error != null) {
            Spacer(Modifier.height(8.dp))
            Text(error, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun Shutter(busy: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(80.dp)
            .clip(CircleShape)
            .background(Color.White)
            .clickable(enabled = !busy, role = Role.Button, onClickLabel = "Take photo", onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(64.dp).clip(CircleShape).background(BrandOrange))
    }
}

@Composable
private fun FocusBrackets(modifier: Modifier) {
    Canvas(modifier) {
        val inset = 40.dp.toPx()
        val arm = 34.dp.toPx()
        val stroke = 3.dp.toPx()
        val w = size.width
        val h = size.height
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
            drawLine(Color.White, Offset(x1, y1), Offset(x2, y2), strokeWidth = stroke, cap = StrokeCap.Round)
        line(inset, inset, inset + arm, inset); line(inset, inset, inset, inset + arm)
        line(w - inset, inset, w - inset - arm, inset); line(w - inset, inset, w - inset, inset + arm)
        line(inset, h - inset, inset + arm, h - inset); line(inset, h - inset, inset, h - inset - arm)
        line(w - inset, h - inset, w - inset - arm, h - inset); line(w - inset, h - inset, w - inset, h - inset - arm)
    }
}