package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.ChatMessage
import com.example.data.model.ChatMeetupProposal
import com.example.data.model.DiscoveryPet
import com.example.data.model.DogPark
import com.example.data.model.EnergyLevel
import com.example.data.model.MatchRoom
import com.example.data.model.NearbyPetCandidate
import com.example.data.model.ParkMeetup
import com.example.data.model.PetActivityLog
import com.example.data.model.PetMatch
import com.example.data.model.PetProfile
import com.example.data.model.PetSwipe
import com.example.data.model.PetWalkLog
import com.example.data.model.PlayActivity
import com.example.data.model.SavedPet
import com.example.data.model.UserProfile
import com.example.data.model.WalkPoint
import com.example.data.util.PayLinkHelper
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class PawMatesRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    suspend fun ensureUserProfile(displayName: String, neighborhood: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("users").document(uid)
        return try {
            val existing = docRef.get().await()
            val safeName = displayName.trim().ifBlank { "Pet Owner" }.take(60)
            val safeNeighborhood = neighborhood.trim().ifBlank { "Mission Dolores" }.take(80)
            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "neighborhood" to safeNeighborhood,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val docRef = db.collection("users").document(userId)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.GET, docRef.path, userId)
                    throw error
                }
        )
    }

    fun observeMyPets(userId: String): Flow<List<PetProfile>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/pets"
        emitAll(
            db.collection("users").document(userId).collection("pets")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PetProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeSwipes(userId: String): Flow<List<PetSwipe>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/swipes"
        emitAll(
            db.collection("users").document(userId).collection("swipes")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PetSwipe::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeMatches(userId: String): Flow<List<PetMatch>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/matches"
        emitAll(
            db.collection("users").document(userId).collection("matches")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PetMatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeMeetups(userId: String): Flow<List<ParkMeetup>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/meetups"
        emitAll(
            db.collection("users").document(userId).collection("meetups")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ParkMeetup::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeFavorites(userId: String): Flow<List<SavedPet>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/favorites"
        emitAll(
            db.collection("users").document(userId).collection("favorites")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SavedPet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeActivityLogs(userId: String): Flow<List<PetActivityLog>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/activity_logs"
        emitAll(
            db.collection("users").document(userId).collection("activity_logs")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PetActivityLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeWalkLogs(userId: String): Flow<List<PetWalkLog>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/walk_logs"
        emitAll(
            db.collection("users").document(userId).collection("walk_logs")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PetWalkLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeDiscoveryPets(userId: String): Flow<List<DiscoveryPet>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "discovery_pets"
        emitAll(
            db.collection(path)
                .whereEqualTo("discoverable", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(DiscoveryPet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeMatchRooms(userId: String): Flow<List<MatchRoom>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "match_rooms"
        emitAll(
            db.collection(path)
                .whereArrayContains("participantUids", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(MatchRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeMessages(roomId: String, userId: String): Flow<List<ChatMessage>> = flow {
        require(roomId.isNotBlank()) { "Room ID must not be blank" }
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "match_rooms/$roomId/messages"
        emitAll(
            db.collection("match_rooms")
                .document(roomId)
                .collection("messages")
                .whereArrayContains("participantUids", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareBy<ChatMessage>(
                                { it.createdAt?.seconds ?: Long.MAX_VALUE },
                                { it.createdAt?.nanoseconds ?: Int.MAX_VALUE }
                            )
                        )
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeMeetupProposals(roomId: String, userId: String): Flow<List<ChatMeetupProposal>> = flow {
        require(roomId.isNotBlank()) { "Room ID must not be blank" }
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "match_rooms/$roomId/meetup_proposals"
        emitAll(
            db.collection("match_rooms")
                .document(roomId)
                .collection("meetup_proposals")
                .whereArrayContains("participantUids", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ChatMeetupProposal::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<ChatMeetupProposal> { it.createdAt?.seconds ?: Long.MAX_VALUE }
                        )
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun saveMyPet(pet: PetProfile, ownerDisplayName: String): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/pets"
        return try {
            val uid = requireUserId()
            val petId = pet.id.takeIf { it.isNotBlank() } ?: "pet_$uid"
            val petRef = db.collection("users").document(uid).collection("pets").document(petId)
            docPath = petRef.path

            val safeName = pet.name.trim().take(40)
            require(safeName.isNotEmpty()) { "Pet name is required" }
            val safeBreed = pet.breed.trim().take(60)
            require(safeBreed.isNotEmpty()) { "Pet breed is required" }
            val safeAge = pet.resolvedAgeYears().coerceIn(0L, 30L)
            val safeActivities = pet.activities.take(6)
            val safePlayStyles = pet.favoredPlayStyles.take(6)
            val cleanBirthDate = pet.birthDate?.takeIf { it.matches(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")) }
            val safeBio = pet.bio.trim().take(240)
            val safeNeighborhood = pet.neighborhood.trim().ifBlank { "Mission Dolores" }.take(80)
            val safeAvatar = pet.avatarKey.ifBlank { "img_pet_golden" }.take(60)

            val cleanPhotoUri = pet.photoUri?.takeIf { it.isNotBlank() }?.take(500)
            val cleanPhotoData = pet.photoData?.takeIf { it.isNotBlank() }?.take(150_000)
            val cleanDocName = pet.vaccinationDocName?.trim()?.takeIf { it.isNotEmpty() }?.take(120)
            val cleanDocUri = pet.vaccinationDocUri?.trim()?.takeIf { it.isNotEmpty() }?.take(500)
            val hasDocProvided = pet.vaccinationDocProvided || cleanDocName != null
            val cleanPayLink = PayLinkHelper.normalizePayLink(pet.payLink)

            val exists = petRef.get().await().exists()
            if (!exists) {
                val createPayload = mapOf(
                    "userId" to uid,
                    "name" to safeName,
                    "breed" to safeBreed,
                    "age" to safeAge,
                    "ageYears" to safeAge,
                    "size" to pet.size,
                    "energyLevel" to pet.energyLevel,
                    "activities" to safeActivities,
                    "favoredPlayStyles" to safePlayStyles,
                    "birthDate" to cleanBirthDate,
                    "bio" to safeBio,
                    "vaccineVerified" to pet.vaccineVerified,
                    "spayedNeutered" to pet.spayedNeutered,
                    "leashFriendly" to pet.leashFriendly,
                    "latitude" to pet.latitude.coerceIn(-90.0, 90.0),
                    "longitude" to pet.longitude.coerceIn(-180.0, 180.0),
                    "neighborhood" to safeNeighborhood,
                    "avatarKey" to safeAvatar,
                    "photoUri" to cleanPhotoUri,
                    "photoData" to cleanPhotoData,
                    "vaccinationDocProvided" to hasDocProvided,
                    "vaccinationDocName" to cleanDocName,
                    "vaccinationDocUri" to cleanDocUri,
                    "discoverable" to pet.discoverable,
                    "payLink" to cleanPayLink,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                petRef.set(createPayload).await()
            } else {
                val updatePayload = mutableMapOf<String, Any>(
                    "name" to safeName,
                    "breed" to safeBreed,
                    "age" to safeAge,
                    "ageYears" to safeAge,
                    "size" to pet.size,
                    "energyLevel" to pet.energyLevel,
                    "activities" to safeActivities,
                    "favoredPlayStyles" to safePlayStyles,
                    "birthDate" to (cleanBirthDate ?: FieldValue.delete()),
                    "bio" to safeBio,
                    "vaccineVerified" to pet.vaccineVerified,
                    "spayedNeutered" to pet.spayedNeutered,
                    "leashFriendly" to pet.leashFriendly,
                    "latitude" to pet.latitude.coerceIn(-90.0, 90.0),
                    "longitude" to pet.longitude.coerceIn(-180.0, 180.0),
                    "neighborhood" to safeNeighborhood,
                    "avatarKey" to safeAvatar,
                    "photoUri" to (cleanPhotoUri ?: FieldValue.delete()),
                    "photoData" to (cleanPhotoData ?: FieldValue.delete()),
                    "vaccinationDocProvided" to hasDocProvided,
                    "vaccinationDocName" to (cleanDocName ?: FieldValue.delete()),
                    "vaccinationDocUri" to (cleanDocUri ?: FieldValue.delete()),
                    "discoverable" to pet.discoverable,
                    "payLink" to (cleanPayLink ?: FieldValue.delete()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                petRef.update(updatePayload).await()
            }

            // Sync non-PII public discovery card
            val discoveryRef = db.collection("discovery_pets").document(petId)
            docPath = discoveryRef.path
            val discoveryExists = discoveryRef.get().await().exists()
            val safeOwnerName = ownerDisplayName.trim().ifBlank { "Neighbor" }.take(60)
            if (!discoveryExists) {
                val discoveryPayload = mapOf(
                    "ownerId" to uid,
                    "ownerName" to safeOwnerName,
                    "name" to safeName,
                    "breed" to safeBreed,
                    "age" to safeAge,
                    "ageYears" to safeAge,
                    "size" to pet.size,
                    "energyLevel" to pet.energyLevel,
                    "activities" to safeActivities,
                    "favoredPlayStyles" to safePlayStyles,
                    "birthDate" to cleanBirthDate,
                    "bio" to safeBio,
                    "vaccineVerified" to pet.vaccineVerified,
                    "spayedNeutered" to pet.spayedNeutered,
                    "leashFriendly" to pet.leashFriendly,
                    "latitude" to pet.latitude.coerceIn(-90.0, 90.0),
                    "longitude" to pet.longitude.coerceIn(-180.0, 180.0),
                    "neighborhood" to safeNeighborhood,
                    "avatarKey" to safeAvatar,
                    "photoUri" to cleanPhotoUri,
                    "photoData" to cleanPhotoData,
                    "vaccinationDocProvided" to hasDocProvided,
                    "vaccinationDocName" to cleanDocName,
                    "vaccinationDocUri" to cleanDocUri,
                    "discoverable" to pet.discoverable,
                    "payLink" to cleanPayLink,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                discoveryRef.set(discoveryPayload).await()
            } else {
                val discoveryUpdate = mapOf(
                    "ownerName" to safeOwnerName,
                    "name" to safeName,
                    "breed" to safeBreed,
                    "age" to safeAge,
                    "ageYears" to safeAge,
                    "size" to pet.size,
                    "energyLevel" to pet.energyLevel,
                    "activities" to safeActivities,
                    "favoredPlayStyles" to safePlayStyles,
                    "birthDate" to (cleanBirthDate ?: FieldValue.delete()),
                    "bio" to safeBio,
                    "vaccineVerified" to pet.vaccineVerified,
                    "spayedNeutered" to pet.spayedNeutered,
                    "leashFriendly" to pet.leashFriendly,
                    "latitude" to pet.latitude.coerceIn(-90.0, 90.0),
                    "longitude" to pet.longitude.coerceIn(-180.0, 180.0),
                    "neighborhood" to safeNeighborhood,
                    "avatarKey" to safeAvatar,
                    "photoUri" to (cleanPhotoUri ?: FieldValue.delete()),
                    "photoData" to (cleanPhotoData ?: FieldValue.delete()),
                    "vaccinationDocProvided" to hasDocProvided,
                    "vaccinationDocName" to (cleanDocName ?: FieldValue.delete()),
                    "vaccinationDocUri" to (cleanDocUri ?: FieldValue.delete()),
                    "discoverable" to pet.discoverable,
                    "payLink" to (cleanPayLink ?: FieldValue.delete()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                discoveryRef.update(discoveryUpdate).await()
            }

            Result.success(petId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePetPhoto(
        petId: String,
        photoUri: String?,
        photoData: String?
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/pets/$petId"
        return try {
            val uid = requireUserId()
            require(petId.isNotBlank()) { "Pet ID is required to link photo" }
            val petRef = db.collection("users").document(uid).collection("pets").document(petId)
            docPath = petRef.path
            val cleanPhotoUri = photoUri?.takeIf { it.isNotBlank() }?.take(500)
            val cleanPhotoData = photoData?.takeIf { it.isNotBlank() }?.take(150_000)
            val updateFields = mapOf<String, Any>(
                "photoUri" to (cleanPhotoUri ?: FieldValue.delete()),
                "photoData" to (cleanPhotoData ?: FieldValue.delete()),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            petRef.update(updateFields).await()

            val discoveryRef = db.collection("discovery_pets").document(petId)
            docPath = discoveryRef.path
            if (discoveryRef.get().await().exists()) {
                discoveryRef.update(updateFields).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateVaccinationRecord(
        petId: String,
        docProvided: Boolean,
        docName: String?,
        docUri: String?,
        vaccineVerified: Boolean
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/pets/$petId"
        return try {
            val uid = requireUserId()
            require(petId.isNotBlank()) { "Pet ID is required to update vaccination record" }
            val petRef = db.collection("users").document(uid).collection("pets").document(petId)
            docPath = petRef.path
            val cleanDocName = docName?.trim()?.takeIf { it.isNotEmpty() }?.take(120)
            val cleanDocUri = docUri?.trim()?.takeIf { it.isNotEmpty() }?.take(500)
            val updateFields = mapOf<String, Any>(
                "vaccineVerified" to vaccineVerified,
                "vaccinationDocProvided" to docProvided,
                "vaccinationDocName" to (cleanDocName ?: FieldValue.delete()),
                "vaccinationDocUri" to (cleanDocUri ?: FieldValue.delete()),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            petRef.update(updateFields).await()

            val discoveryRef = db.collection("discovery_pets").document(petId)
            docPath = discoveryRef.path
            if (discoveryRef.get().await().exists()) {
                discoveryRef.update(updateFields).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateUserPayLink(rawPayLink: String?): Result<String?> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val trimmed = rawPayLink?.trim().orEmpty()
            val normalized = if (trimmed.isEmpty()) {
                null
            } else {
                PayLinkHelper.normalizePayLink(trimmed)
                    ?: return Result.failure(
                        IllegalArgumentException("Enter a valid HTTPS pay link (for example https://paypal.me/yourname).")
                    )
            }

            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            val userSnap = userRef.get().await()
            if (userSnap.exists()) {
                userRef.update(
                    mapOf(
                        "payLink" to (normalized ?: FieldValue.delete()),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to (auth.currentUser?.displayName?.trim()?.ifBlank { "Pet Owner" }?.take(60) ?: "Pet Owner"),
                    "neighborhood" to "Mission Dolores",
                    "payLink" to normalized,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                userRef.set(payload).await()
            }

            val userPets = db.collection("users").document(uid).collection("pets").get().await()
            for (petDoc in userPets.documents) {
                docPath = petDoc.reference.path
                petDoc.reference.update(
                    mapOf(
                        "payLink" to (normalized ?: FieldValue.delete()),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                val discoveryRef = db.collection("discovery_pets").document(petDoc.id)
                if (discoveryRef.get().await().exists()) {
                    discoveryRef.update(
                        mapOf(
                            "payLink" to (normalized ?: FieldValue.delete()),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            Result.success(normalized)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMyPet(petId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/pets/$petId"
        return try {
            val uid = requireUserId()
            val safePetId = petId.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
            require(safePetId.isNotBlank()) { "Pet ID is required" }

            val petRef = db.collection("users").document(uid).collection("pets").document(safePetId)
            docPath = petRef.path
            petRef.delete().await()

            val discoveryRef = db.collection("discovery_pets").document(safePetId)
            docPath = discoveryRef.path
            val discoverySnap = discoveryRef.get().await()
            if (discoverySnap.exists() && discoverySnap.getString("ownerId") == uid) {
                discoveryRef.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordSwipeAndMaybeMatch(
        candidate: NearbyPetCandidate,
        action: String,
        myPet: PetProfile?,
        myDisplayName: String
    ): Result<MatchRoom?> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/swipes/${candidate.id}"
        return try {
            val uid = requireUserId()
            require(action in listOf("like", "pass", "super_paw")) { "Invalid swipe action" }
            val safeTargetId = candidate.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
            val swipeRef = db.collection("users").document(uid).collection("swipes").document(safeTargetId)
            docPath = swipeRef.path

            val swipePayload = mapOf(
                "userId" to uid,
                "targetPetId" to safeTargetId,
                "targetPetName" to candidate.name.take(40),
                "action" to action,
                "createdAt" to FieldValue.serverTimestamp()
            )
            swipeRef.set(swipePayload).await()

            if (action == "pass") {
                return Result.success(null)
            }

            // Compute deterministic MatchRoom ID
            val safeOtherOwnerId = candidate.ownerId
                .ifBlank { safeTargetId }
                .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                .take(56)
            val isRealOtherUser = !candidate.isLocalStarter && safeOtherOwnerId != uid
            val roomId = if (isRealOtherUser) {
                val pair = listOf(uid.take(56), safeOtherOwnerId).sorted()
                "room_${pair[0]}_${pair[1]}".take(128)
            } else {
                "room_${uid.take(56)}_${safeTargetId.take(56)}".take(128)
            }

            val roomRef = db.collection("match_rooms").document(roomId)
            docPath = roomRef.path
            val existingRoomSnap = roomRef.get().await()

            val myPetId = myPet?.id?.takeIf { it.isNotBlank() } ?: "pet_$uid"
            val myPetName = myPet?.name?.trim()?.takeIf { it.isNotEmpty() }?.take(40) ?: "My Pup"
            val myOwnerName = myDisplayName.trim().ifBlank { "Pet Owner" }.take(60)
            val myAvatarKey = myPet?.avatarKey?.ifBlank { "img_pet_golden" }?.take(60) ?: "img_pet_golden"

            val noteText = if (action == "super_paw") {
                "Sent a Super Paw! Ready for a safe park playdate."
            } else {
                "Liked ${candidate.name} for a ${candidate.activities.firstOrNull() ?: "park playdate"}!"
            }

            if (!existingRoomSnap.exists()) {
                val participantUids: List<String>
                val confirmedByUids: List<String>
                val isMutual: Boolean
                val roomStatus: String
                val initialMessage: String

                if (isRealOtherUser) {
                    participantUids = listOf(uid, safeOtherOwnerId)
                    confirmedByUids = listOf(uid)
                    isMutual = false
                    roomStatus = "pending"
                    initialMessage = "Playdate request sent! Waiting for ${candidate.ownerName.ifBlank { "owner" }} to confirm."
                } else if (candidate.preLikedUser) {
                    // Community neighbor already liked you back — mutual match unlocks chat immediately
                    participantUids = listOf(uid)
                    confirmedByUids = listOf(uid)
                    isMutual = true
                    roomStatus = "confirmed"
                    initialMessage = "Mutual PawMatch! Say hello to ${candidate.ownerName.ifBlank { "Neighbor" }}."
                } else {
                    // Pending confirmation from community neighbor
                    participantUids = listOf(uid, safeTargetId)
                    confirmedByUids = listOf(uid)
                    isMutual = false
                    roomStatus = "pending"
                    initialMessage = "Playdate request sent to ${candidate.name}. Awaiting mutual confirmation."
                }

                val roomPayload = mapOf(
                    "participantUids" to participantUids,
                    "confirmedByUids" to confirmedByUids,
                    "mutualConfirmed" to isMutual,
                    "status" to roomStatus,
                    "petAId" to myPetId.take(128),
                    "petAName" to myPetName,
                    "petAOwnerId" to uid.take(128),
                    "petAOwnerName" to myOwnerName,
                    "petAAvatarKey" to myAvatarKey,
                    "petAVerified" to (myPet?.hasVerifiedDocs() == true),
                    "petBId" to safeTargetId.take(128),
                    "petBName" to candidate.name.take(40),
                    "petBOwnerId" to safeOtherOwnerId.take(128),
                    "petBOwnerName" to candidate.ownerName.ifBlank { "Neighbor" }.take(60),
                    "petBAvatarKey" to candidate.avatarKey.ifBlank { "img_pet_corgi" }.take(60),
                    "petBVerified" to candidate.hasVerifiedDocs(),
                    "breed" to candidate.breed.take(60),
                    "neighborhood" to candidate.neighborhood.take(80),
                    "activities" to candidate.activities.take(6),
                    "compatibilityScore" to candidate.compatibilityScore.toLong().coerceIn(0L, 100L),
                    "lastMessage" to initialMessage.take(300),
                    "petAPayLink" to PayLinkHelper.normalizePayLink(myPet?.payLink),
                    "petBPayLink" to PayLinkHelper.normalizePayLink(candidate.payLink),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                roomRef.set(roomPayload).await()
            } else {
                val existingRoom = existingRoomSnap.toObject(
                    MatchRoom::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                if (existingRoom != null && !existingRoom.mutualConfirmed && uid !in existingRoom.confirmedByUids) {
                    val updatedConfirmed = (existingRoom.confirmedByUids + uid).distinct()
                    val isMutual = updatedConfirmed.size == existingRoom.participantUids.size
                    roomRef.update(
                        mapOf(
                            "confirmedByUids" to updatedConfirmed,
                            "mutualConfirmed" to isMutual,
                            "status" to if (isMutual) "confirmed" else "pending",
                            "lastMessage" to "Mutual PawMatch confirmed! Chat is now open.",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            // Maintain personal match summary document for backward compatibility & schedule lookup
            val matchId = "match_$safeTargetId"
            val matchRef = db.collection("users").document(uid).collection("matches").document(matchId)
            docPath = matchRef.path
            val existingMatch = matchRef.get().await()
            if (!existingMatch.exists()) {
                val matchPayload = mapOf(
                    "userId" to uid,
                    "otherPetId" to safeTargetId,
                    "otherPetName" to candidate.name.take(40),
                    "otherPetBreed" to candidate.breed.take(60),
                    "otherOwnerName" to candidate.ownerName.ifBlank { "Neighbor" }.take(60),
                    "avatarKey" to candidate.avatarKey.take(60),
                    "neighborhood" to candidate.neighborhood.take(80),
                    "activities" to candidate.activities.take(6),
                    "compatibilityScore" to candidate.compatibilityScore.toLong().coerceIn(0L, 100L),
                    "status" to "matched",
                    "lastNote" to noteText.take(200),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                matchRef.set(matchPayload).await()
            } else {
                matchRef.update(
                    mapOf(
                        "lastNote" to noteText.take(200),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val createdRoom = roomRef.get().await()
                .toObject(MatchRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            Result.success(createdRoom)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun confirmMutualMatch(roomId: String): Result<Unit> {
        var docPath = "match_rooms/$roomId"
        return try {
            val uid = requireUserId()
            require(roomId.isNotBlank()) { "Room ID cannot be blank" }
            val roomRef = db.collection("match_rooms").document(roomId)
            docPath = roomRef.path
            val snap = roomRef.get().await()
            val room = snap.toObject(MatchRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Match room not found"))

            if (room.mutualConfirmed) {
                return Result.success(Unit)
            }
            if (uid !in room.participantUids || uid in room.confirmedByUids) {
                return Result.failure(IllegalStateException("Awaiting the other owner's confirmation"))
            }

            val updatedConfirmed = (room.confirmedByUids + uid).distinct()
            val isMutual = updatedConfirmed.size == room.participantUids.size
            roomRef.update(
                mapOf(
                    "confirmedByUids" to updatedConfirmed,
                    "mutualConfirmed" to isMutual,
                    "status" to if (isMutual) "confirmed" else "pending",
                    "lastMessage" to if (isMutual) "Mutual PawMatch confirmed! Say hello." else (room.lastMessage ?: "Confirmed"),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun sendMessage(
        room: MatchRoom,
        text: String,
        senderName: String,
        messageType: String = "text",
        parkName: String? = null
    ): Result<Unit> {
        var docPath = "match_rooms/${room.id}/messages"
        return try {
            val uid = requireUserId()
            require(room.id.isNotBlank()) { "Match room ID is missing" }
            require(room.mutualConfirmed) { "Chat opens once both pet owners confirm the match." }
            require(uid in room.participantUids) { "Only matched participants can message in this room." }
            require(messageType in listOf("text", "meetup_invite")) { "Unsupported message type" }

            val cleanText = text.trim().take(500)
            require(cleanText.isNotEmpty()) { "Message cannot be empty" }
            val cleanSenderName = senderName.trim().ifBlank { "Pet Owner" }.take(60)
            val cleanParkName = parkName?.trim()?.takeIf { it.isNotEmpty() }?.take(80)

            val roomRef = db.collection("match_rooms").document(room.id)
            val msgRef = roomRef.collection("messages").document()
            docPath = msgRef.path

            val msgPayload = mapOf(
                "roomId" to room.id,
                "senderId" to uid,
                "senderName" to cleanSenderName,
                "participantUids" to room.participantUids,
                "text" to cleanText,
                "messageType" to messageType,
                "parkName" to cleanParkName,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            msgRef.set(msgPayload).await()

            docPath = roomRef.path
            val roomUpdate = mutableMapOf<String, Any>(
                "lastMessage" to cleanText.take(300),
                "lastSenderId" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (messageType == "meetup_invite") {
                roomUpdate["status"] = "meetup_planned"
            }
            roomRef.update(roomUpdate).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun sendPayLinkMessage(
        room: MatchRoom,
        payLink: String,
        senderName: String,
        note: String = ""
    ): Result<Unit> {
        var docPath = "match_rooms/${room.id}/messages"
        return try {
            val uid = requireUserId()
            require(room.id.isNotBlank()) { "Match room ID is missing" }
            require(room.mutualConfirmed) { "Chat opens once both pet owners confirm the match." }
            require(uid in room.participantUids) { "Only matched participants can message in this room." }
            val safePayLink = PayLinkHelper.normalizePayLink(payLink)
                ?: return Result.failure(IllegalArgumentException("Enter a valid HTTPS pay link."))

            val provider = PayLinkHelper.detectProviderLabel(safePayLink)
            val cleanSenderName = senderName.trim().ifBlank { "Pet Owner" }.take(60)
            val cleanText = note.trim().ifBlank {
                "Shared a $provider link for pet care / meetup split."
            }.take(500)

            val roomRef = db.collection("match_rooms").document(room.id)
            val msgRef = roomRef.collection("messages").document()
            docPath = msgRef.path

            val msgPayload = mapOf(
                "roomId" to room.id,
                "senderId" to uid,
                "senderName" to cleanSenderName,
                "participantUids" to room.participantUids,
                "text" to cleanText,
                "messageType" to "pay_link",
                "payLink" to safePayLink,
                "createdAt" to FieldValue.serverTimestamp()
            )
            msgRef.set(msgPayload).await()

            docPath = roomRef.path
            roomRef.update(
                mapOf(
                    "lastMessage" to "💳 Shared $provider Pay Link".take(300),
                    "lastSenderId" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun proposeChatMeetup(
        room: MatchRoom,
        park: DogPark,
        scheduledAtMillis: Long,
        activity: String,
        notes: String,
        proposerName: String
    ): Result<String> {
        var docPath = "match_rooms/${room.id}/meetup_proposals"
        return try {
            val uid = requireUserId()
            require(room.id.isNotBlank()) { "Match room ID is missing" }
            require(room.mutualConfirmed) { "Chat proposals require mutual match confirmation." }
            require(uid in room.participantUids) { "Only matched participants can propose playdates." }
            require(scheduledAtMillis > 0L) { "Valid date and time are required" }

            val cleanProposerName = proposerName.trim().ifBlank { "Pet Owner" }.take(60)
            val cleanActivity = activity.trim().ifBlank { PlayActivity.OFF_LEASH_PLAY.label }.take(40)
            val cleanNotes = notes.trim().take(240)
            val cleanParkId = park.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128).ifBlank { "park_default" }

            val roomRef = db.collection("match_rooms").document(room.id)
            val propRef = roomRef.collection("meetup_proposals").document()
            docPath = propRef.path

            val payload = mapOf(
                "roomId" to room.id,
                "participantUids" to room.participantUids,
                "proposerId" to uid,
                "proposerName" to cleanProposerName,
                "parkId" to cleanParkId,
                "parkName" to park.name.trim().take(80),
                "parkAddress" to park.address.trim().take(140),
                "parkLat" to park.latitude.coerceIn(-90.0, 90.0),
                "parkLng" to park.longitude.coerceIn(-180.0, 180.0),
                "scheduledAtMillis" to scheduledAtMillis,
                "activity" to cleanActivity,
                "status" to "pending",
                "notes" to cleanNotes.ifBlank { null },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            propRef.set(payload).await()

            // Also post a chat message indicating the meetup proposal
            val msgRef = roomRef.collection("messages").document()
            val msgPayload = mapOf(
                "roomId" to room.id,
                "senderId" to uid,
                "senderName" to cleanProposerName,
                "participantUids" to room.participantUids,
                "text" to "📅 Proposed a playdate at ${park.name} ($cleanActivity)",
                "messageType" to "meetup_invite",
                "parkName" to park.name.trim().take(80),
                "createdAt" to FieldValue.serverTimestamp()
            )
            msgRef.set(msgPayload).await()

            roomRef.update(
                mapOf(
                    "status" to "meetup_planned",
                    "lastMessage" to "📅 Playdate proposed at ${park.name}",
                    "lastSenderId" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(propRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun respondToChatMeetupProposal(
        room: MatchRoom,
        proposal: ChatMeetupProposal,
        accept: Boolean,
        responderName: String
    ): Result<Unit> {
        var docPath = "match_rooms/${room.id}/meetup_proposals/${proposal.id}"
        return try {
            val uid = requireUserId()
            require(proposal.id.isNotBlank()) { "Proposal ID is required" }
            require(uid in room.participantUids) { "Only participants can respond" }
            require(proposal.status == "pending") { "Proposal has already been resolved" }

            val newStatus = if (accept) "confirmed" else "declined"
            val roomRef = db.collection("match_rooms").document(room.id)
            val propRef = roomRef.collection("meetup_proposals").document(proposal.id)
            docPath = propRef.path

            val updatePayload = mutableMapOf<String, Any>(
                "status" to newStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (accept) {
                updatePayload["confirmedByUid"] = uid
            }
            propRef.update(updatePayload).await()

            // Post a notice message in the chat
            val msgRef = roomRef.collection("messages").document()
            val cleanResponder = responderName.trim().ifBlank { "Pet Owner" }.take(60)
            val noticeText = if (accept) {
                "🎉 Playdate confirmed at ${proposal.parkName} by $cleanResponder!"
            } else {
                "Playdate proposal at ${proposal.parkName} was declined."
            }
            val msgPayload = mapOf(
                "roomId" to room.id,
                "senderId" to uid,
                "senderName" to cleanResponder,
                "participantUids" to room.participantUids,
                "text" to noticeText,
                "messageType" to "text",
                "createdAt" to FieldValue.serverTimestamp()
            )
            msgRef.set(msgPayload).await()

            // If accepted, also record the meetup in the user's /users/{uid}/meetups collection so it shows in their Park Meetups screen!
            if (accept) {
                val otherPetName = room.otherPetName(uid)
                val otherOwnerName = room.otherOwnerName(uid)
                val otherAvatar = room.otherAvatarKey(uid)

                val userMeetupRef = db.collection("users").document(uid).collection("meetups").document()
                val meetupPayload = mapOf(
                    "userId" to uid,
                    "matchId" to room.id,
                    "otherPetName" to otherPetName.take(40),
                    "otherOwnerName" to otherOwnerName.take(60),
                    "avatarKey" to otherAvatar.take(60),
                    "parkId" to proposal.parkId.ifBlank { "park_default" }.take(128),
                    "parkName" to proposal.parkName.take(80),
                    "parkAddress" to proposal.parkAddress.take(140),
                    "parkLat" to proposal.parkLat.coerceIn(-90.0, 90.0),
                    "parkLng" to proposal.parkLng.coerceIn(-180.0, 180.0),
                    "scheduledAtMillis" to proposal.scheduledAtMillis,
                    "activity" to proposal.activity.take(40),
                    "status" to "scheduled",
                    "checkedSafetyIds" to listOf("neutral_ground", "loose_leashes"),
                    "notes" to (proposal.notes.take(240).ifBlank { "Playdate organized via in-chat meetup planner" }),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userMeetupRef.set(meetupPayload).await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteChatMessage(roomId: String, messageId: String): Result<Unit> {
        var docPath = "match_rooms/$roomId/messages/$messageId"
        return try {
            val uid = requireUserId()
            require(roomId.isNotBlank()) { "Room ID required" }
            require(messageId.isNotBlank()) { "Message ID required" }
            val msgRef = db.collection("match_rooms").document(roomId).collection("messages").document(messageId)
            docPath = msgRef.path
            msgRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun scheduleParkMeetup(
        match: PetMatch,
        park: DogPark,
        scheduledAtMillis: Long,
        activity: String,
        checkedSafetyIds: List<String>,
        notes: String,
        senderName: String = "Pet Owner"
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/meetups"
        return try {
            val uid = requireUserId()
            require(scheduledAtMillis > 0L) { "Meetup date/time must be selected" }
            val meetupRef = db.collection("users").document(uid).collection("meetups").document()
            docPath = meetupRef.path

            val safeChecklist = checkedSafetyIds.distinct().take(10)
            val safeNotes = notes.trim().take(240)
            val payload = mapOf(
                "userId" to uid,
                "matchId" to match.id.ifBlank { match.otherPetId }.take(128),
                "otherPetName" to match.otherPetName.take(40),
                "otherOwnerName" to match.otherOwnerName.take(60),
                "avatarKey" to match.avatarKey.take(60),
                "parkId" to park.id.take(128),
                "parkName" to park.name.take(80),
                "parkAddress" to park.address.take(140),
                "parkLat" to park.latitude.coerceIn(-90.0, 90.0),
                "parkLng" to park.longitude.coerceIn(-180.0, 180.0),
                "scheduledAtMillis" to scheduledAtMillis,
                "activity" to activity.ifBlank { "Off-Leash Play" }.take(40),
                "status" to "scheduled",
                "checkedSafetyIds" to safeChecklist,
                "notes" to safeNotes,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            meetupRef.set(payload).await()

            // Update user's match card note if present
            val candidateMatchIds = listOfNotNull(
                match.id.takeIf { it.isNotBlank() },
                match.otherPetId.takeIf { it.isNotBlank() }?.let { "match_$it" }
            ).distinct()
            for (candidateMatchId in candidateMatchIds) {
                val matchRef = db.collection("users").document(uid).collection("matches").document(candidateMatchId)
                if (matchRef.get().await().exists()) {
                    matchRef.update(
                        mapOf(
                            "status" to "meetup_planned",
                            "lastNote" to "Meetup at ${park.name}".take(200),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            // Post meetup invite in MatchRoom chat if mutually confirmed
            if (match.id.isNotBlank()) {
                val roomRef = db.collection("match_rooms").document(match.id)
                val roomSnap = runCatching { roomRef.get().await() }.getOrNull()
                val room = roomSnap?.toObject(MatchRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (room != null && room.mutualConfirmed && uid in room.participantUids) {
                    val inviteText = "Proposed a $activity meetup at ${park.name} (${safeChecklist.size}/6 safety checks ready)!"
                    sendMessage(
                        room = room,
                        text = inviteText,
                        senderName = senderName,
                        messageType = "meetup_invite",
                        parkName = park.name
                    )
                }
            }

            Result.success(meetupRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateMeetupChecklist(meetupId: String, checkedSafetyIds: List<String>): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/meetups/$meetupId"
        return try {
            val uid = requireUserId()
            require(meetupId.isNotBlank()) { "Meetup ID cannot be blank" }
            val docRef = db.collection("users").document(uid).collection("meetups").document(meetupId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "checkedSafetyIds" to checkedSafetyIds.distinct().take(10),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateMeetupStatus(meetupId: String, newStatus: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/meetups/$meetupId"
        return try {
            val uid = requireUserId()
            require(meetupId.isNotBlank()) { "Meetup ID cannot be blank" }
            require(newStatus in listOf("scheduled", "completed", "cancelled")) { "Invalid meetup status" }
            val docRef = db.collection("users").document(uid).collection("meetups").document(meetupId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearSwipeHistory(userId: String): Result<Unit> {
        val path = "users/$userId/swipes"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docs = db.collection("users").document(uid).collection("swipes").get().await()
            for (doc in docs.documents) {
                doc.reference.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveFavoritePet(candidate: NearbyPetCandidate): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/favorites/${candidate.id}"
        return try {
            val uid = requireUserId()
            val safePetId = candidate.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
            require(safePetId.isNotBlank()) { "Pet ID is required to bookmark" }
            val favRef = db.collection("users").document(uid).collection("favorites").document(safePetId)
            docPath = favRef.path

            val safeOwnerId = candidate.ownerId
                .ifBlank { safePetId }
                .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                .take(128)
            val cleanPhotoUri = candidate.photoUri?.takeIf { it.isNotBlank() }?.take(500)
            val cleanPhotoData = candidate.photoData?.takeIf { it.isNotBlank() }?.take(150_000)
            val cleanDocName = candidate.vaccinationDocName?.trim()?.takeIf { it.isNotEmpty() }?.take(120)
            val cleanDocUri = candidate.vaccinationDocUri?.trim()?.takeIf { it.isNotEmpty() }?.take(500)

            val payload = mapOf(
                "userId" to uid,
                "petId" to safePetId,
                "ownerId" to safeOwnerId,
                "ownerName" to candidate.ownerName.trim().ifBlank { "Neighbor" }.take(60),
                "name" to candidate.name.trim().ifBlank { "Friend" }.take(40),
                "breed" to candidate.breed.trim().ifBlank { "Friendly Pup" }.take(60),
                "ageYears" to candidate.ageYears.toLong().coerceIn(0L, 30L),
                "size" to candidate.size.name,
                "energyLevel" to candidate.energyLevel.name,
                "activities" to candidate.activities.take(6),
                "favoredPlayStyles" to candidate.favoredPlayStyles.take(6),
                "birthDate" to candidate.birthDate?.trim()?.takeIf { it.isNotBlank() }?.take(10),
                "bio" to candidate.bio.trim().take(240),
                "vaccineVerified" to candidate.vaccineVerified,
                "spayedNeutered" to candidate.spayedNeutered,
                "leashFriendly" to candidate.leashFriendly,
                "latitude" to candidate.latitude.coerceIn(-90.0, 90.0),
                "longitude" to candidate.longitude.coerceIn(-180.0, 180.0),
                "neighborhood" to candidate.neighborhood.trim().ifBlank { "Mission Dolores" }.take(80),
                "avatarKey" to candidate.avatarKey.ifBlank { "img_pet_golden" }.take(60),
                "photoUri" to cleanPhotoUri,
                "photoData" to cleanPhotoData,
                "vaccinationDocProvided" to (candidate.vaccinationDocProvided || cleanDocName != null),
                "vaccinationDocName" to cleanDocName,
                "vaccinationDocUri" to cleanDocUri,
                "compatibilityScore" to candidate.compatibilityScore.toLong().coerceIn(0L, 100L),
                "localStarter" to candidate.isLocalStarter,
                "preLikedUser" to candidate.preLikedUser,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            favRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeFavoritePet(petId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/favorites/$petId"
        return try {
            val uid = requireUserId()
            val safePetId = petId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
            require(safePetId.isNotBlank()) { "Pet ID is required" }
            val favRef = db.collection("users").document(uid).collection("favorites").document(safePetId)
            docPath = favRef.path
            favRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun logPetActivity(
        pet: PetProfile?,
        dateKey: String,
        durationMinutes: Int,
        energyLevel: EnergyLevel,
        activityType: String,
        notes: String
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/activity_logs"
        return try {
            val uid = requireUserId()
            require(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$").matches(dateKey)) { "Invalid activity date" }
            val safeDuration = durationMinutes.coerceIn(1, 300).toLong()
            val safePetId = pet?.id?.takeIf { it.isNotBlank() }?.take(128) ?: "pet_$uid"
            val safePetName = pet?.name?.trim()?.takeIf { it.isNotEmpty() }?.take(40) ?: "My Pup"
            val safeActivity = activityType.trim().ifBlank { "Off-Leash Play" }.take(40)
            val safeNotes = notes.trim().take(200)

            val logRef = db.collection("users").document(uid).collection("activity_logs").document()
            docPath = logRef.path

            val payload = mapOf(
                "userId" to uid,
                "petId" to safePetId,
                "petName" to safePetName,
                "dateKey" to dateKey,
                "durationMinutes" to safeDuration,
                "energyLevel" to energyLevel.name,
                "activityType" to safeActivity,
                "notes" to safeNotes.ifBlank { null },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            logRef.set(payload).await()
            Result.success(logRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteActivityLog(logId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/activity_logs/$logId"
        return try {
            val uid = requireUserId()
            require(logId.isNotBlank()) { "Activity log ID is required" }
            val logRef = db.collection("users").document(uid).collection("activity_logs").document(logId)
            docPath = logRef.path
            logRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveWalkLog(
        pet: PetProfile?,
        dateKey: String,
        startedAtMillis: Long,
        endedAtMillis: Long,
        durationSeconds: Long,
        distanceMeters: Double,
        routePoints: List<WalkPoint>,
        notes: String
    ): Result<PetWalkLog> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/walk_logs"
        return try {
            val uid = requireUserId()
            require(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$").matches(dateKey)) { "Invalid walk date" }
            require(routePoints.isNotEmpty()) { "At least one GPS location point is required" }

            val safePetId = (pet?.id?.takeIf { it.isNotBlank() } ?: "pet_$uid")
                .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                .take(128)
            val safePetName = pet?.name?.trim()?.takeIf { it.isNotEmpty() }?.take(40) ?: "My Pup"
            val safeStart = startedAtMillis.coerceAtLeast(1L)
            val safeEnd = endedAtMillis.coerceAtLeast(safeStart)
            val safeDuration = durationSeconds.coerceIn(1L, 43_200L)
            val safeDistance = distanceMeters.coerceIn(0.0, 200_000.0)
            val safeNotes = notes.trim().take(200)
            val sampledPoints = downsampleWalkPoints(routePoints, maxPoints = 250)
                .map { pt ->
                    WalkPoint(
                        lat = pt.lat.coerceIn(-90.0, 90.0),
                        lng = pt.lng.coerceIn(-180.0, 180.0),
                        timestampMillis = pt.timestampMillis.coerceAtLeast(1L)
                    )
                }

            val walkRef = db.collection("users").document(uid).collection("walk_logs").document()
            docPath = walkRef.path

            val serializedPoints = sampledPoints.map { pt ->
                mapOf(
                    "lat" to pt.lat,
                    "lng" to pt.lng,
                    "timestampMillis" to pt.timestampMillis
                )
            }

            val payload = mapOf(
                "userId" to uid,
                "petId" to safePetId,
                "petName" to safePetName,
                "dateKey" to dateKey,
                "startedAtMillis" to safeStart,
                "endedAtMillis" to safeEnd,
                "durationSeconds" to safeDuration,
                "distanceMeters" to safeDistance,
                "routePoints" to serializedPoints,
                "notes" to safeNotes.ifBlank { null },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            walkRef.set(payload).await()

            Result.success(
                PetWalkLog(
                    id = walkRef.id,
                    userId = uid,
                    petId = safePetId,
                    petName = safePetName,
                    dateKey = dateKey,
                    startedAtMillis = safeStart,
                    endedAtMillis = safeEnd,
                    durationSeconds = safeDuration,
                    distanceMeters = safeDistance,
                    routePoints = sampledPoints,
                    notes = safeNotes
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateWalkNotes(walkId: String, notes: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/walk_logs/$walkId"
        return try {
            val uid = requireUserId()
            val safeId = walkId.trim()
            require(safeId.isNotBlank()) { "Walk ID is required" }
            val walkRef = db.collection("users").document(uid).collection("walk_logs").document(safeId)
            docPath = walkRef.path
            walkRef.update(
                mapOf(
                    "notes" to notes.trim().take(200),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteWalkLog(walkId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/walk_logs/$walkId"
        return try {
            val uid = requireUserId()
            require(walkId.isNotBlank()) { "Walk ID is required" }
            val walkRef = db.collection("users").document(uid).collection("walk_logs").document(walkId)
            docPath = walkRef.path
            walkRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private fun downsampleWalkPoints(points: List<WalkPoint>, maxPoints: Int): List<WalkPoint> {
        if (points.size <= maxPoints) return points
        val result = ArrayList<WalkPoint>(maxPoints)
        val step = (points.size - 1).toDouble() / (maxPoints - 1).toDouble()
        for (i in 0 until maxPoints - 1) {
            val idx = (i * step).toInt().coerceIn(0, points.lastIndex)
            result.add(points[idx])
        }
        result.add(points.last())
        return result
    }

    private fun logStreamError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val toLog = firestoreError ?: (error as? Exception)
        if (toLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(toLog, operationType, path)
        }
    }
}
