package com.example.ui.screens

import android.Manifest
import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.location.GeoPoint
import com.example.data.location.LocationAndParksService
import com.example.data.location.LocationPermissionLevel
import com.example.data.model.DiscoveryFilters
import com.example.data.model.DogPark
import com.example.data.model.EnergyLevel
import com.example.data.model.MatchRoom
import com.example.data.model.NearbyPetCandidate
import com.example.data.model.PetAvatarCatalog
import com.example.data.model.PetMatch
import com.example.data.model.PetSize
import com.example.data.model.PlayActivity
import com.example.data.model.SavedPet
import com.example.ui.components.BreedArchetype
import com.example.ui.components.BreedSilhouetteIcon
import com.example.ui.components.FineLocationDeniedDialog
import com.example.ui.components.FineLocationRationaleDialog
import com.example.ui.components.FineLocationUpgradeBanner
import com.example.ui.components.InteractiveVicinityMap
import com.example.ui.components.PetPhotoImage
import com.example.ui.components.PlayStyleVisual
import com.example.ui.components.RecommendedForYouSection
import com.example.ui.components.SavedPetDetailSheetContent
import com.example.ui.components.SavedPetsAllSheetContent
import com.example.ui.components.SavedPetsSection
import com.example.ui.components.VerifiedPetBadge
import com.example.ui.theme.GoldenAmber
import com.example.ui.theme.MeadowSage
import com.example.ui.theme.TerracottaPrimary
import com.example.ui.viewmodel.DiscoverMode
import com.example.ui.viewmodel.PawMatesViewModel
import com.example.ui.viewmodel.UiState
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscoverScreen(
    viewModel: PawMatesViewModel,
    onOpenChat: (String) -> Unit,
    onOpenScheduleMeetup: (PetMatch, DogPark?) -> Unit,
    onOpenMyPet: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentLocation by viewModel.currentLocation.collectAsStateWithLifecycle()
    val hasFineLocationPermission by viewModel.hasFineLocationPermission.collectAsStateWithLifecycle()
    val locationPermissionLevel by viewModel.locationPermissionLevel.collectAsStateWithLifecycle()
    val discoverMode by viewModel.discoverMode.collectAsStateWithLifecycle()
    val filters by viewModel.filters.collectAsStateWithLifecycle()
    val nearbyPetsState by viewModel.nearbyPetsState.collectAsStateWithLifecycle()
    val recommendationsState by viewModel.recommendationsState.collectAsStateWithLifecycle()
    val nearbyParks by viewModel.nearbyParks.collectAsStateWithLifecycle()
    val selectedPetId by viewModel.selectedPetId.collectAsStateWithLifecycle()
    val recentMatchRoom by viewModel.recentMatchRoom.collectAsStateWithLifecycle()
    val savedPetsState by viewModel.savedPetsState.collectAsStateWithLifecycle()
    val savedPetIds by viewModel.savedPetIds.collectAsStateWithLifecycle()

    val savedPets = (savedPetsState as? UiState.Success)?.data.orEmpty()

    var selectedParkForPreview by remember { mutableStateOf<DogPark?>(null) }
    var showFiltersSheet by remember { mutableStateOf(false) }
    var recommendedExpanded by rememberSaveable { mutableStateOf(true) }
    var savedSectionExpanded by rememberSaveable { mutableStateOf(false) }
    var selectedCandidateSheet by remember { mutableStateOf<Pair<NearbyPetCandidate, String?>?>(null) }
    var showAllSavedSheet by remember { mutableStateOf(false) }

    var showFineLocationRationaleDialog by rememberSaveable { mutableStateOf(false) }
    var showFineLocationDeniedDialog by rememberSaveable { mutableStateOf(false) }
    var deniedWasApproxOnly by rememberSaveable { mutableStateOf(false) }
    var canRetrySystemPrompt by rememberSaveable { mutableStateOf(true) }
    var fineLocationBannerDismissed by rememberSaveable { mutableStateOf(false) }
    var hasAutoPromptedLocation by rememberSaveable { mutableStateOf(false) }

    val locationPermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val fineGranted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseGranted = grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        viewModel.refreshLocation(context)
        if (fineGranted) {
            showFineLocationRationaleDialog = false
            showFineLocationDeniedDialog = false
            viewModel.showMessageBanner("Precise location enabled for finding local matches!")
        } else {
            val activity = context as? Activity
            deniedWasApproxOnly = coarseGranted
            canRetrySystemPrompt = activity?.let {
                ActivityCompat.shouldShowRequestPermissionRationale(
                    it,
                    Manifest.permission.ACCESS_FINE_LOCATION
                )
            } ?: true
            showFineLocationDeniedDialog = true
        }
    }

    fun launchSystemFineLocationPrompt() {
        locationPermissionsLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
    }

    fun requestFineLocationForMatches() {
        if (hasFineLocationPermission) {
            viewModel.refreshLocation(context)
        } else {
            showFineLocationRationaleDialog = true
        }
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshLocation(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        viewModel.refreshLocation(context)
        if (!LocationAndParksService.hasFineLocationPermission(context) && !hasAutoPromptedLocation) {
            hasAutoPromptedLocation = true
            showFineLocationRationaleDialog = true
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        // Header Row: Title + Location CTA + Map/Cards Switcher + Filter Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Nearby Playmates",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clickable { requestFineLocationForMatches() }
                        .padding(vertical = 2.dp)
                        .testTag("location_status_row")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = "Location status",
                        tint = if (currentLocation.isLiveGps && hasFineLocationPermission) {
                            MeadowSage
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = when {
                            currentLocation.isLiveGps && hasFineLocationPermission ->
                                "Precise GPS • Within ${filters.maxDistanceKm.roundToInt()} km"
                            currentLocation.isLiveGps ->
                                "Approx GPS • Tap for Precise"
                            else ->
                                "${currentLocation.neighborhoodLabel} • Tap for GPS"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ModeTogglePill(
                    mode = discoverMode,
                    onModeSelected = { viewModel.setDiscoverMode(it) }
                )

                Surface(
                    shape = CircleShape,
                    color = if (filters.activeFilterCount > 0) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("open_filters_button")
                ) {
                    IconButton(onClick = { showFiltersSheet = true }) {
                        BadgedBox(
                            badge = {
                                if (filters.activeFilterCount > 0) {
                                    Badge { Text("${filters.activeFilterCount}") }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Open discovery filters",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (locationPermissionLevel != LocationPermissionLevel.PRECISE && !fineLocationBannerDismissed) {
            FineLocationUpgradeBanner(
                permissionLevel = locationPermissionLevel,
                onRequestFineLocation = { requestFineLocationForMatches() },
                onDismiss = { fineLocationBannerDismissed = true }
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Firestore-personalized Recommended for You section at the top of Discovery
        val recommendationFeed = (recommendationsState as? UiState.Success)?.data
        if (recommendationFeed != null) {
            RecommendedForYouSection(
                feed = recommendationFeed,
                savedPetIds = savedPetIds,
                expanded = recommendedExpanded,
                onToggleExpanded = { recommendedExpanded = !recommendedExpanded },
                onSelectRecommendation = { rec ->
                    selectedCandidateSheet = rec.candidate to rec.primaryReason
                },
                onToggleBookmark = { rec ->
                    viewModel.toggleFavorite(rec.candidate)
                },
                onOpenMyPet = onOpenMyPet
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Quick Distance, Age Range Toggle & Activity Filter Strip
        QuickFilterBar(
            filters = filters,
            onDistanceChange = { viewModel.updateDistanceFilter(it) },
            onToggleAgeFilter = { viewModel.setAgeFilterEnabled(!filters.ageFilterEnabled) },
            onSelectAgeRange = { minAge, maxAge -> viewModel.updateAgeRange(minAge, maxAge) },
            onToggleActivity = { viewModel.toggleActivityFilter(it) }
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Dedicated Saved / Favorites Pet Profiles Section
        SavedPetsSection(
            savedPets = savedPets,
            centerLocation = currentLocation,
            expanded = savedSectionExpanded,
            onToggleExpanded = { savedSectionExpanded = !savedSectionExpanded },
            onSelectSavedPet = { saved ->
                val distKm = LocationAndParksService.distanceKm(
                    currentLocation.latitude,
                    currentLocation.longitude,
                    saved.latitude,
                    saved.longitude
                )
                selectedCandidateSheet = saved.toNearbyPetCandidate(distKm) to null
            },
            onViewAllClick = { showAllSavedSheet = true }
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Main Discovery Area
        when (val state = nearbyPetsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }

            is UiState.Error -> {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            is UiState.Success -> {
                val pets = state.data
                val selectedPet = pets.firstOrNull { it.id == selectedPetId } ?: pets.firstOrNull()

                if (discoverMode == DiscoverMode.MAP) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        InteractiveVicinityMap(
                            center = currentLocation,
                            pets = pets,
                            parks = nearbyParks.filter { it.distanceKm <= filters.maxDistanceKm.toDouble() + 2.0 },
                            maxDistanceKm = filters.maxDistanceKm,
                            selectedPetId = selectedPet?.id,
                            selectedParkId = selectedParkForPreview?.id,
                            showPets = true,
                            onPetSelected = { pet ->
                                selectedParkForPreview = null
                                viewModel.selectPetOnMap(pet.id)
                            },
                            onParkSelected = { park ->
                                selectedParkForPreview = park
                            },
                            onRecenterRequest = {
                                requestFineLocationForMatches()
                            },
                            modifier = Modifier.fillMaxSize()
                        )

                        // Bottom Floating Preview Card (Pet or Park)
                        val parkPreview = selectedParkForPreview
                        if (parkPreview != null) {
                            ParkQuickPreviewCard(
                                park = parkPreview,
                                onClose = { selectedParkForPreview = null },
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(12.dp)
                            )
                        } else if (selectedPet != null) {
                            MapPetPreviewCard(
                                pet = selectedPet,
                                isBookmarked = selectedPet.id in savedPetIds,
                                onToggleBookmark = { viewModel.toggleFavorite(selectedPet) },
                                onPass = { viewModel.swipePet(selectedPet, "pass") },
                                onSuperPaw = { viewModel.swipePet(selectedPet, "super_paw") },
                                onLike = { viewModel.swipePet(selectedPet, "like") },
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(12.dp)
                            )
                        } else {
                            EmptyDiscoveryOverlay(
                                hasActiveFilters = filters.activeFilterCount > 0,
                                onResetFilters = { viewModel.resetFilters() },
                                onRefreshSwipes = { viewModel.resetSwipes() },
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(14.dp)
                            )
                        }
                    }
                } else {
                    // Swipeable Card Stack View
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        if (pets.isEmpty()) {
                            EmptyDiscoveryOverlay(
                                hasActiveFilters = filters.activeFilterCount > 0,
                                onResetFilters = { viewModel.resetFilters() },
                                onRefreshSwipes = { viewModel.resetSwipes() },
                                modifier = Modifier.widthIn(max = 420.dp)
                            )
                        } else {
                            val topPet = pets.first()
                            SwipeablePetCard(
                                pet = topPet,
                                remainingCount = pets.size,
                                isBookmarked = topPet.id in savedPetIds,
                                onToggleBookmark = { viewModel.toggleFavorite(topPet) },
                                onPass = { viewModel.swipePet(topPet, "pass") },
                                onSuperPaw = { viewModel.swipePet(topPet, "super_paw") },
                                onLike = { viewModel.swipePet(topPet, "like") },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .widthIn(max = 480.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }

    if (showAllSavedSheet) {
        val allSavedSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showAllSavedSheet = false },
            sheetState = allSavedSheetState
        ) {
            SavedPetsAllSheetContent(
                savedPets = savedPets,
                centerLocation = currentLocation,
                onSelectPet = { saved ->
                    showAllSavedSheet = false
                    val distKm = LocationAndParksService.distanceKm(
                        currentLocation.latitude,
                        currentLocation.longitude,
                        saved.latitude,
                        saved.longitude
                    )
                    selectedCandidateSheet = saved.toNearbyPetCandidate(distKm) to null
                },
                onRemovePet = { saved ->
                    viewModel.removeSavedPet(saved.petId.ifBlank { saved.id }, saved.name)
                }
            )
        }
    }

    selectedCandidateSheet?.let { (candidate, recommendationReason) ->
        val visibleInFeed = (nearbyPetsState as? UiState.Success)?.data
            ?.any { it.id == candidate.id } == true
        val detailSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { selectedCandidateSheet = null },
            sheetState = detailSheetState
        ) {
            SavedPetDetailSheetContent(
                candidate = candidate,
                isBookmarked = candidate.id in savedPetIds,
                isVisibleInDiscovery = visibleInFeed,
                recommendationReason = recommendationReason,
                onToggleBookmark = {
                    val wasBookmarked = candidate.id in savedPetIds
                    viewModel.toggleFavorite(candidate)
                    if (wasBookmarked && recommendationReason == null) {
                        selectedCandidateSheet = null
                    }
                },
                onLocateOnMap = {
                    selectedCandidateSheet = null
                    selectedParkForPreview = null
                    viewModel.setDiscoverMode(DiscoverMode.MAP)
                    viewModel.selectPetOnMap(candidate.id)
                },
                onLike = {
                    selectedCandidateSheet = null
                    viewModel.swipePet(candidate, "like")
                },
                onSuperPaw = {
                    selectedCandidateSheet = null
                    viewModel.swipePet(candidate, "super_paw")
                }
            )
        }
    }

    if (showFiltersSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showFiltersSheet = false },
            sheetState = sheetState
        ) {
            DiscoveryFilterSheetContent(
                filters = filters,
                onDistanceChange = { viewModel.updateDistanceFilter(it) },
                onToggleActivity = { viewModel.toggleActivityFilter(it) },
                onToggleSize = { viewModel.toggleSizeFilter(it) },
                onToggleEnergy = { viewModel.toggleEnergyFilter(it) },
                onToggleAgeFilter = { viewModel.setAgeFilterEnabled(it) },
                onUpdateAgeRange = { minAge, maxAge -> viewModel.updateAgeRange(minAge, maxAge) },
                onToggleVaccineOnly = { viewModel.setVaccineVerifiedOnly(it) },
                onReset = { viewModel.resetFilters() },
                onDone = { showFiltersSheet = false }
            )
        }
    }

    recentMatchRoom?.let { room ->
        val myUid = viewModel.userId
        MatchCelebrationDialog(
            room = room,
            myUid = myUid,
            onDismiss = { viewModel.dismissMatchCelebration() },
            onOpenChat = {
                viewModel.dismissMatchCelebration()
                onOpenChat(room.id)
            },
            onScheduleMeetup = {
                viewModel.dismissMatchCelebration()
                onOpenScheduleMeetup(room.toPetMatch(myUid), nearbyParks.firstOrNull())
            }
        )
    }

    if (showFineLocationRationaleDialog) {
        FineLocationRationaleDialog(
            isUpgradeFromApproximate = locationPermissionLevel == LocationPermissionLevel.APPROXIMATE,
            onConfirmAllow = {
                showFineLocationRationaleDialog = false
                launchSystemFineLocationPrompt()
            },
            onDismiss = {
                showFineLocationRationaleDialog = false
            }
        )
    }

    if (showFineLocationDeniedDialog) {
        FineLocationDeniedDialog(
            isApproximateOnly = deniedWasApproxOnly,
            canRetrySystemPrompt = canRetrySystemPrompt,
            onRetryPermission = {
                showFineLocationDeniedDialog = false
                launchSystemFineLocationPrompt()
            },
            onOpenSettings = {
                showFineLocationDeniedDialog = false
                LocationAndParksService.openAppLocationSettings(context)
            },
            onDismiss = {
                showFineLocationDeniedDialog = false
            }
        )
    }
}

@Composable
private fun ModeTogglePill(
    mode: DiscoverMode,
    onModeSelected: (DiscoverMode) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(modifier = Modifier.padding(3.dp)) {
            val mapSelected = mode == DiscoverMode.MAP
            Surface(
                onClick = { onModeSelected(DiscoverMode.MAP) },
                shape = RoundedCornerShape(50),
                color = if (mapSelected) MaterialTheme.colorScheme.surface else Color.Transparent,
                shadowElevation = if (mapSelected) 2.dp else 0.dp,
                modifier = Modifier.testTag("mode_map_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Map,
                        contentDescription = "Map view",
                        modifier = Modifier.size(16.dp),
                        tint = if (mapSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Map",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (mapSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                onClick = { onModeSelected(DiscoverMode.CARDS) },
                shape = RoundedCornerShape(50),
                color = if (!mapSelected) MaterialTheme.colorScheme.surface else Color.Transparent,
                shadowElevation = if (!mapSelected) 2.dp else 0.dp,
                modifier = Modifier.testTag("mode_cards_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Style,
                        contentDescription = "Cards view",
                        modifier = Modifier.size(16.dp),
                        tint = if (!mapSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Cards",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (!mapSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickFilterBar(
    filters: DiscoveryFilters,
    onDistanceChange: (Float) -> Unit,
    onToggleAgeFilter: () -> Unit,
    onSelectAgeRange: (Int, Int) -> Unit,
    onToggleActivity: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // Distance, Age Range Toggle & Activity Pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(1f, 3f, 5f, 10f, 25f).forEach { km ->
                val selected = filters.maxDistanceKm.roundToInt() == km.roundToInt()
                FilterChip(
                    selected = selected,
                    onClick = { onDistanceChange(km) },
                    label = { Text("${km.roundToInt()} km") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier.testTag("distance_chip_${km.roundToInt()}")
                )
            }
            FilterChip(
                selected = filters.ageFilterEnabled,
                onClick = onToggleAgeFilter,
                label = {
                    Text(
                        if (filters.ageFilterEnabled) {
                            "Age ${filters.minAgeYears}–${filters.maxAgeYears}y"
                        } else {
                            "Age Range"
                        }
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer
                ),
                modifier = Modifier.testTag("age_filter_toggle_chip")
            )
            PlayActivity.entries.forEach { activity ->
                val selected = activity.label in filters.selectedActivities
                FilterChip(
                    selected = selected,
                    onClick = { onToggleActivity(activity.label) },
                    label = { Text(activity.shortLabel) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ),
                    modifier = Modifier.testTag("activity_chip_${activity.name.lowercase()}")
                )
            }
        }

        AnimatedVisibility(visible = filters.ageFilterEnabled) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val agePresets = listOf(
                    Triple("0–2y Puppy", 0, 2),
                    Triple("2–4y Young", 2, 4),
                    Triple("4–7y Adult", 4, 7),
                    Triple("7–15y Senior", 7, 15)
                )
                agePresets.forEach { (label, minA, maxA) ->
                    val active = filters.minAgeYears == minA && filters.maxAgeYears == maxA
                    FilterChip(
                        selected = active,
                        onClick = { onSelectAgeRange(minA, maxA) },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer
                        ),
                        modifier = Modifier.testTag("age_preset_${minA}_${maxA}")
                    )
                }
            }
        }
    }
}

@Composable
private fun MapPetPreviewCard(
    pet: NearbyPetCandidate,
    isBookmarked: Boolean,
    onToggleBookmark: () -> Unit,
    onPass: () -> Unit,
    onSuperPaw: () -> Unit,
    onLike: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 10.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth().widthIn(max = 520.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PetPhotoImage(
                    avatarKey = pet.avatarKey,
                    photoUri = pet.photoUri,
                    photoData = pet.photoData,
                    contentDescription = pet.name,
                    modifier = Modifier
                        .size(68.dp)
                        .clip(RoundedCornerShape(18.dp))
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${pet.name}, ${pet.ageYears}y",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (pet.hasVerifiedDocs()) {
                            VerifiedPetBadge(
                                compact = true,
                                docName = pet.vaccinationDocName,
                                petName = pet.name
                            )
                        }
                    }
                    Text(
                        text = "${pet.breed} • ${pet.distanceKm} km · ${pet.neighborhood}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    val breedArchetype = BreedArchetype.fromBreed(pet.breed, pet.avatarKey)
                    val primaryPlayStyle = PlayStyleVisual.fromPet(pet.activities, pet.energyLevel)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = breedArchetype.containerColor,
                            border = BorderStroke(0.8.dp, breedArchetype.accentColor.copy(alpha = 0.45f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                BreedSilhouetteIcon(
                                    archetype = breedArchetype,
                                    tint = breedArchetype.accentColor,
                                    detailTint = Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = breedArchetype.shortLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF231F1D)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = primaryPlayStyle.containerColor
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Icon(
                                    imageVector = primaryPlayStyle.icon,
                                    contentDescription = null,
                                    tint = primaryPlayStyle.accentColor,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = primaryPlayStyle.shortLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = primaryPlayStyle.accentColor
                                )
                            }
                        }
                        pet.activities.drop(1).take(2).forEach { act ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = act,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Text(
                            text = "${pet.compatibilityScore}%",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    IconButton(
                        onClick = onToggleBookmark,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("map_bookmark_button")
                    ) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = if (isBookmarked) "Remove ${pet.name} from saved pets" else "Save ${pet.name}",
                            tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = pet.bio,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onPass,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("map_pass_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Pass")
                }

                Surface(
                    onClick = onSuperPaw,
                    shape = CircleShape,
                    color = GoldenAmber.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, GoldenAmber),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("map_superpaw_button")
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
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .weight(1.3f)
                        .height(48.dp)
                        .testTag("map_like_button")
                ) {
                    Icon(Icons.Rounded.Favorite, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Playdate!")
                }
            }
        }
    }
}

@Composable
private fun ParkQuickPreviewCard(
    park: DogPark,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 10.dp,
        border = BorderStroke(1.dp, MeadowSage.copy(alpha = 0.45f)),
        modifier = modifier.fillMaxWidth().widthIn(max = 520.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Park, contentDescription = null, tint = MeadowSage)
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(park.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${park.distanceKm} km • ${park.safetyRating}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MeadowSage
                        )
                    }
                }
                IconButton(onClick = onClose, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close park preview")
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = park.parkSummary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SwipeablePetCard(
    pet: NearbyPetCandidate,
    remainingCount: Int,
    isBookmarked: Boolean,
    onToggleBookmark: () -> Unit,
    onPass: () -> Unit,
    onSuperPaw: () -> Unit,
    onLike: () -> Unit,
    modifier: Modifier = Modifier
) {
    var dragOffsetX by remember(pet.id) { mutableFloatStateOf(0f) }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            shadowElevation = 8.dp,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .offset { IntOffset(dragOffsetX.roundToInt(), 0) }
                .rotate((dragOffsetX / 45f).coerceIn(-12f, 12f))
                .pointerInput(pet.id) {
                    detectDragGestures(
                        onDragEnd = {
                            when {
                                dragOffsetX > 160f -> onLike()
                                dragOffsetX < -160f -> onPass()
                                else -> dragOffsetX = 0f
                            }
                            dragOffsetX = 0f
                        },
                        onDragCancel = { dragOffsetX = 0f }
                    ) { _, dragAmount ->
                        dragOffsetX += dragAmount.x
                    }
                }
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                PetPhotoImage(
                    avatarKey = pet.avatarKey,
                    photoUri = pet.photoUri,
                    photoData = pet.photoData,
                    contentDescription = pet.name,
                    modifier = Modifier.fillMaxSize()
                )

                // Dark scrim for text readability
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.25f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.82f)
                                )
                            )
                        )
                )

                // Top badges + bookmark action
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.Black.copy(alpha = 0.52f)
                    ) {
                        Text(
                            text = "${pet.distanceKm} km • ${pet.neighborhood}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = onToggleBookmark,
                            shape = CircleShape,
                            color = if (isBookmarked) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.52f),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("card_bookmark_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    contentDescription = if (isBookmarked) "Remove ${pet.name} from saved pets" else "Bookmark ${pet.name}",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Text(
                                text = "${pet.compatibilityScore}% Match",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                // Bottom bio & tags
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(20.dp)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${pet.name}, ${pet.ageYears}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                        if (pet.hasVerifiedDocs()) {
                            VerifiedPetBadge(
                                onDarkBackdrop = true,
                                docName = pet.vaccinationDocName,
                                petName = pet.name,
                                modifier = Modifier.align(Alignment.CenterVertically)
                            )
                        }
                    }
                    Text(
                        text = "${pet.breed} • ${pet.size.label} • ${pet.energyLevel.label}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = pet.bio,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.92f),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        pet.activities.forEach { act ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.22f)
                            ) {
                                Text(
                                    text = act,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Action Buttons Row
        Row(
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onPass,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 5.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .size(58.dp)
                    .testTag("card_pass_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Pass pet",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Surface(
                onClick = onSuperPaw,
                shape = CircleShape,
                color = GoldenAmber.copy(alpha = 0.16f),
                shadowElevation = 4.dp,
                border = BorderStroke(1.5.dp, GoldenAmber),
                modifier = Modifier
                    .size(52.dp)
                    .testTag("card_superpaw_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = "Super Paw",
                        tint = GoldenAmber,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Surface(
                onClick = onLike,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .size(64.dp)
                    .testTag("card_like_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = "Like pet for playdate",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))
        Text(
            text = "$remainingCount nearby pups match your filters",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun EmptyDiscoveryOverlay(
    hasActiveFilters: Boolean,
    onResetFilters: () -> Unit,
    onRefreshSwipes: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        shadowElevation = 8.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Rounded.Pets,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (hasActiveFilters) "No pups in this filter range" else "You've met everyone nearby!",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (hasActiveFilters) {
                    "Try widening your distance radius or clearing activity filters."
                } else {
                    "Refresh your local feed to revisit nearby neighborhood playmates."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (hasActiveFilters) {
                    OutlinedButton(onClick = onResetFilters, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Text("Reset Filters")
                    }
                }
                Button(onClick = onRefreshSwipes, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Refresh Feed")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DiscoveryFilterSheetContent(
    filters: DiscoveryFilters,
    onDistanceChange: (Float) -> Unit,
    onToggleActivity: (String) -> Unit,
    onToggleSize: (PetSize) -> Unit,
    onToggleEnergy: (EnergyLevel) -> Unit,
    onToggleAgeFilter: (Boolean) -> Unit,
    onUpdateAgeRange: (Int, Int) -> Unit,
    onToggleVaccineOnly: (Boolean) -> Unit,
    onReset: () -> Unit,
    onDone: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Vicinity & Playdate Filters", style = MaterialTheme.typography.headlineSmall)
            TextButton(onClick = onReset) { Text("Reset All") }
        }

        // Distance Radius Slider
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Maximum Distance", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "${filters.maxDistanceKm.roundToInt()} km",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Slider(
                value = filters.maxDistanceKm,
                onValueChange = onDistanceChange,
                valueRange = 1f..25f,
                steps = 23,
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary
                )
            )
        }

        // Activity Preferences
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Activity Preferences", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PlayActivity.entries.forEach { activity ->
                    FilterChip(
                        selected = activity.label in filters.selectedActivities,
                        onClick = { onToggleActivity(activity.label) },
                        label = { Text(activity.label) }
                    )
                }
            }
        }

        // Pet Size
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Pet Size", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PetSize.entries.forEach { size ->
                    FilterChip(
                        selected = size in filters.selectedSizes,
                        onClick = { onToggleSize(size) },
                        label = { Text(size.label) }
                    )
                }
            }
        }

        // Energy Level
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Play Energy", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EnergyLevel.entries.forEach { energy ->
                    FilterChip(
                        selected = energy in filters.selectedEnergies,
                        onClick = { onToggleEnergy(energy) },
                        label = { Text(energy.label) }
                    )
                }
            }
        }

        // Age Range Filter Toggle + Slider
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.42f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Filter by Age Range", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = if (filters.ageFilterEnabled) {
                                "Showing pets aged ${filters.minAgeYears}–${filters.maxAgeYears} years"
                            } else {
                                "Showing pets of all ages"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = filters.ageFilterEnabled,
                        onCheckedChange = onToggleAgeFilter,
                        modifier = Modifier.testTag("age_filter_switch")
                    )
                }

                AnimatedVisibility(visible = filters.ageFilterEnabled) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        RangeSlider(
                            value = filters.minAgeYears.toFloat()..filters.maxAgeYears.toFloat(),
                            onValueChange = { range ->
                                onUpdateAgeRange(
                                    range.start.roundToInt(),
                                    range.endInclusive.roundToInt()
                                )
                            },
                            valueRange = 0f..15f,
                            steps = 14,
                            modifier = Modifier.testTag("age_range_slider")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("0 yrs", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = "${filters.minAgeYears} – ${filters.maxAgeYears} yrs",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text("15 yrs", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // Vaccine Verification Safety Toggle
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Verified Pets Only", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Only show pups with verified vaccination records.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = filters.vaccineVerifiedOnly,
                    onCheckedChange = onToggleVaccineOnly
                )
            }
        }

        Button(
            onClick = onDone,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("apply_filters_button"),
            shape = RoundedCornerShape(50)
        ) {
            Text("Show Nearby Pets")
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun MatchCelebrationDialog(
    room: MatchRoom,
    myUid: String,
    onDismiss: () -> Unit,
    onOpenChat: () -> Unit,
    onScheduleMeetup: () -> Unit
) {
    val otherPetName = room.otherPetName(myUid)
    val otherOwnerName = room.otherOwnerName(myUid)
    val otherAvatarKey = room.otherAvatarKey(myUid)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 16.dp
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (room.mutualConfirmed) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    modifier = Modifier.size(56.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = if (room.mutualConfirmed) MeadowSage else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = if (room.mutualConfirmed) "Mutual PawMatch!" else "Playdate Request Sent!",
                    style = MaterialTheme.typography.headlineSmall,
                    color = if (room.mutualConfirmed) MeadowSage else MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (room.mutualConfirmed) {
                        "$otherPetName & $otherOwnerName liked you back! Real-time chat is now unlocked."
                    } else {
                        "Your playdate invite was sent to $otherPetName & $otherOwnerName. Chat unlocks once they mutually confirm."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(16.dp))
                Image(
                    painter = painterResource(PetAvatarCatalog.drawableForKey(otherAvatarKey)),
                    contentDescription = otherPetName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(112.dp)
                        .clip(CircleShape)
                )
                if (room.isOtherPetVerified(myUid)) {
                    Spacer(Modifier.height(10.dp))
                    VerifiedPetBadge(
                        docName = "Vaccination records verified",
                        petName = otherPetName
                    )
                }
                Spacer(Modifier.height(18.dp))
                if (room.mutualConfirmed) {
                    Button(
                        onClick = onOpenChat,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("match_open_chat_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Message $otherOwnerName")
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onScheduleMeetup,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("match_schedule_meetup_button")
                    ) {
                        Icon(Icons.Rounded.EventAvailable, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Schedule Park Meetup")
                    }
                } else {
                    Button(
                        onClick = onScheduleMeetup,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("match_schedule_meetup_button")
                    ) {
                        Icon(Icons.Rounded.EventAvailable, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Pre-Plan Park Meetup")
                    }
                }
                Spacer(Modifier.height(8.dp))
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("Keep Exploring")
                }
            }
        }
    }
}
