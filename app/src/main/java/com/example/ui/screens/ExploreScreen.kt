package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.core.UserPreferences
import com.example.domain.CommunityProject
import com.example.domain.HealthState
import com.example.domain.PriorityBand
import com.example.domain.ReferenceCatalog
import com.example.domain.ShadeReport
import com.example.domain.TreePassport
import com.example.domain.UiState
import com.example.ui.components.CityPickerDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HealthBadge
import com.example.ui.components.PriorityBadge
import com.example.ui.components.openInGoogleMaps
import java.util.Locale
import kotlin.math.cos
import kotlin.math.roundToInt

private const val BASE_PIXELS_PER_DEG = 2400f

@SuppressLint("MissingPermission")
private fun readDeviceLocation(context: Context): Pair<Double, Double>? {
    return try {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val gps = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
        val net = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
        val best = gps ?: net ?: return null
        best.latitude to best.longitude
    } catch (_: Exception) {
        null
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(
    preferences: UserPreferences,
    reportsState: UiState<List<ShadeReport>>,
    treesState: UiState<List<TreePassport>>,
    projectsState: UiState<List<CommunityProject>>,
    onSelectCity: (String, String) -> Unit,
    onOpenReportDetail: (ShadeReport) -> Unit,
    onOpenTreePassport: (TreePassport) -> Unit,
    onOpenReportForm: () -> Unit,
    onJoinProject: (CommunityProject) -> Unit,
    onAnalyzeWithCopilotMaps: (String) -> Unit
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(MapFilter.ALL) }
    var listMode by remember { mutableStateOf(false) }
    var showCityPicker by remember { mutableStateOf(false) }
    var showLayerSheet by remember { mutableStateOf(false) }
    var layers by remember { mutableStateOf(MapLayerState()) }
    var selectedPin by remember { mutableStateOf<MapRecordItem?>(null) }

    val cityCenter = ReferenceCatalog.findCity(preferences.city)
    var userGpsLatLng by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var anchorLat by remember(cityCenter.city) { mutableDoubleStateOf(cityCenter.latitude) }
    var anchorLng by remember(cityCenter.city) { mutableDoubleStateOf(cityCenter.longitude) }
    var gpsStatusHint by remember { mutableStateOf<String?>(null) }

    var scale by remember { mutableFloatStateOf(1.15f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            val coords = readDeviceLocation(context)
            if (coords != null) {
                userGpsLatLng = coords
                anchorLat = coords.first
                anchorLng = coords.second
                panOffset = Offset.Zero
                scale = 1.6f
                gpsStatusHint = "Centered on your GPS"
            } else {
                gpsStatusHint = "No recent GPS fix — showing ${cityCenter.city}"
            }
        } else {
            gpsStatusHint = "Location permission denied — showing ${cityCenter.city}"
        }
    }

    val reports = (reportsState as? UiState.Success)?.data.orEmpty()
    val trees = (treesState as? UiState.Success)?.data.orEmpty()
    val projects = (projectsState as? UiState.Success)?.data.orEmpty()

    val reportItems = remember(reports, activeFilter, searchQuery) {
        reports.map { MapRecordItem.ReportItem(it) }.filter { item ->
            val band = PriorityBand.safeFrom(item.report.priorityBand)
            val matchesFilter = when (activeFilter) {
                MapFilter.ALL, MapFilter.SHADE_GAPS -> true
                MapFilter.HIGH_PRIORITY -> band == PriorityBand.HIGH
                MapFilter.MEDIUM_PRIORITY -> band == PriorityBand.MEDIUM
                MapFilter.LOW_PRIORITY -> band == PriorityBand.LOW
                MapFilter.TREES, MapFilter.PROJECTS -> false
            }
            matchesFilter && (searchQuery.isBlank() ||
                item.title.contains(searchQuery, ignoreCase = true) ||
                item.subtitle.contains(searchQuery, ignoreCase = true))
        }
    }

    val treeItems = remember(trees, activeFilter, searchQuery) {
        if (activeFilter != MapFilter.ALL && activeFilter != MapFilter.TREES) emptyList()
        else trees.map { MapRecordItem.TreeItem(it) }.filter {
            searchQuery.isBlank() ||
                it.title.contains(searchQuery, ignoreCase = true) ||
                it.subtitle.contains(searchQuery, ignoreCase = true)
        }
    }

    val projectItems = remember(projects, activeFilter, searchQuery) {
        if (activeFilter != MapFilter.ALL && activeFilter != MapFilter.PROJECTS) emptyList()
        else projects.map { MapRecordItem.ProjectItem(it) }.filter {
            searchQuery.isBlank() ||
                it.title.contains(searchQuery, ignoreCase = true) ||
                it.subtitle.contains(searchQuery, ignoreCase = true)
        }
    }

    val visiblePinItems = remember(reportItems, treeItems, projectItems, layers) {
        buildList<MapRecordItem> {
            if (layers.showShadeGaps) addAll(reportItems)
            if (layers.showTrees) addAll(treeItems)
            if (layers.showProjects) addAll(projectItems)
        }
    }

    val heatClusters = remember(reportItems) {
        computeHeatClusters(reportItems, clusterRadiusKm = 0.75)
    }

    val highHeatCount = remember(reportItems) {
        reportItems.count { it.report.priorityBand == PriorityBand.HIGH.name }
    }
    val avgPriority = remember(reportItems) {
        if (reportItems.isEmpty()) 0 else reportItems.map { it.report.priorityScore.toInt() }.average().roundToInt()
    }

    val refLatLng = userGpsLatLng ?: (anchorLat to anchorLng)
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.35f || isSystemInDarkTheme()

    val infinitePulse = rememberInfiniteTransition(label = "mapPulse")
    val pulseScale by infinitePulse.animateFloat(
        initialValue = 1f,
        targetValue = 1.65f,
        animationSpec = infiniteRepeatable(tween(1200), RepeatMode.Restart),
        label = "pulseScale"
    )
    val pulseAlpha by infinitePulse.animateFloat(
        initialValue = 0.55f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(1200), RepeatMode.Restart),
        label = "pulseAlpha"
    )

    if (showCityPicker) {
        CityPickerDialog(
            selectedCity = preferences.city,
            onSelect = {
                onSelectCity(it.countryCode, it.city)
                anchorLat = it.latitude
                anchorLng = it.longitude
                userGpsLatLng = null
                gpsStatusHint = null
                panOffset = Offset.Zero
                scale = 1.15f
                selectedPin = null
            },
            onDismiss = { showCityPicker = false }
        )
    }

    if (showLayerSheet) {
        ModalBottomSheet(onDismissRequest = { showLayerSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Map Layers",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    "Thermal plumes and cooling halos are computed directly from submitted shade-gap reports and registered trees.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LayerToggleRow(
                    title = "Urban Heat Islands",
                    subtitle = "Density heat contours from sun-exposed reports",
                    checked = layers.showHeatIslands,
                    onCheckedChange = { layers = layers.copy(showHeatIslands = it) }
                )
                LayerToggleRow(
                    title = "Canopy Cooling Halos",
                    subtitle = "Cool shade zones around registered trees",
                    checked = layers.showCanopyCooling,
                    onCheckedChange = { layers = layers.copy(showCanopyCooling = it) }
                )
                LayerToggleRow(
                    title = "Shade Gap Pins",
                    subtitle = "${reportItems.size} discovered shade-gap reports",
                    checked = layers.showShadeGaps,
                    onCheckedChange = { layers = layers.copy(showShadeGaps = it) }
                )
                LayerToggleRow(
                    title = "Tree Passport Pins",
                    subtitle = "${treeItems.size} tracked trees",
                    checked = layers.showTrees,
                    onCheckedChange = { layers = layers.copy(showTrees = it) }
                )
                LayerToggleRow(
                    title = "Community Projects",
                    subtitle = "${projectItems.size} local planting drives",
                    checked = layers.showProjects,
                    onCheckedChange = { layers = layers.copy(showProjects = it) }
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Search, City & Filter Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search heat spots, shade gaps, trees…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("explore_search_input")
                )
                IconButton(
                    onClick = { listMode = !listMode },
                    modifier = Modifier
                        .semantics { contentDescription = if (listMode) "Switch to map view" else "Switch to list view" }
                        .testTag("explore_toggle_view")
                ) {
                    Icon(
                        imageVector = if (listMode) Icons.Rounded.Map else Icons.Rounded.FormatListBulleted,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = false,
                    onClick = { showCityPicker = true },
                    label = { Text(preferences.city) },
                    leadingIcon = {
                        Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                )
                MapFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = activeFilter == filter,
                        onClick = { activeFilter = filter },
                        label = { Text(filter.label) },
                        modifier = Modifier.testTag("map_filter_${filter.name.lowercase()}")
                    )
                }
            }

            // Live Heat-Island Summary Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MiniStatPill(
                    label = "Hotspots",
                    value = "$highHeatCount",
                    tint = Color(0xFFD93F2B),
                    modifier = Modifier.weight(1f)
                )
                MiniStatPill(
                    label = "Shade Gaps",
                    value = "${reportItems.size}",
                    tint = Color(0xFFD97706),
                    modifier = Modifier.weight(1f)
                )
                MiniStatPill(
                    label = "Cool Trees",
                    value = "${treeItems.size}",
                    tint = Color(0xFF1E7E4A),
                    modifier = Modifier.weight(1f)
                )
                MiniStatPill(
                    label = "Avg Score",
                    value = if (reportItems.isEmpty()) "—" else "$avgPriority",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (listMode) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (visiblePinItems.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.WbSunny,
                            title = "No matching records yet",
                            subtitle = "Report a shade gap in ${preferences.city} to populate urban heat-island data, or use Copilot Maps Grounding to discover exposed locations.",
                            actionLabel = "Report Shade Gap",
                            onAction = onOpenReportForm
                        )
                    }
                } else {
                    items(visiblePinItems, key = { it.id }) { item ->
                        MapItemCard(
                            item = item,
                            distanceText = formatDistance(haversineDistanceKm(refLatLng.first, refLatLng.second, item.lat, item.lng)),
                            onOpenReportDetail = onOpenReportDetail,
                            onOpenTreePassport = onOpenTreePassport,
                            onJoinProject = onJoinProject,
                            onAnalyzeInCopilot = onAnalyzeWithCopilotMaps,
                            onDismiss = null
                        )
                    }
                }
            }
        } else {
            // Interactive Urban Heat Island & Shade Gap Map Canvas
            val density = LocalDensity.current
            val pixelsPerDeg = BASE_PIXELS_PER_DEG * scale

            // Compute accurate scale bar length (~100m - 5km)
            val metersPerDegLng = 111_320.0 * cos(Math.toRadians(anchorLat)).coerceAtLeast(0.25)
            val targetBarPx = with(density) { 80.dp.toPx() }
            val rawMeters = (targetBarPx / pixelsPerDeg) * metersPerDegLng
            val niceMeters = listOf(100, 250, 500, 1000, 2000, 5000, 10000, 20000)
                .firstOrNull { it >= rawMeters * 0.7 } ?: 20000
            val scaleBarLabel = if (niceMeters >= 1000) "${niceMeters / 1000} km" else "$niceMeters m"
            val scaleBarWidthDp = with(density) {
                ((niceMeters / metersPerDegLng) * pixelsPerDeg).toFloat().coerceIn(48f, 160f).toDp()
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(if (isDark) Color(0xFF0F1B17) else Color(0xFFEDF2E8))
                    .onSizeChanged { canvasSize = it }
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            scale = (scale * zoom).coerceIn(0.65f, 4.5f)
                            panOffset += pan
                        }
                    }
                    .testTag("interactive_heat_map")
            ) {
                // Basemap + Urban Heat Island Plumes + Canopy Cooling Halos
                val baseLand = if (isDark) Color(0xFF14241E) else Color(0xFFE7EDE1)
                val blockTint = if (isDark) Color(0xFF192D26) else Color(0xFFDDE6D5)
                val parkTint = if (isDark) Color(0xFF1A3A2B) else Color(0xFFCBE3C2)
                val waterTint = if (isDark) Color(0xFF153445) else Color(0xFFBEDCEB)
                val roadMinor = if (isDark) Color(0xFF243C33) else Color(0xFFFFFFFF).copy(alpha = 0.75f)
                val roadMajor = if (isDark) Color(0xFF2E4B40) else Color(0xFFFFFBF2)
                val gridStroke = if (isDark) Color(0xFF2C483E).copy(alpha = 0.35f) else Color(0xFF8FA695).copy(alpha = 0.30f)

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val centerX = w / 2f + panOffset.x
                    val centerY = h / 2f + panOffset.y
                    val cell = 84.dp.toPx() * scale

                    drawRect(baseLand)

                    // Subtle urban city-block tiles
                    for (ix in -5..5) {
                        for (iy in -5..5) {
                            val bx = centerX + ix * cell + 8.dp.toPx() * scale
                            val by = centerY + iy * cell + 8.dp.toPx() * scale
                            val bw = cell - 16.dp.toPx() * scale
                            val bh = cell - 16.dp.toPx() * scale
                            if (bx + bw > 0 && bx < w && by + bh > 0 && by < h) {
                                drawRoundRect(
                                    color = if ((ix + iy * 3) % 5 == 0) parkTint else blockTint,
                                    topLeft = Offset(bx, by),
                                    size = Size(bw, bh),
                                    cornerRadius = CornerRadius(10.dp.toPx() * scale)
                                )
                            }
                        }
                    }

                    // Gentle waterway curve anchored to city coordinate frame
                    val riverPath = Path().apply {
                        moveTo(centerX - cell * 5.2f, centerY - cell * 1.4f)
                        cubicTo(
                            centerX - cell * 1.8f, centerY - cell * 0.2f,
                            centerX + cell * 1.2f, centerY - cell * 2.2f,
                            centerX + cell * 5.5f, centerY + cell * 0.9f
                        )
                    }
                    drawPath(
                        path = riverPath,
                        color = waterTint,
                        style = Stroke(width = 18.dp.toPx() * scale.coerceAtMost(1.8f), cap = StrokeCap.Round)
                    )

                    // Minor streets grid
                    for (i in -6..6) {
                        val x = centerX + i * cell
                        val y = centerY + i * cell
                        drawLine(roadMinor, Offset(x, 0f), Offset(x, h), strokeWidth = 2.5.dp.toPx())
                        drawLine(roadMinor, Offset(0f, y), Offset(w, y), strokeWidth = 2.5.dp.toPx())
                    }

                    // Major arterial avenues
                    drawLine(
                        roadMajor,
                        Offset(centerX - cell * 6f, centerY + cell * 0.9f),
                        Offset(centerX + cell * 6f, centerY - cell * 0.7f),
                        strokeWidth = 7.dp.toPx() * scale.coerceAtMost(1.6f)
                    )
                    drawLine(
                        roadMajor,
                        Offset(centerX + cell * 0.5f, centerY - cell * 6f),
                        Offset(centerX - cell * 1.1f, centerY + cell * 6f),
                        strokeWidth = 6.dp.toPx() * scale.coerceAtMost(1.6f)
                    )

                    // Coordinate dashed reference lines
                    val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 12f))
                    drawLine(gridStroke, Offset(centerX, 0f), Offset(centerX, h), strokeWidth = 1.dp.toPx(), pathEffect = dash)
                    drawLine(gridStroke, Offset(0f, centerY), Offset(w, centerY), strokeWidth = 1.dp.toPx(), pathEffect = dash)

                    // 1) CANOPY COOLING HALOS (from real registered TreePassports)
                    if (layers.showCanopyCooling) {
                        treeItems.forEach { item ->
                            val pxX = centerX + ((item.lng - anchorLng) * pixelsPerDeg).toFloat()
                            val pxY = centerY - ((item.lat - anchorLat) * pixelsPerDeg).toFloat()
                            val canopyFactor = (item.tree.canopyWidthMeters.toFloat() / 6f).coerceIn(0.6f, 2.2f)
                            val radius = (34.dp.toPx() * canopyFactor * scale.coerceIn(0.75f, 2.2f))
                            if (pxX > -radius && pxX < w + radius && pxY > -radius && pxY < h + radius) {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            Color(0xFF1F9D55).copy(alpha = if (isDark) 0.34f else 0.28f),
                                            Color(0xFF34D399).copy(alpha = 0.12f),
                                            Color.Transparent
                                        ),
                                        center = Offset(pxX, pxY),
                                        radius = radius
                                    ),
                                    radius = radius,
                                    center = Offset(pxX, pxY)
                                )
                            }
                        }
                    }

                    // 2) URBAN HEAT ISLAND THERMAL CONTOURS (from real ShadeReports & clusters)
                    if (layers.showHeatIslands) {
                        heatClusters.forEach { cluster ->
                            val pxX = centerX + ((cluster.lng - anchorLng) * pixelsPerDeg).toFloat()
                            val pxY = centerY - ((cluster.lat - anchorLat) * pixelsPerDeg).toFloat()
                            val baseRadius = (58.dp.toPx() + (cluster.reportCount - 1) * 18.dp.toPx()) *
                                cluster.avgHeatWeight.coerceIn(0.55f, 1.25f) *
                                scale.coerceIn(0.8f, 2.4f)

                            if (pxX > -baseRadius && pxX < w + baseRadius && pxY > -baseRadius && pxY < h + baseRadius) {
                                val coreColor = when {
                                    cluster.peakScore >= 70 -> Color(0xFFE03131)
                                    cluster.peakScore >= 45 -> Color(0xFFF76707)
                                    else -> Color(0xFFF59F00)
                                }
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colorStops = arrayOf(
                                            0.0f to coreColor.copy(alpha = (0.48f * cluster.avgHeatWeight).coerceAtMost(0.58f)),
                                            0.38f to Color(0xFFF76707).copy(alpha = 0.28f * cluster.avgHeatWeight),
                                            0.72f to Color(0xFFFCC419).copy(alpha = 0.15f * cluster.avgHeatWeight),
                                            1.0f to Color.Transparent
                                        ),
                                        center = Offset(pxX, pxY),
                                        radius = baseRadius
                                    ),
                                    radius = baseRadius,
                                    center = Offset(pxX, pxY)
                                )
                                // Crisp subtle isotherm contour ring
                                drawCircle(
                                    color = coreColor.copy(alpha = 0.28f),
                                    radius = baseRadius * 0.48f,
                                    center = Offset(pxX, pxY),
                                    style = Stroke(
                                        width = 1.2.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                                    )
                                )
                            }
                        }
                    }
                }

                // Real GPS User Dot
                userGpsLatLng?.let { (uLat, uLng) ->
                    val pxX = canvasSize.width / 2f + panOffset.x + ((uLng - anchorLng) * pixelsPerDeg).toFloat()
                    val pxY = canvasSize.height / 2f + panOffset.y - ((uLat - anchorLat) * pixelsPerDeg).toFloat()
                    val half = with(density) { 18.dp.toPx() }
                    if (canvasSize.width > 0) {
                        Box(
                            modifier = Modifier
                                .offset { IntOffset((pxX - half).roundToInt(), (pxY - half).roundToInt()) }
                                .size(36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .scale(pulseScale)
                                    .clip(CircleShape)
                                    .background(Color(0xFF1D7AFC).copy(alpha = pulseAlpha))
                            )
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF1D7AFC))
                                    .border(2.5.dp, Color.White, CircleShape)
                            )
                        }
                    }
                }

                // Cluster Hotspot Pills (for overlapping shade-gap heat islands)
                if (layers.showHeatIslands) {
                    heatClusters.filter { it.reportCount >= 2 }.forEach { cluster ->
                        val pxX = canvasSize.width / 2f + panOffset.x + ((cluster.lng - anchorLng) * pixelsPerDeg).toFloat()
                        val pxY = canvasSize.height / 2f + panOffset.y - ((cluster.lat - anchorLat) * pixelsPerDeg).toFloat() -
                            with(density) { 30.dp.toPx() }
                        if (canvasSize.width > 0 && pxX > -60f && pxX < canvasSize.width + 60f && pxY > -40f && pxY < canvasSize.height + 40f) {
                            Surface(
                                color = Color(0xFFC92A2A).copy(alpha = 0.92f),
                                shape = RoundedCornerShape(99.dp),
                                modifier = Modifier.offset {
                                    IntOffset((pxX - with(density) { 42.dp.toPx() }).roundToInt(), pxY.roundToInt())
                                }
                            ) {
                                Text(
                                    text = "${cluster.reportCount} gaps · ${cluster.peakScore}",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }

                // Interactive Map Record Pins (real lat/lng projected relative to anchor)
                val pinHalfPx = with(density) { 24.dp.toPx() }
                visiblePinItems.forEachIndexed { index, item ->
                    val dx = ((item.lng - anchorLng) * pixelsPerDeg).toFloat()
                    val dy = (-(item.lat - anchorLat) * pixelsPerDeg).toFloat()
                    val jitterX = if (dx == 0f && dy == 0f) ((index % 4) - 1.5f) * 34f * scale else 0f
                    val jitterY = if (dx == 0f && dy == 0f) ((index / 4) - 0.5f) * 34f * scale else 0f

                    val pxX = canvasSize.width / 2f + panOffset.x + dx + jitterX
                    val pxY = canvasSize.height / 2f + panOffset.y + dy + jitterY

                    if (canvasSize.width > 0 && pxX > -60f && pxX < canvasSize.width + 60f && pxY > -60f && pxY < canvasSize.height + 60f) {
                        val isSelected = selectedPin?.id == item.id
                        val icon = when (item) {
                            is MapRecordItem.ReportItem -> Icons.Rounded.ReportProblem
                            is MapRecordItem.TreeItem -> Icons.Rounded.Park
                            is MapRecordItem.ProjectItem -> Icons.Rounded.Groups
                        }
                        Box(
                            modifier = Modifier
                                .offset { IntOffset((pxX - pinHalfPx).roundToInt(), (pxY - pinHalfPx).roundToInt()) }
                                .size(48.dp)
                                .clickable { selectedPin = item }
                                .semantics { contentDescription = "${item.title} map marker" },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .scale(pulseScale)
                                        .clip(CircleShape)
                                        .background(item.pinColor.copy(alpha = pulseAlpha))
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(if (isSelected) 38.dp else 30.dp)
                                    .clip(CircleShape)
                                    .background(item.pinColor)
                                    .border(2.5.dp, Color.White, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(if (isSelected) 19.dp else 15.dp)
                                )
                            }
                        }
                    }
                }

                // Top-Left Coordinate Pill & Dynamic Scale Bar
                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                        shape = RoundedCornerShape(12.dp),
                        tonalElevation = 2.dp
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "%s · %.3f°, %.3f°",
                                    preferences.city,
                                    anchorLat,
                                    anchorLng
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            gpsStatusHint?.let { hint ->
                                Text(
                                    text = hint,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                    // Dynamic Scale Bar
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(scaleBarWidthDp)
                                    .height(3.dp)
                                    .background(MaterialTheme.colorScheme.onSurface)
                            )
                            Text(
                                text = scaleBarLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                // Top-Right Control Stack (Layers, Zoom +/-, GPS, Add Report)
                Column(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SmallFloatingActionButton(
                        onClick = { showLayerSheet = true },
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("map_layers_button")
                    ) {
                        Icon(Icons.Rounded.Layers, contentDescription = "Map layers")
                    }
                    SmallFloatingActionButton(
                        onClick = { scale = (scale * 1.35f).coerceAtMost(4.5f) },
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Zoom in")
                    }
                    SmallFloatingActionButton(
                        onClick = { scale = (scale / 1.35f).coerceAtLeast(0.65f) },
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Zoom out")
                    }
                    SmallFloatingActionButton(
                        onClick = {
                            locationLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_COARSE_LOCATION,
                                    Manifest.permission.ACCESS_FINE_LOCATION
                                )
                            )
                        },
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = Color(0xFF1D7AFC),
                        modifier = Modifier.testTag("map_gps_button")
                    ) {
                        Icon(Icons.Rounded.MyLocation, contentDescription = "Center on my GPS location")
                    }
                    SmallFloatingActionButton(
                        onClick = onOpenReportForm,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ) {
                        Icon(Icons.Rounded.ReportProblem, contentDescription = "Report shade gap")
                    }
                }

                // Bottom Thermal Legend + AI Local Heat Discovery Pill
                val bottomPadding = if (selectedPin != null) 186.dp else 12.dp
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 12.dp, bottom = bottomPadding),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (selectedPin == null) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(99.dp),
                            tonalElevation = 3.dp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .clickable {
                                    onAnalyzeWithCopilotMaps(
                                        "Identify likely urban heat-island corridors, busy unshaded transit stops or plazas, and nearby plant nurseries in ${preferences.city}, ${preferences.countryCode}. Mention which native shade trees fit well."
                                    )
                                }
                                .testTag("map_discover_heat_ai")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "Discover Heat Spots",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                        shape = RoundedCornerShape(12.dp),
                        tonalElevation = 2.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Heat Intensity",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("Cool", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Box(
                                    modifier = Modifier
                                        .width(86.dp)
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(
                                            Brush.horizontalGradient(
                                                colors = listOf(
                                                    Color(0xFF1F9D55),
                                                    Color(0xFFFCC419),
                                                    Color(0xFFF76707),
                                                    Color(0xFFE03131)
                                                )
                                            )
                                        )
                                )
                                Text("High", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                // Animated Selected Pin Inspection Card
                androidx.compose.animation.AnimatedVisibility(
                    visible = selectedPin != null,
                    enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                    exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(12.dp)
                ) {
                    selectedPin?.let { pin ->
                        MapItemCard(
                            item = pin,
                            distanceText = formatDistance(haversineDistanceKm(refLatLng.first, refLatLng.second, pin.lat, pin.lng)),
                            onOpenReportDetail = onOpenReportDetail,
                            onOpenTreePassport = onOpenTreePassport,
                            onJoinProject = onJoinProject,
                            onAnalyzeInCopilot = onAnalyzeWithCopilotMaps,
                            onDismiss = { selectedPin = null }
                        )
                    }
                }

                if (selectedPin == null && visiblePinItems.isEmpty()) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 12.dp, bottom = 12.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                        shape = RoundedCornerShape(14.dp),
                        tonalElevation = 2.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .clickable(onClick = onOpenReportForm)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Add 1st gap",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniStatPill(
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = tint.copy(alpha = 0.10f),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = tint,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LayerToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun MapItemCard(
    item: MapRecordItem,
    distanceText: String,
    onOpenReportDetail: (ShadeReport) -> Unit,
    onOpenTreePassport: (TreePassport) -> Unit,
    onJoinProject: (CommunityProject) -> Unit,
    onAnalyzeInCopilot: (String) -> Unit,
    onDismiss: (() -> Unit)?
) {
    val context = LocalContext.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp)),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    when (item) {
                        is MapRecordItem.ReportItem -> PriorityBadge(
                            band = PriorityBand.safeFrom(item.report.priorityBand),
                            score = item.report.priorityScore.toInt()
                        )
                        is MapRecordItem.TreeItem -> HealthBadge(state = HealthState.safeFrom(item.tree.healthState))
                        is MapRecordItem.ProjectItem -> Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(99.dp)
                        ) {
                            Text(
                                text = "Project · ${item.project.targetTreeCount} trees",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    Text(
                        text = distanceText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (item.isPrivate) {
                        Icon(Icons.Rounded.Lock, contentDescription = "Private record", modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (onDismiss != null) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close details", modifier = Modifier.size(18.dp))
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        when (item) {
                            is MapRecordItem.ReportItem -> onOpenReportDetail(item.report)
                            is MapRecordItem.TreeItem -> onOpenTreePassport(item.tree)
                            is MapRecordItem.ProjectItem -> onJoinProject(item.project)
                        }
                    },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = when (item) {
                            is MapRecordItem.ReportItem -> "Details"
                            is MapRecordItem.TreeItem -> "Passport"
                            is MapRecordItem.ProjectItem -> "Join"
                        },
                        maxLines = 1
                    )
                }
                OutlinedButton(
                    onClick = { openInGoogleMaps(context, item.lat, item.lng, item.title) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.LocationOn, contentDescription = "Open in Google Maps", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Maps", maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        val prompt = when (item) {
                            is MapRecordItem.ReportItem -> "Analyze this shade-gap heat spot: \"${item.report.title}\" at ${item.report.locationName}, ${item.report.city} (priority ${item.report.priorityScore}/100, ${item.report.scoringVersion}). Suggest nearby nurseries and suitable native shade trees."
                            is MapRecordItem.TreeItem -> "Give tailored care advice for a ${item.tree.commonName} (${item.tree.scientificName}) at ${item.tree.locationName}, ${item.tree.city} currently marked ${item.tree.healthState}."
                            is MapRecordItem.ProjectItem -> "Help plan volunteers and watering logistics for planting project \"${item.project.name}\" in ${item.project.city}."
                        }
                        onAnalyzeInCopilot(prompt)
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = "Analyze with Copilot Maps", modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}
