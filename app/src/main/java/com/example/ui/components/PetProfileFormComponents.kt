package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.EnergyLevel
import com.example.data.model.FavoredPlayStyle
import com.example.data.model.PetProfile
import com.example.data.model.PetSize
import com.example.data.model.PlayActivity
import com.example.ui.theme.MeadowSage

private val POPULAR_BREEDS = listOf(
    "Golden Retriever",
    "Pembroke Welsh Corgi",
    "French Bulldog",
    "Australian Shepherd",
    "Labrador Retriever",
    "Poodle Mix",
    "Mixed Breed"
)

private val DESCRIPTION_STARTERS = listOf(
    "Friendly & playful — loves fetch and sunny park sprints!",
    "Gentle greeter who enjoys calm parallel walks and sniffing.",
    "High-energy playmate ready for chase and off-leash zoomies!"
)

@Composable
fun PetProfileSwitcherRow(
    pets: List<PetProfile>,
    selectedPetId: String?,
    isAddingNew: Boolean,
    onSelectPet: (PetProfile) -> Unit,
    onStartAddPet: () -> Unit,
    onDeleteSelectedPet: ((PetProfile) -> Unit)?,
    modifier: Modifier = Modifier
) {
    if (pets.isEmpty() && !isAddingNew) return

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        pets.forEach { pet ->
            val selected = !isAddingNew && selectedPetId == pet.id
            FilterChip(
                selected = selected,
                onClick = { onSelectPet(pet) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Pets,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = { Text(pet.name.ifBlank { "My Pet" }) },
                modifier = Modifier.testTag("select_pet_chip_${pet.id}")
            )
        }

        AssistChip(
            onClick = onStartAddPet,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            },
            label = { Text(if (isAddingNew) "New Pet Draft" else "Add Pet") },
            colors = AssistChipDefaults.assistChipColors(
                containerColor = if (isAddingNew) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surface
                }
            ),
            modifier = Modifier.testTag("add_new_pet_button")
        )

        if (!isAddingNew && pets.size > 1 && onDeleteSelectedPet != null) {
            val selectedPet = pets.firstOrNull { it.id == selectedPetId }
            if (selectedPet != null) {
                IconButton(
                    onClick = { onDeleteSelectedPet(selectedPet) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("delete_pet_profile_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Remove ${selectedPet.name}",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PetMatchPreviewCard(
    petName: String,
    breed: String,
    ageYears: Int,
    size: PetSize,
    energyLevel: EnergyLevel,
    activities: Set<String>,
    favoredPlayStyles: Set<String>,
    bio: String,
    neighborhood: String,
    avatarKey: String,
    photoUri: String?,
    photoData: String?,
    hasVerifiedDocs: Boolean,
    vaccinationDocName: String?,
    modifier: Modifier = Modifier
) {
    val displayName = petName.trim().ifBlank { "Your Pet" }
    val displayBreed = breed.trim().ifBlank { "Add breed below" }
    val ageLabel = when (ageYears) {
        0 -> "<1 yr"
        1 -> "1 yr"
        else -> "$ageYears yrs"
    }
    val displayBio = bio.trim().ifBlank {
        "Add a brief description below so nearby owners know your pet's play style and personality."
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
        tonalElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("pet_match_preview_card")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                            )
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.pet_profile_matching_preview),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PetPhotoImage(
                        avatarKey = avatarKey,
                        photoUri = photoUri,
                        photoData = photoData,
                        contentDescription = "$displayName preview photo",
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                    )

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "$displayName · $ageLabel",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (hasVerifiedDocs) {
                                VerifiedPetBadge(
                                    compact = true,
                                    docName = vaccinationDocName,
                                    petName = displayName
                                )
                            }
                        }

                        Text(
                            text = "$displayBreed · ${size.label.substringBefore(" (")}",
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
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = MeadowSage,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = neighborhood.trim().ifBlank { "Mission Dolores" },
                                style = MaterialTheme.typography.labelSmall,
                                color = MeadowSage
                            )
                        }
                    }
                }

                Text(
                    text = displayBio,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (bio.isBlank()) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )

                val previewTags = buildList {
                    add(energyLevel.shortLabel)
                    addAll(activities.take(2))
                    addAll(favoredPlayStyles.take(2))
                }.distinct().take(4)

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    previewTags.forEach { tag ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PetProfileDetailsCard(
    petName: String,
    onPetNameChange: (String) -> Unit,
    breed: String,
    onBreedChange: (String) -> Unit,
    ageYearsInput: String,
    onAgeYearsInputChange: (String) -> Unit,
    ageYears: Int,
    onIncrementAge: () -> Unit,
    onDecrementAge: () -> Unit,
    birthDate: String,
    onBirthDateChange: (String) -> Unit,
    neighborhood: String,
    onNeighborhoodChange: (String) -> Unit,
    bio: String,
    onBioChange: (String) -> Unit,
    selectedSize: PetSize,
    onSizeSelected: (PetSize) -> Unit,
    selectedEnergy: EnergyLevel,
    onEnergySelected: (EnergyLevel) -> Unit,
    selectedActivities: Set<String>,
    onToggleActivity: (String) -> Unit,
    selectedPlayStyles: Set<String>,
    onTogglePlayStyle: (String) -> Unit,
    showValidationErrors: Boolean,
    modifier: Modifier = Modifier
) {
    val nameMissing = showValidationErrors && petName.trim().isEmpty()
    val breedMissing = showValidationErrors && breed.trim().isEmpty()
    val bioMissing = showValidationErrors && bio.trim().isEmpty()
    val parsedAge = ageYearsInput.toIntOrNull()
    val ageInvalid = ageYearsInput.isNotBlank() && (parsedAge == null || parsedAge !in 0..30)
    val birthDateInvalid = birthDate.isNotBlank() &&
        !birthDate.trim().matches(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$"))

    val ageStage = when {
        ageYears <= 1 -> "Puppy"
        ageYears <= 3 -> "Young Adult"
        ageYears <= 7 -> "Adult"
        else -> "Senior"
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Pet Details & Matching Bio",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            OutlinedTextField(
                value = petName,
                onValueChange = { if (it.length <= 40) onPetNameChange(it) },
                label = { Text("Pet Name *") },
                placeholder = { Text("e.g., Sunny") },
                singleLine = true,
                isError = nameMissing,
                supportingText = {
                    if (nameMissing) {
                        Text("Please enter your pet's name.")
                    }
                },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pet_name_input")
            )

            OutlinedTextField(
                value = breed,
                onValueChange = { if (it.length <= 60) onBreedChange(it) },
                label = { Text("Breed *") },
                placeholder = { Text("e.g., Golden Retriever") },
                singleLine = true,
                isError = breedMissing,
                supportingText = {
                    if (breedMissing) {
                        Text("Enter a breed or tap a quick suggestion below.")
                    }
                },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pet_breed_input")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                POPULAR_BREEDS.forEach { presetBreed ->
                    val matched = breed.equals(presetBreed, ignoreCase = true)
                    FilterChip(
                        selected = matched,
                        onClick = { onBreedChange(presetBreed) },
                        label = { Text(presetBreed, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            // Age input + stepper + stage label
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = ageYearsInput,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(2)
                        onAgeYearsInputChange(digits)
                    },
                    label = { Text("Age (yrs)") },
                    singleLine = true,
                    isError = ageInvalid,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .width(106.dp)
                        .testTag("pet_age_input")
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$ageYears ${if (ageYears == 1) "year" else "years"} old",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = ageStage,
                        style = MaterialTheme.typography.labelSmall,
                        color = MeadowSage
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = onDecrementAge,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("pet_age_decrement")
                    ) { Text("-") }
                    OutlinedButton(
                        onClick = onIncrementAge,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("pet_age_increment")
                    ) { Text("+") }
                }
            }

            OutlinedTextField(
                value = birthDate,
                onValueChange = { if (it.length <= 10) onBirthDateChange(it) },
                label = { Text("Birthday (optional)") },
                placeholder = { Text("YYYY-MM-DD") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Cake,
                        contentDescription = null
                    )
                },
                singleLine = true,
                isError = birthDateInvalid,
                supportingText = {
                    if (birthDateInvalid) {
                        Text("Use YYYY-MM-DD format (e.g., 2023-05-14).")
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pet_birthdate_input")
            )

            OutlinedTextField(
                value = neighborhood,
                onValueChange = { if (it.length <= 80) onNeighborhoodChange(it) },
                label = { Text("Neighborhood") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = bio,
                onValueChange = { if (it.length <= 240) onBioChange(it) },
                label = { Text("Brief Description for Matching *") },
                placeholder = { Text("Share temperament, greeting style, and favorite games for playmate matching.") },
                minLines = 3,
                maxLines = 4,
                isError = bioMissing,
                supportingText = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (bioMissing) {
                                "Add a short description for matching."
                            } else {
                                stringResource(R.string.pet_profile_description_hint)
                            }
                        )
                        Text("${bio.length}/240")
                    }
                },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pet_bio_input")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DESCRIPTION_STARTERS.forEach { starter ->
                    AssistChip(
                        onClick = { onBioChange(starter) },
                        label = {
                            Text(
                                text = starter,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }
            }

            Text("Size", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PetSize.entries.forEach { size ->
                    FilterChip(
                        selected = selectedSize == size,
                        onClick = { onSizeSelected(size) },
                        label = { Text(size.label) }
                    )
                }
            }

            Text("Energy Level", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EnergyLevel.entries.forEach { energy ->
                    FilterChip(
                        selected = selectedEnergy == energy,
                        onClick = { onEnergySelected(energy) },
                        label = { Text(energy.label) }
                    )
                }
            }

            Text("Favorite Playdate Activities", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PlayActivity.entries.forEach { act ->
                    val selected = act.label in selectedActivities
                    FilterChip(
                        selected = selected,
                        onClick = { onToggleActivity(act.label) },
                        leadingIcon = if (selected) {
                            { Icon(Icons.Rounded.Check, null, Modifier.size(16.dp)) }
                        } else null,
                        label = { Text(act.label) }
                    )
                }
            }

            Text("Favored Play Styles", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FavoredPlayStyle.entries.forEach { style ->
                    val selected = style.label in selectedPlayStyles
                    FilterChip(
                        selected = selected,
                        onClick = { onTogglePlayStyle(style.label) },
                        leadingIcon = if (selected) {
                            { Icon(Icons.Rounded.Check, null, Modifier.size(16.dp)) }
                        } else null,
                        label = { Text(style.label) }
                    )
                }
            }
        }
    }
}
