package com.example.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.location.GeoPoint
import com.example.data.location.LocationAndParksService
import com.example.data.location.LocationPermissionLevel
import com.example.data.model.ChatMeetupProposal
import com.example.data.model.ChatMessage
import com.example.data.model.DiscoveryFilters
import com.example.data.model.DiscoveryPet
import com.example.data.model.DogPark
import com.example.data.model.EnergyLevel
import com.example.data.model.MatchRoom
import com.example.data.model.NearbyPetCandidate
import com.example.data.model.ParkMeetup
import com.example.data.model.PetActivityLog
import com.example.data.model.PetMatch
import com.example.data.model.PetProfile
import com.example.data.model.PetSize
import com.example.data.model.PetSwipe
import com.example.data.model.PetWalkLog
import com.example.data.model.PlayActivity
import com.example.data.model.RecommendationContextSummary
import com.example.data.model.RecommendationFeed
import com.example.data.model.RecommendedPetMatch
import com.example.data.model.SavedPet
import com.example.data.model.UserProfile
import com.example.data.model.WalkPoint
import com.example.data.repository.PawMatesRepository
import kotlin.math.abs
import com.example.notifications.NotificationPreferences
import com.example.notifications.PawMatesNotificationHelper
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class DiscoverMode { MAP, CARDS }

data class ActiveWalkState(
    val isTracking: Boolean = false,
    val isPaused: Boolean = false,
    val isSaving: Boolean = false,
    val startedAtMillis: Long = 0L,
    val elapsedSeconds: Long = 0L,
    val distanceMeters: Double = 0.0,
    val routePoints: List<WalkPoint> = emptyList(),
    val hasGpsLock: Boolean = false
)

