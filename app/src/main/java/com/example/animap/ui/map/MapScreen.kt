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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.NearMe
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.animap.ui.home.ReportThumbnail
import com.example.animap.ui.onboarding.EnsureLocationReady
import com.example.animap.ui.theme.BrandOrange
import com.example.animap.ui.theme.BrandSand
import com.example.animap.ui.theme.BrandTeal
import com.example.animap.ui.theme.InkBrown
import com.example.animap.ui.theme.InkBrownSoft
import com.example.animap.ui.theme.OutlineSoft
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

private val MAPTILER_KEY: String = BuildConfig.MAPTILER_KEY

private val TealDark = Color(0xFF4A9993)
private val OrangeEdge = Color(0xFFC06F22)

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("MissingPermission")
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

    var showLegendSheet by remember { mutableStateOf(false) }
    var activeCluster by remember { mutableStateOf<ClusterNode?>(null) }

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
                // Keep last known center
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
    val zoomStep by remember { derivedStateOf { (zoomRaw * 2).roundToInt() } }

    val mapView = remember {
        configureOsmdroid(context)
        MapView(context).apply {
            setTileSource(buildTileSource())
            setMultiTouchControls(true)
            isTilesScaledToDpi = true
            minZoomLevel = 3.0
            maxZoomLevel = 19.0
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            controller.setZoom(14.5)
            controller.setCenter(state.center)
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

    val nodes = remember(visible, state.selectedId, zoomStep) {
        clusterReports(visible.filter { it.id != state.selectedId }, zoomStep / 2.0)
    }
    val trackedOverlays = remember { mutableListOf<Overlay>() }

    LaunchedEffect(nodes, state.center, state.located, state.radiusKm, selected) {
        syncOverlays(
            map = mapView,
            tracked = trackedOverlays,
            center = state.center,
            located = state.located,
            radiusKm = state.radiusKm,
            nodes = nodes,
            selected = selected,
            onMapTap = {
                vm.select(null)
                activeCluster = null
            },
            onClusterTap = { node ->
                val isCoLocated = node.reports.all {
                    distanceKm(node.position, it.position) < 0.015
                }
                if (mapView.zoomLevelDouble >= 18.0 || isCoLocated) {
                    vm.select(null)
                    activeCluster = node
                } else {
                    mapView.controller.animateTo(node.position, mapView.zoomLevelDouble + 2.0, 400L)
                }
            },
            onReportTap = {
                activeCluster = null
                vm.select(it.id)
            },
        )
        mapView.invalidate()
    }

    Box(modifier.fillMaxSize()) {

        // ---------- Map ----------
        AndroidView(
            factory = { mapView },
            modifier = Modifier.fillMaxSize(),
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
            SearchBar(
                query = state.query,
                onQueryChange = vm::onQuery,
                onClearQuery = { vm.onQuery("") },
                onFilterClick = { showLegendSheet = true },
            )

            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MapFilter.entries.forEach { f ->
                    FilterChip(
                        label = f.label,
                        dot = f.kind?.color(),
                        selected = state.filter == f,
                        onClick = {
                            activeCluster = null
                            vm.onFilter(f)
                        },
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                CountPill(inRange)
                Spacer(Modifier.weight(1f))
                RadiusToggle(selectedKm = state.radiusKm, onSelect = vm::onRadius)
            }
        }

        // ---------- Locate button + preview sheet ----------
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
                    val navTarget = state.selectedExactPoint ?: report.position
                    ReportPreviewSheet(
                        report = report,
                        distanceKm = distanceKm(state.center, navTarget),
                        hasExactPin = state.selectedExactPoint != null,
                        onViewDetails = { onViewDetails(report.id) },
                        onDirections = { openDirections(context, navTarget) },
                    )
                }
            }
        }

        // ---------- Bottom navigation ----------
        AniMapBottomBar(
            selected = "Map",
            onNavigate = onNavigateTab,
            onReport = onOpenReportForm,
            tasksBadge = maxOf(tasksBadge, state.myTasksCount),
            modifier = Modifier.align(Alignment.BottomCenter),
        )

        if (showLegendSheet) {
            ModalBottomSheet(
                onDismissRequest = { showLegendSheet = false },
                containerColor = MaterialTheme.colorScheme.surface,
            ) {
                MapLegendSheetContent(
                    activeFilter = state.filter,
                    onSelectFilter = {
                        activeCluster = null
                        vm.onFilter(it)
                        showLegendSheet = false
                    },
                )
            }
        }

        activeCluster?.let { cluster ->
            ModalBottomSheet(
                onDismissRequest = { activeCluster = null },
                containerColor = MaterialTheme.colorScheme.surface,
            ) {
                ClusterReportsSheetContent(
                    reports = cluster.reports,
                    userCenter = state.center,
                    onSelectReport = { report ->
                        activeCluster = null
                        vm.select(report.id)
                    },
                )
            }
        }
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

private fun configureOsmdroid(context: Context) {
    Configuration.getInstance().apply {
        load(context, context.getSharedPreferences("osmdroid", Context.MODE_PRIVATE))
        userAgentValue = "AniMap/1.0 (student project; ${BuildConfig.CONTACT_EMAIL})"
        osmdroidBasePath = File(context.cacheDir, "osmdroid_v2")
        osmdroidTileCache = File(context.cacheDir, "osmdroid_v2/tiles")
    }
}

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
                iconMarker(map, MapIcons.cluster(ctx, node.reports.size, node.highestKind), node.position) {
                    onClusterTap(node)
                }
            )
        }
    }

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
    setOnMarkerClickListener { _, _ ->
        onClick?.invoke()
        true
    }
}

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

