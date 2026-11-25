package com.example.animap.ui.map

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.NearMe
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.animap.BuildConfig
import com.example.animap.ui.components.AniMapBottomBar
import com.example.animap.ui.components.BottomBarHeight
import com.example.animap.ui.onboarding.EnsureLocationReady
import com.example.animap.ui.theme.BrandOrange
import com.example.animap.ui.theme.BrandSand
import com.example.animap.ui.theme.BrandTeal
import com.example.animap.ui.theme.InkBrown
import com.example.animap.ui.theme.InkBrownSoft
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.tileprovider.tilesource.ITileSource
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Overlay
import org.osmdroid.views.overlay.Polygon
import java.io.File
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.roundToInt
import com.example.animap.ui.home.ReportThumbnail

/**
 * MapTiler key, read from local.properties (MAPTILER_KEY=...) via BuildConfig.
 * If it is empty the app falls back to the standard OpenStreetMap server.
 */
private val MAPTILER_KEY: String = BuildConfig.MAPTILER_KEY

private val TealDark = Color(0xFF4A9993)
private val OrangeEdge = Color(0xFFC06F22)

@SuppressLint("MissingPermission") // guarded by permissionGranted
@Composable
fun MapScreen(
    onNavigateTab: (String) -> Unit,
    onOpenReportForm: () -> Unit,
    onViewDetails: (reportId: String) -> Unit,
    modifier: Modifier = Modifier,
    tasksBadge: Int = 0,
    vm: MapViewModel = viewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val fused = remember { LocationServices.getFusedLocationProviderClient(context) }

    // ---------- Location permission + high-accuracy position ----------
    var permissionGranted by remember { mutableStateOf(context.hasLocationPermission()) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result -> permissionGranted = result.values.any { it } }

    val requestPermission = {
        permissionLauncher.launch(
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        )
    }

    val refreshLocation: suspend () -> Unit = {
        if (context.hasLocationPermission()) {
            permissionGranted = true
            try {
                val loc = withTimeoutOrNull(6_000) {
                    val cts = CancellationTokenSource()
                    fused.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token).await()
                } ?: fused.lastLocation.await()

                if (loc != null) {
                    vm.onLocation(GeoPoint(loc.latitude, loc.longitude))
                }
            } catch (_: SecurityException) {
                // permission revoked mid-flight; keep the last known center
            }
        }
    }

    EnsureLocationReady(
        onLocationReady = {
            scope.launch { refreshLocation() }
        }
    )

    LaunchedEffect(permissionGranted) {
        if (permissionGranted) refreshLocation()
    }

    // ---------- OpenStreetMap view ----------
    val navHeight = BottomBarHeight + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val navHeightPx = with(density) { navHeight.roundToPx() }
    val fitPaddingPx = with(density) { 28.dp.roundToPx() }

    var zoomRaw by remember { mutableDoubleStateOf(14.5) }
    val zoomStep by remember { derivedStateOf { (zoomRaw * 2).roundToInt() } } // half-zoom steps

    val mapView = remember {
        configureOsmdroid(context)
        MapView(context).apply {
            setTileSource(buildTileSource())
            setMultiTouchControls(true)
            isTilesScaledToDpi = true // readable labels, and 1 world pixel == 1 dp (used by clustering)
            minZoomLevel = 3.0
            maxZoomLevel = 19.0
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            controller.setZoom(14.5)
            controller.setCenter(state.center)
            // Required OpenStreetMap attribution, kept above the bottom bar
            overlays.add(
                CopyrightOverlay(context).apply {
                    setAlignBottom(true)
                    setAlignRight(false)
                    setOffset(0, navHeightPx)
                }
            )
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        val listener = object : MapListener {
            override fun onScroll(event: ScrollEvent?): Boolean = false
            override fun onZoom(event: ZoomEvent?): Boolean {
                event?.let { zoomRaw = it.zoomLevel }
                return false
            }
        }
        mapView.addMapListener(listener)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.removeMapListener(listener)
            mapView.onPause()
            mapView.onDetach()
        }
    }

    // Fit the radius circle on screen (also used by the locate button)
    val fitRadius = {
        val s = vm.state.value
        val box = BoundingBox.fromGeoPoints(Polygon.pointsAsCircle(s.center, s.radiusKm * 1000.0))
        mapView.zoomToBoundingBox(box, true, fitPaddingPx)
    }
    LaunchedEffect(state.center, state.radiusKm) { fitRadius() }

    // ---------- Derived data ----------
    val visible = state.visible
    val inRange = state.inRangeCount
    val selected = state.selected
    var lastSelected by remember { mutableStateOf<MapReport?>(null) }
    LaunchedEffect(selected) { if (selected != null) lastSelected = selected }
    val sheetReport = selected ?: lastSelected

    // The selected pin is drawn separately (bigger), so keep it out of the cluster set.
    val nodes = remember(visible, state.selectedId, zoomStep) {
        clusterReports(visible.filter { it.id != state.selectedId }, zoomStep / 2.0)
    }
    val trackedOverlays = remember { mutableListOf<Overlay>() }

    Box(modifier.fillMaxSize()) {

        // ---------- Map ----------
        AndroidView(
            factory = { mapView },
            modifier = Modifier.fillMaxSize(),
            update = { map ->
                syncOverlays(
                    map = map,
                    tracked = trackedOverlays,
                    center = state.center,
                    located = state.located,
                    radiusKm = state.radiusKm,
                    nodes = nodes,
                    selected = selected,
                    onMapTap = { vm.select(null) },
                    onClusterTap = { node ->
                        map.controller.animateTo(node.position, map.zoomLevelDouble + 2.0, 400L)
                    },
                    onReportTap = { vm.select(it.id) },
                )
                map.invalidate()
            },
        )

        // ---------- Top overlay: search, chips, count + radius ----------
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SearchBar(query = state.query, onQueryChange = vm::onQuery, onFilterClick = { /* TODO: filter sheet */ })

            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MapFilter.entries.forEach { f ->
                    FilterChip(
                        label = f.label,
                        dot = f.kind?.color(),
                        selected = state.filter == f,
                        onClick = { vm.onFilter(f) },
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                CountPill(inRange)
                Spacer(Modifier.weight(1f))
                RadiusToggle(selectedKm = state.radiusKm, onSelect = vm::onRadius)
            }
        }

        // ---------- Locate button + preview sheet (sit just above the nav bar) ----------
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = navHeight),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(end = 16.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.End,
            ) {
                RoundIconButton(
                    icon = Icons.Outlined.MyLocation,
                    description = "Center on my location",
                    onClick = {
                        if (context.hasLocationPermission()) {
                            scope.launch {
                                refreshLocation()
                                fitRadius()
                            }
                        } else {
                            requestPermission()
                        }
                    },
                )
            }

            AnimatedVisibility(
                visible = selected != null,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
            ) {
                sheetReport?.let { report ->
                    ReportPreviewSheet(
                        report = report,
                        distanceKm = distanceKm(state.center, report.position),
                        onViewDetails = { onViewDetails(report.id) },
                        onDirections = { openDirections(context, report.position) },
                    )
                }
            }
        }

        // ---------- Bottom navigation ----------
        AniMapBottomBar(
            selected = "Map",
            onNavigate = onNavigateTab,
            onReport = onOpenReportForm,
            tasksBadge = tasksBadge,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

// =====================================================================
// osmdroid plumbing
// =====================================================================

private fun buildTileSource(): ITileSource =
    if (MAPTILER_KEY.isNotBlank()) {
        XYTileSource(
            "MapTilerStreets", 0, 20, 256, ".png?key=$MAPTILER_KEY",
            arrayOf("https://api.maptiler.com/maps/streets-v2/256/"),
            "© MapTiler © OpenStreetMap contributors",
        )
    } else {
        TileSourceFactory.MAPNIK
    }

/** Must run before the first MapView is created. */
private fun configureOsmdroid(context: Context) {
    Configuration.getInstance().apply {
        load(context, context.getSharedPreferences("osmdroid", Context.MODE_PRIVATE))
        // OSM tile servers require a unique, descriptive user agent with a contact
        userAgentValue = "AniMap/1.0 (student project; ${BuildConfig.CONTACT_EMAIL})"
        // cache inside the app's cache dir: no storage permission needed
        osmdroidBasePath = File(context.cacheDir, "osmdroid_v2")
        osmdroidTileCache = File(context.cacheDir, "osmdroid_v2/tiles")
    }
}

/** Rebuilds everything drawn on top of the tiles (circle, user dot, pins, clusters). */
private fun syncOverlays(
    map: MapView,
    tracked: MutableList<Overlay>,
    center: GeoPoint,
    located: Boolean,
    radiusKm: Int,
    nodes: List<MapNode>,
    selected: MapReport?,
    onMapTap: () -> Unit,
    onClusterTap: (ClusterNode) -> Unit,
    onReportTap: (MapReport) -> Unit,
) {
    map.overlays.removeAll(tracked.toSet())
    tracked.clear()

    val ctx = map.context
    val d = ctx.resources.displayMetrics.density
    fun add(o: Overlay) {
        tracked += o
        map.overlays.add(o)
    }

    // Tap on empty map -> close the preview sheet (lowest, so markers win)
    add(
        MapEventsOverlay(object : MapEventsReceiver {
            override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                onMapTap()
                return false
            }

            override fun longPressHelper(p: GeoPoint?): Boolean = false
        })
    )

    add(
        RadiusCircleOverlay(
            center = center,
            radiusMeters = radiusKm * 1000.0,
            fillColor = BrandTeal.copy(alpha = 0.14f).toArgb(),
            strokeColor = TealDark.toArgb(),
            strokePx = 2f * d,
            dashPx = 10f * d,
            gapPx = 7f * d,
        )
    )

    if (located) add(iconMarker(map, MapIcons.userDot(ctx), center, onClick = null))

    nodes.forEach { node ->
        when (node) {
            is SingleNode -> add(
                iconMarker(map, MapIcons.pin(ctx, node.report.kind, selected = false), node.position) {
                    onReportTap(node.report)
                }
            )

            is ClusterNode -> add(
                iconMarker(map, MapIcons.cluster(ctx, node.reports.size), node.position) {
                    onClusterTap(node)
                }
            )
        }
    }

    // Selected pin last = drawn on top
    selected?.let {
        add(iconMarker(map, MapIcons.pin(ctx, it.kind, selected = true), it.position, onClick = null))
    }
}

