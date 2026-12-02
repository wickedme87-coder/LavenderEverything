package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ChatMeetupProposal
import com.example.data.model.ChatMessage
import com.example.data.model.DogPark
import com.example.data.model.MatchRoom
import com.example.data.model.PetAvatarCatalog
import com.example.data.util.PayLinkHelper
import com.example.ui.theme.MeadowSage
import com.example.ui.viewmodel.UiState
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatchChatInterface(
    room: MatchRoom,
    myUid: String,
    messagesState: UiState<List<ChatMessage>>,
    proposalsState: UiState<List<ChatMeetupProposal>>,
    nearbyParks: List<DogPark>,
    mySavedPayLink: String?,
    showBackButton: Boolean = true,
    onBack: () -> Unit = {},
    onConfirmMutualMatch: () -> Unit,
    onSendMessage: (String, onDone: (Boolean) -> Unit) -> Unit,
    onDeleteMessage: (String) -> Unit,
    onSendPayLink: (url: String, note: String, saveToProfile: Boolean, onDone: (Boolean) -> Unit) -> Unit,
    onProposeMeetup: (park: DogPark, scheduledAtMillis: Long, activity: String, notes: String, onDone: (Boolean) -> Unit) -> Unit,
    onRespondToProposal: (ChatMeetupProposal, accept: Boolean) -> Unit,
    onOpenFullMeetupSheet: () -> Unit,
    onPayLinkLaunchError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var draftText by rememberSaveable(room.id) { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }
    var showPayLinkDialog by remember { mutableStateOf(false) }
    var showProposeMeetupDialog by remember { mutableStateOf(false) }
    var messagePendingDelete by remember { mutableStateOf<ChatMessage?>(null) }

    val messages = (messagesState as? UiState.Success)?.data.orEmpty()
    val timelineItems = remember(messages) { MatchChatHelpers.buildTimelineItems(messages) }
    val activeProposal = (proposalsState as? UiState.Success)?.data
        ?.firstOrNull { it.status == "pending" || it.status == "confirmed" }

    val showScrollToLatest by remember {
        derivedStateOf {
            val total = listState.layoutInfo.totalItemsCount
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 3 && lastVisible < total - 2
        }
    }

    LaunchedEffect(room.id, messages.size) {
        if (messages.isNotEmpty() && !showScrollToLatest) {
            listState.animateScrollToItem(messages.lastIndex + 1)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
            .testTag("match_chat_interface")
    ) {
        TopAppBar(
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            navigationIcon = {
                if (showBackButton) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("chat_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to matches"
                        )
                    }
                }
            },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(
                            PetAvatarCatalog.drawableForKey(room.otherAvatarKey(myUid))
                        ),
                        contentDescription = room.otherPetName(myUid),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = room.otherPetName(myUid),
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (room.isOtherPetVerified(myUid)) {
                                VerifiedPetBadge(
                                    compact = true,
                                    interactive = false
                                )
                            } else if (room.mutualConfirmed) {
                                Icon(
                                    imageVector = Icons.Rounded.Verified,
                                    contentDescription = "Mutually confirmed",
                                    tint = MeadowSage,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            if (room.mutualConfirmed) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MeadowSage.copy(alpha = 0.14f)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(MeadowSage)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = stringResource(R.string.chat_live_badge),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MeadowSage,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = "Owner: ${room.otherOwnerName(myUid)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            },
            actions = {
                val otherValidPayLink = PayLinkHelper.normalizePayLink(room.otherPayLink(myUid))
                if (room.mutualConfirmed && otherValidPayLink != null) {
                    TextButton(
                        onClick = {
                            if (!PayLinkHelper.openPayLink(context, otherValidPayLink)) {
                                onPayLinkLaunchError()
                            }
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("chat_open_other_pay_link")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Payments,
                            contentDescription = "Open owner pay link",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Pay")
                    }
                }
                if (room.mutualConfirmed) {
                    TextButton(
                        onClick = onOpenFullMeetupSheet,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("chat_plan_meetup_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EventAvailable,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Meetup")
                    }
                }
            }
        )

        if (room.mutualConfirmed && activeProposal != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                InChatMeetupProposalCard(
                    proposal = activeProposal,
                    myUid = myUid,
                    participantCount = room.participantUids.size,
                    otherOwnerName = room.otherOwnerName(myUid),
                    onAccept = { onRespondToProposal(activeProposal, true) },
                    onDecline = { onRespondToProposal(activeProposal, false) }
                )
            }
        }

        // Real-time Firestore message stream
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (messagesState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                is UiState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Text(
                            text = messagesState.message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }

                is UiState.Success -> {
                    if (timelineItems.isEmpty()) {
                        EmptyChatGuidance(
                            room = room,
                            myUid = myUid,
                            onSendIcebreaker = { starter ->
                                if (room.mutualConfirmed && !isSending) {
                                    isSending = true
                                    onSendMessage(starter) { isSending = false }
                                }
                            },
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(horizontal = 20.dp)
                        )
                    } else {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("chat_messages_list")
                        ) {
                            item(key = "safety_header") {
                                SafetyReminderBanner(
                                    otherPetName = room.otherPetName(myUid),
                                    mutualConfirmed = room.mutualConfirmed
                                )
                            }
                            items(timelineItems, key = { it.message.id }) { item ->
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (item.showDayHeader) {
                                        ChatDateSeparator(label = item.dayLabel)
                                    }
                                    ChatMessageBubble(
                                        message = item.message,
                                        isMine = item.message.senderId == myUid,
                                        onRequestDelete = if (item.message.senderId == myUid) {
                                            { messagePendingDelete = item.message }
                                        } else {
                                            null
                                        },
                                        onPayLinkLaunchError = onPayLinkLaunchError
                                    )
                                }
                            }
                        }
                    }
                }
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = showScrollToLatest && messages.isNotEmpty(),
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
            ) {
                SmallFloatingActionButton(
                    onClick = {
                        coroutineScope.launch {
                            listState.animateScrollToItem(messages.lastIndex + 1)
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.testTag("chat_scroll_to_latest_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowDownward,
                        contentDescription = "Jump to latest message"
                    )
                }
            }
        }

        if (room.mutualConfirmed) {
            ChatQuickActionStrip(
                otherPetName = room.otherPetName(myUid),
                onSelectIcebreaker = { prompt -> draftText = prompt },
                onProposeParkClick = { showProposeMeetupDialog = true },
                onSharePayLinkClick = { showPayLinkDialog = true }
            )
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 6.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = draftText,
                            onValueChange = { if (it.length <= 500) draftText = it },
                            placeholder = { Text("Message ${room.otherOwnerName(myUid)}...") },
                            maxLines = 4,
                            shape = RoundedCornerShape(24.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                            ),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(
                                onSend = {
                                    val text = draftText.trim()
                                    if (text.isNotEmpty() && !isSending) {
                                        isSending = true
                                        onSendMessage(text) { ok ->
                                            isSending = false
                                            if (ok) draftText = ""
                                        }
                                    }
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("chat_message_input")
                        )

                        FilledIconButton(
                            onClick = {
                                val text = draftText.trim()
                                if (text.isNotEmpty() && !isSending) {
                                    isSending = true
                                    onSendMessage(text) { ok ->
                                        isSending = false
                                        if (ok) draftText = ""
                                    }
                                }
                            },
                            enabled = draftText.isNotBlank() && !isSending,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .size(50.dp)
                                .testTag("chat_send_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Send message"
                            )
                        }
                    }

                    AnimatedVisibility(visible = draftText.length >= 420) {
                        Text(
                            text = "${draftText.length}/500 characters",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 18.dp, bottom = 8.dp)
                        )
                    }
                }
            }
        } else {
            MutualConfirmationLockFooter(
                room = room,
                myUid = myUid,
                onConfirmMutualMatch = onConfirmMutualMatch
            )
        }
    }

    if (showPayLinkDialog) {
        SharePayLinkDialog(
            initialUrl = mySavedPayLink,
            otherOwnerName = room.otherOwnerName(myUid),
            onDismiss = { showPayLinkDialog = false },
            onSend = { url, note, saveToProfile ->
                showPayLinkDialog = false
                if (!isSending) {
                    isSending = true
                    onSendPayLink(url, note, saveToProfile) {
                        isSending = false
                    }
                }
            }
        )
    }

    if (showProposeMeetupDialog) {
        ProposeChatMeetupDialog(
            otherPetName = room.otherPetName(myUid),
            nearbyParks = nearbyParks,
            suggestedActivities = room.activities,
            onDismiss = { showProposeMeetupDialog = false },
            onSubmit = { park, scheduledAtMillis, activity, notes ->
                showProposeMeetupDialog = false
                if (!isSending) {
                    isSending = true
                    onProposeMeetup(park, scheduledAtMillis, activity, notes) {
                        isSending = false
                    }
                }
            }
        )
    }

    messagePendingDelete?.let { pendingMsg ->
        AlertDialog(
            onDismissRequest = { messagePendingDelete = null },
            title = { Text(stringResource(R.string.chat_delete_message_title)) },
            text = { Text(stringResource(R.string.chat_delete_message_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteMessage(pendingMsg.id)
                        messagePendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("confirm_delete_chat_message_button")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { messagePendingDelete = null },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ChatQuickActionStrip(
    otherPetName: String,
    onSelectIcebreaker: (String) -> Unit,
    onProposeParkClick: () -> Unit,
    onSharePayLinkClick: () -> Unit
) {
    val suggestions = remember(otherPetName) {
        listOf(
            "Want to meet at a fenced dog park?",
            "How does $otherPetName do on parallel walks?",
            "Are Saturday mornings good for a playdate?"
        )
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AssistChip(
            onClick = onProposeParkClick,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Park,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            },
            label = { Text("Propose Park", style = MaterialTheme.typography.labelSmall) },
            colors = AssistChipDefaults.assistChipColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                labelColor = MeadowSage,
                leadingIconContentColor = MeadowSage
            ),
            modifier = Modifier.testTag("chat_propose_park_chip")
        )
        AssistChip(
            onClick = onSharePayLinkClick,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Payments,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            },
            label = { Text("Pay Link", style = MaterialTheme.typography.labelSmall) },
            colors = AssistChipDefaults.assistChipColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                labelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                leadingIconContentColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier.testTag("chat_send_pay_link_chip")
        )
        suggestions.forEach { suggestion ->
            AssistChip(
                onClick = { onSelectIcebreaker(suggestion) },
                label = { Text(suggestion, style = MaterialTheme.typography.labelSmall) },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    }
}

@Composable
private fun MutualConfirmationLockFooter(
    room: MatchRoom,
    myUid: String,
    onConfirmMutualMatch: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (room.canUserConfirm(myUid)) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (room.canUserConfirm(myUid)) {
                        "${room.otherOwnerName(myUid)} wants to schedule a playdate!"
                    } else {
                        "Chat unlocks once ${room.otherOwnerName(myUid)} confirms this match"
                    },
                    style = MaterialTheme.typography.titleSmall
                )
            }
            if (room.canUserConfirm(myUid)) {
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onConfirmMutualMatch,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("chat_confirm_mutual_button")
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.chat_confirm_to_unlock))
                }
            } else {
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.HourglassTop,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Both owners must confirm before real-time messaging opens.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
