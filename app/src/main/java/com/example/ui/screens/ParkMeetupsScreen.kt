package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ParkMeetup
import com.example.data.model.PetAvatarCatalog
import com.example.data.model.SafetyFirstProtocol
import com.example.ui.theme.MeadowSage
import com.example.ui.viewmodel.PawMatesViewModel
import com.example.ui.viewmodel.UiState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class MeetupsViewMode { CALENDAR, LIST }

@Composable
fun ParkMeetupsScreen(
    viewModel: PawMatesViewModel,
    onOpenNewMeetupSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val meetupsState by viewModel.meetupsState.collectAsStateWithLifecycle()
    var viewMode by remember { mutableStateOf(MeetupsViewMode.CALENDAR) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onOpenNewMeetupSheet,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("New Meetup") },
                modifier = Modifier.testTag("new_park_meetup_fab")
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Park Meetups",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Safe, pre-checked playdates at neighborhood parks.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(8.dp))
                MeetupsModeTogglePill(
                    mode = viewMode,
                    onModeSelected = { viewMode = it }
                )
            }
            Spacer(Modifier.height(14.dp))

            when (val state = meetupsState) {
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
                    if (state.data.isEmpty()) {
                        EmptyMeetupsView(
                            onScheduleClick = onOpenNewMeetupSheet,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                    } else if (viewMode == MeetupsViewMode.CALENDAR) {
                        MeetupsCalendarContent(
                            allMeetups = state.data,
                            onToggleSafetyItem = { meetup, safetyId ->
                                viewModel.toggleMeetupSafetyItem(meetup, safetyId)
                            },
                            onMarkComplete = { meetup ->
                                viewModel.updateMeetupStatus(meetup.id, "completed")
                            },
                            onCancel = { meetup ->
                                viewModel.updateMeetupStatus(meetup.id, "cancelled")
                            },
                            onScheduleClick = onOpenNewMeetupSheet,
                            onSwitchToAllList = { viewMode = MeetupsViewMode.LIST }
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = 90.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("meetups_list_column")
                        ) {
                            items(state.data, key = { it.id }) { meetup ->
                                ParkMeetupCard(
                                    meetup = meetup,
                                    onToggleSafetyItem = { safetyId ->
                                        viewModel.toggleMeetupSafetyItem(meetup, safetyId)
                                    },
                                    onMarkComplete = {
                                        viewModel.updateMeetupStatus(meetup.id, "completed")
                                    },
                                    onCancel = {
                                        viewModel.updateMeetupStatus(meetup.id, "cancelled")
                                    },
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
}

@Composable
private fun MeetupsModeTogglePill(
    mode: MeetupsViewMode,
    onModeSelected: (MeetupsViewMode) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(modifier = Modifier.padding(3.dp)) {
            val calendarSelected = mode == MeetupsViewMode.CALENDAR
            Surface(
                onClick = { onModeSelected(MeetupsViewMode.CALENDAR) },
                shape = RoundedCornerShape(50),
                color = if (calendarSelected) MaterialTheme.colorScheme.surface else Color.Transparent,
                shadowElevation = if (calendarSelected) 2.dp else 0.dp,
                modifier = Modifier.testTag("meetups_calendar_mode_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = "Calendar view",
                        modifier = Modifier.size(16.dp),
                        tint = if (calendarSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Calendar",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (calendarSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                onClick = { onModeSelected(MeetupsViewMode.LIST) },
                shape = RoundedCornerShape(50),
                color = if (!calendarSelected) MaterialTheme.colorScheme.surface else Color.Transparent,
                shadowElevation = if (!calendarSelected) 2.dp else 0.dp,
                modifier = Modifier.testTag("meetups_list_mode_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ViewList,
                        contentDescription = "All meetups list",
                        modifier = Modifier.size(16.dp),
                        tint = if (!calendarSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "All",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (!calendarSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun MeetupsCalendarContent(
    allMeetups: List<ParkMeetup>,
    onToggleSafetyItem: (ParkMeetup, String) -> Unit,
    onMarkComplete: (ParkMeetup) -> Unit,
    onCancel: (ParkMeetup) -> Unit,
    onScheduleClick: () -> Unit,
    onSwitchToAllList: () -> Unit
) {
    val todayCal = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }
    val startOfTodayMillis = remember(todayCal) { todayCal.timeInMillis }
    val todayKey = remember(todayCal) { formatDayKey(todayCal.timeInMillis) }

    var displayedYear by remember { mutableIntStateOf(todayCal.get(Calendar.YEAR)) }
    var displayedMonth by remember { mutableIntStateOf(todayCal.get(Calendar.MONTH)) }
    var selectedDayKey by remember { mutableStateOf<String?>(null) }

    val upcomingMeetups = remember(allMeetups, startOfTodayMillis) {
        allMeetups
            .filter { it.status == "scheduled" && it.scheduledAtMillis >= startOfTodayMillis }
            .sortedBy { it.scheduledAtMillis }
    }

    val meetupCountByDay = remember(upcomingMeetups) {
        upcomingMeetups.groupingBy { formatDayKey(it.scheduledAtMillis) }.eachCount()
    }

    val displayedMeetups = remember(upcomingMeetups, selectedDayKey) {
        if (selectedDayKey == null) {
            upcomingMeetups
        } else {
            upcomingMeetups.filter { formatDayKey(it.scheduledAtMillis) == selectedDayKey }
        }
    }

    val groupedByDay = remember(displayedMeetups) {
        displayedMeetups.groupBy { formatDayKey(it.scheduledAtMillis) }
    }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("meetups_calendar_list")
    ) {
        item(key = "calendar_card") {
            MonthCalendarCard(
                year = displayedYear,
                month = displayedMonth,
                todayKey = todayKey,
                selectedDayKey = selectedDayKey,
                meetupCountByDay = meetupCountByDay,
                onPreviousMonth = {
                    val cal = Calendar.getInstance().apply {
                        set(Calendar.YEAR, displayedYear)
                        set(Calendar.MONTH, displayedMonth)
                        set(Calendar.DAY_OF_MONTH, 1)
                        add(Calendar.MONTH, -1)
                    }
                    displayedYear = cal.get(Calendar.YEAR)
                    displayedMonth = cal.get(Calendar.MONTH)
                },
                onNextMonth = {
                    val cal = Calendar.getInstance().apply {
                        set(Calendar.YEAR, displayedYear)
                        set(Calendar.MONTH, displayedMonth)
                        set(Calendar.DAY_OF_MONTH, 1)
                        add(Calendar.MONTH, 1)
                    }
                    displayedYear = cal.get(Calendar.YEAR)
                    displayedMonth = cal.get(Calendar.MONTH)
                },
                onDaySelected = { dayKey ->
                    selectedDayKey = if (selectedDayKey == dayKey) null else dayKey
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
            )
        }

        item(key = "upcoming_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (selectedDayKey != null) {
                            "Meetups on ${formatFriendlyDayHeading(selectedDayKey!!, todayKey)}"
                        } else {
                            "Upcoming Chronological Schedule"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${displayedMeetups.size} upcoming ${if (displayedMeetups.size == 1) "playdate" else "playdates"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (selectedDayKey != null) {
                    FilterChip(
                        selected = true,
                        onClick = { selectedDayKey = null },
                        label = { Text("All Upcoming") },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear day filter",
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.testTag("clear_calendar_day_filter")
                    )
                }
            }
        }

        if (displayedMeetups.isEmpty()) {
            item(key = "empty_upcoming") {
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
                            imageVector = Icons.Rounded.EventAvailable,
                            contentDescription = null,
                            tint = MeadowSage,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = if (selectedDayKey != null) {
                                "No playdates scheduled on this date"
                            } else {
                                "No upcoming Park Meetups"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (selectedDayKey != null) {
                                "Tap All Upcoming to see all scheduled dates, or plan a meetup for this day."
                            } else {
                                "Schedule a safe local park meetup with one of your PawMatches."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (selectedDayKey != null) {
                                OutlinedButton(
                                    onClick = { selectedDayKey = null },
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("Show All Upcoming")
                                }
                            } else if (allMeetups.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = onSwitchToAllList,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("View Past History")
                                }
                            }
                            Button(
                                onClick = onScheduleClick,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Schedule")
                            }
                        }
                    }
                }
            }
        } else {
            groupedByDay.forEach { (dayKey, dayMeetups) ->
                item(key = "day_header_$dayKey") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (dayKey == todayKey) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MeadowSage
                            },
                            modifier = Modifier.size(8.dp)
                        ) {}
                        Text(
                            text = formatFriendlyDayHeading(dayKey, todayKey),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (dayKey == todayKey) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MeadowSage
                            },
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                items(dayMeetups, key = { "cal_${it.id}" }) { meetup ->
                    CalendarMeetupTimelineRow(
                        meetup = meetup,
                        onToggleSafetyItem = { safetyId -> onToggleSafetyItem(meetup, safetyId) },
                        onMarkComplete = { onMarkComplete(meetup) },
                        onCancel = { onCancel(meetup) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthCalendarCard(
    year: Int,
    month: Int,
    todayKey: String,
    selectedDayKey: String?,
    meetupCountByDay: Map<String, Int>,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onDaySelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val monthTitle = remember(year, month) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time)
    }

    val daysGrid = remember(year, month) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val firstDayOffset = cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val cells = mutableListOf<Pair<Int, String>?>()
        repeat(firstDayOffset) { cells.add(null) }
        for (day in 1..daysInMonth) {
            cal.set(Calendar.DAY_OF_MONTH, day)
            cells.add(day to formatDayKey(cal.timeInMillis))
        }
        while (cells.size % 7 != 0) {
            cells.add(null)
        }
        cells.chunked(7)
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 2.dp,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onPreviousMonth,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("calendar_prev_month")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Previous month"
                    )
                }

                Text(
                    text = monthTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                IconButton(
                    onClick = onNextMonth,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("calendar_next_month")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Next month"
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").forEach { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            daysGrid.forEach { week ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    week.forEach { cell ->
                        if (cell == null) {
                            Spacer(modifier = Modifier.weight(1f).height(48.dp))
                        } else {
                            val (dayNum, dayKey) = cell
                            val isToday = dayKey == todayKey
                            val isSelected = dayKey == selectedDayKey
                            val eventCount = meetupCountByDay[dayKey] ?: 0

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        when {
                                            isSelected -> MaterialTheme.colorScheme.primary
                                            isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                            else -> Color.Transparent
                                        }
                                    )
                                    .clickable { onDaySelected(dayKey) }
                                    .testTag("calendar_day_$dayKey"),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "$dayNum",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (isToday || isSelected || eventCount > 0) {
                                                FontWeight.SemiBold
                                            } else {
                                                FontWeight.Normal
                                            }
                                        ),
                                        color = when {
                                            isSelected -> MaterialTheme.colorScheme.onPrimary
                                            isToday -> MaterialTheme.colorScheme.primary
                                            else -> MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                    if (eventCount > 0) {
                                        Spacer(Modifier.height(2.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isSelected) Color.White else MeadowSage
                                                )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarMeetupTimelineRow(
    meetup: ParkMeetup,
    onToggleSafetyItem: (String) -> Unit,
    onMarkComplete: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var expanded by remember { mutableStateOf(false) }
    val timeFormatter = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }
    val timeLabel = remember(meetup.scheduledAtMillis) {
        timeFormatter.format(Date(meetup.scheduledAtMillis))
    }
    val totalChecks = SafetyFirstProtocol.items.size
    val checkedCount = meetup.checkedSafetyIds.size
    val progress = (checkedCount.toFloat() / totalChecks.toFloat()).coerceIn(0f, 1f)

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MeadowSage.copy(alpha = 0.4f)),
        shadowElevation = 2.dp,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Time Pill
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = timeLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(Modifier.width(12.dp))

                Image(
                    painter = painterResource(PetAvatarCatalog.drawableForKey(meetup.avatarKey)),
                    contentDescription = meetup.otherPetName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                )

                Spacer(Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Playdate with ${meetup.otherPetName}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${meetup.parkName} · ${meetup.activity}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = MeadowSage,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "$checkedCount/$totalChecks Safety First",
                            style = MaterialTheme.typography.labelSmall,
                            color = MeadowSage
                        )
                    }
                }

                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = "Toggle meetup details",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Owner: ${meetup.otherOwnerName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = meetup.parkAddress,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (meetup.notes.isNotBlank()) {
                                Text(
                                    text = "Note: ${meetup.notes}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                val geoUri = Uri.parse(
                                    "geo:${meetup.parkLat},${meetup.parkLng}?q=${Uri.encode(meetup.parkName)}"
                                )
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, geoUri)) }
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Directions,
                                contentDescription = "Open park in Maps",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        color = MeadowSage,
                        trackColor = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                    )
                    Spacer(Modifier.height(8.dp))

                    SafetyFirstProtocol.items.forEach { item ->
                        val isChecked = item.id in meetup.checkedSafetyIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleSafetyItem(item.id) }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { onToggleSafetyItem(item.id) },
                                colors = CheckboxDefaults.colors(checkedColor = MeadowSage)
                            )
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onCancel,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text("Cancel")
                        }
                        Button(
                            onClick = onMarkComplete,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1.3f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Complete")
                        }
                    }
                }
            }
        }
    }
}

private fun formatDayKey(epochMillis: Long): String {
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(epochMillis))
}

private fun formatFriendlyDayHeading(dayKey: String, todayKey: String): String {
    val parsed = runCatching {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dayKey)
    }.getOrNull() ?: return dayKey

    val tomorrowCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }
    val tomorrowKey = formatDayKey(tomorrowCal.timeInMillis)
    val prettyDate = SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(parsed)

    return when (dayKey) {
        todayKey -> "Today · $prettyDate"
        tomorrowKey -> "Tomorrow · $prettyDate"
        else -> prettyDate
    }
}

