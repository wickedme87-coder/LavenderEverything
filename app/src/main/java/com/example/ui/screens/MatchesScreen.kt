package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.MatchRoom
import com.example.data.model.PetAvatarCatalog
import com.example.data.model.PetMatch
import com.example.notifications.PawMatesNotificationHelper
import com.example.ui.components.MatchChatInterface
import com.example.ui.components.VerifiedPetBadge
import com.example.ui.theme.GoldenAmber
import com.example.ui.theme.MeadowSage
import com.example.ui.viewmodel.PawMatesViewModel
import com.example.ui.viewmodel.UiState

@Composable
fun MatchesScreen(
    viewModel: PawMatesViewModel,
    onNavigateDiscover: () -> Unit,
    onOpenChat: (String) -> Unit,
    onScheduleMeetupForMatch: (PetMatch) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val matchRoomsState by viewModel.matchRoomsState.collectAsStateWithLifecycle()
    val myUid = viewModel.userId

    var hasNotifPermission by remember {
        mutableStateOf(PawMatesNotificationHelper.hasNotificationPermission(context))
    }
    var dismissedBanner by rememberSaveable { mutableStateOf(false) }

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
            dismissedBanner = true
        }
    }

    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val myPetsState by viewModel.myPetsState.collectAsStateWithLifecycle()
    val nearbyParks by viewModel.nearbyParks.collectAsStateWithLifecycle()
    var selectedWideRoomId by rememberSaveable { mutableStateOf<String?>(null) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 600.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = "PawMatches & Chat",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Real-time chat unlocks once both pet owners mutually confirm a playdate match.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission && !dismissedBanner) {
                NotificationOptInBanner(
                    onEnableClick = {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    },
                    onDismissClick = { dismissedBanner = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                )
                Spacer(Modifier.height(12.dp))
            }

            when (val state = matchRoomsState) {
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
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }

                is UiState.Success -> {
                    if (state.data.isEmpty()) {
                        EmptyMatchesCard(
                            onNavigateDiscover = onNavigateDiscover,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                    } else if (isWideScreen) {
                        val activeRoom = state.data.firstOrNull { it.id == selectedWideRoomId }
                            ?: state.data.firstOrNull { it.mutualConfirmed }
                            ?: state.data.first()

                        LaunchedEffect(activeRoom.id) {
                            selectedWideRoomId = activeRoom.id
                            viewModel.setActiveChatRoomId(activeRoom.id)
                        }
                        DisposableEffect(Unit) {
                            onDispose { viewModel.setActiveChatRoomId(null) }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(bottom = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            LazyColumn(
                                contentPadding = PaddingValues(bottom = 24.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .weight(0.42f)
                                    .fillMaxHeight()
                            ) {
                                items(state.data, key = { it.id }) { room ->
                                    MatchRoomCard(
                                        room = room,
                                        myUid = myUid,
                                        isSelected = room.id == activeRoom.id,
                                        onConfirmMutual = { viewModel.confirmMutualMatch(room.id) },
                                        onOpenChat = { selectedWideRoomId = room.id },
                                        onPlanMeetup = { onScheduleMeetupForMatch(room.toPetMatch(myUid)) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }

                            val messagesFlow = remember(activeRoom.id) { viewModel.observeChatMessages(activeRoom.id) }
                            val messagesState by messagesFlow.collectAsStateWithLifecycle(initialValue = UiState.Loading)
                            val proposalsFlow = remember(activeRoom.id) { viewModel.observeMeetupProposals(activeRoom.id) }
                            val proposalsState by proposalsFlow.collectAsStateWithLifecycle(
                                initialValue = UiState.Success(emptyList())
                            )
                            val mySavedPayLink = userProfile?.payLink
                                ?: (myPetsState as? UiState.Success)?.data?.firstOrNull()?.payLink

                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .weight(0.58f)
                                    .fillMaxHeight()
                            ) {
                                MatchChatInterface(
                                    room = activeRoom,
                                    myUid = myUid,
                                    messagesState = messagesState,
                                    proposalsState = proposalsState,
                                    nearbyParks = nearbyParks,
                                    mySavedPayLink = mySavedPayLink,
                                    showBackButton = false,
                                    onConfirmMutualMatch = { viewModel.confirmMutualMatch(activeRoom.id) },
                                    onSendMessage = { text, onDone ->
                                        viewModel.sendMessage(activeRoom, text, onSent = onDone)
                                    },
                                    onDeleteMessage = { msgId ->
                                        viewModel.deleteChatMessage(activeRoom.id, msgId)
                                    },
                                    onSendPayLink = { url, note, saveToProfile, onDone ->
                                        if (saveToProfile) {
                                            viewModel.savePayLink(url)
                                        }
                                        viewModel.sendPayLinkInChat(activeRoom, url, note, onSent = onDone)
                                    },
                                    onProposeMeetup = { park, scheduledAtMillis, activity, notes, onDone ->
                                        viewModel.proposeChatMeetup(
                                            activeRoom,
                                            park,
                                            scheduledAtMillis,
                                            activity,
                                            notes,
                                            onComplete = onDone
                                        )
                                    },
                                    onRespondToProposal = { proposal, accept ->
                                        viewModel.respondToChatMeetupProposal(activeRoom, proposal, accept)
                                    },
                                    onOpenFullMeetupSheet = {
                                        onScheduleMeetupForMatch(activeRoom.toPetMatch(myUid))
                                    },
                                    onPayLinkLaunchError = {
                                        viewModel.showMessageBanner("No browser or payment app found to open this link.")
                                    }
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(state.data, key = { it.id }) { room ->
                                MatchRoomCard(
                                    room = room,
                                    myUid = myUid,
                                    isSelected = false,
                                    onConfirmMutual = { viewModel.confirmMutualMatch(room.id) },
                                    onOpenChat = { onOpenChat(room.id) },
                                    onPlanMeetup = { onScheduleMeetupForMatch(room.toPetMatch(myUid)) },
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
private fun NotificationOptInBanner(
    onEnableClick: () -> Unit,
    onDismissClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Turn on Playdate & Chat Alerts",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = "Get notified right away when neighbors send playdate requests or messages.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                )
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = onEnableClick,
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("enable_notifications_banner_button")
            ) {
                Text("Enable")
            }
            IconButton(
                onClick = onDismissClick,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("dismiss_notifications_banner_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Dismiss notification banner",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MatchRoomCard(
    room: MatchRoom,
    myUid: String,
    isSelected: Boolean = false,
    onConfirmMutual: () -> Unit,
    onOpenChat: () -> Unit,
    onPlanMeetup: () -> Unit,
    modifier: Modifier = Modifier
) {
    val planned = room.status == "meetup_planned"
    val canConfirm = room.canUserConfirm(myUid)
    val otherPetName = room.otherPetName(myUid)
    val otherOwnerName = room.otherOwnerName(myUid)
    val otherAvatarKey = room.otherAvatarKey(myUid)

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = when {
                isSelected -> MaterialTheme.colorScheme.primary
                room.mutualConfirmed -> MeadowSage.copy(alpha = 0.45f)
                else -> MaterialTheme.colorScheme.outlineVariant
            }
        ),
        shadowElevation = if (isSelected) 4.dp else 2.dp,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(PetAvatarCatalog.drawableForKey(otherAvatarKey)),
                    contentDescription = otherPetName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = otherPetName,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = when {
                                room.mutualConfirmed -> MaterialTheme.colorScheme.secondaryContainer
                                canConfirm -> MaterialTheme.colorScheme.primaryContainer
                                else -> GoldenAmber.copy(alpha = 0.16f)
                            }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Icon(
                                    imageVector = when {
                                        room.mutualConfirmed -> Icons.Rounded.Verified
                                        canConfirm -> Icons.Rounded.CheckCircle
                                        else -> Icons.Rounded.HourglassTop
                                    },
                                    contentDescription = null,
                                    tint = when {
                                        room.mutualConfirmed -> MeadowSage
                                        canConfirm -> MaterialTheme.colorScheme.primary
                                        else -> GoldenAmber
                                    },
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = when {
                                        room.mutualConfirmed -> "Mutually Confirmed"
                                        canConfirm -> "Needs Your Confirm"
                                        else -> "Awaiting Confirm"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when {
                                        room.mutualConfirmed -> MeadowSage
                                        canConfirm -> MaterialTheme.colorScheme.primary
                                        else -> GoldenAmber
                                    }
                                )
                            }
                        }
                    }
                    Text(
                        text = "${room.breed.ifBlank { "Friendly Pup" }} · Owner: $otherOwnerName",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (room.isOtherPetVerified(myUid)) {
                        Spacer(Modifier.height(4.dp))
                        VerifiedPetBadge(
                            compact = true,
                            docName = "Vaccination records verified",
                            petName = otherPetName
                        )
                    }
                    val previewText = room.lastMessage
                    if (!previewText.isNullOrBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = previewText,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (planned || room.mutualConfirmed) MeadowSage else MaterialTheme.colorScheme.primary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (room.activities.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    room.activities.take(4).forEach { act ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = act,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            if (room.mutualConfirmed) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onOpenChat,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("match_open_chat_${room.id}")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Chat,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Chat")
                    }

                    OutlinedButton(
                        onClick = onPlanMeetup,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("match_plan_meetup_${room.id}")
                    ) {
                        Icon(
                            imageVector = if (planned) Icons.Rounded.Park else Icons.Rounded.EventAvailable,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (planned) "New Meetup" else "Meetup")
                    }
                }
            } else if (canConfirm) {
                Button(
                    onClick = onConfirmMutual,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = MeadowSage),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("match_confirm_mutual_${room.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Confirm Mutual Match to Unlock Chat")
                }
            } else {
                OutlinedButton(
                    onClick = onOpenChat,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("match_pending_room_${room.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.HourglassTop,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Chat Unlocks When $otherOwnerName Confirms")
                }
            }
        }
    }
}

@Composable
private fun EmptyMatchesCard(
    onNavigateDiscover: () -> Unit,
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
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = "No PawMatches yet",
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Explore the nearby map to connect with friendly pets in your neighborhood, confirm a mutual match, and chat to organize a park playdate.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = onNavigateDiscover,
                shape = RoundedCornerShape(50),
                modifier = Modifier.height(48.dp)
            ) {
                Icon(Icons.Rounded.Explore, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Explore Nearby Pets")
            }
        }
    }
}
