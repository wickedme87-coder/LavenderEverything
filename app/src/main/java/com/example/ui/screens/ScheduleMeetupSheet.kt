package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.Fence
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.location.GeoPoint
import com.example.data.model.DogPark
import com.example.data.model.PetAvatarCatalog
import com.example.data.model.PetMatch
import com.example.data.model.PlayActivity
import com.example.data.model.SafetyFirstProtocol
import com.example.ui.components.InteractiveVicinityMap
import com.example.ui.theme.MeadowSage
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ScheduleMeetupSheet(
    centerLocation: GeoPoint,
    availableMatches: List<PetMatch>,
    nearbyParks: List<DogPark>,
    initialMatch: PetMatch?,
    initialPark: DogPark?,
    onDismiss: () -> Unit,
    onConfirmSchedule: (
        match: PetMatch,
        park: DogPark,
        scheduledAtMillis: Long,
        activity: String,
        checkedSafetyIds: List<String>,
        notes: String
    ) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val fallbackMatch = remember(availableMatches, initialMatch) {
        initialMatch ?: availableMatches.firstOrNull() ?: PetMatch(
            id = "community_waffles",
            otherPetId = "community_waffles",
            otherPetName = "Waffles",
            otherPetBreed = "Pembroke Welsh Corgi",
            otherOwnerName = "Maya R.",
            avatarKey = "img_pet_corgi",
            neighborhood = "Dolores Heights",
            activities = listOf(PlayActivity.OFF_LEASH_PLAY.label),
            compatibilityScore = 96L
        )
    }
    var selectedMatch by remember { mutableStateOf(fallbackMatch) }
    var selectedActivity by remember {
        mutableStateOf(
            fallbackMatch.activities.firstOrNull() ?: PlayActivity.OFF_LEASH_PLAY.label
        )
    }

    // Park Finder filters & selection
    var requireFenced by remember { mutableStateOf(false) }
    var requireWater by remember { mutableStateOf(false) }
    var requireSmallDog by remember { mutableStateOf(false) }
    var requireLights by remember { mutableStateOf(false) }

    val filteredParks = remember(nearbyParks, requireFenced, requireWater, requireSmallDog, requireLights) {
        nearbyParks.filter { park ->
            (!requireFenced || park.fenced) &&
                (!requireWater || park.hasWaterStation) &&
                (!requireSmallDog || park.hasSmallDogArea) &&
                (!requireLights || park.hasEveningLights)
        }
    }
    var selectedPark by remember {
        mutableStateOf(initialPark ?: filteredParks.firstOrNull() ?: nearbyParks.first())
    }

    // Date & Time Selection
    val defaultCal = remember {
        Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 10)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }
    var selectedDateMillis by remember { mutableLongStateOf(defaultCal.timeInMillis) }
    var selectedHour by remember { mutableIntStateOf(10) }
    var selectedMinute by remember { mutableIntStateOf(0) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    // Safety First Checklist state
    var checkedSafetyIds by remember {
        mutableStateOf(setOf("neutral_ground", "vaccine_check"))
    }
    var notes by remember { mutableStateOf("") }
    var isSaving by remember { mutableStateOf(false) }

    val combinedDateTimeMillis = remember(selectedDateMillis, selectedHour, selectedMinute) {
        Calendar.getInstance().apply {
            timeInMillis = selectedDateMillis
            set(Calendar.HOUR_OF_DAY, selectedHour)
            set(Calendar.MINUTE, selectedMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    val dateFormatter = remember { SimpleDateFormat("EEE, MMM d", Locale.getDefault()) }
    val timeFormatter = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Sheet Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Plan a Park Meetup",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "Pick a safe park, time & review the Safety First checklist",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close meetup planner")
                }
            }

            // 1. Playmate & Activity Picker
            SectionCard(title = "1. Playmate & Activity") {
                if (availableMatches.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        availableMatches.forEach { match ->
                            val isSelected = match.id == selectedMatch.id
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedMatch = match
                                    match.activities.firstOrNull()?.let { selectedActivity = it }
                                },
                                leadingIcon = {
                                    Image(
                                        painter = painterResource(PetAvatarCatalog.drawableForKey(match.avatarKey)),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                    )
                                },
                                label = { Text(match.otherPetName) }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(PetAvatarCatalog.drawableForKey(selectedMatch.avatarKey)),
                            contentDescription = selectedMatch.otherPetName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "${selectedMatch.otherPetName} · ${selectedMatch.otherPetBreed}",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Owner: ${selectedMatch.otherOwnerName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PlayActivity.entries.forEach { act ->
                        FilterChip(
                            selected = selectedActivity == act.label,
                            onClick = { selectedActivity = act.label },
                            label = { Text(act.label) }
                        )
                    }
                }
            }

            // 2. Map Integration for Finding Safe Parks
            SectionCard(title = "2. Find a Safe Dog Park") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = requireFenced,
                        onClick = { requireFenced = !requireFenced },
                        leadingIcon = { Icon(Icons.Rounded.Fence, null, Modifier.size(16.dp)) },
                        label = { Text("Fenced") }
                    )
                    FilterChip(
                        selected = requireWater,
                        onClick = { requireWater = !requireWater },
                        leadingIcon = { Icon(Icons.Rounded.WaterDrop, null, Modifier.size(16.dp)) },
                        label = { Text("Water") }
                    )
                    FilterChip(
                        selected = requireSmallDog,
                        onClick = { requireSmallDog = !requireSmallDog },
                        label = { Text("Small Dog Area") }
                    )
                    FilterChip(
                        selected = requireLights,
                        onClick = { requireLights = !requireLights },
                        leadingIcon = { Icon(Icons.Rounded.LightMode, null, Modifier.size(16.dp)) },
                        label = { Text("Lit") }
                    )
                }

                Spacer(Modifier.height(10.dp))

                InteractiveVicinityMap(
                    center = centerLocation,
                    pets = emptyList(),
                    parks = filteredParks,
                    maxDistanceKm = 8f,
                    selectedPetId = null,
                    selectedParkId = selectedPark.id,
                    showPets = false,
                    onParkSelected = { selectedPark = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                )

                Spacer(Modifier.height(10.dp))

                // Selected Park Details + Directions Intent
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MeadowSage.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = selectedPark.name,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${selectedPark.distanceKm} km · ${selectedPark.safetyRating}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MeadowSage
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    val geoUri = Uri.parse(
                                        "geo:${selectedPark.latitude},${selectedPark.longitude}?q=${Uri.encode(selectedPark.name)}"
                                    )
                                    val intent = Intent(Intent.ACTION_VIEW, geoUri)
                                    runCatching { context.startActivity(intent) }
                                },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Rounded.Directions, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Maps")
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = selectedPark.parkSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 3. Date & Time Selection Tool
            SectionCard(title = "3. Date & Time Selection") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("meetup_pick_date_button")
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(dateFormatter.format(Date(combinedDateTimeMillis)))
                    }

                    OutlinedButton(
                        onClick = { showTimePicker = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("meetup_pick_time_button")
                    ) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(timeFormatter.format(Date(combinedDateTimeMillis)))
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Quick Golden-Hour & Morning Slots",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        Triple("Tomorrow 9:30 AM", 1, Pair(9, 30)),
                        Triple("Tomorrow 4:30 PM", 1, Pair(16, 30)),
                        Triple("In 2 Days 10:00 AM", 2, Pair(10, 0)),
                        Triple("This Weekend 11:00 AM", 3, Pair(11, 0))
                    ).forEach { (label, daysAhead, hm) ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, daysAhead) }
                                selectedDateMillis = cal.timeInMillis
                                selectedHour = hm.first
                                selectedMinute = hm.second
                            },
                            label = { Text(label) }
                        )
                    }
                }
            }

            // 4. Safety First Checklist for First-Time Meetups
            SectionCard(title = "4. Safety First Checklist (First Meeting)") {
                val progress = checkedSafetyIds.size.toFloat() / SafetyFirstProtocol.items.size.toFloat()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = MeadowSage,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "${checkedSafetyIds.size} of ${SafetyFirstProtocol.items.size} safety checks ready",
                            style = MaterialTheme.typography.labelMedium,
                            color = MeadowSage
                        )
                    }
                    TextButton(
                        onClick = {
                            checkedSafetyIds = SafetyFirstProtocol.items.map { it.id }.toSet()
                        }
                    ) {
                        Text("Check All")
                    }
                }

                LinearProgressIndicator(
                    progress = { progress },
                    color = MeadowSage,
                    trackColor = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50))
                )
                Spacer(Modifier.height(8.dp))

                SafetyFirstProtocol.items.forEach { item ->
                    val checked = item.id in checkedSafetyIds
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                checkedSafetyIds = if (checked) {
                                    checkedSafetyIds - item.id
                                } else {
                                    checkedSafetyIds + item.id
                                }
                            }
                            .padding(vertical = 4.dp)
                            .testTag("safety_check_${item.id}"),
                        verticalAlignment = Alignment.Top
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { isChecked ->
                                checkedSafetyIds = if (isChecked) {
                                    checkedSafetyIds + item.id
                                } else {
                                    checkedSafetyIds - item.id
                                }
                            },
                            colors = CheckboxDefaults.colors(checkedColor = MeadowSage)
                        )
                        Column(modifier = Modifier.padding(top = 6.dp)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = item.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = notes,
                    onValueChange = { if (it.length <= 240) notes = it },
                    label = { Text("Meetup spot note (optional)") },
                    placeholder = { Text("e.g., Meet by the north double gate wearing a red cap") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2
                )
            }

            Button(
                onClick = {
                    isSaving = true
                    onConfirmSchedule(
                        selectedMatch,
                        selectedPark,
                        combinedDateTimeMillis,
                        selectedActivity,
                        checkedSafetyIds.toList(),
                        notes
                    )
                },
                enabled = !isSaving,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("confirm_park_meetup_button")
            ) {
                Icon(Icons.Rounded.Park, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Confirm Park Meetup")
            }

            Spacer(Modifier.height(20.dp))
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = selectedDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { selectedDateMillis = it }
                        showDatePicker = false
                    }
                ) { Text("Select") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = selectedHour,
            initialMinute = selectedMinute,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Choose Meetup Time") },
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        selectedHour = timePickerState.hour
                        selectedMinute = timePickerState.minute
                        showTimePicker = false
                    }
                ) { Text("Set Time") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}
