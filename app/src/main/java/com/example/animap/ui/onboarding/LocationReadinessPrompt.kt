package com.example.animap.ui.onboarding

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.animap.ui.theme.BrandOrange
import com.example.animap.ui.theme.InkBrown
import com.example.animap.ui.theme.InkMuted
import com.example.animap.ui.theme.SurfaceWhite
import com.google.android.gms.common.api.ResolvableApiException
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.LocationSettingsRequest
import com.google.android.gms.location.Priority

private val APP_LOCATION_PERMS = arrayOf(
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.ACCESS_COARSE_LOCATION
)

fun promptDeviceGpsOn(
    context: Context,
    launcher: (IntentSenderRequest) -> Unit,
    onReady: () -> Unit = {}
) {
    val req = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5_000L).build()
    val settingsReq = LocationSettingsRequest.Builder()
        .addLocationRequest(req)
        .setAlwaysShow(true)
        .build()

    LocationServices.getSettingsClient(context)
        .checkLocationSettings(settingsReq)
        .addOnSuccessListener { onReady() }
        .addOnFailureListener { ex ->
            if (ex is ResolvableApiException) {
                runCatching {
                    launcher(IntentSenderRequest.Builder(ex.resolution).build())
                }
            }
        }
}

@Composable
fun EnsureLocationReady(
    onLocationReady: () -> Unit = {}
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivityForLocation() }

    var showAccuracyDialog by rememberSaveable { mutableStateOf(false) }
    var promptedThisSession by rememberSaveable { mutableStateOf(false) }

    val gpsResolutionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            onLocationReady()
        }
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        if (perms.values.any { it }) {
            promptDeviceGpsOn(
                context = context,
                launcher = { gpsResolutionLauncher.launch(it) },
                onReady = onLocationReady
            )
        }
    }

    LaunchedEffect(Unit) {
        if (promptedThisSession) return@LaunchedEffect
        promptedThisSession = true

        val hasPermission = APP_LOCATION_PERMS.any {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }

        if (hasPermission) {
            // Permission already agreed -> ensure device GPS toggle is ON
            promptDeviceGpsOn(
                context = context,
                launcher = { gpsResolutionLauncher.launch(it) },
                onReady = onLocationReady
            )
        } else {
            // User skipped permission earlier -> gently ask once per session
            showAccuracyDialog = true
        }
    }

    if (showAccuracyDialog) {
        val permanentlyDenied = activity != null && APP_LOCATION_PERMS.none {
            ActivityCompat.shouldShowRequestPermissionRationale(activity, it)
        } && ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED

        AlertDialog(
            onDismissRequest = { showAccuracyDialog = false },
            containerColor = SurfaceWhite,
            title = {
                Text(
                    text = "Turn on location for accuracy?",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = InkBrown
                )
            },
            text = {
                Text(
                    text = "Allowing location helps AniMap find animal reports within 2 km of you and pin sightings accurately on the map.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkMuted
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showAccuracyDialog = false
                        if (permanentlyDenied) {
                            context.startActivity(
                                Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.fromParts("package", context.packageName, null)
                                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        } else {
                            permLauncher.launch(APP_LOCATION_PERMS)
                        }
                    }
                ) {
                    Text(
                        text = "Turn on",
                        style = MaterialTheme.typography.labelLarge,
                        color = BrandOrange,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showAccuracyDialog = false }) {
                    Text(
                        text = "Not now",
                        style = MaterialTheme.typography.labelLarge,
                        color = InkMuted,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        )
    }
}

private tailrec fun Context.findActivityForLocation(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivityForLocation()
    else -> null
}