private fun iconMarker(
    map: MapView,
    icon: MapIcon,
    at: GeoPoint,
    onClick: (() -> Unit)?,
): Marker = Marker(map).apply {
    position = at
    this.icon = BitmapDrawable(map.resources, icon.bitmap)
    setAnchor(icon.anchorX, icon.anchorY)
    // Returning true consumes the tap so osmdroid's default info window never opens
    setOnMarkerClickListener { _, _ ->
        onClick?.invoke()
        true
    }
}

/** Dashed teal circle. A custom overlay so taps inside the circle still reach the map. */
private class RadiusCircleOverlay(
    private val center: GeoPoint,
    private val radiusMeters: Double,
    fillColor: Int,
    strokeColor: Int,
    strokePx: Float,
    dashPx: Float,
    gapPx: Float,
) : Overlay() {

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = fillColor
    }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = strokeColor
        strokeWidth = strokePx
        pathEffect = DashPathEffect(floatArrayOf(dashPx, gapPx), 0f)
    }

    override fun draw(canvas: Canvas, mapView: MapView, shadow: Boolean) {
        if (shadow) return
        val projection = mapView.projection
        val c = projection.toPixels(center, null)
        val edge = projection.toPixels(center.destinationPoint(radiusMeters, 90.0), null)
        val r = hypot((edge.x - c.x).toFloat(), (edge.y - c.y).toFloat())
        canvas.drawCircle(c.x.toFloat(), c.y.toFloat(), r, fillPaint)
        canvas.drawCircle(c.x.toFloat(), c.y.toFloat(), r, strokePaint)
    }
}

