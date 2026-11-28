package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.BookmarkRemove
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocationSearching
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.location.GeoPoint
import com.example.data.location.LocationAndParksService
import com.example.data.model.NearbyPetCandidate
import com.example.data.model.SavedPet
import com.example.ui.theme.GoldenAmber
import com.example.ui.theme.MeadowSage

@Composable
fun SavedPetsSection(
    savedPets: List<SavedPet>,
    centerLocation: GeoPoint,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onSelectSavedPet: (SavedPet) -> Unit,
    onViewAllClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (savedPets.isNotEmpty()) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("saved_pets_section")
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (savedPets.isNotEmpty()) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Saved Playmates",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (savedPets.isNotEmpty()) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        }
                    ) {
                        Text(
                            text = "${savedPets.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (savedPets.isNotEmpty()) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }

                if (savedPets.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = onViewAllClick,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("saved_pets_view_all_button")
                        ) {
                            Text("View all", style = MaterialTheme.typography.labelMedium)
                        }
                        IconButton(
                            onClick = onToggleExpanded,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("saved_pets_expand_toggle")
                        ) {
                            Icon(
                                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (expanded) "Collapse saved pets" else "Expand saved pets"
                            )
                        }
                    }
                }
            }

            if (savedPets.isEmpty()) {
                Text(
                    text = "Tap the bookmark icon on any pet card or map pin to save favorites here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp, bottom = 2.dp)
                )
            } else {
                AnimatedVisibility(visible = expanded) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(top = 6.dp, bottom = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(savedPets, key = { it.petId.ifBlank { it.id } }) { saved ->
                            val distKm = LocationAndParksService.distanceKm(
                                centerLocation.latitude,
                                centerLocation.longitude,
                                saved.latitude,
                                saved.longitude
                            )
                            SavedPetQuickChip(
                                savedPet = saved,
                                distanceKm = distKm,
                                onClick = { onSelectSavedPet(saved) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedPetQuickChip(
    savedPet: SavedPet,
    distanceKm: Double,
    onClick: () -> Unit
) {
    val petId = savedPet.petId.ifBlank { savedPet.id }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .width(194.dp)
            .testTag("saved_pet_card_$petId")
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PetPhotoImage(
                avatarKey = savedPet.avatarKey,
                photoUri = savedPet.photoUri,
                photoData = savedPet.photoData,
                contentDescription = savedPet.name,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
            )
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${savedPet.name}, ${savedPet.ageYears}y",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$distanceKm km · ${savedPet.breed}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (savedPet.hasVerifiedDocs()) {
                    Spacer(Modifier.height(4.dp))
                    VerifiedPetBadge(
                        compact = true,
                        interactive = false
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SavedPetDetailSheetContent(
    candidate: NearbyPetCandidate,
    isBookmarked: Boolean,
    isVisibleInDiscovery: Boolean,
    recommendationReason: String? = null,
    onToggleBookmark: () -> Unit,
    onLocateOnMap: () -> Unit,
    onLike: () -> Unit,
    onSuperPaw: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            PetPhotoImage(
                avatarKey = candidate.avatarKey,
                photoUri = candidate.photoUri,
                photoData = candidate.photoData,
                contentDescription = candidate.name,
                modifier = Modifier
                    .size(84.dp)
                    .clip(RoundedCornerShape(22.dp))
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${candidate.name}, ${candidate.ageYears}y",
                    style = MaterialTheme.typography.headlineSmall
                )
                if (candidate.hasVerifiedDocs()) {
                    Spacer(Modifier.height(4.dp))
                    VerifiedPetBadge(
                        docName = candidate.vaccinationDocName,
                        petName = candidate.name
                    )
                }
                Text(
                    text = "${candidate.breed} · Owner: ${candidate.ownerName}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${candidate.distanceKm} km · ${candidate.neighborhood} · ${candidate.compatibilityScore}% Match",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(
                onClick = onToggleBookmark,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("saved_detail_bookmark_button")
            ) {
                Icon(
                    imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    contentDescription = if (isBookmarked) "Remove from saved pets" else "Save pet",
                    tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (!recommendationReason.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Recommended for you: $recommendationReason",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = candidate.bio.ifBlank { "Friendly local neighbor looking for park playdates." },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(14.dp)
            )
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            InfoPill(candidate.size.label)
            InfoPill(candidate.energyLevel.label)
            if (candidate.leashFriendly) InfoPill("Leash Friendly")
            candidate.activities.forEach { act ->
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = act,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isVisibleInDiscovery) {
                OutlinedButton(
                    onClick = onLocateOnMap,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("saved_detail_locate_button")
                ) {
                    Icon(Icons.Rounded.LocationSearching, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("On Map")
                }
            }

            Surface(
                onClick = onSuperPaw,
                shape = CircleShape,
                color = GoldenAmber.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, GoldenAmber),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("saved_detail_superpaw_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = "Send Super Paw",
                        tint = GoldenAmber
                    )
                }
            }

            Button(
                onClick = onLike,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .weight(1.3f)
                    .height(48.dp)
                    .testTag("saved_detail_like_button")
            ) {
                Icon(Icons.Rounded.Favorite, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Playdate!")
            }
        }

        Spacer(Modifier.height(12.dp))
    }
}

@Composable
fun SavedPetsAllSheetContent(
    savedPets: List<SavedPet>,
    centerLocation: GeoPoint,
    onSelectPet: (SavedPet) -> Unit,
    onRemovePet: (SavedPet) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
        Text(
            text = "Saved Playmates (${savedPets.size})",
            style = MaterialTheme.typography.headlineSmall
        )
        Text(
            text = "Tap any bookmarked profile to inspect details or send a playdate request.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))

        if (savedPets.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "No saved pets yet. Tap the bookmark icon on any discovery card or map pin.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(18.dp)
                )
            }
            Spacer(Modifier.height(20.dp))
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(savedPets, key = { it.petId.ifBlank { it.id } }) { saved ->
                    val distKm = LocationAndParksService.distanceKm(
                        centerLocation.latitude,
                        centerLocation.longitude,
                        saved.latitude,
                        saved.longitude
                    )
                    Surface(
                        onClick = { onSelectPet(saved) },
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PetPhotoImage(
                                avatarKey = saved.avatarKey,
                                photoUri = saved.photoUri,
                                photoData = saved.photoData,
                                contentDescription = saved.name,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "${saved.name}, ${saved.ageYears}y",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    if (saved.hasVerifiedDocs()) {
                                        VerifiedPetBadge(
                                            compact = true,
                                            interactive = false
                                        )
                                    }
                                }
                                Text(
                                    text = "${saved.breed} · $distKm km · ${saved.neighborhood}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { onRemovePet(saved) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("remove_saved_pet_${saved.petId.ifBlank { saved.id }}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.BookmarkRemove,
                                    contentDescription = "Remove ${saved.name} from saved pets",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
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
private fun InfoPill(text: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}
