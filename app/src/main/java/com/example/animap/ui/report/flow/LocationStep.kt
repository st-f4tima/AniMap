package com.example.animap.ui.report.flow

import android.Manifest
import android.graphics.drawable.BitmapDrawable
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.animap.BuildConfig
import com.example.animap.ui.components.AniMapIconButton
import com.example.animap.ui.map.MapIcons
import com.example.animap.ui.theme.AniMapTheme
import com.example.animap.ui.theme.BrandTealDeep
import com.example.animap.ui.theme.BrandTealTint
import com.example.animap.ui.theme.Cream
import com.example.animap.ui.theme.ErrorContainer
import com.example.animap.ui.theme.ErrorRed
import com.example.animap.ui.theme.InkBrown
import com.example.animap.ui.theme.InkBrownSoft
import com.example.animap.ui.theme.OutlineSoft
import com.example.animap.ui.theme.Success
import com.example.animap.ui.theme.SuccessContainer
import com.example.animap.ui.theme.SurfaceMid
import com.example.animap.ui.theme.SurfaceWhite
import kotlinx.coroutines.delay
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.tileprovider.tilesource.ITileSource
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

@Composable
internal fun LocationStep(
    state: ReportFlowState,
    onCenterChanged: (GeoPoint) -> Unit,
    onLocateMe: () -> Unit,
    onAddressChange: (String) -> Unit,
    onPermissionResult: () -> Unit,
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasPermission by remember { mutableStateOf(!isPreview && hasLocationPermission(context)) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        hasPermission = result.values.any { it }
        if (hasPermission) onPermissionResult()
    }
    LaunchedEffect(isPreview) {
        if (isPreview) return@LaunchedEffect
        if (!hasPermission) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                )
            )
        } else if (state.device == null) {
            onPermissionResult()
        }
    }

    // True while WE move the map, so the scroll listener doesn't count it as the user dragging.
    val programmatic = remember { AtomicBoolean(true) }
    val currentOnCenter by rememberUpdatedState(onCenterChanged)

    val mapView = remember(isPreview) {
        if (isPreview) null else {
            configureReportMap(context)
            MapView(context).apply {
                setTileSource(buildReportTileSource())
                setMultiTouchControls(true)
                isTilesScaledToDpi = true
                minZoomLevel = 3.0
                maxZoomLevel = 19.0
                zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
                overlayManager.tilesOverlay.loadingBackgroundColor = android.graphics.Color.rgb(0xF3, 0xE6, 0xD6)
                overlayManager.tilesOverlay.loadingLineColor = android.graphics.Color.TRANSPARENT
                controller.setZoom(17.0)
                controller.setCenter(state.pin)
                postDelayed({ programmatic.set(false) }, 700)
            }
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val activeMap = mapView ?: return@DisposableEffect onDispose { }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> activeMap.onResume()
                Lifecycle.Event.ON_PAUSE -> activeMap.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        val listener = object : MapListener {
            override fun onScroll(event: ScrollEvent?): Boolean {
                if (!programmatic.get()) {
                    val c = activeMap.mapCenter
                    currentOnCenter(GeoPoint(c.latitude, c.longitude))
                }
                return false
            }

            override fun onZoom(event: ZoomEvent?): Boolean = false
        }
        activeMap.addMapListener(listener)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            activeMap.removeMapListener(listener)
            activeMap.onPause()
            activeMap.onDetach()
        }
    }

    // GPS arrived or "locate me" tapped: glide the map to the pin.
    LaunchedEffect(state.recenterTick, mapView) {
        val activeMap = mapView ?: return@LaunchedEffect
        programmatic.set(true)
        activeMap.controller.animateTo(state.pin, 17.0, 350L)
        delay(700)
        programmatic.set(false)
    }

    // Teal-dot marker for where the phone actually is.
    LaunchedEffect(state.device, mapView) {
        val activeMap = mapView ?: return@LaunchedEffect
        activeMap.overlays.removeAll { it is Marker }
        state.device?.let { device ->
            val dot = MapIcons.userDot(context)
            activeMap.overlays.add(
                Marker(activeMap).apply {
                    position = device
                    icon = BitmapDrawable(context.resources, dot.bitmap)
                    setAnchor(dot.anchorX, dot.anchorY)
                    setOnMarkerClickListener { _, _ -> true }
                }
            )
        }
        activeMap.invalidate()
    }

    // Offline: use only the cached tiles instead of retrying the network.
    LaunchedEffect(state.online, mapView) {
        mapView?.setUseDataConnection(state.online)
    }

    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Box(
            Modifier
                .weight(1f)
                .heightIn(min = 160.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(SurfaceMid),
        ) {
            if (mapView != null) {
                AndroidView(factory = { mapView }, modifier = Modifier.fillMaxSize())
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(BrandTealTint.copy(alpha = 0.45f))
                )
            }

            // Fixed pin: the tip sits exactly on the map centre.
            Box(Modifier.align(Alignment.Center), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .size(width = 24.dp, height = 8.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.22f))
                )
                ReportPin(Modifier.offset(y = (-29).dp))
            }

            if (!state.pinMoved) {
                Box(
                    Modifier
                        .align(Alignment.Center)
                        .offset(y = (-84).dp)
                        .clip(CircleShape)
                        .background(InkBrown.copy(alpha = 0.9f))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Text(
                        "Drag to adjust",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = SurfaceWhite,
                    )
                }
            }

            if (!state.online) {
                Box(
                    Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                        .clip(CircleShape)
                        .background(InkBrown.copy(alpha = 0.9f))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        "Offline map: saved areas only",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = SurfaceWhite,
                    )
                }
            }

            AniMapIconButton(
                icon = Icons.Outlined.MyLocation,
                contentDescription = "Use my location",
                contentColor = BrandTealDeep,
                size = 52.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp)
                    .shadow(4.dp, CircleShape),
                onClick = {
                    if (!hasPermission) {
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION,
                            )
                        )
                    } else {
                        onLocateMe()
                    }
                },
            )
        }

        Spacer(Modifier.height(12.dp))

        FlowCard {
            GpsChip(state.gps)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = state.addressNote,
                onValueChange = onAddressChange,
                singleLine = true,
                leadingIcon = { Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = BrandTealDeep) },
                trailingIcon = { Icon(Icons.Outlined.Edit, contentDescription = "Edit landmark", tint = InkBrownSoft) },
                placeholder = { Text("Add a landmark, like “near the bus stop”", color = InkBrownSoft.copy(alpha = 0.6f)) },
                textStyle = TextStyle(fontWeight = FontWeight.Bold, color = InkBrown),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = SurfaceWhite,
                    unfocusedContainerColor = SurfaceWhite,
                    focusedBorderColor = BrandTealDeep,
                    unfocusedBorderColor = OutlineSoft,
                    cursorColor = BrandTealDeep,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Lock, contentDescription = null, tint = InkBrownSoft, modifier = Modifier.size(18.dp))
                Text(
                    "The public map shows an approximate area. Only the volunteer who claims this report sees the exact pin.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkBrownSoft,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun GpsChip(gps: GpsStatus) {
    val (container, content, text) = when (gps) {
        GpsStatus.Searching -> Triple(BrandTealTint, BrandTealDeep, "Finding your location…")
        is GpsStatus.Locked -> Triple(SuccessContainer, Success, "Exact spot found · within ${gps.meters} m")
        is GpsStatus.Approx -> Triple(
            BrandTealTint,
            BrandTealDeep,
            if (gps.meters != null) "Close by (within ${gps.meters} m) · drag to adjust" else "Approximate spot · drag to adjust",
        )
        GpsStatus.Unavailable -> Triple(ErrorContainer, ErrorRed, "No location yet. Drag the map to the spot")
    }
    Row(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(container)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        when (gps) {
            GpsStatus.Searching -> CircularProgressIndicator(color = content, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
            is GpsStatus.Locked -> Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = content, modifier = Modifier.size(20.dp))
            else -> Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = content, modifier = Modifier.size(20.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = content)
    }
}

// ---- osmdroid setup ----

private fun buildReportTileSource(): ITileSource {
    val key = BuildConfig.MAPTILER_KEY
    return if (key.isNotBlank()) {
        XYTileSource(
            "MapTilerStreets", 0, 20, 256, ".png?key=$key",
            arrayOf("https://api.maptiler.com/maps/streets-v2/256/"),
            "© MapTiler © OpenStreetMap contributors",
        )
    } else {
        TileSourceFactory.MAPNIK
    }
}

private fun configureReportMap(context: android.content.Context) {
    Configuration.getInstance().apply {
        load(context, context.getSharedPreferences("osmdroid", android.content.Context.MODE_PRIVATE))
        userAgentValue = "AniMap/1.0 (student project; ${BuildConfig.CONTACT_EMAIL})"
        osmdroidBasePath = File(context.cacheDir, "osmdroid_v2")
        osmdroidTileCache = File(context.cacheDir, "osmdroid_v2/tiles")
    }
}

@Preview(showBackground = true)
@Composable
private fun LocationStepPreview() {
    AniMapTheme {
        Box(Modifier.background(Cream).padding(top = 12.dp)) {
            LocationStep(
                state = ReportFlowState(
                    gps = GpsStatus.Locked(12),
                    addressNote = "Rizal Ave, near the bakery",
                ),
                onCenterChanged = {},
                onLocateMe = {},
                onAddressChange = {},
                onPermissionResult = {},
            )
        }
    }
}