// =====================================================================
// UI pieces
// =====================================================================

@Composable
private fun SearchBar(query: String, onQueryChange: (String) -> Unit, onFilterClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
    ) {
        Row(
            Modifier.padding(start = 18.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.Search, contentDescription = null, tint = InkBrown)
            Spacer(Modifier.width(12.dp))
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = InkBrown),
                cursorBrush = SolidColor(BrandOrange),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    if (query.isEmpty()) {
                        Text(
                            "Search area or animal",
                            style = MaterialTheme.typography.bodyLarge,
                            color = InkBrownSoft,
                        )
                    }
                    inner()
                },
            )
            Surface(
                onClick = onFilterClick,
                shape = CircleShape,
                color = BrandSand.copy(alpha = 0.6f),
                modifier = Modifier.size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Tune, contentDescription = "Filters", tint = InkBrown)
                }
            }
        }
    }
}

@Composable
private fun FilterChip(label: String, dot: Color?, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) BrandOrange else MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp,
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (dot != null) {
                Box(
                    Modifier
                        .size(10.dp)
                        .background(dot, CircleShape)
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = InkBrown,
            )
        }
    }
}

@Composable
private fun CountPill(count: Int) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp,
    ) {
        Text(
            text = if (count == 1) "1 report in range" else "$count reports in range",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = InkBrown,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
        )
    }
}