@Composable
private fun ParkMeetupCard(
    meetup: ParkMeetup,
    onToggleSafetyItem: (String) -> Unit,
    onMarkComplete: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var checklistExpanded by remember { mutableStateOf(meetup.status == "scheduled") }
    val formatter = remember { SimpleDateFormat("EEE, MMM d · h:mm a", Locale.getDefault()) }
    val isTerminal = meetup.status == "completed" || meetup.status == "cancelled"
    val totalChecks = SafetyFirstProtocol.items.size
    val checkedCount = meetup.checkedSafetyIds.size
    val progress = (checkedCount.toFloat() / totalChecks.toFloat()).coerceIn(0f, 1f)

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (meetup.status == "scheduled") MeadowSage.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outlineVariant
        ),
        shadowElevation = 3.dp,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(PetAvatarCatalog.drawableForKey(meetup.avatarKey)),
                    contentDescription = meetup.otherPetName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Playdate with ${meetup.otherPetName}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "${meetup.activity} · Owner: ${meetup.otherOwnerName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = when (meetup.status) {
                        "completed" -> MaterialTheme.colorScheme.secondaryContainer
                        "cancelled" -> MaterialTheme.colorScheme.errorContainer
                        else -> MaterialTheme.colorScheme.primaryContainer
                    }
                ) {
                    Text(
                        text = meetup.status.replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.labelSmall,
                        color = when (meetup.status) {
                            "completed" -> MaterialTheme.colorScheme.onSecondaryContainer
                            "cancelled" -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.onPrimaryContainer
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Park & Schedule Info Box
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Park,
                            contentDescription = null,
                            tint = MeadowSage,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = meetup.parkName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = meetup.parkAddress,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = {
                                val geoUri = Uri.parse(
                                    "geo:${meetup.parkLat},${meetup.parkLng}?q=${Uri.encode(meetup.parkName)}"
                                )
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, geoUri)) }
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Directions,
                                contentDescription = "Open park in Maps",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = formatter.format(Date(meetup.scheduledAtMillis)),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (meetup.notes.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Note: ${meetup.notes}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Safety First Checklist Expandable Section
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { checklistExpanded = !checklistExpanded }
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = MeadowSage,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Safety First Checklist ($checkedCount/$totalChecks)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MeadowSage
                    )
                }
                Icon(
                    imageVector = if (checklistExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = "Toggle safety checklist",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            LinearProgressIndicator(
                progress = { progress },
                color = MeadowSage,
                trackColor = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
            )

            AnimatedVisibility(visible = checklistExpanded) {
                Column(modifier = Modifier.padding(top = 8.dp)) {
                    SafetyFirstProtocol.items.forEach { item ->
                        val isChecked = item.id in meetup.checkedSafetyIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isTerminal) {
                                    onToggleSafetyItem(item.id)
                                }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isChecked,
                                enabled = !isTerminal,
                                onCheckedChange = { onToggleSafetyItem(item.id) },
                                colors = CheckboxDefaults.colors(checkedColor = MeadowSage)
                            )
                            Column {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                                )
                                Text(
                                    text = item.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            if (!isTerminal) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onCancel,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = onMarkComplete,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Complete")
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyMeetupsView(
    onScheduleClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 460.dp)
            .padding(top = 36.dp)
    ) {
        Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Park,
                        contentDescription = null,
                        tint = MeadowSage,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = "No Park Meetups Yet",
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Find a fenced local park on the map, choose a playdate time, and prepare with our Safety First checklist.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = onScheduleClick,
                shape = RoundedCornerShape(50),
                modifier = Modifier.height(48.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Plan a Park Meetup")
            }
        }
    }
}
