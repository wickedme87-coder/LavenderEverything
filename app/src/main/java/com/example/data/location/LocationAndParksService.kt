package com.example.data.location

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Looper
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.example.data.model.DogPark
import com.example.data.model.EnergyLevel
import com.example.data.model.NearbyPetCandidate
import com.example.data.model.PetSize
import com.example.data.model.PlayActivity
import com.example.data.model.WalkPoint
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

enum class LocationPermissionLevel {
    NONE,
    APPROXIMATE,
    PRECISE
}

data class GeoPoint(
    val latitude: Double,
    val longitude: Double,
    val neighborhoodLabel: String = "Mission Dolores",
    val isLiveGps: Boolean = false,
    val hasPreciseLocation: Boolean = false
)

object LocationAndParksService {
    val DEFAULT_POINT = GeoPoint(
        latitude = 37.7685,
        longitude = -122.4216,
        neighborhoodLabel = "Mission Dolores",
        isLiveGps = false,
        hasPreciseLocation = false
    )

    fun hasCoarseLocationPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasFineLocationPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasAnyLocationPermission(context: Context): Boolean =
        hasFineLocationPermission(context) || hasCoarseLocationPermission(context)

    fun getLocationPermissionLevel(context: Context): LocationPermissionLevel {
        return when {
            hasFineLocationPermission(context) -> LocationPermissionLevel.PRECISE
            hasCoarseLocationPermission(context) -> LocationPermissionLevel.APPROXIMATE
            else -> LocationPermissionLevel.NONE
        }
    }

    fun openAppLocationSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    @SuppressLint("MissingPermission")
    suspend fun resolveCurrentLocation(context: Context): GeoPoint {
        if (!hasAnyLocationPermission(context)) {
            return DEFAULT_POINT
        }
        val isPrecise = hasFineLocationPermission(context)
        return try {
            val client = LocationServices.getFusedLocationProviderClient(context)
            val priority = if (isPrecise) {
                Priority.PRIORITY_HIGH_ACCURACY
            } else {
                Priority.PRIORITY_BALANCED_POWER_ACCURACY
            }
            val lastLoc = client.lastLocation.await()
                ?: client.getCurrentLocation(priority, null).await()
            if (lastLoc != null) {
                GeoPoint(
                    latitude = lastLoc.latitude,
                    longitude = lastLoc.longitude,
                    neighborhoodLabel = if (isPrecise) "Your Neighborhood" else "Approximate Area",
                    isLiveGps = true,
                    hasPreciseLocation = isPrecise
                )
            } else {
                DEFAULT_POINT.copy(hasPreciseLocation = isPrecise)
            }
        } catch (_: Exception) {
            DEFAULT_POINT.copy(hasPreciseLocation = isPrecise)
        }
    }

