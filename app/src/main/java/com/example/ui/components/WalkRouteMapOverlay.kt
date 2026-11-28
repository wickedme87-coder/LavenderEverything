package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.location.GeoPoint
import com.example.data.model.DogPark
import com.example.data.model.PetWalkLog
import com.example.data.model.WalkPoint
import com.example.ui.theme.GoldenAmber
import com.example.ui.theme.MeadowSage
import com.example.ui.theme.TerracottaPrimary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt

fun formatWalkDuration(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val hrs = safe / 3600L
    val mins = (safe % 3600L) / 60L
    val secs = safe % 60L
    return if (hrs > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hrs, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}

fun formatWalkDistance(distanceMeters: Double): String {
    val safe = distanceMeters.coerceAtLeast(0.0)
    return if (safe >= 1000.0) {
        String.format(Locale.US, "%.2f km", safe / 1000.0)
    } else {
        "${safe.roundToInt()} m"
    }
}

fun formatWalkPace(distanceMeters: Double, durationSeconds: Long): String {
    if (distanceMeters < 15.0 || durationSeconds <= 0L) return "—"
    val secPerKm = (durationSeconds.toDouble() / (distanceMeters / 1000.0)).roundToInt()
    val paceMin = (secPerKm / 60).coerceAtMost(59)
    val paceSec = secPerKm % 60
    return String.format(Locale.US, "%d'%02d\" /km", paceMin, paceSec)
}

@Composable
fun WalkRouteMapCanvas(
    routePoints: List<WalkPoint>,
    fallbackCenter: GeoPoint,
    nearbyParks: List<DogPark> = emptyList(),
    isLive: Boolean = false,
    showControls: Boolean = true,
    modifier: Modifier = Modifier
) {
    var zoomScale by remember(routePoints.size, isLive) { mutableFloatStateOf(1f) }
    var panOffset by remember(isLive) { mutableStateOf(Offset.Zero) }

    val infiniteTransition = rememberInfiniteTransition(label = "walk_beacon")
    val pulseProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "walk_pulse"
    )

    val effectivePoints = remember(routePoints, fallbackCenter) {
        if (routePoints.isNotEmpty()) {
            routePoints
        } else {
            listOf(WalkPoint(fallbackCenter.latitude, fallbackCenter.longitude, System.currentTimeMillis()))
        }
    }

    val minLat = remember(effectivePoints) { effectivePoints.minOf { it.lat } }
    val maxLat = remember(effectivePoints) { effectivePoints.maxOf { it.lat } }
    val minLng = remember(effectivePoints) { effectivePoints.minOf { it.lng } }
    val maxLng = remember(effectivePoints) { effectivePoints.maxOf { it.lng } }
    val centerLat = (minLat + maxLat) / 2.0
    val centerLng = (minLng + maxLng) / 2.0
    val cosLat = cos(Math.toRadians(centerLat)).coerceAtLeast(0.2)

    val spanKmY = ((maxLat - minLat) * 111.0).coerceAtLeast(0.18)
    val spanKmX = ((maxLng - minLng) * 111.0 * cosLat).coerceAtLeast(0.18)

    val mapLandColor = Color(0xFFF3EFE6)
    val mapBlockColor = Color(0xFFECE5D8)
    val mapRoadMajor = Color(0xFFFFFFFF)
    val mapRoadMinor = Color(0xFFF8F5EE)
    val mapParkFill = Color(0xFFD2E9D4)
    val mapParkAccent = Color(0xFFB3DAB7)
    val mapWaterColor = Color(0xFFCFE6F2)

    val baseModifier = modifier
        .clip(RoundedCornerShape(22.dp))
        .background(mapLandColor)
        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))

    val interactiveModifier = if (showControls) {
        baseModifier.pointerInput(Unit) {
            detectTransformGestures { _, pan, zoom, _ ->
                zoomScale = (zoomScale * zoom).coerceIn(0.6f, 4.0f)
                panOffset = Offset(
                    x = (panOffset.x + pan.x).coerceIn(-400f, 400f),
                    y = (panOffset.y + pan.y).coerceIn(-400f, 400f)
                )
            }
        }
    } else {
        baseModifier
    }

    BoxWithConstraints(modifier = interactiveModifier) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val mapCenterPx = Offset(widthPx / 2f + panOffset.x, heightPx / 2f + panOffset.y)

        val usableW = (widthPx * 0.68f).coerceAtLeast(60f)
        val usableH = (heightPx * 0.68f).coerceAtLeast(60f)
        val basePxPerKm = minOf(usableW / spanKmX, usableH / spanKmY).toFloat()
        val pxPerKm = basePxPerKm * zoomScale

        fun project(lat: Double, lng: Double): Offset {
            val dKmY = (centerLat - lat) * 111.0
            val dKmX = (lng - centerLng) * 111.0 * cosLat
            return Offset(
                x = mapCenterPx.x + (dKmX * pxPerKm).toFloat(),
                y = mapCenterPx.y + (dKmY * pxPerKm).toFloat()
            )
        }

        val projectedPoints = remember(effectivePoints, widthPx, heightPx, zoomScale, panOffset) {
            effectivePoints.map { project(it.lat, it.lng) }
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val stepPx = 96f * zoomScale.coerceIn(0.75f, 1.5f)
            val originX = ((mapCenterPx.x % stepPx) - stepPx)
            val originY = ((mapCenterPx.y % stepPx) - stepPx)

            var gx = originX
            var colIdx = 0
            while (gx < size.width + stepPx) {
                var gy = originY
                var rowIdx = 0
                while (gy < size.height + stepPx) {
                    if ((colIdx + rowIdx) % 3 != 0) {
                        drawRoundRect(
                            color = mapBlockColor,
                            topLeft = Offset(gx + 8f, gy + 8f),
                            size = Size(stepPx - 16f, stepPx - 16f),
                            cornerRadius = CornerRadius(12f, 12f)
                        )
                    }
                    gy += stepPx
                    rowIdx++
                }
                gx += stepPx
                colIdx++
            }

            // Creek ribbon
            val creekPath = Path().apply {
                moveTo(-40f, mapCenterPx.y - 160f * zoomScale)
                cubicTo(
                    mapCenterPx.x * 0.45f, mapCenterPx.y - 30f * zoomScale,
                    mapCenterPx.x * 1.2f, mapCenterPx.y + 110f * zoomScale,
                    size.width + 60f, mapCenterPx.y + 30f * zoomScale
                )
            }
            drawPath(
                path = creekPath,
                color = mapWaterColor,
                style = Stroke(width = 20f * zoomScale, cap = StrokeCap.Round)
            )

            // Green park patches anchored to nearby parks
            nearbyParks.forEach { park ->
                val pPos = project(park.latitude, park.longitude)
                if (pPos.x in -120f..(size.width + 120f) && pPos.y in -120f..(size.height + 120f)) {
                    val patchR = 38f * zoomScale
                    drawRoundRect(
                        color = mapParkFill,
                        topLeft = Offset(pPos.x - patchR, pPos.y - patchR * 0.75f),
                        size = Size(patchR * 2f, patchR * 1.5f),
                        cornerRadius = CornerRadius(18f * zoomScale, 18f * zoomScale)
                    )
                    drawCircle(
                        color = mapParkAccent,
                        radius = patchR * 0.35f,
                        center = Offset(pPos.x - patchR * 0.3f, pPos.y - patchR * 0.15f)
                    )
                }
            }

            // Street grid
            gx = originX
            var roadCol = 0
            while (gx < size.width + stepPx) {
                drawLine(
                    color = if (roadCol % 2 == 0) mapRoadMajor else mapRoadMinor,
                    start = Offset(gx, 0f),
                    end = Offset(gx, size.height),
                    strokeWidth = if (roadCol % 2 == 0) 8f else 4f
                )
                gx += stepPx
                roadCol++
            }
            var gy = originY
            var roadRow = 0
            while (gy < size.height + stepPx) {
                drawLine(
                    color = if (roadRow % 2 == 0) mapRoadMajor else mapRoadMinor,
                    start = Offset(0f, gy),
                    end = Offset(size.width, gy),
                    strokeWidth = if (roadRow % 2 == 0) 8f else 4f
                )
                gy += stepPx
                roadRow++
            }

            // Route polyline
            if (projectedPoints.size >= 2) {
                val routePath = Path().apply {
                    moveTo(projectedPoints.first().x, projectedPoints.first().y)
                    for (i in 1 until projectedPoints.size) {
                        lineTo(projectedPoints[i].x, projectedPoints[i].y)
                    }
                }

                // Soft outer glow
                drawPath(
                    path = routePath,
                    color = TerracottaPrimary.copy(alpha = 0.22f),
                    style = Stroke(
                        width = 20f,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )

                // White border for crisp map contrast
                drawPath(
                    path = routePath,
                    color = Color.White,
                    style = Stroke(
                        width = 12f,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )

                // Primary route gradient path
                drawPath(
                    path = routePath,
                    brush = Brush.linearGradient(
                        colors = listOf(MeadowSage, TerracottaPrimary)
                    ),
                    style = Stroke(
                        width = 7.5f,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )

                // Dashed directional trail highlight
                drawPath(
                    path = routePath,
                    color = Color.White.copy(alpha = 0.55f),
                    style = Stroke(
                        width = 2.5f,
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 14f), 0f)
                    )
                )
            }

            // Intermediate waypoint dots
            val stepDot = max(1, projectedPoints.size / 12)
            projectedPoints.forEachIndexed { idx, pt ->
                if (idx > 0 && idx < projectedPoints.lastIndex && idx % stepDot == 0) {
                    drawCircle(
                        color = Color.White,
                        radius = 5.5f,
                        center = pt
                    )
                    drawCircle(
                        color = TerracottaPrimary,
                        radius = 3.5f,
                        center = pt
                    )
                }
            }

            // Start & End anchors
            val startPt = projectedPoints.first()
            val endPt = projectedPoints.last()

            if (isLive) {
                drawCircle(
                    color = TerracottaPrimary.copy(alpha = (1f - pulseProgress) * 0.35f),
                    radius = 18f + pulseProgress * 30f,
                    center = endPt
                )
            }

            // Start circle
            drawCircle(color = Color.White, radius = 12f, center = startPt)
            drawCircle(color = MeadowSage, radius = 8.5f, center = startPt)

            // End circle (if distinct or single point)
            drawCircle(color = Color.White, radius = 13f, center = endPt)
            drawCircle(color = TerracottaPrimary, radius = 9.5f, center = endPt)
        }

        // Nearby Park Pin Chips inside full overlay
        if (showControls) {
            nearbyParks.forEach { park ->
                val pPos = project(park.latitude, park.longitude)
                if (pPos.x in 20f..(widthPx - 100f) && pPos.y in 20f..(heightPx - 40f)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFF6FBF7).copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, MeadowSage.copy(alpha = 0.5f)),
                        modifier = Modifier.offset {
                            IntOffset((pPos.x - 40f).roundToInt(), (pPos.y - 26f).roundToInt())
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Park,
                                contentDescription = null,
                                tint = MeadowSage,
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = park.name.split(" ").take(2).joinToString(" "),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = Color(0xFF154930)
                            )
                        }
                    }
                }
            }

            // Start & End callout labels
            val startPt = projectedPoints.first()
            val endPt = projectedPoints.last()
            if (startPt.x in 8f..(widthPx - 60f) && startPt.y in 20f..(heightPx - 12f)) {
                RouteEndpointTag(
                    label = if (projectedPoints.size <= 1 && isLive) "LIVE" else "START",
                    containerColor = MeadowSage,
                    modifier = Modifier.offset {
                        IntOffset((startPt.x - 24f).roundToInt(), (startPt.y - 34f).roundToInt())
                    }
                )
            }
            if (projectedPoints.size >= 2 &&
                endPt.x in 8f..(widthPx - 60f) &&
                endPt.y in 20f..(heightPx - 12f)
            ) {
                RouteEndpointTag(
                    label = if (isLive) "NOW" else "FINISH",
                    containerColor = TerracottaPrimary,
                    modifier = Modifier.offset {
                        IntOffset((endPt.x - 26f).roundToInt(), (endPt.y - 34f).roundToInt())
                    }
                )
            }

            // Map Legend Pill (Top-Start)
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                shadowElevation = 3.dp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(MeadowSage)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Start", style = MaterialTheme.typography.labelSmall)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(TerracottaPrimary)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(if (isLive) "Live GPS" else "Finish", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            // Zoom & Fit Controls (Top-End)
            Column(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    shadowElevation = 3.dp
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(
                            onClick = { zoomScale = (zoomScale * 1.3f).coerceAtMost(4.0f) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("walk_map_zoom_in")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Zoom in route map")
                        }
                        IconButton(
                            onClick = { zoomScale = (zoomScale / 1.3f).coerceAtLeast(0.6f) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("walk_map_zoom_out")
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Zoom out route map")
                        }
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    shadowElevation = 3.dp
                ) {
                    IconButton(
                        onClick = {
                            zoomScale = 1f
                            panOffset = Offset.Zero
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("walk_map_fit_route")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CenterFocusStrong,
                            contentDescription = "Fit route to view",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RouteEndpointTag(
    label: String,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = containerColor,
        border = BorderStroke(1.dp, Color.White),
        shadowElevation = 3.dp,
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
            color = Color.White,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun WalkRouteMapOverlayDialog(
    walk: PetWalkLog,
    fallbackCenter: GeoPoint,
    nearbyParks: List<DogPark>,
    onSaveNotes: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var notesDraft by remember(walk.id, walk.notes) { mutableStateOf(walk.notes) }
    val timeFormatter = remember { SimpleDateFormat("MMM d · h:mm a", Locale.getDefault()) }
    val timeText = remember(walk.startedAtMillis) {
        if (walk.startedAtMillis > 0L) timeFormatter.format(Date(walk.startedAtMillis)) else walk.dateKey
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 620.dp)
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .testTag("walk_route_overlay_dialog")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MeadowSage.copy(alpha = 0.16f),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = MeadowSage
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "${walk.petName}'s Walk Route",
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = timeText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("close_walk_overlay_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close walk route map")
                    }
                }

                // Map Overlay showing the logged walk path
                WalkRouteMapCanvas(
                    routePoints = walk.routePoints,
                    fallbackCenter = fallbackCenter,
                    nearbyParks = nearbyParks,
                    isLive = false,
                    showControls = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .testTag("walk_route_map_canvas")
                )

                // Post-Walk KPI Metrics Grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WalkStatTile(
                        icon = Icons.Rounded.Route,
                        label = "Distance",
                        value = formatWalkDistance(walk.distanceMeters),
                        accent = TerracottaPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    WalkStatTile(
                        icon = Icons.Rounded.Schedule,
                        label = "Duration",
                        value = formatWalkDuration(walk.durationSeconds),
                        accent = MeadowSage,
                        modifier = Modifier.weight(1f)
                    )
                    WalkStatTile(
                        icon = Icons.Rounded.Speed,
                        label = "Avg Pace",
                        value = formatWalkPace(walk.distanceMeters, walk.durationSeconds),
                        accent = GoldenAmber,
                        modifier = Modifier.weight(1f)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Pets,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Logged GPS Checkpoints",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${walk.routePoints.size} pts",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                OutlinedTextField(
                    value = notesDraft,
                    onValueChange = { if (it.length <= 200) notesDraft = it },
                    label = { Text("Walk notes") },
                    placeholder = { Text("Add trail conditions or favorite sniffing spots...") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (notesDraft.trim() != walk.notes.trim()) {
                        OutlinedButton(
                            onClick = { onSaveNotes(notesDraft) },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("save_walk_notes_button")
                        ) {
                            Text("Save Notes")
                        }
                    }
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("done_walk_overlay_button")
                    ) {
                        Text("Done")
                    }
                }
            }
        }
    }
}

@Composable
private fun WalkStatTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = accent.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
