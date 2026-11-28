package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.EnergyLevel
import com.example.data.model.PetActivityLog
import com.example.data.model.PlayActivity
import com.example.ui.components.SavedWalkHistoryCard
import com.example.ui.components.WalkRouteMapOverlayDialog
import com.example.ui.components.WalkTrackerCard
import com.example.ui.theme.GoldenAmber
import com.example.ui.theme.MeadowSage
import com.example.ui.theme.TerracottaPrimary
import com.example.ui.viewmodel.PawMatesViewModel
import com.example.ui.viewmodel.UiState
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberBottom
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberStart
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.common.ProvideVicoTheme
import com.patrykandpatrick.vico.compose.m3.common.rememberM3VicoTheme
import com.patrykandpatrick.vico.core.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.core.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.core.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.core.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.core.cartesian.data.columnSeries
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private enum class ActivityChartMetric(val label: String) {
    DURATION("Playtime (min)"),
    ENERGY("Energy Level (1–3)")
}

private data class DailyActivityBucket(
    val dateKey: String,
    val dayLabel: String,
    val totalMinutes: Int,
    val avgEnergyScore: Float,
    val logCount: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivityTrackerScreen(
    viewModel: PawMatesViewModel,
    modifier: Modifier = Modifier
) {
    val myPetsState by viewModel.myPetsState.collectAsStateWithLifecycle()
    val activityLogsState by viewModel.activityLogsState.collectAsStateWithLifecycle()
    val walkLogsState by viewModel.walkLogsState.collectAsStateWithLifecycle()
    val activeWalk by viewModel.activeWalkState.collectAsStateWithLifecycle()
    val selectedWalkForOverlay by viewModel.selectedWalkForOverlay.collectAsStateWithLifecycle()
    val currentLocation by viewModel.currentLocation.collectAsStateWithLifecycle()
    val nearbyParks by viewModel.nearbyParks.collectAsStateWithLifecycle()
    val petName = (myPetsState as? UiState.Success)?.data?.firstOrNull()?.name?.takeIf { it.isNotBlank() } ?: "Your Pup"

    var selectedMetric by rememberSaveable { mutableStateOf(ActivityChartMetric.DURATION) }
    var showLogSheet by remember { mutableStateOf(false) }

    val dayBuckets = remember(activityLogsState) {
        val logs = (activityLogsState as? UiState.Success)?.data.orEmpty()
        buildLastSevenDayBuckets(logs)
    }

    val walkLogs = remember(walkLogsState) {
        (walkLogsState as? UiState.Success)?.data.orEmpty()
    }
    val todayDateKey = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val todayWalks = remember(walkLogs, todayDateKey) {
        walkLogs.filter { it.dateKey == todayDateKey }
    }
    val todayWalkDistanceMeters = remember(todayWalks) {
        todayWalks.sumOf { it.distanceMeters }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showLogSheet = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Log Activity") },
                modifier = Modifier.testTag("log_activity_fab")
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Daily Activity Tracker",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Track $petName's daily playtime duration and energy trends.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(14.dp))

            when (val state = activityLogsState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                is UiState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = state.message,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }

                is UiState.Success -> {
                    val logs = state.data
                    val totalWeekMinutes = dayBuckets.sumOf { it.totalMinutes }
                    val activeDaysCount = dayBuckets.count { it.logCount > 0 }
                    val avgMinutes = if (activeDaysCount > 0) totalWeekMinutes / activeDaysCount else 0
                    val logsInWindow = logs.filter { log -> dayBuckets.any { it.dateKey == log.dateKey } }
                    val avgEnergy = if (logsInWindow.isNotEmpty()) {
                        EnergyLevel.fromScore(
                            logsInWindow.map { it.resolvedEnergy().score }.average().toFloat()
                        ).shortLabel
                    } else {
                        "—"
                    }

                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("activity_tracker_list")
                    ) {
                        item {
                            WalkTrackerCard(
                                petName = petName,
                                activeWalk = activeWalk,
                                currentLocation = currentLocation,
                                nearbyParks = nearbyParks,
                                todayWalkDistanceMeters = todayWalkDistanceMeters,
                                todayWalkCount = todayWalks.size,
                                onStartWalk = { viewModel.startWalk() },
                                onTogglePause = { viewModel.togglePauseWalk() },
                                onFinishWalk = { viewModel.finishAndSaveWalk() },
                                onDiscardWalk = { viewModel.discardActiveWalk() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 600.dp)
                            )
                        }

                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 600.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SummaryKpiCard(
                                    title = "7-Day Play",
                                    value = "$totalWeekMinutes m",
                                    accent = TerracottaPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                SummaryKpiCard(
                                    title = "Active Avg",
                                    value = "$avgMinutes m",
                                    accent = MeadowSage,
                                    modifier = Modifier.weight(1f)
                                )
                                SummaryKpiCard(
                                    title = "Energy Mood",
                                    value = avgEnergy,
                                    accent = GoldenAmber,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        item {
                            ActivityBarChartCard(
                                buckets = dayBuckets,
                                metric = selectedMetric,
                                onMetricChange = { selectedMetric = it },
                                hasAnyData = dayBuckets.any { it.logCount > 0 },
                                onLogFirstClick = { showLogSheet = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 600.dp)
                            )
                        }

                        if (walkLogs.isNotEmpty()) {
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .widthIn(max = 600.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "GPS Walk Routes (${walkLogs.size})",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "Tap to open map",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TerracottaPrimary
                                    )
                                }
                            }

                            items(walkLogs, key = { "walk_${it.id}" }) { walk ->
                                SavedWalkHistoryCard(
                                    walk = walk,
                                    fallbackCenter = currentLocation,
                                    onViewMap = { viewModel.openWalkOverlay(walk) },
                                    onDelete = { viewModel.deleteWalkLog(walk.id) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .widthIn(max = 600.dp)
                                )
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 600.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Activity Log (${logs.size})",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                if (logs.isNotEmpty()) {
                                    Text(
                                        text = "$activeDaysCount/7 days active",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MeadowSage
                                    )
                                }
                            }
                        }

                        if (logs.isEmpty()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .widthIn(max = 600.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(22.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DirectionsRun,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(34.dp)
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = "No sessions logged yet",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = "Log a park walk, fetch session, or off-leash playdate to build $petName's daily activity chart.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        } else {
                            items(logs, key = { it.id }) { log ->
                                ActivityLogCard(
                                    log = log,
                                    onDelete = { viewModel.deleteActivityLog(log.id) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .widthIn(max = 600.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLogSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showLogSheet = false },
            sheetState = sheetState
        ) {
            LogActivitySheetContent(
                petName = petName,
                onDismiss = { showLogSheet = false },
                onSave = { dateKey, durationMins, energy, activityType, notes ->
                    viewModel.logDailyActivity(
                        dateKey = dateKey,
                        durationMinutes = durationMins,
                        energyLevel = energy,
                        activityType = activityType,
                        notes = notes
                    ) { ok ->
                        if (ok) showLogSheet = false
                    }
                }
            )
        }
    }

    selectedWalkForOverlay?.let { completedWalk ->
        WalkRouteMapOverlayDialog(
            walk = completedWalk,
            fallbackCenter = currentLocation,
            nearbyParks = nearbyParks,
            onSaveNotes = { updatedNotes -> viewModel.updateWalkNotes(completedWalk.id, updatedNotes) },
            onDismiss = { viewModel.openWalkOverlay(null) }
        )
    }
}

@Composable
private fun SummaryKpiCard(
    title: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ActivityBarChartCard(
    buckets: List<DailyActivityBucket>,
    metric: ActivityChartMetric,
    onMetricChange: (ActivityChartMetric) -> Unit,
    hasAnyData: Boolean,
    onLogFirstClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val modelProducer = remember { CartesianChartModelProducer() }
    val dayLabels = remember(buckets) { buckets.map { it.dayLabel } }

    LaunchedEffect(buckets, metric) {
        val seriesValues: List<Number> = when (metric) {
            ActivityChartMetric.DURATION -> buckets.map { it.totalMinutes }
            ActivityChartMetric.ENERGY -> buckets.map { it.avgEnergyScore }
        }
        modelProducer.runTransaction {
            columnSeries {
                series(seriesValues)
            }
        }
    }

    val bottomValueFormatter = remember(dayLabels) {
        CartesianValueFormatter { _, value, _ ->
            val idx = value.roundToInt().coerceIn(0, (dayLabels.size - 1).coerceAtLeast(0))
            dayLabels.getOrElse(idx) { "" }
        }
    }

    val startValueFormatter = remember(metric) {
        CartesianValueFormatter { _, value, _ ->
            when (metric) {
                ActivityChartMetric.DURATION -> "${value.roundToInt()}m"
                ActivityChartMetric.ENERGY -> when (value.roundToInt()) {
                    1 -> "Chill"
                    2 -> "Bal"
                    3 -> "Zoom"
                    else -> ""
                }
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 2.dp,
        modifier = modifier.testTag("activity_chart_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.BarChart,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("7-Day Trends", style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    text = if (metric == ActivityChartMetric.DURATION) "Minutes / day" else "1 Chill · 2 Bal · 3 Zoom",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = metric == ActivityChartMetric.DURATION,
                    onClick = { onMetricChange(ActivityChartMetric.DURATION) },
                    label = { Text(ActivityChartMetric.DURATION.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier.testTag("chart_metric_duration")
                )
                FilterChip(
                    selected = metric == ActivityChartMetric.ENERGY,
                    onClick = { onMetricChange(ActivityChartMetric.ENERGY) },
                    label = { Text(ActivityChartMetric.ENERGY.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ),
                    modifier = Modifier.testTag("chart_metric_energy")
                )
            }

            Spacer(Modifier.height(12.dp))

            if (!hasAnyData) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Your 7-day bar chart will appear here as soon as you log playtime.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onLogFirstClick,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Log First Session")
                        }
                    }
                }
            } else {
                ProvideVicoTheme(rememberM3VicoTheme()) {
                    CartesianChartHost(
                        chart = rememberCartesianChart(
                            rememberColumnCartesianLayer(),
                            startAxis = VerticalAxis.rememberStart(
                                valueFormatter = startValueFormatter
                            ),
                            bottomAxis = HorizontalAxis.rememberBottom(
                                valueFormatter = bottomValueFormatter
                            )
                        ),
                        modelProducer = modelProducer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .testTag("vico_activity_bar_chart")
                    )
                }
            }
        }
    }
}

@Composable
private fun ActivityLogCard(
    log: PetActivityLog,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val energy = log.resolvedEnergy()
    val energyColor = when (energy) {
        EnergyLevel.CHILL -> MeadowSage
        EnergyLevel.MODERATE -> GoldenAmber
        EnergyLevel.HIGH_ENERGY -> TerracottaPrimary
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = energyColor.copy(alpha = 0.14f),
                modifier = Modifier.size(46.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Pets,
                        contentDescription = null,
                        tint = energyColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = log.activityType,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = energyColor.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = energy.shortLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = energyColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = "${log.durationMinutes} min",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarToday,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = formatDateKeyLabel(log.dateKey),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (log.notes.isNotBlank()) {
                    Text(
                        text = log.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("delete_activity_${log.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete activity log",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LogActivitySheetContent(
    petName: String,
    onDismiss: () -> Unit,
    onSave: (dateKey: String, durationMinutes: Int, energyLevel: EnergyLevel, activityType: String, notes: String) -> Unit
) {
    val dateChoices = remember { buildRecentDateChoices(days = 7) }
    var selectedDateKey by remember { mutableStateOf(dateChoices.first().first) }
    var selectedActivity by remember { mutableStateOf(PlayActivity.OFF_LEASH_PLAY.label) }
    var durationSlider by remember { mutableFloatStateOf(30f) }
    var selectedEnergy by remember { mutableStateOf(EnergyLevel.MODERATE) }
    var notes by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Log $petName's Playtime",
            style = MaterialTheme.typography.headlineSmall
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Day", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                dateChoices.forEach { (key, label) ->
                    FilterChip(
                        selected = selectedDateKey == key,
                        onClick = { selectedDateKey = key },
                        label = { Text(label) }
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Playtime Duration", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "${durationSlider.roundToInt()} min",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(15, 30, 45, 60, 90).forEach { mins ->
                    FilterChip(
                        selected = durationSlider.roundToInt() == mins,
                        onClick = { durationSlider = mins.toFloat() },
                        label = { Text("${mins}m") },
                        modifier = Modifier.testTag("duration_preset_$mins")
                    )
                }
            }
            Slider(
                value = durationSlider,
                onValueChange = { durationSlider = it },
                valueRange = 5f..180f,
                steps = 34,
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.testTag("duration_slider")
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = GoldenAmber, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Energy Level", style = MaterialTheme.typography.titleSmall)
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                EnergyLevel.entries.forEach { energy ->
                    FilterChip(
                        selected = selectedEnergy == energy,
                        onClick = { selectedEnergy = energy },
                        label = { Text(energy.label) },
                        modifier = Modifier.testTag("energy_option_${energy.name.lowercase()}")
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Activity Type", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PlayActivity.entries.forEach { activity ->
                    FilterChip(
                        selected = selectedActivity == activity.label,
                        onClick = { selectedActivity = activity.label },
                        label = { Text(activity.label) }
                    )
                }
            }
        }

        OutlinedTextField(
            value = notes,
            onValueChange = { if (it.length <= 200) notes = it },
            label = { Text("Notes (optional)") },
            placeholder = { Text("e.g., Great recall at Sunlit Meadow!") },
            maxLines = 2,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
            ) {
                Text("Cancel")
            }
            Button(
                onClick = {
                    onSave(
                        selectedDateKey,
                        durationSlider.roundToInt().coerceIn(1, 300),
                        selectedEnergy,
                        selectedActivity,
                        notes
                    )
                },
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .weight(1.4f)
                    .height(50.dp)
                    .testTag("save_activity_log_button")
            ) {
                Text("Save Log")
            }
        }

        Spacer(Modifier.height(14.dp))
    }
}

private fun buildLastSevenDayBuckets(logs: List<PetActivityLog>): List<DailyActivityBucket> {
    val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val dayFmt = SimpleDateFormat("EEE", Locale.getDefault())
    val grouped = logs.groupBy { it.dateKey }
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_YEAR, -6)

    return (0 until 7).map { offset ->
        val date = cal.time
        val key = isoFmt.format(date)
        val label = if (offset == 6) "Today" else dayFmt.format(date)
        val dayLogs = grouped[key].orEmpty()
        val totalMins = dayLogs.sumOf { it.durationMinutes.toInt() }
        val avgEnergy = if (dayLogs.isNotEmpty()) {
            dayLogs.map { it.resolvedEnergy().score }.average().toFloat()
        } else {
            0f
        }
        cal.add(Calendar.DAY_OF_YEAR, 1)
        DailyActivityBucket(
            dateKey = key,
            dayLabel = label,
            totalMinutes = totalMins,
            avgEnergyScore = avgEnergy,
            logCount = dayLogs.size
        )
    }
}

private fun buildRecentDateChoices(days: Int): List<Pair<String, String>> {
    val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val labelFmt = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
    val cal = Calendar.getInstance()
    return (0 until days).map { idx ->
        val date = cal.time
        val key = isoFmt.format(date)
        val label = when (idx) {
            0 -> "Today"
            1 -> "Yesterday"
            else -> labelFmt.format(date)
        }
        cal.add(Calendar.DAY_OF_YEAR, -1)
        key to label
    }
}

private fun formatDateKeyLabel(dateKey: String): String {
    val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val outFmt = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
    val todayKey = isoFmt.format(Date())
    if (dateKey == todayKey) return "Today"
    val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    if (dateKey == isoFmt.format(cal.time)) return "Yesterday"
    return runCatching {
        val parsed = isoFmt.parse(dateKey)
        if (parsed != null) outFmt.format(parsed) else dateKey
    }.getOrDefault(dateKey)
}
