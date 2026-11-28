package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.location.GeoPoint
import com.example.data.model.DogPark
import com.example.data.model.NearbyPetCandidate
import com.example.ui.theme.MeadowSage
import com.example.ui.theme.TerracottaPrimary
import kotlin.math.cos
import kotlin.math.roundToInt

@Composable
fun InteractiveVicinityMap(
    center: GeoPoint,
    pets: List<NearbyPetCandidate>,
    parks: List<DogPark>,
    maxDistanceKm: Float,
    selectedPetId: String?,
    selectedParkId: String? = null,
    showPets: Boolean = true,
    onPetSelected: (NearbyPetCandidate) -> Unit = {},
    onParkSelected: (DogPark) -> Unit = {},
    onRecenterRequest: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var markerDisplayMode by rememberSaveable { mutableStateOf(MarkerDisplayMode.BREED_AND_STYLE) }
    var showLegend by rememberSaveable { mutableStateOf(false) }
    val animatedRadiusKm by animateFloatAsState(
        targetValue = maxDistanceKm,
        animationSpec = spring(stiffness = 300f),
        label = "radius_km"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "user_beacon")
    val pulseProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "beacon_pulse"
    )

    val mapLandColor = Color(0xFFF3EFE6)
    val mapBlockColor = Color(0xFFECE5D8)
    val mapRoadMajor = Color(0xFFFFFFFF)
    val mapRoadMinor = Color(0xFFF8F5EE)
    val mapParkFill = Color(0xFFD2E9D4)
    val mapParkAccent = Color(0xFFB3DAB7)
    val mapWaterColor = Color(0xFFCFE6F2)

    BoxWithConstraints(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(mapLandColor)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp))
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    zoomScale = (zoomScale * zoom).coerceIn(0.6f, 2.8f)
                    panOffset = Offset(
                        x = (panOffset.x + pan.x).coerceIn(-360f, 360f),
                        y = (panOffset.y + pan.y).coerceIn(-360f, 360f)
                    )
                }
            }
    ) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val mapCenterPx = Offset(widthPx / 2f + panOffset.x, heightPx / 2f + panOffset.y)

        // Scale so that the active radius fits comfortably on screen at zoomScale = 1f
        val baseKmSpan = (animatedRadiusKm.coerceAtLeast(1f)) * 1.45f
        val pxPerKm = (minOf(widthPx, heightPx) * 0.44f / baseKmSpan) * zoomScale
        val cosLat = cos(Math.toRadians(center.latitude)).coerceAtLeast(0.2)

        fun project(lat: Double, lng: Double): Offset {
            val dKmY = (center.latitude - lat) * 111.0
            val dKmX = (lng - center.longitude) * 111.0 * cosLat
            return Offset(
                x = mapCenterPx.x + (dKmX * pxPerKm).toFloat(),
                y = mapCenterPx.y + (dKmY * pxPerKm).toFloat()
            )
        }

        // Vector Cartographic Backdrop
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stepPx = 110f * zoomScale.coerceIn(0.75f, 1.5f)
            val originX = ((mapCenterPx.x % stepPx) - stepPx)
            val originY = ((mapCenterPx.y % stepPx) - stepPx)

            // City blocks
            var gx = originX
            var colIdx = 0
            while (gx < size.width + stepPx) {
                var gy = originY
                var rowIdx = 0
                while (gy < size.height + stepPx) {
                    if ((colIdx + rowIdx) % 3 != 0) {
                        drawRoundRect(
                            color = mapBlockColor,
                            topLeft = Offset(gx + 10f, gy + 10f),
                            size = Size(stepPx - 20f, stepPx - 20f),
                            cornerRadius = CornerRadius(14f, 14f)
                        )
                    }
                    gy += stepPx
                    rowIdx++
                }
                gx += stepPx
                colIdx++
            }

            // Creek / water ribbon
            val creekPath = Path().apply {
                moveTo(-40f, mapCenterPx.y - 180f * zoomScale)
                cubicTo(
                    mapCenterPx.x * 0.45f, mapCenterPx.y - 40f * zoomScale,
                    mapCenterPx.x * 1.25f, mapCenterPx.y + 130f * zoomScale,
                    size.width + 60f, mapCenterPx.y + 40f * zoomScale
                )
            }
            drawPath(
                path = creekPath,
                color = mapWaterColor,
                style = Stroke(width = 24f * zoomScale, cap = StrokeCap.Round)
            )

            // Green park polygons anchored to real park coordinates
            parks.forEach { park ->
                val pPos = project(park.latitude, park.longitude)
                val patchR = 46f * zoomScale
                drawRoundRect(
                    color = mapParkFill,
                    topLeft = Offset(pPos.x - patchR * 1.15f, pPos.y - patchR * 0.85f),
                    size = Size(patchR * 2.3f, patchR * 1.7f),
                    cornerRadius = CornerRadius(24f * zoomScale, 24f * zoomScale)
                )
                drawCircle(
                    color = mapParkAccent,
                    radius = patchR * 0.42f,
                    center = Offset(pPos.x - patchR * 0.45f, pPos.y - patchR * 0.25f)
                )
                drawCircle(
                    color = mapParkAccent,
                    radius = patchR * 0.34f,
                    center = Offset(pPos.x + patchR * 0.48f, pPos.y + patchR * 0.2f)
                )
            }

            // Minor & Major street grid
            gx = originX
            var roadCol = 0
            while (gx < size.width + stepPx) {
                drawLine(
                    color = if (roadCol % 2 == 0) mapRoadMajor else mapRoadMinor,
                    start = Offset(gx, 0f),
                    end = Offset(gx, size.height),
                    strokeWidth = if (roadCol % 2 == 0) 9f else 5f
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
                    strokeWidth = if (roadRow % 2 == 0) 9f else 5f
                )
                gy += stepPx
                roadRow++
            }

            // Distance discovery radar ring
            val radiusPx = animatedRadiusKm * pxPerKm
            drawCircle(
                color = TerracottaPrimary.copy(alpha = 0.08f),
                radius = radiusPx,
                center = mapCenterPx
            )
            drawCircle(
                color = TerracottaPrimary.copy(alpha = 0.55f),
                radius = radiusPx,
                center = mapCenterPx,
                style = Stroke(
                    width = 3.5f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f), 0f)
                )
            )

            // User center beacon + pulse
            drawCircle(
                color = TerracottaPrimary.copy(alpha = (1f - pulseProgress) * 0.32f),
                radius = (18f + pulseProgress * 34f),
                center = mapCenterPx
            )
            drawCircle(
                color = Color.White,
                radius = 14f,
                center = mapCenterPx
            )
            drawCircle(
                color = TerracottaPrimary,
                radius = 9f,
                center = mapCenterPx
            )
        }

        // Park Pins
        parks.forEach { park ->
            val pos = project(park.latitude, park.longitude)
            if (pos.x in -60f..(widthPx + 60f) && pos.y in -60f..(heightPx + 60f)) {
                val isSelected = park.id == selectedParkId
                ParkPinOverlay(
                    park = park,
                    isSelected = isSelected,
                    onClick = { onParkSelected(park) },
                    modifier = Modifier.offset {
                        IntOffset((pos.x - 56f).roundToInt(), (pos.y - 36f).roundToInt())
                    }
                )
            }
        }

        // Custom Pet Breed & Play Style Pins
        if (showPets) {
            pets.forEach { pet ->
                val pos = project(pet.latitude, pet.longitude)
                if (pos.x in -80f..(widthPx + 80f) && pos.y in -80f..(heightPx + 80f)) {
                    val isSelected = pet.id == selectedPetId
                    PetCustomMapMarker(
                        pet = pet,
                        isSelected = isSelected,
                        displayMode = markerDisplayMode,
                        onClick = { onPetSelected(pet) },
                        modifier = Modifier.offset {
                            IntOffset((pos.x - 56f).roundToInt(), (pos.y - 76f).roundToInt())
                        }
                    )
                }
            }
        }

        // Top-left scale / radius pill + Marker Display Mode + Legend toggle
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                shadowElevation = 3.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (center.isLiveGps) MeadowSage else TerracottaPrimary)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${center.neighborhoodLabel} • ${maxDistanceKm.roundToInt()} km",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (showPets) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        onClick = {
                            markerDisplayMode = if (markerDisplayMode == MarkerDisplayMode.BREED_AND_STYLE) {
                                MarkerDisplayMode.PHOTO_PINS
                            } else {
                                MarkerDisplayMode.BREED_AND_STYLE
                            }
                        },
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("map_marker_mode_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (markerDisplayMode == MarkerDisplayMode.BREED_AND_STYLE) {
                                    Icons.Rounded.Pets
                                } else {
                                    Icons.Rounded.PhotoLibrary
                                },
                                contentDescription = "Switch map pin style",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = markerDisplayMode.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Surface(
                        onClick = { showLegend = !showLegend },
                        shape = RoundedCornerShape(50),
                        color = if (showLegend) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (showLegend) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("map_legend_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = "Toggle map pin guide",
                                tint = if (showLegend) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Key",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (showLegend) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = showPets && showLegend,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                MapMarkerLegendCard(
                    onDismiss = { showLegend = false },
                    modifier = Modifier.widthIn(max = 280.dp)
                )
            }
        }

        // Right-side map zoom & recenter controls
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                shadowElevation = 4.dp
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(
                        onClick = { zoomScale = (zoomScale * 1.25f).coerceAtMost(2.8f) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("map_zoom_in_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Zoom in map",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = { zoomScale = (zoomScale / 1.25f).coerceAtLeast(0.6f) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("map_zoom_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "Zoom out map",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                shadowElevation = 4.dp
            ) {
                IconButton(
                    onClick = {
                        panOffset = Offset.Zero
                        zoomScale = 1f
                        onRecenterRequest()
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("map_recenter_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MyLocation,
                        contentDescription = "Recenter on my location",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}



@Composable
private fun ParkPinOverlay(
    park: DogPark,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) MeadowSage else Color(0xFFF6FBF7),
        border = BorderStroke(1.5.dp, if (isSelected) Color.White else MeadowSage.copy(alpha = 0.65f)),
        shadowElevation = if (isSelected) 8.dp else 3.dp,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .shadow(if (isSelected) 6.dp else 1.dp, RoundedCornerShape(14.dp))
            .testTag("map_park_pin_${park.id}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Park,
                contentDescription = park.name,
                tint = if (isSelected) Color.White else MeadowSage,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = park.name.split(" ").take(2).joinToString(" "),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                color = if (isSelected) Color.White else Color(0xFF154930),
                maxLines = 1
            )
        }
    }
}
