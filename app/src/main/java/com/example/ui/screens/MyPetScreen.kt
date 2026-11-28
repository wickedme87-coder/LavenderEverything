package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.media.PetPhotoHelper
import com.example.data.model.EnergyLevel
import com.example.data.model.PetAvatarCatalog
import com.example.data.model.PetProfile
import com.example.data.model.PetSize
import com.example.data.model.PlayActivity
import com.example.notifications.PawMatesNotificationHelper
import com.example.ui.components.PayLinkSetupCard
import com.example.ui.components.PetPhotoImage
import com.example.ui.components.VerifiedPetBadge
import com.example.ui.theme.MeadowSage
import com.example.ui.viewmodel.PawMatesViewModel
import com.example.ui.viewmodel.UiState
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MyPetScreen(
    viewModel: PawMatesViewModel,
    userDisplayName: String,
    userEmail: String,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val myPetsState by viewModel.myPetsState.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val notificationPrefs by viewModel.notificationPrefs.collectAsStateWithLifecycle()
    val existingPet = (myPetsState as? UiState.Success)?.data?.firstOrNull()
    val resolvedPayLink = userProfile?.payLink ?: existingPet?.payLink

    var hasNotifPermission by remember {
        mutableStateOf(PawMatesNotificationHelper.hasNotificationPermission(context))
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotifPermission = PawMatesNotificationHelper.hasNotificationPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted || PawMatesNotificationHelper.hasNotificationPermission(context)
        if (granted) {
            PawMatesNotificationHelper.ensureChannels(context)
            viewModel.showMessageBanner("Playdate & chat notifications enabled!")
        } else {
            viewModel.showMessageBanner("Notifications blocked. You can enable them in Android Settings.")
        }
    }

    var petName by remember { mutableStateOf("") }
    var breed by remember { mutableStateOf("") }
    var ageYears by remember { mutableIntStateOf(2) }
    var selectedSize by remember { mutableStateOf(PetSize.MEDIUM) }
    var selectedEnergy by remember { mutableStateOf(EnergyLevel.MODERATE) }
    var selectedActivities by remember { mutableStateOf(setOf(PlayActivity.OFF_LEASH_PLAY.label, PlayActivity.FETCH.label)) }
    var bio by remember { mutableStateOf("") }
    var neighborhood by remember { mutableStateOf("Mission Dolores") }
    var avatarKey by remember { mutableStateOf("img_pet_golden") }
    var photoUri by remember { mutableStateOf<String?>(null) }
    var photoData by remember { mutableStateOf<String?>(null) }
    var vaccinationDocProvided by remember { mutableStateOf(false) }
    var vaccinationDocName by remember { mutableStateOf<String?>(null) }
    var vaccinationDocUri by remember { mutableStateOf<String?>(null) }
    var vaccineVerified by remember { mutableStateOf(true) }
    var spayedNeutered by remember { mutableStateOf(true) }
    var leashFriendly by remember { mutableStateOf(true) }
    var discoverable by remember { mutableStateOf(true) }
    var hydrated by remember { mutableStateOf(false) }

    var pendingCameraUriString by rememberSaveable { mutableStateOf<String?>(null) }
    var isProcessingPhoto by remember { mutableStateOf(false) }
    var cameraPermissionDenied by remember { mutableStateOf(false) }

    LaunchedEffect(existingPet) {
        if (existingPet != null && !hydrated) {
            petName = existingPet.name
            breed = existingPet.breed
            ageYears = existingPet.resolvedAgeYears().toInt()
            selectedSize = PetSize.fromRaw(existingPet.size)
            selectedEnergy = EnergyLevel.fromRaw(existingPet.energyLevel)
            selectedActivities = existingPet.activities.toSet()
            bio = existingPet.bio
            neighborhood = existingPet.neighborhood
            avatarKey = existingPet.avatarKey
            photoUri = existingPet.photoUri
            photoData = existingPet.photoData
            vaccinationDocProvided = existingPet.vaccinationDocProvided
            vaccinationDocName = existingPet.vaccinationDocName
            vaccinationDocUri = existingPet.vaccinationDocUri
            vaccineVerified = existingPet.vaccineVerified
            spayedNeutered = existingPet.spayedNeutered
            leashFriendly = existingPet.leashFriendly
            discoverable = existingPet.discoverable
            hydrated = true
        }
    }

    fun handleCapturedOrPickedUri(sourceUri: Uri) {
        isProcessingPhoto = true
        scope.launch {
            val processed = PetPhotoHelper.processAndPersistPetPhoto(
                context = context,
                sourceUri = sourceUri,
                userId = viewModel.userId
            )
            isProcessingPhoto = false
            if (processed != null) {
                photoUri = processed.localUri
                photoData = processed.base64Data
                viewModel.attachCapturedPhoto(existingPet, processed.localUri, processed.base64Data)
            } else {
                viewModel.showMessageBanner("Could not process that photo. Please try again.")
            }
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val capturedUri = pendingCameraUriString?.let { Uri.parse(it) }
        pendingCameraUriString = null
        if (success && capturedUri != null) {
            handleCapturedOrPickedUri(capturedUri)
        }
    }

    fun launchCameraCapture() {
        cameraPermissionDenied = false
        val uri = PetPhotoHelper.createCameraOutputUri(context)
        pendingCameraUriString = uri.toString()
        takePictureLauncher.launch(uri)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraCapture()
        } else {
            cameraPermissionDenied = true
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            cameraPermissionDenied = false
            handleCapturedOrPickedUri(uri)
        }
    }

    val vaccinationDocPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val resolvedName = PetPhotoHelper.resolveDocumentDisplayName(context, uri)
            val uriString = uri.toString().take(500)
            vaccinationDocProvided = true
            vaccinationDocName = resolvedName
            vaccinationDocUri = uriString
            vaccineVerified = true
            viewModel.attachVaccinationRecord(existingPet, resolvedName, uriString)
        }
    }

    fun onTakePhotoClick() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            launchCameraCapture()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val hasCustomPhoto = !photoData.isNullOrBlank() || !photoUri.isNullOrBlank()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header + Sign Out
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "My Pet Profile",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "Signed in as ${userDisplayName.ifBlank { userEmail }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Sign Out")
                }
            }

            // Camera Capture + Photo Picker + Preset Avatar Row
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        PetPhotoImage(
                            avatarKey = avatarKey,
                            photoUri = photoUri,
                            photoData = photoData,
                            contentDescription = "My pet photo",
                            modifier = Modifier
                                .size(120.dp)
                                .clip(CircleShape)
                        )
                        if (isProcessingPhoto) {
                            Box(
                                modifier = Modifier
                                    .size(120.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.42f)),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    if (hasCustomPhoto) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CloudDone,
                                        contentDescription = null,
                                        tint = MeadowSage,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = if (existingPet != null) "Linked to Firestore" else "Photo ready to save",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MeadowSage
                                    )
                                }
                            }
                            TextButton(
                                onClick = {
                                    photoUri = null
                                    photoData = null
                                    viewModel.removePetPhoto(existingPet)
                                },
                                modifier = Modifier.testTag("remove_pet_photo_button")
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Remove")
                            }
                        }
                    } else {
                        Text(
                            text = "Take a camera photo or pick from your gallery",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onTakePhotoClick() },
                            enabled = !isProcessingPhoto,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("take_pet_photo_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoCamera,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Take Photo")
                        }

                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isProcessingPhoto,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("pick_pet_photo_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoLibrary,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Gallery")
                        }
                    }

                    if (cameraPermissionDenied) {
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Camera permission is needed to snap a live pet photo, or use Gallery.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { onTakePhotoClick() }) {
                                    Text("Retry")
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Or choose a quick avatar",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PetAvatarCatalog.keys.forEach { key ->
                            val selected = !hasCustomPhoto && avatarKey == key
                            Surface(
                                shape = CircleShape,
                                border = BorderStroke(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .size(48.dp)
                                    .clickable {
                                        photoUri = null
                                        photoData = null
                                        avatarKey = key
                                    }
                            ) {
                                Image(
                                    painter = painterResource(PetAvatarCatalog.drawableForKey(key)),
                                    contentDescription = key,
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }
                    }
                }
            }

            // Core Details
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = petName,
                        onValueChange = { if (it.length <= 40) petName = it },
                        label = { Text("Pet Name") },
                        placeholder = { Text("e.g., Sunny") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("pet_name_input")
                    )
                    OutlinedTextField(
                        value = breed,
                        onValueChange = { if (it.length <= 60) breed = it },
                        label = { Text("Breed") },
                        placeholder = { Text("e.g., Golden Retriever") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("pet_breed_input")
                    )
                    OutlinedTextField(
                        value = neighborhood,
                        onValueChange = { if (it.length <= 80) neighborhood = it },
                        label = { Text("Neighborhood") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    val ageStage = when {
                        ageYears <= 1 -> "Puppy"
                        ageYears <= 3 -> "Young Adult"
                        ageYears <= 7 -> "Adult"
                        else -> "Senior"
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Age: $ageYears ${if (ageYears == 1) "year" else "years"}",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = ageStage,
                                style = MaterialTheme.typography.labelSmall,
                                color = MeadowSage
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { if (ageYears > 0) ageYears-- },
                                modifier = Modifier.testTag("pet_age_decrement")
                            ) { Text("-") }
                            OutlinedButton(
                                onClick = { if (ageYears < 25) ageYears++ },
                                modifier = Modifier.testTag("pet_age_increment")
                            ) { Text("+") }
                        }
                    }

                    Text("Size", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PetSize.entries.forEach { size ->
                            FilterChip(
                                selected = selectedSize == size,
                                onClick = { selectedSize = size },
                                label = { Text(size.label) }
                            )
                        }
                    }

                    Text("Energy Level", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EnergyLevel.entries.forEach { energy ->
                            FilterChip(
                                selected = selectedEnergy == energy,
                                onClick = { selectedEnergy = energy },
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
                                onClick = {
                                    selectedActivities = if (selected && selectedActivities.size > 1) {
                                        selectedActivities - act.label
                                    } else {
                                        (selectedActivities + act.label).take(6).toSet()
                                    }
                                },
                                leadingIcon = if (selected) {
                                    { Icon(Icons.Rounded.Check, null, Modifier.size(16.dp)) }
                                } else null,
                                label = { Text(act.label) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = bio,
                        onValueChange = { if (it.length <= 240) bio = it },
                        label = { Text("Playdate Bio") },
                        placeholder = { Text("Tell neighbors about your pup's favorite games and greeting style.") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Safety Badges, Vaccination Documentation & Discovery Visibility
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = MeadowSage)
                            Spacer(Modifier.width(8.dp))
                            Text("Playdate Safety & Visibility", style = MaterialTheme.typography.titleMedium)
                        }
                        if (vaccineVerified && (vaccinationDocProvided || !vaccinationDocName.isNullOrBlank())) {
                            VerifiedPetBadge(
                                compact = true,
                                docName = vaccinationDocName,
                                petName = petName.ifBlank { "Your pet" }
                            )
                        }
                    }
                    ToggleRow("Vaccinations Up-to-Date", vaccineVerified) { vaccineVerified = it }
                    ToggleRow("Spayed / Neutered", spayedNeutered) { spayedNeutered = it }
                    ToggleRow("Leash Greeting Friendly", leashFriendly) { leashFriendly = it }
                    ToggleRow("Show My Pet on Nearby Map", discoverable) { discoverable = it }

                    Spacer(Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(
                            1.dp,
                            if (vaccinationDocProvided) MeadowSage.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Vaccination Documentation",
                                style = MaterialTheme.typography.titleSmall
                            )
                            val docLabel = vaccinationDocName
                            if (!docLabel.isNullOrBlank() || vaccinationDocProvided) {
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
                                            imageVector = Icons.Rounded.Description,
                                            contentDescription = null,
                                            tint = MeadowSage,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = docLabel ?: "Vaccination_Record.pdf",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    TextButton(
                                        onClick = {
                                            vaccinationDocProvided = false
                                            vaccinationDocName = null
                                            vaccinationDocUri = null
                                            viewModel.removeVaccinationRecord(existingPet)
                                        },
                                        modifier = Modifier.testTag("remove_vaccination_doc_button")
                                    ) {
                                        Text("Remove")
                                    }
                                }
                            } else {
                                Text(
                                    text = "Upload a vet vaccination record (PDF or photo) to display the Verified Pet badge on your profile.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    vaccinationDocPickerLauncher.launch(arrayOf("application/pdf", "image/*"))
                                },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("attach_vaccination_doc_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.UploadFile,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    if (vaccinationDocProvided || !vaccinationDocName.isNullOrBlank()) {
                                        "Replace Vaccination Record"
                                    } else {
                                        "Attach Vaccination Record"
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Playdate & Chat Alerts
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Playdate & Chat Alerts", style = MaterialTheme.typography.titleMedium)
                        }
                        if (hasNotifPermission) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = MeadowSage,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "Active",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MeadowSage
                                    )
                                }
                            }
                        }
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Allow system notifications to get instant alerts on Android 13+.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    },
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("request_notifications_button")
                                ) {
                                    Text("Allow Alerts")
                                }
                            }
                        }
                    } else if (!hasNotifPermission) {
                        Text(
                            text = "System notifications are currently off in Android Settings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    ToggleRow(
                        label = "New Chat Messages",
                        checked = notificationPrefs.notifyChatMessages,
                        switchTestTag = "toggle_notify_chat"
                    ) {
                        viewModel.setNotifyChatMessages(it)
                    }
                    ToggleRow(
                        label = "Playdate Requests & Matches",
                        checked = notificationPrefs.notifyPlaydateRequests,
                        switchTestTag = "toggle_notify_requests"
                    ) {
                        viewModel.setNotifyPlaydateRequests(it)
                    }
                    Text(
                        text = "Instant alerts trigger in real time while PawMates is active.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            PayLinkSetupCard(
                savedPayLink = resolvedPayLink,
                ownerName = userDisplayName.ifBlank { userEmail },
                petName = petName.ifBlank { existingPet?.name.orEmpty() },
                onSavePayLink = { url, onComplete ->
                    viewModel.savePayLink(url, onComplete)
                },
                onStatusMessage = { msg -> viewModel.showMessageBanner(msg) }
            )

            Button(
                onClick = {
                    val safeName = petName.trim().ifBlank { "Sunny" }
                    val safeBreed = breed.trim().ifBlank { "Friendly Mix" }
                    viewModel.saveMyPet(
                        PetProfile(
                            id = existingPet?.id.orEmpty(),
                            name = safeName,
                            breed = safeBreed,
                            age = ageYears.toLong(),
                            ageYears = ageYears.toLong(),
                            size = selectedSize.name,
                            energyLevel = selectedEnergy.name,
                            activities = selectedActivities.toList(),
                            bio = bio.trim().ifBlank { "Always excited for a friendly park walk!" },
                            vaccineVerified = vaccineVerified,
                            spayedNeutered = spayedNeutered,
                            leashFriendly = leashFriendly,
                            neighborhood = neighborhood,
                            avatarKey = avatarKey,
                            photoUri = photoUri,
                            photoData = photoData,
                            vaccinationDocProvided = vaccinationDocProvided,
                            vaccinationDocName = vaccinationDocName,
                            vaccinationDocUri = vaccinationDocUri,
                            discoverable = discoverable,
                            payLink = resolvedPayLink
                        )
                    )
                },
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_pet_profile_button")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Save Pet Profile")
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    switchTestTag: String? = null,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (switchTestTag != null) Modifier.testTag(switchTestTag) else Modifier
        )
    }
}