// UI pieces
@Composable
private fun SearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    onFilterClick: () -> Unit,
) {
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
                            "Search condition, status, or animal",
                            style = MaterialTheme.typography.bodyLarge,
                            color = InkBrownSoft,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    inner()
                },
            )
            if (query.isNotEmpty()) {
                Surface(
                    onClick = onClearQuery,
                    shape = CircleShape,
                    color = Color.Transparent,
                    modifier = Modifier.size(36.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Outlined.Close,
                            contentDescription = "Clear search",
                            tint = InkBrownSoft,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Spacer(Modifier.width(4.dp))
            }
            Surface(
                onClick = onFilterClick,
                shape = CircleShape,
                color = BrandSand.copy(alpha = 0.6f),
                modifier = Modifier.size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Tune, contentDescription = "Pin legend", tint = InkBrown)
                }
            }
        }
    }
}

@Composable
private fun ClusterReportsSheetContent(
    reports: List<MapReport>,
    userCenter: GeoPoint,
    onSelectReport: (MapReport) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "${reports.size} reports in this area",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = InkBrown,
        )
        Text(
            text = "Select a report to preview its location or open full details.",
            style = MaterialTheme.typography.bodySmall,
            color = InkBrownSoft,
        )

        reports.forEach { report ->
            Surface(
                onClick = { onSelectReport(report) },
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFFFFFDF9),
                border = BorderStroke(1.dp, OutlineSoft),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ReportThumbnail(
                        photoUrl = report.photoUrl,
                        animal = report.animal,
                        isInjured = report.kind == PinKind.CRITICAL,
                        modifier = Modifier.size(56.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = report.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = InkBrown,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            KindChip(report.kind)
                            StatusChip(report.status)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${formatKm(distanceKm(userCenter, report.position))} · ${timeAgo(report.createdAtMillis)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkBrownSoft,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MapLegendSheetContent(
    activeFilter: MapFilter,
    onSelectFilter: (MapFilter) -> Unit,
) {
    val legendItems = listOf(
        Triple(PinKind.CRITICAL, "Critical", "Life-threatening injury or severe distress"),
        Triple(PinKind.URGENT, "High / Urgent", "Needs timely rescue or medical attention"),
        Triple(PinKind.MODERATE, "Moderate / Low", "Stray or lost animal needing food or check-in"),
        Triple(PinKind.UNVERIFIED, "Unverified", "Severity not specified yet"),
        Triple(PinKind.RESOLVED, "Resolved", "Fed, treated, or rescued by a volunteer"),
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Map Pin Guide",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = InkBrown,
        )
        Text(
            text = "Tap any category to filter pins on the map. Public pins show an approximate area until you claim a task.",
            style = MaterialTheme.typography.bodySmall,
            color = InkBrownSoft,
        )

        legendItems.forEach { (kind, title, desc) ->
            val targetFilter = MapFilter.entries.firstOrNull { it.kind == kind } ?: MapFilter.ALL
            val isSelected = activeFilter == targetFilter
            Surface(
                onClick = { onSelectFilter(targetFilter) },
                shape = RoundedCornerShape(14.dp),
                color = if (isSelected) BrandSand.copy(alpha = 0.55f) else Color(0xFFFFFDF9),
                border = BorderStroke(1.dp, if (isSelected) BrandOrange else OutlineSoft),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = kind.color(),
                        border = if (kind == PinKind.UNVERIFIED) BorderStroke(1.5.dp, InkBrown) else null,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = kind.glyph(),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = kind.onColor(),
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = InkBrown,
                        )
                        Text(
                            text = desc,
                            style = MaterialTheme.typography.bodySmall,
                            color = InkBrownSoft,
                        )
                    }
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
                color = if (selected) Color.White else InkBrown,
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
                        color = if (isSelected) Color.White else InkBrown,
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
    hasExactPin: Boolean,
    onViewDetails: () -> Unit,
    onDirections: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 10.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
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

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        report.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = InkBrown,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Spacer(Modifier.height(8.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KindChip(report.kind)
                        StatusChip(report.status)
                    }

                    Spacer(Modifier.height(6.dp))

                    val areaSuffix = if (hasExactPin) " · Exact pin" else " · Approx. area"
                    Text(
                        "${formatKm(distanceKm)} · ${timeAgo(report.createdAtMillis)}$areaSuffix",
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
            Text(text, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleMedium, color = Color.White)
        }
    }
}

// Helpers

private fun formatKm(km: Double): String = String.format(Locale.US, "%.1f km", km)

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
            // No maps app installed
        }
    }
}