package com.example.animap.ui.onboarding

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner

// ---------- Shared palette (also used by ReadyScreen) ----------
internal object OnbColors {
    val Cream = Color(0xFFFCF5EE)
    val Sand = Color(0xFFE9CCAE)          // brand sand
    val SandEdge = Color(0xFFBBA88F)
    val SandBorder = Color(0xFFE3D2BB)
    val Teal = Color(0xFF66BBB6)          // brand teal
    val TealDark = Color(0xFF4A9993)
    val TealTint = Color(0xFFCFEEEB)
    val Orange = Color(0xFFEE7F2D)        // brand orange
    val Amber = Color(0xFFEEC45E)         // brand amber
    val Ink = Color(0xFF2B1D14)
    val Muted = Color(0xFF7A6555)
    val Green = Color(0xFF1E6B3E)
    val GreenTint = Color(0xFFD9F0DF)
    val Link = Color(0xFFB4501A)
}

// ---------- Permission helpers ----------
private val LOCATION_PERMISSIONS = arrayOf(
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.ACCESS_COARSE_LOCATION,
)

private fun Context.has(permission: String) =
    ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

private fun Context.notificationsAllowed(): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) has(Manifest.permission.POST_NOTIFICATIONS)
    else NotificationManagerCompat.from(this).areNotificationsEnabled()

private fun Context.openAppSettings() = startActivity(
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
)

private fun Context.openNotificationSettings() = startActivity(
    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
)

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/** Only call right after a denial: "no rationale" then means "don't ask again". */
private fun Activity?.deniedForGood(perms: Array<String>) =
    this != null && perms.none { ActivityCompat.shouldShowRequestPermissionRationale(this, it) }

internal data class PermissionUi(val granted: Boolean, val needsSettings: Boolean = false)

// ---------- Stateful screen ----------
@Composable
fun PermissionsScreen(
    onContinue: () -> Unit,
    onMaybeLater: () -> Unit = onContinue,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }

    // Re-check on resume, e.g. after the user flips a switch in system Settings.
    var refresh by remember { mutableIntStateOf(0) }
    DisposableEffect(activity) {
        val lifecycle = (activity as? LifecycleOwner)?.lifecycle
        val observer = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) refresh++ }
        lifecycle?.addObserver(observer)
        onDispose { lifecycle?.removeObserver(observer) }
    }

    val locationGranted = remember(refresh) { LOCATION_PERMISSIONS.any { context.has(it) } }
    val cameraGranted = remember(refresh) { context.has(Manifest.permission.CAMERA) }
    val notificationsGranted = remember(refresh) { context.notificationsAllowed() }

    var locationBlocked by rememberSaveable { mutableStateOf(false) }
    var cameraBlocked by rememberSaveable { mutableStateOf(false) }
    var notificationsBlocked by rememberSaveable { mutableStateOf(false) }

    val gpsResolutionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) {
        refresh++
    }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        refresh++
        if (result.values.any { it }) {
            promptDeviceGpsOn(
                context = context,
                launcher = { gpsResolutionLauncher.launch(it) }
            )
        } else {
            locationBlocked = activity.deniedForGood(LOCATION_PERMISSIONS)
        }
    }
    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        refresh++
        if (!granted) cameraBlocked = activity.deniedForGood(arrayOf(Manifest.permission.CAMERA))
    }
    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        refresh++
        if (!granted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationsBlocked = activity.deniedForGood(arrayOf(Manifest.permission.POST_NOTIFICATIONS))
        }
    }

    PermissionsContent(
        location = PermissionUi(locationGranted, locationBlocked),
        camera = PermissionUi(cameraGranted, cameraBlocked),
        notifications = PermissionUi(notificationsGranted, notificationsBlocked || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU),
        onAllowLocation = {
            if (locationBlocked) {
                context.openAppSettings()
            } else if (locationGranted) {
                promptDeviceGpsOn(
                    context = context,
                    launcher = { gpsResolutionLauncher.launch(it) }
                )
            } else {
                locationLauncher.launch(LOCATION_PERMISSIONS)
            }
        },
        onAllowCamera = {
            if (cameraBlocked) context.openAppSettings() else cameraLauncher.launch(Manifest.permission.CAMERA)
        },
        onAllowNotifications = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationsBlocked) {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                context.openNotificationSettings()
            }
        },
        onContinue = onContinue,
        onMaybeLater = onMaybeLater,
    )
}

