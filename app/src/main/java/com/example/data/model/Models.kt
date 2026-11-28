package com.example.data.model

import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class PetSize(val label: String) {
    SMALL("Small (<12 kg)"),
    MEDIUM("Medium (12–25 kg)"),
    LARGE("Large (25+ kg)");

    companion object {
        fun fromRaw(raw: String?): PetSize =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class EnergyLevel(val label: String, val score: Int, val shortLabel: String) {
    CHILL("Chill Sniffer", 1, "Chill"),
    MODERATE("Balanced Explorer", 2, "Balanced"),
    HIGH_ENERGY("Zoomies Pro", 3, "Zoomies");

    companion object {
        fun fromRaw(raw: String?): EnergyLevel =
            entries.firstOrNull { it.name == raw } ?: MODERATE

        fun fromScore(score: Float): EnergyLevel = when {
            score < 1.5f -> CHILL
            score < 2.5f -> MODERATE
            else -> HIGH_ENERGY
        }
    }
}

enum class PlayActivity(val label: String, val shortLabel: String) {
    FETCH("Fetch", "Fetch"),
    TRAIL_WALK("Trail Walk", "Trails"),
    OFF_LEASH_PLAY("Off-Leash Play", "Off-Leash"),
    PUPPUCCINO("Puppuccino", "Cafe"),
    AGILITY("Agility", "Agility"),
    GENTLE_SOCIAL("Gentle Social", "Gentle");

    companion object {
        val allLabels: List<String> = entries.map { it.label }
    }
}

enum class FavoredPlayStyle(val label: String) {
    FETCH("Fetch"),
    CHASE("Chase"),
    WRESTLING("Wrestling"),
    TUG_OF_WAR("Tug-of-War"),
    PARALLEL_SNIFF("Parallel Sniff"),
    KEEP_AWAY("Keep-Away");

    companion object {
        val allLabels: List<String> = entries.map { it.label }
    }
}

fun isBirthMonth(birthDate: String?, referenceDate: java.time.LocalDate = java.time.LocalDate.now()): Boolean {
    if (birthDate.isNullOrBlank() || birthDate.length < 7) return false
    return runCatching {
        val parts = birthDate.split("-")
        if (parts.size >= 2) {
            val month = parts[1].toInt()
            month == referenceDate.monthValue
        } else false
    }.getOrDefault(false)
}

fun isBirthdayToday(birthDate: String?, referenceDate: java.time.LocalDate = java.time.LocalDate.now()): Boolean {
    if (birthDate.isNullOrBlank() || birthDate.length < 10) return false
    return runCatching {
        val parts = birthDate.split("-")
        if (parts.size >= 3) {
            val month = parts[1].toInt()
            val day = parts[2].toInt()
            month == referenceDate.monthValue && day == referenceDate.dayOfMonth
        } else false
    }.getOrDefault(false)
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val neighborhood: String = "Mission Dolores",
    val payLink: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PetProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val breed: String = "",
    val age: Long? = null,
    val ageYears: Long = 2L,
    val size: String = PetSize.MEDIUM.name,
    val energyLevel: String = EnergyLevel.MODERATE.name,
    val activities: List<String> = emptyList(),
    val favoredPlayStyles: List<String> = emptyList(),
    val birthDate: String? = null,
    val bio: String = "",
    val vaccineVerified: Boolean = true,
    val spayedNeutered: Boolean = true,
    val leashFriendly: Boolean = true,
    val latitude: Double = 37.7685,
    val longitude: Double = -122.4216,
    val neighborhood: String = "Mission Dolores",
    val avatarKey: String = "img_pet_golden",
    val photoUri: String? = null,
    val photoData: String? = null,
    val vaccinationDocProvided: Boolean = false,
    val vaccinationDocName: String? = null,
    val vaccinationDocUri: String? = null,
    val discoverable: Boolean = true,
    val payLink: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedAgeYears(): Long = age ?: ageYears
    fun hasVerifiedDocs(): Boolean =
        vaccineVerified && (vaccinationDocProvided || !vaccinationDocName.isNullOrBlank())
}

@Keep
@IgnoreExtraProperties
data class DiscoveryPet(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val name: String = "",
    val breed: String = "",
    val age: Long? = null,
    val ageYears: Long = 2L,
    val size: String = PetSize.MEDIUM.name,
    val energyLevel: String = EnergyLevel.MODERATE.name,
    val activities: List<String> = emptyList(),
    val favoredPlayStyles: List<String> = emptyList(),
    val birthDate: String? = null,
    val bio: String = "",
    val vaccineVerified: Boolean = true,
    val spayedNeutered: Boolean = true,
    val leashFriendly: Boolean = true,
    val latitude: Double = 37.7685,
    val longitude: Double = -122.4216,
    val neighborhood: String = "Mission Dolores",
    val avatarKey: String = "img_pet_golden",
    val photoUri: String? = null,
    val photoData: String? = null,
    val vaccinationDocProvided: Boolean = false,
    val vaccinationDocName: String? = null,
    val vaccinationDocUri: String? = null,
    val discoverable: Boolean = true,
    val payLink: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedAgeYears(): Long = age ?: ageYears
    fun hasVerifiedDocs(): Boolean =
        vaccineVerified && (vaccinationDocProvided || !vaccinationDocName.isNullOrBlank())
}

@Keep
@IgnoreExtraProperties
data class PetSwipe(
    @DocumentId val id: String = "",
    val userId: String = "",
    val targetPetId: String = "",
    val targetPetName: String = "",
    val action: String = "like",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PetMatch(
    @DocumentId val id: String = "",
    val userId: String = "",
    val otherPetId: String = "",
    val otherPetName: String = "",
    val otherPetBreed: String = "",
    val otherOwnerName: String = "",
    val avatarKey: String = "img_pet_corgi",
    val neighborhood: String = "Mission Dolores",
    val activities: List<String> = emptyList(),
    val compatibilityScore: Long = 90L,
    val status: String = "matched",
    val lastNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MatchRoom(
    @DocumentId val id: String = "",
    val participantUids: List<String> = emptyList(),
    val confirmedByUids: List<String> = emptyList(),
    val mutualConfirmed: Boolean = false,
    val status: String = "pending",
    val petAId: String = "",
    val petAName: String = "",
    val petAOwnerId: String = "",
    val petAOwnerName: String = "",
    val petAAvatarKey: String = "img_pet_golden",
    val petAVerified: Boolean = false,
    val petBId: String = "",
    val petBName: String = "",
    val petBOwnerId: String = "",
    val petBOwnerName: String = "",
    val petBAvatarKey: String = "img_pet_corgi",
    val petBVerified: Boolean = false,
    val breed: String = "",
    val neighborhood: String = "Mission Dolores",
    val activities: List<String> = emptyList(),
    val compatibilityScore: Long = 90L,
    val lastMessage: String? = null,
    val lastSenderId: String? = null,
    val petAPayLink: String? = null,
    val petBPayLink: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isInitiatedByMe(myUid: String): Boolean = petAOwnerId == myUid
    fun otherPetId(myUid: String): String = if (isInitiatedByMe(myUid)) petBId else petAId
    fun otherPetName(myUid: String): String = if (isInitiatedByMe(myUid)) petBName else petAName
    fun otherOwnerName(myUid: String): String = if (isInitiatedByMe(myUid)) petBOwnerName else petAOwnerName
    fun otherAvatarKey(myUid: String): String = if (isInitiatedByMe(myUid)) petBAvatarKey else petAAvatarKey
    fun isOtherPetVerified(myUid: String): Boolean = if (isInitiatedByMe(myUid)) petBVerified else petAVerified
    fun otherPayLink(myUid: String): String? = if (isInitiatedByMe(myUid)) petBPayLink else petAPayLink
    fun canUserConfirm(myUid: String): Boolean =
        !mutualConfirmed && myUid in participantUids && myUid !in confirmedByUids

    fun toPetMatch(myUid: String): PetMatch = PetMatch(
        id = id,
        userId = myUid,
        otherPetId = otherPetId(myUid),
        otherPetName = otherPetName(myUid),
        otherPetBreed = breed.ifBlank { "Friendly Pup" },
        otherOwnerName = otherOwnerName(myUid),
        avatarKey = otherAvatarKey(myUid),
        neighborhood = neighborhood,
        activities = activities,
        compatibilityScore = compatibilityScore,
        status = if (status == "meetup_planned") "meetup_planned" else "matched",
        lastNote = lastMessage ?: ""
    )
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val participantUids: List<String> = emptyList(),
    val text: String = "",
    val messageType: String = "text",
    val parkName: String? = null,
    val payLink: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ParkMeetup(
    @DocumentId val id: String = "",
    val userId: String = "",
    val matchId: String = "",
    val otherPetName: String = "",
    val otherOwnerName: String = "",
    val avatarKey: String = "img_pet_corgi",
    val parkId: String = "",
    val parkName: String = "",
    val parkAddress: String = "",
    val parkLat: Double = 0.0,
    val parkLng: Double = 0.0,
    val scheduledAtMillis: Long = 0L,
    val activity: String = PlayActivity.OFF_LEASH_PLAY.label,
    val status: String = "scheduled",
    val checkedSafetyIds: List<String> = emptyList(),
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedPet(
    @DocumentId val id: String = "",
    val userId: String = "",
    val petId: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val name: String = "",
    val breed: String = "",
    val ageYears: Long = 2L,
    val size: String = PetSize.MEDIUM.name,
    val energyLevel: String = EnergyLevel.MODERATE.name,
    val activities: List<String> = emptyList(),
    val favoredPlayStyles: List<String> = emptyList(),
    val birthDate: String? = null,
    val bio: String = "",
    val vaccineVerified: Boolean = true,
    val spayedNeutered: Boolean = true,
    val leashFriendly: Boolean = true,
    val latitude: Double = 37.7685,
    val longitude: Double = -122.4216,
    val neighborhood: String = "Mission Dolores",
    val avatarKey: String = "img_pet_golden",
    val photoUri: String? = null,
    val photoData: String? = null,
    val vaccinationDocProvided: Boolean = false,
    val vaccinationDocName: String? = null,
    val vaccinationDocUri: String? = null,
    val compatibilityScore: Long = 90L,
    val localStarter: Boolean = false,
    val preLikedUser: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun hasVerifiedDocs(): Boolean =
        vaccineVerified && (vaccinationDocProvided || !vaccinationDocName.isNullOrBlank())

    fun toNearbyPetCandidate(distanceKm: Double): NearbyPetCandidate = NearbyPetCandidate(
        id = petId.ifBlank { id },
        ownerId = ownerId,
        ownerName = ownerName.ifBlank { "Neighbor" },
        name = name,
        breed = breed,
        ageYears = ageYears.toInt(),
        size = PetSize.fromRaw(size),
        energyLevel = EnergyLevel.fromRaw(energyLevel),
        activities = activities,
        favoredPlayStyles = favoredPlayStyles,
        birthDate = birthDate,
        bio = bio,
        vaccineVerified = vaccineVerified,
        spayedNeutered = spayedNeutered,
        leashFriendly = leashFriendly,
        latitude = latitude,
        longitude = longitude,
        neighborhood = neighborhood,
        avatarKey = avatarKey,
        distanceKm = distanceKm,
        compatibilityScore = compatibilityScore.toInt(),
        isLocalStarter = localStarter,
        preLikedUser = preLikedUser,
        photoUri = photoUri,
        photoData = photoData,
        vaccinationDocProvided = vaccinationDocProvided,
        vaccinationDocName = vaccinationDocName,
        vaccinationDocUri = vaccinationDocUri
    )
}

@Keep
@IgnoreExtraProperties
data class PetActivityLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val petId: String = "",
    val petName: String = "",
    val dateKey: String = "",
    val durationMinutes: Long = 30L,
    val energyLevel: String = EnergyLevel.MODERATE.name,
    val activityType: String = PlayActivity.OFF_LEASH_PLAY.label,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedEnergy(): EnergyLevel = EnergyLevel.fromRaw(energyLevel)
}

data class NearbyPetCandidate(
    val id: String,
    val ownerId: String,
    val ownerName: String,
    val name: String,
    val breed: String,
    val ageYears: Int,
    val size: PetSize,
    val energyLevel: EnergyLevel,
    val activities: List<String>,
    val favoredPlayStyles: List<String> = emptyList(),
    val birthDate: String? = null,
    val bio: String,
    val vaccineVerified: Boolean,
    val spayedNeutered: Boolean,
    val leashFriendly: Boolean,
    val latitude: Double,
    val longitude: Double,
    val neighborhood: String,
    val avatarKey: String,
    val distanceKm: Double,
    val compatibilityScore: Int,
    val isLocalStarter: Boolean = false,
    val preLikedUser: Boolean = false,
    val photoUri: String? = null,
    val photoData: String? = null,
    val vaccinationDocProvided: Boolean = false,
    val vaccinationDocName: String? = null,
    val vaccinationDocUri: String? = null,
    val payLink: String? = null
) {
    fun hasVerifiedDocs(): Boolean =
        vaccineVerified && (vaccinationDocProvided || !vaccinationDocName.isNullOrBlank())
}

data class DogPark(
    val id: String,
    val name: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val distanceKm: Double,
    val fenced: Boolean,
    val hasSmallDogArea: Boolean,
    val hasWaterStation: Boolean,
    val hasEveningLights: Boolean,
    val safetyRating: String,
    val parkSummary: String
)

data class SafetyChecklistItem(
    val id: String,
    val title: String,
    val description: String,
    val recommended: Boolean = true
)

object SafetyFirstProtocol {
    val items: List<SafetyChecklistItem> = listOf(
        SafetyChecklistItem(
            id = "neutral_ground",
            title = "Neutral, public fenced park",
            description = "Meet in an open, visible area with double-gated fencing rather than private yards."
        ),
        SafetyChecklistItem(
            id = "vaccine_check",
            title = "Confirm current vaccinations",
            description = "Both dogs are up to date on Rabies, DHPP, and Bordetella."
        ),
        SafetyChecklistItem(
            id = "parallel_walk",
            title = "5-minute parallel leash walk",
            description = "Walk side-by-side at a comfortable distance before any nose-to-nose greeting."
        ),
        SafetyChecklistItem(
            id = "loose_leashes",
            title = "3-second loose-leash greeting",
            description = "Avoid tight leash tension; pause after 3 seconds if either pup looks stiff."
        ),
        SafetyChecklistItem(
            id = "share_plan",
            title = "Share meetup details with a friend",
            description = "Let someone know the park name, time window, and who you're meeting."
        ),
        SafetyChecklistItem(
            id = "bring_essentials",
            title = "Pack water, bowl & waste bags",
            description = "Bring fresh water and keep toys tucked away during first introductions."
        )
    )
}

object PetAvatarCatalog {
    val keys = listOf(
        "img_pet_golden",
        "img_pet_corgi",
        "img_pet_aussie",
        "img_pet_frenchie",
        "img_pet_husky"
    )

    fun drawableForKey(key: String): Int = when (key) {
        "img_pet_corgi" -> R.drawable.img_pet_corgi
        "img_pet_aussie" -> R.drawable.img_pet_aussie
        "img_pet_frenchie" -> R.drawable.img_pet_frenchie
        "img_pet_husky" -> R.drawable.img_pet_husky
        else -> R.drawable.img_pet_golden
    }
}

data class DiscoveryFilters(
    val maxDistanceKm: Float = 10f,
    val selectedActivities: Set<String> = emptySet(),
    val selectedSizes: Set<PetSize> = emptySet(),
    val selectedEnergies: Set<EnergyLevel> = emptySet(),
    val vaccineVerifiedOnly: Boolean = false,
    val ageFilterEnabled: Boolean = false,
    val minAgeYears: Int = 0,
    val maxAgeYears: Int = 4
) {
    val activeFilterCount: Int
        get() = selectedActivities.size +
            selectedSizes.size +
            selectedEnergies.size +
            (if (vaccineVerifiedOnly) 1 else 0) +
            (if (ageFilterEnabled) 1 else 0) +
            (if (maxDistanceKm != 10f) 1 else 0)
}

data class RecommendationContextSummary(
    val hasOwnerPetProfile: Boolean = false,
    val petName: String? = null,
    val targetEnergy: EnergyLevel = EnergyLevel.MODERATE,
    val preferredActivities: List<String> = emptyList(),
    val basedOnActivityLogs: Boolean = false,
    val topLoggedActivity: String? = null
)

data class RecommendedPetMatch(
    val candidate: NearbyPetCandidate,
    val matchScore: Int,
    val primaryReason: String,
    val matchHighlights: List<String>,
    val fromLiveFirestore: Boolean
)

data class RecommendationFeed(
    val summary: RecommendationContextSummary = RecommendationContextSummary(),
    val items: List<RecommendedPetMatch> = emptyList()
)

@Keep
@IgnoreExtraProperties
data class ChatMeetupProposal(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val participantUids: List<String> = emptyList(),
    val proposerId: String = "",
    val proposerName: String = "",
    val parkId: String = "",
    val parkName: String = "",
    val parkAddress: String = "",
    val parkLat: Double = 0.0,
    val parkLng: Double = 0.0,
    val scheduledAtMillis: Long = 0L,
    val activity: String = PlayActivity.OFF_LEASH_PLAY.label,
    val status: String = "pending", // "pending", "confirmed", "declined"
    val confirmedByUid: String? = null,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class GeminiCompatibilityInsight(
    val targetPetId: String = "",
    val score: Int = 88,
    val headline: String = "",
    val summary: String = "",
    val matchedTraits: List<String> = emptyList(),
    val meetupTip: String = ""
)

data class BreedMatchRecommendation(
    val breedName: String = "",
    val compatibilityScore: Int = 92,
    val complementaryReason: String = "",
    val sharedPlayStyles: List<String> = emptyList(),
    val idealParkSetting: String = "",
    val introductionTip: String = ""
)

data class BreedSuggestionAnalysis(
    val petName: String = "",
    val analyzedEnergy: String = "",
    val analyzedPlayStyleSummary: String = "",
    val recommendations: List<BreedMatchRecommendation> = emptyList()
)

@Keep
@IgnoreExtraProperties
data class WalkPoint(
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val timestampMillis: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class PetWalkLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val petId: String = "",
    val petName: String = "",
    val dateKey: String = "",
    val startedAtMillis: Long = 0L,
    val endedAtMillis: Long = 0L,
    val durationSeconds: Long = 0L,
    val distanceMeters: Double = 0.0,
    val routePoints: List<WalkPoint> = emptyList(),
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)