class PawMatesViewModel(
    private val repository: PawMatesRepository,
    private val currentUserId: String,
    private val ownerDisplayName: String,
    private val appContext: Context? = null
) : ViewModel() {

    private data class RoomAlertSnapshot(
        val mutualConfirmed: Boolean,
        val confirmedByUids: List<String>,
        val lastMessage: String?,
        val lastSenderId: String?,
        val updatedAtMillis: Long
    )

    private var roomsBaselineCaptured = false
    private val knownRoomSnapshots = mutableMapOf<String, RoomAlertSnapshot>()
    private var activeChatRoomId: String? = null
    private var walkTimerJob: Job? = null
    private var walkLocationJob: Job? = null

    private val _notificationPrefs = MutableStateFlow(
        appContext?.let { PawMatesNotificationHelper.loadPreferences(it) } ?: NotificationPreferences()
    )
    val notificationPrefs: StateFlow<NotificationPreferences> = _notificationPrefs.asStateFlow()

    private val _currentLocation = MutableStateFlow(LocationAndParksService.DEFAULT_POINT)
    val currentLocation: StateFlow<GeoPoint> = _currentLocation.asStateFlow()

    private val _hasLocationPermission = MutableStateFlow(false)
    val hasLocationPermission: StateFlow<Boolean> = _hasLocationPermission.asStateFlow()

    private val _hasFineLocationPermission = MutableStateFlow(false)
    val hasFineLocationPermission: StateFlow<Boolean> = _hasFineLocationPermission.asStateFlow()

    private val _locationPermissionLevel = MutableStateFlow(LocationPermissionLevel.NONE)
    val locationPermissionLevel: StateFlow<LocationPermissionLevel> = _locationPermissionLevel.asStateFlow()

    private val _discoverMode = MutableStateFlow(DiscoverMode.MAP)
    val discoverMode: StateFlow<DiscoverMode> = _discoverMode.asStateFlow()

    private val _filters = MutableStateFlow(DiscoveryFilters())
    val filters: StateFlow<DiscoveryFilters> = _filters.asStateFlow()

    private val _selectedPetId = MutableStateFlow<String?>(null)
    val selectedPetId: StateFlow<String?> = _selectedPetId.asStateFlow()

    val userId: String
        get() = currentUserId

    private val _recentMatchRoom = MutableStateFlow<MatchRoom?>(null)
    val recentMatchRoom: StateFlow<MatchRoom?> = _recentMatchRoom.asStateFlow()

    private val _activeWalkState = MutableStateFlow(ActiveWalkState())
    val activeWalkState: StateFlow<ActiveWalkState> = _activeWalkState.asStateFlow()

    private val _selectedWalkForOverlay = MutableStateFlow<PetWalkLog?>(null)
    val selectedWalkForOverlay: StateFlow<PetWalkLog?> = _selectedWalkForOverlay.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    val userProfile: StateFlow<UserProfile?> = repository.observeUserProfile(currentUserId)
        .catch { error ->
            unwrapAndRethrowIfCancellation(error)
            Log.w(TAG, "Error observing user profile", error)
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    val myPetsState: StateFlow<UiState<List<PetProfile>>> = repository.observeMyPets(currentUserId)
        .toUiState("Failed to load your pet profile")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val matchesState: StateFlow<UiState<List<PetMatch>>> = repository.observeMatches(currentUserId)
        .map { list -> list.sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) } }
        .toUiState("Failed to load matches")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val matchRoomsState: StateFlow<UiState<List<MatchRoom>>> = repository.observeMatchRooms(currentUserId)
        .map { list -> list.sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) } }
        .onEach { rooms -> processRoomNotifications(rooms) }
        .toUiState("Failed to load playdate chat rooms")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val meetupsState: StateFlow<UiState<List<ParkMeetup>>> = repository.observeMeetups(currentUserId)
        .map { list -> list.sortedBy { it.scheduledAtMillis } }
        .toUiState("Failed to load park meetups")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val savedPetsState: StateFlow<UiState<List<SavedPet>>> = repository.observeFavorites(currentUserId)
        .map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
        .toUiState("Failed to load saved pets")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val savedPetIds: StateFlow<Set<String>> = savedPetsState
        .map { state ->
            (state as? UiState.Success)?.data
                ?.map { it.petId.ifBlank { it.id } }
                ?.toSet()
                .orEmpty()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptySet())

    val activityLogsState: StateFlow<UiState<List<PetActivityLog>>> = repository.observeActivityLogs(currentUserId)
        .map { list ->
            list.sortedWith(
                compareByDescending<PetActivityLog> { it.dateKey }
                    .thenByDescending { it.createdAt?.seconds ?: 0L }
            )
        }
        .toUiState("Failed to load daily activity logs")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val walkLogsState: StateFlow<UiState<List<PetWalkLog>>> = repository.observeWalkLogs(currentUserId)
        .map { list ->
            list.sortedByDescending { it.startedAtMillis }
        }
        .toUiState("Failed to load walk history")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    private val swipesFlow: Flow<List<PetSwipe>> = repository.observeSwipes(currentUserId)
        .catch { error ->
            unwrapAndRethrowIfCancellation(error)
            Log.w(TAG, "Error observing swipes", error)
            emit(emptyList())
        }

    private val discoveryPetsFlow: Flow<List<DiscoveryPet>> = repository.observeDiscoveryPets(currentUserId)
        .catch { error ->
            unwrapAndRethrowIfCancellation(error)
            Log.w(TAG, "Error observing community pets", error)
            emit(emptyList())
        }

    val nearbyParks: StateFlow<List<DogPark>> = _currentLocation
        .map { center -> LocationAndParksService.getNearbyParks(center) }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            LocationAndParksService.getNearbyParks(LocationAndParksService.DEFAULT_POINT)
        )

    val nearbyPetsState: StateFlow<UiState<List<NearbyPetCandidate>>> = combine(
        _currentLocation,
        _filters,
        discoveryPetsFlow,
        swipesFlow,
        myPetsState
    ) { center, activeFilters, liveDiscoveryPets, swipes, myPetsUi ->
        val swipedIds = swipes.map { it.targetPetId }.toSet()
        val myActivities = (myPetsUi as? UiState.Success)?.data?.firstOrNull()?.activities?.toSet().orEmpty()

        val liveCandidates = liveDiscoveryPets
            .filter { it.ownerId != currentUserId && it.discoverable }
            .map { pet ->
                val dist = LocationAndParksService.distanceKm(
                    center.latitude, center.longitude,
                    pet.latitude, pet.longitude
                )
                val sharedCount = pet.activities.count { it in myActivities }
                val score = (82 + sharedCount * 5 + (if (pet.vaccineVerified) 4 else 0)).coerceAtMost(99)
                NearbyPetCandidate(
                    id = pet.id,
                    ownerId = pet.ownerId,
                    ownerName = pet.ownerName.ifBlank { "Neighbor" },
                    name = pet.name,
                    breed = pet.breed,
                    ageYears = pet.resolvedAgeYears().toInt(),
                    size = PetSize.fromRaw(pet.size),
                    energyLevel = EnergyLevel.fromRaw(pet.energyLevel),
                    activities = pet.activities,
                    favoredPlayStyles = pet.favoredPlayStyles,
                    birthDate = pet.birthDate,
                    bio = pet.bio,
                    vaccineVerified = pet.vaccineVerified,
                    spayedNeutered = pet.spayedNeutered,
                    leashFriendly = pet.leashFriendly,
                    latitude = pet.latitude,
                    longitude = pet.longitude,
                    neighborhood = pet.neighborhood,
                    avatarKey = pet.avatarKey,
                    distanceKm = dist,
                    compatibilityScore = score,
                    isLocalStarter = false,
                    photoUri = pet.photoUri,
                    photoData = pet.photoData,
                    vaccinationDocProvided = pet.vaccinationDocProvided,
                    vaccinationDocName = pet.vaccinationDocName,
                    vaccinationDocUri = pet.vaccinationDocUri,
                    payLink = pet.payLink
                )
            }

        val starterCandidates = LocationAndParksService.getCommunityStarterPets(center)
        val combined = (liveCandidates + starterCandidates)
            .distinctBy { it.id }
            .filter { candidate ->
                candidate.id !in swipedIds &&
                    candidate.distanceKm <= activeFilters.maxDistanceKm.toDouble() &&
                    (activeFilters.selectedActivities.isEmpty() ||
                        candidate.activities.any { it in activeFilters.selectedActivities }) &&
                    (activeFilters.selectedSizes.isEmpty() ||
                        candidate.size in activeFilters.selectedSizes) &&
                    (activeFilters.selectedEnergies.isEmpty() ||
                        candidate.energyLevel in activeFilters.selectedEnergies) &&
                    (!activeFilters.vaccineVerifiedOnly || candidate.hasVerifiedDocs()) &&
                    (!activeFilters.ageFilterEnabled ||
                        candidate.ageYears in activeFilters.minAgeYears..activeFilters.maxAgeYears)
            }
            .sortedBy { it.distanceKm }

        UiState.Success(combined) as UiState<List<NearbyPetCandidate>>
    }.catch { error ->
        unwrapAndRethrowIfCancellation(error)
        emit(UiState.Error(error.message ?: "Failed to load nearby pets"))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val recommendationsState: StateFlow<UiState<RecommendationFeed>> = combine(
        _currentLocation,
        discoveryPetsFlow,
        swipesFlow,
        myPetsState,
        activityLogsState
    ) { center, liveDiscoveryPets, swipes, myPetsUi, logsUi ->
        val swipedIds = swipes.map { it.targetPetId }.toSet()
        val myPet = (myPetsUi as? UiState.Success)?.data?.firstOrNull()
        val recentLogs = (logsUi as? UiState.Success)?.data.orEmpty().take(7)

        val profileEnergy = myPet?.let { EnergyLevel.fromRaw(it.energyLevel) }
        val avgLogEnergyScore = if (recentLogs.isNotEmpty()) {
            recentLogs.map { it.resolvedEnergy().score }.average().toFloat()
        } else {
            null
        }
        val targetEnergy = when {
            profileEnergy != null && avgLogEnergyScore != null && recentLogs.size >= 2 -> {
                EnergyLevel.fromScore((profileEnergy.score + avgLogEnergyScore) / 2f)
            }
            profileEnergy != null -> profileEnergy
            avgLogEnergyScore != null -> EnergyLevel.fromScore(avgLogEnergyScore)
            else -> EnergyLevel.MODERATE
        }

        val loggedActivitiesRanked = recentLogs
            .groupingBy { it.activityType }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { it.key }
        val topLoggedActivity = loggedActivitiesRanked.firstOrNull()
        val preferredActivities = (myPet?.activities.orEmpty() + loggedActivitiesRanked).distinct()

        val liveCandidates = liveDiscoveryPets
            .filter { it.ownerId != currentUserId && it.discoverable }
            .map { pet ->
                val dist = LocationAndParksService.distanceKm(
                    center.latitude, center.longitude,
                    pet.latitude, pet.longitude
                )
                val sharedCount = pet.activities.count { it in preferredActivities }
                val score = (82 + sharedCount * 5 + (if (pet.vaccineVerified) 4 else 0)).coerceAtMost(99)
                NearbyPetCandidate(
                    id = pet.id,
                    ownerId = pet.ownerId,
                    ownerName = pet.ownerName.ifBlank { "Neighbor" },
                    name = pet.name,
                    breed = pet.breed,
                    ageYears = pet.resolvedAgeYears().toInt(),
                    size = PetSize.fromRaw(pet.size),
                    energyLevel = EnergyLevel.fromRaw(pet.energyLevel),
                    activities = pet.activities,
                    favoredPlayStyles = pet.favoredPlayStyles,
                    birthDate = pet.birthDate,
                    bio = pet.bio,
                    vaccineVerified = pet.vaccineVerified,
                    spayedNeutered = pet.spayedNeutered,
                    leashFriendly = pet.leashFriendly,
                    latitude = pet.latitude,
                    longitude = pet.longitude,
                    neighborhood = pet.neighborhood,
                    avatarKey = pet.avatarKey,
                    distanceKm = dist,
                    compatibilityScore = score,
                    isLocalStarter = false,
                    photoUri = pet.photoUri,
                    photoData = pet.photoData,
                    vaccinationDocProvided = pet.vaccinationDocProvided,
                    vaccinationDocName = pet.vaccinationDocName,
                    vaccinationDocUri = pet.vaccinationDocUri,
                    payLink = pet.payLink
                )
            }

        val starterCandidates = LocationAndParksService.getCommunityStarterPets(center)
        val pool = (liveCandidates + starterCandidates)
            .distinctBy { it.id }
            .filter { it.id !in swipedIds && it.ownerId != currentUserId }

        val ranked = pool.map { candidate ->
            scoreRecommendation(
                candidate = candidate,
                myPet = myPet,
                targetEnergy = targetEnergy,
                preferredActivities = preferredActivities,
                topLoggedActivity = topLoggedActivity
            )
        }.sortedWith(
            compareByDescending<RecommendedPetMatch> { it.matchScore }
                .thenByDescending { it.fromLiveFirestore }
                .thenBy { it.candidate.distanceKm }
        ).take(8)

        val summary = RecommendationContextSummary(
            hasOwnerPetProfile = myPet != null,
            petName = myPet?.name?.takeIf { it.isNotBlank() },
            targetEnergy = targetEnergy,
            preferredActivities = preferredActivities,
            basedOnActivityLogs = recentLogs.isNotEmpty(),
            topLoggedActivity = topLoggedActivity
        )
        UiState.Success(RecommendationFeed(summary = summary, items = ranked)) as UiState<RecommendationFeed>
    }.catch { error ->
        unwrapAndRethrowIfCancellation(error)
        emit(UiState.Error(error.message ?: "Failed to build recommendations"))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    private fun scoreRecommendation(
        candidate: NearbyPetCandidate,
        myPet: PetProfile?,
        targetEnergy: EnergyLevel,
        preferredActivities: List<String>,
        topLoggedActivity: String?
    ): RecommendedPetMatch {
        var score = 42
        val exactEnergyMatch = candidate.energyLevel == targetEnergy
        val adjacentEnergyMatch = abs(candidate.energyLevel.score - targetEnergy.score) == 1
        score += when {
            exactEnergyMatch -> 28
            adjacentEnergyMatch -> 12
            else -> 0
        }

        val sharedActivities = candidate.activities.filter { it in preferredActivities }
        score += sharedActivities.size.coerceAtMost(3) * 11

        val matchesTopLog = topLoggedActivity != null && topLoggedActivity in candidate.activities
        if (matchesTopLog) {
            score += 10
        }

        var similarAge = false
        if (myPet != null) {
            val mySize = PetSize.fromRaw(myPet.size)
            score += when {
                candidate.size == mySize -> 8
                abs(candidate.size.ordinal - mySize.ordinal) == 1 -> 4
                else -> 0
            }
            val ageDiff = abs(candidate.ageYears - myPet.resolvedAgeYears().toInt())
            similarAge = ageDiff <= 2
            score += when {
                ageDiff <= 2 -> 6
                ageDiff <= 4 -> 2
                else -> 0
            }
        }

        if (candidate.hasVerifiedDocs()) {
            score += 6
        } else if (candidate.vaccineVerified) {
            score += 3
        }

        score += when {
            candidate.distanceKm <= 2.5 -> 6
            candidate.distanceKm <= 5.0 -> 3
            else -> 0
        }

        val clampedScore = score.coerceIn(62, 99)

        val primaryReason = when {
            exactEnergyMatch && sharedActivities.isNotEmpty() ->
                "${targetEnergy.shortLabel} vibe · Both love ${sharedActivities.first()}"
            matchesTopLog && topLoggedActivity != null ->
                "Matched to your $topLoggedActivity logs"
            exactEnergyMatch ->
                "Matches ${targetEnergy.label} energy"
            sharedActivities.size >= 2 ->
                "Both love ${sharedActivities.take(2).joinToString(" & ")}"
            sharedActivities.isNotEmpty() ->
                "Shares ${sharedActivities.first()} play style"
            adjacentEnergyMatch ->
                "${candidate.energyLevel.shortLabel} pace · ${candidate.distanceKm} km away"
            else ->
                "${candidate.breed} · ${candidate.distanceKm} km away"
        }

        val highlights = buildList {
            if (exactEnergyMatch) add("${candidate.energyLevel.shortLabel} Match")
            if (matchesTopLog && topLoggedActivity != null) {
                add("Recent $topLoggedActivity")
            } else if (sharedActivities.isNotEmpty()) {
                add(sharedActivities.first())
            }
            if (candidate.hasVerifiedDocs()) {
                add("Verified Docs")
            } else if (similarAge) {
                add("Similar Age")
            }
        }.take(3)

        val enrichedCandidate = candidate.copy(compatibilityScore = clampedScore)
        return RecommendedPetMatch(
            candidate = enrichedCandidate,
            matchScore = clampedScore,
            primaryReason = primaryReason,
            matchHighlights = highlights,
            fromLiveFirestore = !candidate.isLocalStarter
        )
    }

    init {
        appContext?.let { PawMatesNotificationHelper.ensureChannels(it) }
        viewModelScope.launch {
            repository.ensureUserProfile(ownerDisplayName, LocationAndParksService.DEFAULT_POINT.neighborhoodLabel)
        }
    }

    fun setActiveChatRoomId(roomId: String?) {
        activeChatRoomId = roomId
    }

    fun setNotifyChatMessages(enabled: Boolean) {
        val updated = _notificationPrefs.value.copy(notifyChatMessages = enabled)
        _notificationPrefs.value = updated
        appContext?.let { PawMatesNotificationHelper.savePreferences(it, updated) }
    }

    fun setNotifyPlaydateRequests(enabled: Boolean) {
        val updated = _notificationPrefs.value.copy(notifyPlaydateRequests = enabled)
        _notificationPrefs.value = updated
        appContext?.let { PawMatesNotificationHelper.savePreferences(it, updated) }
    }

    private fun processRoomNotifications(rooms: List<MatchRoom>) {
        val ctx = appContext ?: return
        if (!roomsBaselineCaptured) {
            rooms.forEach { room ->
                knownRoomSnapshots[room.id] = room.toAlertSnapshot()
            }
            roomsBaselineCaptured = true
            return
        }

        rooms.forEach { room ->
            val previous = knownRoomSnapshots[room.id]
            val current = room.toAlertSnapshot()

            val isIncomingPlaydateRequest =
                previous == null && !room.mutualConfirmed && room.canUserConfirm(currentUserId)
            val isNewlyConfirmedMutualMatch =
                previous != null && !previous.mutualConfirmed && room.mutualConfirmed
            val isNewIncomingChatMessage =
                room.mutualConfirmed &&
                    !room.lastMessage.isNullOrBlank() &&
                    room.lastSenderId != null &&
                    room.lastSenderId != currentUserId &&
                    activeChatRoomId != room.id &&
                    (previous == null ||
                        previous.lastMessage != room.lastMessage ||
                        previous.updatedAtMillis != current.updatedAtMillis)

            when {
                isIncomingPlaydateRequest -> {
                    PawMatesNotificationHelper.notifyPlaydateRequest(ctx, room, currentUserId)
                }
                isNewIncomingChatMessage -> {
                    PawMatesNotificationHelper.notifyNewChatMessage(ctx, room, currentUserId)
                }
                isNewlyConfirmedMutualMatch -> {
                    PawMatesNotificationHelper.notifyMutualMatchConfirmed(ctx, room, currentUserId)
                }
            }
            knownRoomSnapshots[room.id] = current
        }
    }

    private fun MatchRoom.toAlertSnapshot(): RoomAlertSnapshot {
        return RoomAlertSnapshot(
            mutualConfirmed = mutualConfirmed,
            confirmedByUids = confirmedByUids,
            lastMessage = lastMessage,
            lastSenderId = lastSenderId,
            updatedAtMillis = updatedAt?.toDate()?.time ?: 0L
        )
    }

    fun refreshLocation(context: Context) {
        val level = LocationAndParksService.getLocationPermissionLevel(context)
        _locationPermissionLevel.value = level
        _hasLocationPermission.value = level != LocationPermissionLevel.NONE
        _hasFineLocationPermission.value = level == LocationPermissionLevel.PRECISE
        viewModelScope.launch {
            val resolved = LocationAndParksService.resolveCurrentLocation(context)
            _currentLocation.value = resolved
        }
    }

    fun setDiscoverMode(mode: DiscoverMode) {
        _discoverMode.value = mode
    }

    fun selectPetOnMap(petId: String?) {
        _selectedPetId.value = petId
    }

    fun updateDistanceFilter(maxKm: Float) {
        _filters.update { it.copy(maxDistanceKm = maxKm) }
    }

    fun toggleActivityFilter(activityLabel: String) {
        _filters.update { current ->
            val updated = if (activityLabel in current.selectedActivities) {
                current.selectedActivities - activityLabel
            } else {
                current.selectedActivities + activityLabel
            }
            current.copy(selectedActivities = updated)
        }
    }

    fun toggleSizeFilter(size: PetSize) {
        _filters.update { current ->
            val updated = if (size in current.selectedSizes) {
                current.selectedSizes - size
            } else {
                current.selectedSizes + size
            }
            current.copy(selectedSizes = updated)
        }
    }

    fun toggleEnergyFilter(energy: EnergyLevel) {
        _filters.update { current ->
            val updated = if (energy in current.selectedEnergies) {
                current.selectedEnergies - energy
            } else {
                current.selectedEnergies + energy
            }
            current.copy(selectedEnergies = updated)
        }
    }

    fun setVaccineVerifiedOnly(enabled: Boolean) {
        _filters.update { it.copy(vaccineVerifiedOnly = enabled) }
    }

    fun setAgeFilterEnabled(enabled: Boolean) {
        _filters.update { it.copy(ageFilterEnabled = enabled) }
    }

    fun updateAgeRange(minAge: Int, maxAge: Int) {
        val safeMin = minAge.coerceIn(0, 15)
        val safeMax = maxAge.coerceIn(safeMin, 15)
        _filters.update {
            it.copy(
                ageFilterEnabled = true,
                minAgeYears = safeMin,
                maxAgeYears = safeMax
            )
        }
    }

    fun resetFilters() {
        _filters.value = DiscoveryFilters()
    }

    fun observeChatMessages(roomId: String): Flow<UiState<List<ChatMessage>>> {
        return repository.observeMessages(roomId, currentUserId)
            .toUiState("Failed to load messages")
    }

    fun observeMeetupProposals(roomId: String): Flow<UiState<List<ChatMeetupProposal>>> {
        return repository.observeMeetupProposals(roomId, currentUserId)
            .toUiState("Failed to load playdate proposals")
    }

    fun swipePet(candidate: NearbyPetCandidate, action: String) {
        viewModelScope.launch {
            if (_selectedPetId.value == candidate.id) {
                _selectedPetId.value = null
            }
            val currentPet = (myPetsState.value as? UiState.Success)?.data?.firstOrNull()
            val result = repository.recordSwipeAndMaybeMatch(
                candidate = candidate,
                action = action,
                myPet = currentPet,
                myDisplayName = ownerDisplayName
            )
            result.onSuccess { room ->
                if (room != null) {
                    _recentMatchRoom.value = room
                }
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Couldn't save interaction"
            }
        }
    }

    fun confirmMutualMatch(roomId: String) {
        viewModelScope.launch {
            repository.confirmMutualMatch(roomId)
                .onSuccess {
                    _statusBanner.value = "Mutual PawMatch confirmed! Chat is now unlocked."
                }
                .onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Could not confirm match"
                }
        }
    }

    fun sendMessage(room: MatchRoom, text: String, onSent: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            repository.sendMessage(
                room = room,
                text = text,
                senderName = ownerDisplayName
            ).onSuccess {
                onSent(true)
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Message failed to send"
                onSent(false)
            }
        }
    }

    fun sendPayLinkInChat(
        room: MatchRoom,
        rawUrl: String,
        note: String = "",
        onSent: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.sendPayLinkMessage(
                room = room,
                payLink = rawUrl,
                senderName = ownerDisplayName,
                note = note
            ).onSuccess {
                _statusBanner.value = "Pay link shared in chat!"
                onSent(true)
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Couldn't share pay link"
                onSent(false)
            }
        }
    }

    fun proposeChatMeetup(
        room: MatchRoom,
        park: DogPark,
        scheduledAtMillis: Long,
        activity: String,
        notes: String,
        onComplete: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.proposeChatMeetup(
                room = room,
                park = park,
                scheduledAtMillis = scheduledAtMillis,
                activity = activity,
                notes = notes,
                proposerName = ownerDisplayName
            ).onSuccess {
                _statusBanner.value = "Playdate proposed at ${park.name}!"
                onComplete(true)
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Couldn't send playdate proposal"
                onComplete(false)
            }
        }
    }

    fun respondToChatMeetupProposal(
        room: MatchRoom,
        proposal: ChatMeetupProposal,
        accept: Boolean
    ) {
        viewModelScope.launch {
            repository.respondToChatMeetupProposal(
                room = room,
                proposal = proposal,
                accept = accept,
                responderName = ownerDisplayName
            ).onSuccess {
                _statusBanner.value = if (accept) {
                    "Playdate confirmed at ${proposal.parkName}!"
                } else {
                    "Playdate proposal declined"
                }
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Couldn't update playdate proposal"
            }
        }
    }

    fun deleteChatMessage(roomId: String, messageId: String) {
        viewModelScope.launch {
            repository.deleteChatMessage(roomId, messageId)
                .onSuccess { _statusBanner.value = "Message deleted" }
                .onFailure { err -> _statusBanner.value = err.localizedMessage ?: "Couldn't delete message" }
        }
    }

    fun savePayLink(rawUrl: String?, onComplete: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            repository.updateUserPayLink(rawUrl)
                .onSuccess { normalized ->
                    _statusBanner.value = if (normalized.isNullOrBlank()) {
                        "Pay link removed"
                    } else {
                        "Pay link saved!"
                    }
                    onComplete(true)
                }
                .onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Couldn't save pay link"
                    onComplete(false)
                }
        }
    }

    fun toggleFavorite(candidate: NearbyPetCandidate) {
        val alreadySaved = candidate.id in savedPetIds.value
        viewModelScope.launch {
            if (alreadySaved) {
                repository.removeFavoritePet(candidate.id)
                    .onSuccess { _statusBanner.value = "Removed ${candidate.name} from Saved Pets" }
                    .onFailure { err -> _statusBanner.value = err.localizedMessage ?: "Couldn't remove bookmark" }
            } else {
                repository.saveFavoritePet(candidate)
                    .onSuccess { _statusBanner.value = "Saved ${candidate.name} to Favorites!" }
                    .onFailure { err -> _statusBanner.value = err.localizedMessage ?: "Couldn't save pet profile" }
            }
        }
    }

    fun removeSavedPet(petId: String, petName: String) {
        viewModelScope.launch {
            repository.removeFavoritePet(petId)
                .onSuccess { _statusBanner.value = "Removed $petName from Saved Pets" }
                .onFailure { err -> _statusBanner.value = err.localizedMessage ?: "Couldn't remove saved pet" }
        }
    }

    fun dismissMatchCelebration() {
        _recentMatchRoom.value = null
    }

    fun resetSwipes() {
        viewModelScope.launch {
            repository.clearSwipeHistory(currentUserId)
                .onSuccess { _statusBanner.value = "Nearby pets refreshed" }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to refresh feed" }
        }
    }

    fun saveMyPet(pet: PetProfile, onComplete: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val loc = _currentLocation.value
            val effectivePayLink = pet.payLink ?: userProfile.value?.payLink
            val hasExistingPets = (myPetsState.value as? UiState.Success)?.data?.isNotEmpty() == true
            val resolvedId = when {
                pet.id.isNotBlank() -> pet.id
                hasExistingPets -> "pet_${currentUserId.take(24)}_${System.currentTimeMillis()}"
                else -> ""
            }
            val enriched = pet.copy(
                id = resolvedId,
                latitude = loc.latitude,
                longitude = loc.longitude,
                neighborhood = pet.neighborhood.ifBlank { loc.neighborhoodLabel },
                payLink = effectivePayLink
            )
            val result = repository.saveMyPet(enriched, ownerDisplayName)
            result.onSuccess {
                _statusBanner.value = "${pet.name}'s profile saved!"
                onComplete(true)
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Could not save pet profile"
                onComplete(false)
            }
        }
    }

    fun deleteMyPet(petId: String, petName: String, onComplete: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteMyPet(petId)
                .onSuccess {
                    _statusBanner.value = "Removed $petName's profile"
                    onComplete(true)
                }
                .onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Could not remove pet profile"
                    onComplete(false)
                }
        }
    }

    fun attachCapturedPhoto(existingPet: PetProfile?, localUri: String, base64Data: String) {
        if (existingPet == null || existingPet.id.isBlank()) {
            _statusBanner.value = "Photo ready! Tap Save Pet Profile to link it to Firestore."
            return
        }
        viewModelScope.launch {
            repository.updatePetPhoto(existingPet.id, localUri, base64Data)
                .onSuccess {
                    _statusBanner.value = "Photo stored & linked to ${existingPet.name}'s profile!"
                }
                .onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Could not link pet photo to Firestore"
                }
        }
    }

    fun removePetPhoto(existingPet: PetProfile?) {
        if (existingPet == null || existingPet.id.isBlank()) return
        viewModelScope.launch {
            repository.updatePetPhoto(existingPet.id, null, null)
                .onSuccess {
                    _statusBanner.value = "Removed custom pet photo."
                }
                .onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Could not remove photo"
                }
        }
    }

    fun attachVaccinationRecord(existingPet: PetProfile?, docName: String, docUri: String) {
        if (existingPet == null || existingPet.id.isBlank()) {
            _statusBanner.value = "Vaccination record ready! Tap Save Pet Profile to earn the Verified Pet badge."
            return
        }
        viewModelScope.launch {
            repository.updateVaccinationRecord(
                petId = existingPet.id,
                docProvided = true,
                docName = docName,
                docUri = docUri,
                vaccineVerified = true
            ).onSuccess {
                _statusBanner.value = "Verified Pet badge unlocked for ${existingPet.name}!"
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Could not save vaccination record"
            }
        }
    }

    fun removeVaccinationRecord(existingPet: PetProfile?) {
        if (existingPet == null || existingPet.id.isBlank()) return
        viewModelScope.launch {
            repository.updateVaccinationRecord(
                petId = existingPet.id,
                docProvided = false,
                docName = null,
                docUri = null,
                vaccineVerified = existingPet.vaccineVerified
            ).onSuccess {
                _statusBanner.value = "Vaccination record removed."
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Could not remove vaccination record"
            }
        }
    }

    fun showMessageBanner(message: String) {
        _statusBanner.value = message
    }

    fun scheduleParkMeetup(
        match: PetMatch,
        park: DogPark,
        scheduledAtMillis: Long,
        activity: String,
        checkedSafetyIds: List<String>,
        notes: String,
        onScheduled: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.scheduleParkMeetup(
                match = match,
                park = park,
                scheduledAtMillis = scheduledAtMillis,
                activity = activity,
                checkedSafetyIds = checkedSafetyIds,
                notes = notes,
                senderName = ownerDisplayName
            )
            result.onSuccess {
                _statusBanner.value = "Park Meetup scheduled at ${park.name}!"
                onScheduled(true)
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Could not schedule meetup"
                onScheduled(false)
            }
        }
    }

    fun toggleMeetupSafetyItem(meetup: ParkMeetup, safetyItemId: String) {
        viewModelScope.launch {
            val updated = if (safetyItemId in meetup.checkedSafetyIds) {
                meetup.checkedSafetyIds - safetyItemId
            } else {
                meetup.checkedSafetyIds + safetyItemId
            }
            repository.updateMeetupChecklist(meetup.id, updated)
                .onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Failed to update checklist"
                }
        }
    }

    fun updateMeetupStatus(meetupId: String, status: String) {
        viewModelScope.launch {
            repository.updateMeetupStatus(meetupId, status)
                .onSuccess {
                    _statusBanner.value = when (status) {
                        "completed" -> "Playdate marked complete!"
                        "cancelled" -> "Park Meetup cancelled"
                        else -> "Meetup updated"
                    }
                }
                .onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Failed to update meetup"
                }
        }
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun logDailyActivity(
        dateKey: String,
        durationMinutes: Int,
        energyLevel: EnergyLevel,
        activityType: String,
        notes: String,
        onComplete: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            val myPet = (myPetsState.value as? UiState.Success)?.data?.firstOrNull()
            repository.logPetActivity(
                pet = myPet,
                dateKey = dateKey,
                durationMinutes = durationMinutes,
                energyLevel = energyLevel,
                activityType = activityType,
                notes = notes
            ).onSuccess {
                _statusBanner.value = "Logged ${durationMinutes}m ${activityType.lowercase()}!"
                onComplete(true)
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Couldn't save activity log"
                onComplete(false)
            }
        }
    }

    fun deleteActivityLog(logId: String) {
        viewModelScope.launch {
            repository.deleteActivityLog(logId)
                .onSuccess { _statusBanner.value = "Activity log removed" }
                .onFailure { err -> _statusBanner.value = err.localizedMessage ?: "Couldn't delete log" }
        }
    }

    fun startWalk(context: Context? = appContext) {
        if (_activeWalkState.value.isTracking) return
        val ctx = context ?: appContext ?: return
        val hasPermission = LocationAndParksService.hasAnyLocationPermission(ctx)
        _hasLocationPermission.value = hasPermission

        val now = System.currentTimeMillis()
        walkTimerJob?.cancel()
        walkLocationJob?.cancel()

        _activeWalkState.value = ActiveWalkState(
            isTracking = true,
            isPaused = false,
            isSaving = false,
            startedAtMillis = now,
            elapsedSeconds = 0L,
            distanceMeters = 0.0,
            routePoints = emptyList(),
            hasGpsLock = false
        )

        walkTimerJob = viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                _activeWalkState.update { state ->
                    if (state.isTracking && !state.isPaused) {
                        state.copy(elapsedSeconds = state.elapsedSeconds + 1L)
                    } else {
                        state
                    }
                }
            }
        }

        if (hasPermission) {
            walkLocationJob = viewModelScope.launch {
                LocationAndParksService.observeWalkLocationUpdates(ctx)
                    .catch { err ->
                        Log.w(TAG, "Walk GPS stream stopped", err)
                    }
                    .collect { incomingPoint ->
                        _activeWalkState.update { state ->
                            if (!state.isTracking || state.isPaused) return@update state
                            val existing = state.routePoints
                            if (existing.isEmpty()) {
                                _currentLocation.value = GeoPoint(
                                    latitude = incomingPoint.lat,
                                    longitude = incomingPoint.lng,
                                    neighborhoodLabel = "Live Walk GPS",
                                    isLiveGps = true
                                )
                                state.copy(
                                    routePoints = listOf(incomingPoint),
                                    hasGpsLock = true
                                )
                            } else {
                                val last = existing.last()
                                val segmentMeters = LocationAndParksService.exactDistanceMeters(
                                    last.lat, last.lng,
                                    incomingPoint.lat, incomingPoint.lng
                                )
                                val dtSeconds = ((incomingPoint.timestampMillis - last.timestampMillis) / 1000.0)
                                    .coerceAtLeast(1.0)
                                val maxReasonableMove = (dtSeconds * 25.0).coerceAtLeast(120.0)
                                if (segmentMeters >= 2.5 && segmentMeters <= maxReasonableMove) {
                                    _currentLocation.value = GeoPoint(
                                        latitude = incomingPoint.lat,
                                        longitude = incomingPoint.lng,
                                        neighborhoodLabel = "Live Walk GPS",
                                        isLiveGps = true
                                    )
                                    state.copy(
                                        distanceMeters = state.distanceMeters + segmentMeters,
                                        routePoints = existing + incomingPoint,
                                        hasGpsLock = true
                                    )
                                } else {
                                    state.copy(hasGpsLock = true)
                                }
                            }
                        }
                    }
            }
        }
    }

    fun togglePauseWalk() {
        _activeWalkState.update { state ->
            if (!state.isTracking) state else state.copy(isPaused = !state.isPaused)
        }
    }

    fun discardActiveWalk() {
        walkTimerJob?.cancel()
        walkLocationJob?.cancel()
        walkTimerJob = null
        walkLocationJob = null
        _activeWalkState.value = ActiveWalkState()
        _statusBanner.value = "Walk discarded"
    }

    fun finishAndSaveWalk(
        notes: String = "",
        logToDailyActivity: Boolean = true,
        onFinished: (PetWalkLog?) -> Unit = {}
    ) {
        val snapshot = _activeWalkState.value
        if (!snapshot.isTracking || snapshot.isSaving) return

        walkTimerJob?.cancel()
        walkLocationJob?.cancel()
        walkTimerJob = null
        walkLocationJob = null

        _activeWalkState.update { it.copy(isSaving = true, isPaused = true) }

        viewModelScope.launch {
            val endedAt = System.currentTimeMillis().coerceAtLeast(snapshot.startedAtMillis)
            val safeDuration = snapshot.elapsedSeconds.coerceAtLeast(1L)
            val anchor = _currentLocation.value
            val finalRoute = if (snapshot.routePoints.isNotEmpty()) {
                snapshot.routePoints
            } else {
                listOf(
                    WalkPoint(
                        lat = anchor.latitude,
                        lng = anchor.longitude,
                        timestampMillis = snapshot.startedAtMillis.coerceAtLeast(1L)
                    )
                )
            }
            val dateKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(endedAt))
            val myPet = (myPetsState.value as? UiState.Success)?.data?.firstOrNull()

            val saveResult = repository.saveWalkLog(
                pet = myPet,
                dateKey = dateKey,
                startedAtMillis = snapshot.startedAtMillis,
                endedAtMillis = endedAt,
                durationSeconds = safeDuration,
                distanceMeters = snapshot.distanceMeters,
                routePoints = finalRoute,
                notes = notes
            )

            saveResult.onSuccess { savedWalk ->
                if (logToDailyActivity) {
                    val mins = ((safeDuration + 30L) / 60L).toInt().coerceIn(1, 300)
                    val distLabel = if (savedWalk.distanceMeters >= 1000.0) {
                        String.format(Locale.US, "%.2f km", savedWalk.distanceMeters / 1000.0)
                    } else {
                        "${savedWalk.distanceMeters.toInt()} m"
                    }
                    val activityNotes = notes.trim().ifBlank { "GPS Walk ($distLabel)" }
                    val energy = when {
                        savedWalk.distanceMeters >= 2000.0 -> EnergyLevel.HIGH_ENERGY
                        savedWalk.distanceMeters >= 700.0 -> EnergyLevel.MODERATE
                        else -> EnergyLevel.CHILL
                    }
                    repository.logPetActivity(
                        pet = myPet,
                        dateKey = dateKey,
                        durationMinutes = mins,
                        energyLevel = energy,
                        activityType = PlayActivity.TRAIL_WALK.label,
                        notes = activityNotes
                    )
                }

                _activeWalkState.value = ActiveWalkState()
                _selectedWalkForOverlay.value = savedWalk
                _statusBanner.value = "Walk saved! Viewing route map."
                onFinished(savedWalk)
            }.onFailure { err ->
                _activeWalkState.update { it.copy(isSaving = false) }
                _statusBanner.value = err.localizedMessage ?: "Couldn't save walk"
                onFinished(null)
            }
        }
    }

    fun openWalkOverlay(walk: PetWalkLog?) {
        _selectedWalkForOverlay.value = walk
    }

    fun updateWalkNotes(walkId: String, notes: String) {
        viewModelScope.launch {
            repository.updateWalkNotes(walkId, notes)
                .onSuccess {
                    _selectedWalkForOverlay.update { current ->
                        if (current?.id == walkId) current.copy(notes = notes.trim().take(200)) else current
                    }
                    _statusBanner.value = "Walk notes updated"
                }
                .onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Couldn't update walk notes"
                }
        }
    }

    fun deleteWalkLog(walkId: String) {
        viewModelScope.launch {
            repository.deleteWalkLog(walkId)
                .onSuccess {
                    if (_selectedWalkForOverlay.value?.id == walkId) {
                        _selectedWalkForOverlay.value = null
                    }
                    _statusBanner.value = "Walk removed"
                }
                .onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Couldn't delete walk"
                }
        }
    }

    override fun onCleared() {
        super.onCleared()
        walkTimerJob?.cancel()
        walkLocationJob?.cancel()
    }

    private fun <T> Flow<T>.toUiState(fallbackError: String): Flow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = unwrapAndRethrowIfCancellation(error)
                val rootError = firestoreError ?: error
                Log.w(TAG, fallbackError, rootError)
                emit(UiState.Error(rootError.message ?: fallbackError))
            }

    private fun unwrapAndRethrowIfCancellation(error: Throwable): FirebaseFirestoreException? {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) {
            throw error
        }
        return firestoreError
    }

    private companion object {
        const val TAG = "PawMatesVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