@Composable
private fun RadiusToggle(selectedKm: Int, onSelect: (Int) -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 3.dp,
    ) {
        Row(Modifier.padding(4.dp)) {
            listOf(1, 2).forEach { km ->
                val isSelected = km == selectedKm
                Box(
                    Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) BrandOrange else Color.Transparent)
                        .clickable { onSelect(km) }
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "$km km",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = InkBrown,
                    )
                }
            }
        }
    }
}

@Composable
private fun RoundIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 4.dp,
        modifier = Modifier.size(52.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = description, tint = InkBrown)
        }
    }
}

@Composable
private fun ReportPreviewSheet(
    report: MapReport,
    distanceKm: Double,
    onViewDetails: () -> Unit,
    onDirections: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 10.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        // Extra bottom padding keeps the buttons clear of the raised Report button.
        Column(
            Modifier.padding(
                start = 16.dp,
                end = 16.dp,
                top = 10.dp,
                bottom = 40.dp
            )
        ) {
            Box(
                Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(40.dp)
                    .height(4.dp)
                    .background(BrandSand, CircleShape)
            )

            Spacer(Modifier.height(16.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                ReportThumbnail(
                    photoUrl = report.photoUrl,
                    animal = report.animal,
                    isInjured = report.kind == PinKind.CRITICAL,
                    modifier = Modifier.size(76.dp)
                )

                Spacer(Modifier.width(14.dp))

                Column {
                    Text(
                        report.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = InkBrown,
                    )

                    Spacer(Modifier.height(8.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KindChip(report.kind)
                        StatusChip(report.status)
                    }

                    Spacer(Modifier.height(6.dp))

                    Text(
                        "${formatKm(distanceKm)} · ${timeAgo(report.createdAtMillis)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkBrownSoft,
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                ChunkyButton(
                    text = "View details",
                    onClick = onViewDetails,
                    modifier = Modifier.weight(1f),
                )

                Spacer(Modifier.width(12.dp))

                Surface(
                    onClick = onDirections,
                    shape = CircleShape,
                    color = BrandSand,
                    modifier = Modifier.size(56.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Outlined.NearMe,
                            contentDescription = "Directions",
                            tint = InkBrown
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KindChip(kind: PinKind) {
    val bg = when (kind) {
        PinKind.UNVERIFIED -> MaterialTheme.colorScheme.surface
        else -> kind.color()
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg,
        border = if (kind == PinKind.UNVERIFIED) BorderStroke(1.5.dp, InkBrownSoft) else null,
    ) {
        Text(
            kind.label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = kind.onColor(),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun StatusChip(status: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, InkBrownSoft.copy(alpha = 0.5f)),
    ) {
        Text(
            status,
            style = MaterialTheme.typography.labelMedium,
            color = InkBrownSoft,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

/** Orange pill with a darker ledge, same look as the auth buttons. */
@Composable
private fun ChunkyButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val pill = RoundedCornerShape(50)
    Box(modifier.height(60.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(56.dp)
                .align(Alignment.BottomCenter)
                .clip(pill)
                .background(OrangeEdge)
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(54.dp)
                .align(Alignment.TopCenter)
                .clip(pill)
                .background(BrandOrange)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Text(text, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleMedium, color = InkBrown)
        }
    }
}

// =====================================================================
// Helpers
// =====================================================================

private fun formatKm(km: Double): String = String.format(Locale.getDefault(), "%.1f km", km)

private fun Context.hasLocationPermission(): Boolean =
    ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

private fun openDirections(context: Context, to: GeoPoint) {
    val nav = Intent(
        Intent.ACTION_VIEW,
        Uri.parse("google.navigation:q=${to.latitude},${to.longitude}")
    ).setPackage("com.google.android.apps.maps")
    val fallback = Intent(
        Intent.ACTION_VIEW,
        Uri.parse("geo:${to.latitude},${to.longitude}?q=${to.latitude},${to.longitude}")
    )
    try {
        context.startActivity(nav)
    } catch (_: Exception) {
        try {
            context.startActivity(fallback)
        } catch (_: Exception) {
            // no maps app installed; nothing else to do
        }
    }
}