// ---------- Stateless content (previewable) ----------
@Composable
internal fun PermissionsContent(
    location: PermissionUi,
    camera: PermissionUi,
    notifications: PermissionUi,
    onAllowLocation: () -> Unit,
    onAllowCamera: () -> Unit,
    onAllowNotifications: () -> Unit,
    onContinue: () -> Unit,
    onMaybeLater: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(OnbColors.Cream)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
    ) {
        StepBar(activeStep = 1)
        Spacer(Modifier.height(24.dp))

        Text(
            "Three quick permissions",
            modifier = Modifier.semantics { heading() },
            color = OnbColors.Ink, fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.ExtraBold,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Each one helps animals get help faster. Nothing is shared without a reason.",
            color = OnbColors.Muted, fontSize = 16.sp, lineHeight = 23.sp,
        )
        Spacer(Modifier.height(20.dp))

        PermissionCard(
            icon = Icons.Outlined.LocationOn, tile = OnbColors.Teal,
            title = "Location",
            body = "Shows reports near you and places your sightings on the map. Only a volunteer who claims a report sees the exact spot.",
            state = location,
            grantedLabel = "Allowed while using the app",
            actionLabel = "Allow location",
            onAction = onAllowLocation,
        )
        Spacer(Modifier.height(16.dp))
        PermissionCard(
            icon = Icons.Outlined.PhotoCamera, tile = OnbColors.Amber,
            title = "Camera",
            body = "Take a photo of the animal. Photos are shrunk on your phone first, so they send fast on weak signal.",
            state = camera,
            grantedLabel = "Camera allowed",
            actionLabel = "Allow camera",
            onAction = onAllowCamera,
        )
        Spacer(Modifier.height(16.dp))
        PermissionCard(
            icon = Icons.Outlined.Notifications, tile = OnbColors.Orange,
            title = "Notifications",
            body = "Get alerts for critical reports within 1 or 2 km, and updates on reports you filed.",
            state = notifications,
            grantedLabel = "Notifications on",
            actionLabel = "Allow notifications",
            onAction = onAllowNotifications,
        )

        Spacer(Modifier.height(24.dp))
        ChunkyButton("Continue", OnbColors.Teal, OnbColors.TealDark, onClick = onContinue)

        Text(
            "Maybe later",
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 8.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(role = Role.Button, onClick = onMaybeLater)
                .heightIn(min = 48.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            color = OnbColors.Link, fontSize = 17.sp, fontWeight = FontWeight.Bold,
        )
        Text(
            "You can change these anytime in Profile.",
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            color = OnbColors.Muted, fontSize = 13.sp, textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun PermissionCard(
    icon: ImageVector,
    tile: Color,
    title: String,
    body: String,
    state: PermissionUi,
    grantedLabel: String,
    actionLabel: String,
    onAction: () -> Unit,
) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color.White)
            .border(1.dp, OnbColors.SandBorder, shape)
            .padding(16.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(tile),
                contentAlignment = Alignment.Center,
            ) { Icon(icon, contentDescription = null, tint = OnbColors.Ink, modifier = Modifier.size(24.dp)) }
            Column(Modifier.weight(1f)) {
                Text(title, color = OnbColors.Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(body, color = OnbColors.Muted, fontSize = 15.sp, lineHeight = 22.sp)
            }
        }
        Spacer(Modifier.height(12.dp))
        if (state.granted) {
            AllowedPill(grantedLabel)
        } else {
            ChunkyButton(
                text = if (state.needsSettings) "Open settings" else actionLabel,
                color = OnbColors.Sand, edge = OnbColors.SandEdge,
                fullWidth = false, textSize = 16.sp, minHeight = 48.dp,
                onClick = onAction,
            )
        }
    }
}

@Composable
private fun AllowedPill(text: String) {
    Row(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(OnbColors.GreenTint)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = OnbColors.Green, modifier = Modifier.size(20.dp))
        Text(text, color = OnbColors.Green, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

// ---------- Shared building blocks (internal: reused by ReadyScreen) ----------
@Composable
internal fun StepBar(activeStep: Int, totalSteps: Int = 3) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        repeat(totalSteps) { i ->
            Box(
                Modifier.weight(1f).height(6.dp).clip(CircleShape)
                    .background(if (i <= activeStep) OnbColors.Teal else OnbColors.SandBorder)
            )
        }
    }
}

/** Pill button with a darker "ledge" underneath, matching the auth screens. */
@Composable
internal fun ChunkyButton(
    text: String,
    color: Color,
    edge: Color,
    modifier: Modifier = Modifier,
    fullWidth: Boolean = true,
    textSize: TextUnit = 19.sp,
    minHeight: Dp = 54.dp,
    onClick: () -> Unit,
) {
    val pill = RoundedCornerShape(50)
    val width = if (fullWidth) Modifier.fillMaxWidth() else Modifier
    Box(
        modifier
            .then(width)
            .clip(pill)
            .background(edge)
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Box(
            Modifier
                .then(width)
                .padding(bottom = 4.dp)
                .clip(pill)
                .background(color)
                .heightIn(min = minHeight)
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(text, color = OnbColors.Ink, fontSize = textSize, fontWeight = FontWeight.Bold)
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 880)
@Composable
private fun PermissionsPreview() {
    PermissionsContent(
        location = PermissionUi(granted = true),
        camera = PermissionUi(granted = false),
        notifications = PermissionUi(granted = false),
        onAllowLocation = {}, onAllowCamera = {}, onAllowNotifications = {},
        onContinue = {}, onMaybeLater = {},
    )
}