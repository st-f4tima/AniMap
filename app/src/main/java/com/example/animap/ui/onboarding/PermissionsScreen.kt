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
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.example.animap.ui.components.AniMapButton
import com.example.animap.ui.components.OnboardingStepBar
import com.example.animap.ui.theme.AniMapTheme
import com.example.animap.ui.theme.BrandAmber
import com.example.animap.ui.theme.BrandLink
import com.example.animap.ui.theme.BrandOrange
import com.example.animap.ui.theme.BrandSand
import com.example.animap.ui.theme.BrandTeal
import com.example.animap.ui.theme.Cream
import com.example.animap.ui.theme.InkBrown
import com.example.animap.ui.theme.InkMuted
import com.example.animap.ui.theme.OutlineSoft
import com.example.animap.ui.theme.SuccessGreen
import com.example.animap.ui.theme.SuccessGreenTint
import com.example.animap.ui.theme.SurfaceWhite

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
        notifications = PermissionUi(
            notificationsGranted,
            notificationsBlocked || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
        ),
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
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
    ) {
        OnboardingStepBar(activeStep = 1)
        Spacer(Modifier.height(24.dp))

        Text(
            text = "Three quick permissions",
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
            color = InkBrown,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Each one helps animals get help faster. Nothing is shared without a reason.",
            style = MaterialTheme.typography.bodyMedium,
            color = InkMuted,
        )
        Spacer(Modifier.height(20.dp))

        PermissionCard(
            icon = Icons.Outlined.LocationOn,
            tileColor = BrandTeal,
            title = "Location",
            body = "Shows reports near you and places your sightings on the map. Only a volunteer who claims a report sees the exact spot.",
            state = location,
            grantedLabel = "Allowed while using the app",
            actionLabel = "Allow location",
            onAction = onAllowLocation,
        )
        Spacer(Modifier.height(16.dp))
        PermissionCard(
            icon = Icons.Outlined.PhotoCamera,
            tileColor = BrandAmber,
            title = "Camera",
            body = "Take a photo of the animal. Photos are shrunk on your phone first, so they send fast on weak signal.",
            state = camera,
            grantedLabel = "Camera allowed",
            actionLabel = "Allow camera",
            onAction = onAllowCamera,
        )
        Spacer(Modifier.height(16.dp))
        PermissionCard(
            icon = Icons.Outlined.Notifications,
            tileColor = BrandOrange,
            title = "Notifications",
            body = "Get alerts for critical reports within 1 or 2 km, and updates on reports you filed.",
            state = notifications,
            grantedLabel = "Notifications on",
            actionLabel = "Allow notifications",
            onAction = onAllowNotifications,
        )

        Spacer(Modifier.height(24.dp))
        AniMapButton(
            text = "Continue",
            containerColor = BrandTeal,
            height = 54.dp,
            onClick = onContinue,
        )

        Text(
            text = "Maybe later",
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 8.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(role = Role.Button, onClick = onMaybeLater)
                .heightIn(min = 48.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = BrandLink,
        )
        Text(
            text = "You can change these anytime in Profile.",
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            style = MaterialTheme.typography.bodySmall,
            color = InkMuted,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun PermissionCard(
    icon: ImageVector,
    tileColor: Color,
    title: String,
    body: String,
    state: PermissionUi,
    grantedLabel: String,
    actionLabel: String,
    onAction: () -> Unit,
) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(SurfaceWhite)
            .border(BorderStroke(1.dp, OutlineSoft), shape)
            .padding(16.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(tileColor),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = InkBrown,
                    modifier = Modifier.size(24.dp),
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = InkBrown,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkMuted,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        if (state.granted) {
            AllowedPill(grantedLabel)
        } else {
            AniMapButton(
                text = if (state.needsSettings) "Open settings" else actionLabel,
                containerColor = BrandSand,
                fullWidth = false,
                height = 44.dp,
                textStyle = MaterialTheme.typography.labelLarge,
                onClick = onAction,
            )
        }
    }
}

@Composable
private fun AllowedPill(text: String) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(SuccessGreenTint)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = Icons.Outlined.CheckCircle,
            contentDescription = null,
            tint = SuccessGreen,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = SuccessGreen,
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 880)
@Composable
private fun PermissionsPreview() {
    AniMapTheme {
        PermissionsContent(
            location = PermissionUi(granted = true),
            camera = PermissionUi(granted = false),
            notifications = PermissionUi(granted = false),
            onAllowLocation = {},
            onAllowCamera = {},
            onAllowNotifications = {},
            onContinue = {},
            onMaybeLater = {},
        )
    }
}