    @SuppressLint("MissingPermission")
    fun observeWalkLocationUpdates(context: Context): Flow<WalkPoint> = callbackFlow {
        if (!hasAnyLocationPermission(context)) {
            close()
            return@callbackFlow
        }

        val client = LocationServices.getFusedLocationProviderClient(context)
        val priority = if (hasFineLocationPermission(context)) {
            Priority.PRIORITY_HIGH_ACCURACY
        } else {
            Priority.PRIORITY_BALANCED_POWER_ACCURACY
        }

        val request = LocationRequest.Builder(priority, 3000L)
            .setMinUpdateIntervalMillis(1500L)
            .setMinUpdateDistanceMeters(3f)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                for (location in result.locations) {
                    trySend(
                        WalkPoint(
                            lat = location.latitude,
                            lng = location.longitude,
                            timestampMillis = System.currentTimeMillis()
                        )
                    )
                }
            }
        }

        try {
            client.lastLocation.addOnSuccessListener { lastLoc ->
                if (lastLoc != null) {
                    trySend(
                        WalkPoint(
                            lat = lastLoc.latitude,
                            lng = lastLoc.longitude,
                            timestampMillis = System.currentTimeMillis()
                        )
                    )
                }
            }
            client.requestLocationUpdates(request, callback, Looper.getMainLooper())
        } catch (se: SecurityException) {
            close(se)
            return@callbackFlow
        } catch (e: Exception) {
            close(e)
            return@callbackFlow
        }

        awaitClose {
            client.removeLocationUpdates(callback)
        }
    }

    fun exactDistanceMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val r = 6371000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLng / 2) * sin(dLng / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }

    fun distanceKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        return ((exactDistanceMeters(lat1, lng1, lat2, lng2) / 1000.0) * 10.0).roundToInt() / 10.0
    }

    fun getNearbyParks(center: GeoPoint): List<DogPark> {
        val raw = listOf(
            RawParkSpec(
                id = "park_dolores_meadow",
                name = "Sunlit Meadow Dog Park",
                address = "South Lawn • Double-gated fenced play area",
                dLat = 0.0042,
                dLng = -0.0054,
                fenced = true,
                hasSmallDogArea = true,
                hasWaterStation = true,
                hasEveningLights = true,
                safetyRating = "4.9 ★ Safe & Fenced",
                parkSummary = "Wide grassy lawn with separate small-dog enclosure, shaded benches, and fresh water bowls."
            ),
            RawParkSpec(
                id = "park_duboce_grove",
                name = "Oak Grove Off-Leash Commons",
                address = "North Trailhead • Shaded pine canopy",
                dLat = -0.0065,
                dLng = 0.0068,
                fenced = true,
                hasSmallDogArea = false,
                hasWaterStation = true,
                hasEveningLights = true,
                safetyRating = "4.8 ★ Community Favorite",
                parkSummary = "Friendly neighborhood hub with wide walking loops for easy 5-minute parallel leash greetings."
            ),
            RawParkSpec(
                id = "park_willow_creek",
                name = "Willow Creek Trail & Lawn",
                address = "Creekside Path • Perimeter trail & open field",
                dLat = 0.0115,
                dLng = 0.0102,
                fenced = false,
                hasSmallDogArea = false,
                hasWaterStation = true,
                hasEveningLights = false,
                safetyRating = "4.6 ★ Leash Trail",
                parkSummary = "Calm paved and mulch path ideal for gentle parallel walks and sniffari playdates."
            ),
            RawParkSpec(
                id = "park_clover_courtyard",
                name = "Clover Pup Courtyard & Cafe",
                address = "Cedar Ave • Patio seating & agility turf",
                dLat = -0.0148,
                dLng = -0.0124,
                fenced = true,
                hasSmallDogArea = true,
                hasWaterStation = true,
                hasEveningLights = true,
                safetyRating = "4.9 ★ Cafe & Turf",
                parkSummary = "Clean turf courtyard right next to a dog-friendly espresso bar for puppuccino meetups."
            ),
            RawParkSpec(
                id = "park_hillcrest_lookout",
                name = "Hillcrest Ridge Dog Run",
                address = "Summit Rd • Enclosed hillside run",
                dLat = 0.0265,
                dLng = -0.0210,
                fenced = true,
                hasSmallDogArea = true,
                hasWaterStation = true,
                hasEveningLights = true,
                safetyRating = "4.8 ★ Scenic & Gated",
                parkSummary = "High-visibility fenced hillside run great for fetch sessions and energetic zoomies."
            ),
            RawParkSpec(
                id = "park_harbor_green",
                name = "Bayside Breeze Dog Meadow",
                address = "Marina Blvd • Spacious agility & fetch field",
                dLat = -0.0390,
                dLng = 0.0340,
                fenced = true,
                hasSmallDogArea = true,
                hasWaterStation = true,
                hasEveningLights = false,
                safetyRating = "4.7 ★ Wide Open Lawn",
                parkSummary = "Expansive green meadow with agility weave poles and plenty of space for gentle introductions."
            )
        )
        return raw.map { spec ->
            val lat = center.latitude + spec.dLat
            val lng = center.longitude + spec.dLng
            DogPark(
                id = spec.id,
                name = spec.name,
                address = spec.address,
                latitude = lat,
                longitude = lng,
                distanceKm = distanceKm(center.latitude, center.longitude, lat, lng),
                fenced = spec.fenced,
                hasSmallDogArea = spec.hasSmallDogArea,
                hasWaterStation = spec.hasWaterStation,
                hasEveningLights = spec.hasEveningLights,
                safetyRating = spec.safetyRating,
                parkSummary = spec.parkSummary
            )
        }.sortedBy { it.distanceKm }
    }

    fun getCommunityStarterPets(center: GeoPoint): List<NearbyPetCandidate> {
        val specs = listOf(
            RawPetSpec(
                id = "community_waffles",
                ownerName = "Maya R.",
                name = "Waffles",
                breed = "Pembroke Welsh Corgi",
                ageYears = 2,
                size = PetSize.SMALL,
                energyLevel = EnergyLevel.MODERATE,
                activities = listOf(PlayActivity.PUPPUCCINO.label, PlayActivity.GENTLE_SOCIAL.label, PlayActivity.OFF_LEASH_PLAY.label),
                favoredPlayStyles = listOf("Chase", "Gentle Social"),
                birthDate = "2024-11-27",
                bio = "Polite short-legged greeter who loves sunny lawns, puppuccinos, and gentle chase games.",
                dLat = 0.0038,
                dLng = -0.0046,
                neighborhood = "Dolores Heights",
                avatarKey = "img_pet_corgi",
                compatibility = 96,
                preLikedUser = true,
                vaccineVerified = true,
                vaccinationDocName = "Rabies & DHPP Certificate (2026)"
            ),
            RawPetSpec(
                id = "community_barley",
                ownerName = "Liam K.",
                name = "Barley",
                breed = "Golden Retriever",
                ageYears = 3,
                size = PetSize.LARGE,
                energyLevel = EnergyLevel.MODERATE,
                activities = listOf(PlayActivity.FETCH.label, PlayActivity.TRAIL_WALK.label, PlayActivity.OFF_LEASH_PLAY.label),
                favoredPlayStyles = listOf("Fetch", "Tug-of-War"),
                birthDate = "2023-11-14",
                bio = "Carries two tennis balls at once! Certified good boy who waits patiently on parallel walks.",
                dLat = -0.0055,
                dLng = 0.0052,
                neighborhood = "Duboce Triangle",
                avatarKey = "img_pet_golden",
                compatibility = 94,
                preLikedUser = true,
                vaccineVerified = true,
                vaccinationDocName = "Mission Vet Vaccine Card (Rabies, DHPP, Bordetella)"
            ),
            RawPetSpec(
                id = "community_juniper",
                ownerName = "Elena S.",
                name = "Juniper",
                breed = "Australian Shepherd",
                ageYears = 2,
                size = PetSize.MEDIUM,
                energyLevel = EnergyLevel.HIGH_ENERGY,
                activities = listOf(PlayActivity.AGILITY.label, PlayActivity.FETCH.label, PlayActivity.TRAIL_WALK.label),
                favoredPlayStyles = listOf("Chase", "Wrestling"),
                birthDate = "2024-05-18",
                bio = "Agility fan and trail sprinter looking for energetic playmates who love frisbee & zoomies.",
                dLat = 0.0125,
                dLng = 0.0110,
                neighborhood = "Lower Haight",
                avatarKey = "img_pet_aussie",
                compatibility = 91,
                preLikedUser = false,
                vaccineVerified = false,
                vaccinationDocName = null
            ),
            RawPetSpec(
                id = "community_mochi",
                ownerName = "Noah T.",
                name = "Mochi",
                breed = "French Bulldog",
                ageYears = 4,
                size = PetSize.SMALL,
                energyLevel = EnergyLevel.CHILL,
                activities = listOf(PlayActivity.PUPPUCCINO.label, PlayActivity.GENTLE_SOCIAL.label),
                favoredPlayStyles = listOf("Parallel Sniff"),
                birthDate = "2022-11-20",
                bio = "Expert patio sunbather and snack negotiator. Prefers calm 1-on-1 sniff walks and cafe hangs.",
                dLat = -0.0140,
                dLng = -0.0115,
                neighborhood = "Noe Valley",
                avatarKey = "img_pet_frenchie",
                compatibility = 89,
                preLikedUser = true,
                vaccineVerified = true,
                vaccinationDocName = "Noe Pet Clinic Immunization Record"
            ),
            RawPetSpec(
                id = "community_koda",
                ownerName = "Priya M.",
                name = "Koda",
                breed = "Siberian Husky Mix",
                ageYears = 3,
                size = PetSize.LARGE,
                energyLevel = EnergyLevel.HIGH_ENERGY,
                activities = listOf(PlayActivity.TRAIL_WALK.label, PlayActivity.OFF_LEASH_PLAY.label, PlayActivity.AGILITY.label),
                favoredPlayStyles = listOf("Wrestling", "Chase"),
                birthDate = "2023-08-09",
                bio = "Playful, vocal, and super friendly with other medium/large dogs in fenced parks.",
                dLat = 0.0285,
                dLng = -0.0195,
                neighborhood = "Twin Peaks",
                avatarKey = "img_pet_husky",
                compatibility = 87,
                preLikedUser = false,
                vaccineVerified = false,
                vaccinationDocName = null
            ),
            RawPetSpec(
                id = "community_clover",
                ownerName = "Hannah L.",
                name = "Clover",
                breed = "Mini Aussie",
                ageYears = 1,
                size = PetSize.SMALL,
                energyLevel = EnergyLevel.MODERATE,
                activities = listOf(PlayActivity.OFF_LEASH_PLAY.label, PlayActivity.FETCH.label, PlayActivity.GENTLE_SOCIAL.label),
                favoredPlayStyles = listOf("Keep-Away", "Chase"),
                birthDate = "2025-11-02",
                bio = "Cheerful puppy graduate who loves bow-play invitations and soft grass zoomies.",
                dLat = -0.0450,
                dLng = 0.0390,
                neighborhood = "Mission Bay",
                avatarKey = "img_pet_aussie",
                compatibility = 85,
                preLikedUser = false,
                vaccineVerified = true,
                vaccinationDocName = "Puppy Booster & Rabies Record.pdf"
            ),
            RawPetSpec(
                id = "community_maple",
                ownerName = "Sam D.",
                name = "Maple",
                breed = "Golden Lab Mix",
                ageYears = 5,
                size = PetSize.LARGE,
                energyLevel = EnergyLevel.CHILL,
                activities = listOf(PlayActivity.TRAIL_WALK.label, PlayActivity.GENTLE_SOCIAL.label, PlayActivity.PUPPUCCINO.label),
                favoredPlayStyles = listOf("Parallel Sniff", "Gentle Social"),
                birthDate = "2021-03-12",
                bio = "Calm mentor dog great for nervous first-timers. Loves creekside strolls and polite sniffs.",
                dLat = 0.0780,
                dLng = 0.0620,
                neighborhood = "Presidio Heights",
                avatarKey = "img_pet_golden",
                compatibility = 92,
                preLikedUser = true,
                vaccineVerified = true,
                vaccinationDocName = "Presidio Vet Wellness & Vaccine Cert"
            )
        )
        return specs.map { spec ->
            val lat = center.latitude + spec.dLat
            val lng = center.longitude + spec.dLng
            NearbyPetCandidate(
                id = spec.id,
                ownerId = spec.id,
                ownerName = spec.ownerName,
                name = spec.name,
                breed = spec.breed,
                ageYears = spec.ageYears,
                size = spec.size,
                energyLevel = spec.energyLevel,
                activities = spec.activities,
                favoredPlayStyles = spec.favoredPlayStyles,
                birthDate = spec.birthDate,
                bio = spec.bio,
                vaccineVerified = spec.vaccineVerified,
                spayedNeutered = true,
                leashFriendly = true,
                latitude = lat,
                longitude = lng,
                neighborhood = spec.neighborhood,
                avatarKey = spec.avatarKey,
                distanceKm = distanceKm(center.latitude, center.longitude, lat, lng),
                compatibilityScore = spec.compatibility,
                isLocalStarter = true,
                preLikedUser = spec.preLikedUser,
                vaccinationDocProvided = !spec.vaccinationDocName.isNullOrBlank(),
                vaccinationDocName = spec.vaccinationDocName
            )
        }
    }

    private data class RawParkSpec(
        val id: String,
        val name: String,
        val address: String,
        val dLat: Double,
        val dLng: Double,
        val fenced: Boolean,
        val hasSmallDogArea: Boolean,
        val hasWaterStation: Boolean,
        val hasEveningLights: Boolean,
        val safetyRating: String,
        val parkSummary: String
    )

    private data class RawPetSpec(
        val id: String,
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
        val dLat: Double,
        val dLng: Double,
        val neighborhood: String,
        val avatarKey: String,
        val compatibility: Int,
        val preLikedUser: Boolean,
        val vaccineVerified: Boolean,
        val vaccinationDocName: String?
    )
}
