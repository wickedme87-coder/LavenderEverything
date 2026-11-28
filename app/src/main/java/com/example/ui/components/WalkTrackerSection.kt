package com.example.ui.components

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.GpsNotFixed
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.location.GeoPoint
import com.example.data.location.LocationAndParksService
import com.example.data.model.DogPark
import com.example.data.model.PetWalkLog
import com.example.ui.theme.GoldenAmber
import com.example.ui.theme.MeadowSage
import com.example.ui.theme.TerracottaPrimary
import com.example.ui.viewmodel.ActiveWalkState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun WalkTrackerCard(
    petName: String,
    activeWalk: ActiveWalkState,
    currentLocation: GeoPoint,
    nearbyParks: List<DogPark>,
    todayWalkDistanceMeters: Double,
    todayWalkCount: Int,
    onStartWalk: () -> Unit,
    onTogglePause: () -> Unit,
    onFinishWalk: () -> Unit,
    onDiscardWalk: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var permissionDeniedMessage by remember { mutableStateOf(false) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            permissionDeniedMessage = false
            onStartWalk()
        } else {
            permissionDeniedMessage = true
        }
    }

    val statusDotColor by animateColorAsState(
        targetValue = when {
            !activeWalk.isTracking -> MeadowSage
            activeWalk.isPaused -> GoldenAmber
            activeWalk.hasGpsLock -> MeadowSage
            else -> TerracottaPrimary
        },
        label = "walk_dot_color"
    )

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (activeWalk.isTracking) 1.5.dp else 1.dp,
            color = if (activeWalk.isTracking) TerracottaPrimary.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant
        ),
        shadowElevation = if (activeWalk.isTracking) 4.dp else 2.dp,
        modifier = modifier.testTag("walk_tracker_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            TerracottaPrimary.copy(alpha = 0.06f),
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = TerracottaPrimary.copy(alpha = 0.14f),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Route,
                                contentDescription = null,
                                tint = TerracottaPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.walk_tracker_title),
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (activeWalk.isTracking) {
                                if (activeWalk.isPaused) "Walk paused · Tap Resume or Finish"
                                else if (activeWalk.hasGpsLock) "GPS locked · ${activeWalk.routePoints.size} route pts"
                                else "Acquiring GPS signal..."
                            } else {
                                if (todayWalkCount > 0) {
                                    "Today: $todayWalkCount walk${if (todayWalkCount == 1) "" else "s"} · ${formatWalkDistance(todayWalkDistanceMeters)}"
                                } else {
                                    "Log $petName's route, duration & distance"
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (activeWalk.isTracking) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = statusDotColor.copy(alpha = 0.14f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (activeWalk.hasGpsLock) Icons.Rounded.GpsFixed else Icons.Rounded.GpsNotFixed,
                                contentDescription = null,
                                tint = statusDotColor,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (activeWalk.isPaused) "PAUSED" else "LIVE",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = statusDotColor
                            )
                        }
                    }
                }
            }

            if (activeWalk.isTracking) {
                // Live Walk Stats
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LiveMetricBox(
                        label = "Duration",
                        value = formatWalkDuration(activeWalk.elapsedSeconds),
                        modifier = Modifier.weight(1f)
                    )
                    LiveMetricBox(
                        label = "Distance",
                        value = formatWalkDistance(activeWalk.distanceMeters),
                        modifier = Modifier.weight(1f)
                    )
                    LiveMetricBox(
                        label = "Pace",
                        value = formatWalkPace(activeWalk.distanceMeters, activeWalk.elapsedSeconds),
                        modifier = Modifier.weight(1f)
                    )
                }

                // Live mini route preview canvas
                WalkRouteMapCanvas(
                    routePoints = activeWalk.routePoints,
                    fallbackCenter = currentLocation,
                    nearbyParks = nearbyParks,
                    isLive = true,
                    showControls = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(168.dp)
                        .testTag("live_walk_route_preview")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onTogglePause,
                        enabled = !activeWalk.isSaving,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("walk_pause_resume_button")
                    ) {
                        Icon(
                            imageVector = if (activeWalk.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(if (activeWalk.isPaused) "Resume" else "Pause")
                    }

                    Button(
                        onClick = onFinishWalk,
                        enabled = !activeWalk.isSaving,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MeadowSage,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1.35f)
                            .height(48.dp)
                            .testTag("walk_finish_button")
                    ) {
                        if (activeWalk.isSaving) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Stop,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text("Finish & Map")
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onDiscardWalk,
                        enabled = !activeWalk.isSaving,
                        modifier = Modifier.testTag("walk_discard_button")
                    ) {
                        Text(
                            text = "Discard Walk",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                if (permissionDeniedMessage) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.walk_location_rationale),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Button(
                    onClick = {
                        if (LocationAndParksService.hasFineLocationPermission(context)) {
                            permissionDeniedMessage = false
                            onStartWalk()
                        } else {
                            locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("start_walk_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Start GPS Walk")
                }
            }
        }
    }
}

@Composable
private fun LiveMetricBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SavedWalkHistoryCard(
    walk: PetWalkLog,
    fallbackCenter: GeoPoint,
    onViewMap: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dateFormatter = remember { SimpleDateFormat("MMM d · h:mm a", Locale.getDefault()) }
    val whenLabel = remember(walk.startedAtMillis, walk.dateKey) {
        if (walk.startedAtMillis > 0L) dateFormatter.format(Date(walk.startedAtMillis)) else walk.dateKey
    }

    Surface(
        onClick = onViewMap,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.testTag("saved_walk_card_${walk.id}")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Mini map route thumbnail
            Box(modifier = Modifier.size(68.dp)) {
                WalkRouteMapCanvas(
                    routePoints = walk.routePoints,
                    fallbackCenter = fallbackCenter,
                    isLive = false,
                    showControls = false,
                    modifier = Modifier
                        .matchParentSize()
                        .clip(RoundedCornerShape(14.dp))
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = formatWalkDistance(walk.distanceMeters),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = TerracottaPrimary
                    )
                    Text(
                        text = "·",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = formatWalkDuration(walk.durationSeconds),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Text(
                    text = "${walk.petName} · $whenLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Map,
                        contentDescription = null,
                        tint = MeadowSage,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Tap to view route (${walk.routePoints.size} pts)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MeadowSage
                    )
                }

                if (walk.notes.isNotBlank()) {
                    Text(
                        text = walk.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("delete_walk_${walk.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete walk log",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
