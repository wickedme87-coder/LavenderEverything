package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.MatchRoom
import com.example.data.model.PetMatch
import com.example.ui.components.MatchChatInterface
import com.example.ui.viewmodel.PawMatesViewModel
import com.example.ui.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    roomId: String,
    viewModel: PawMatesViewModel,
    onBack: () -> Unit,
    onPlanMeetup: (PetMatch) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val matchRoomsState by viewModel.matchRoomsState.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val myPetsState by viewModel.myPetsState.collectAsStateWithLifecycle()
    val nearbyParks by viewModel.nearbyParks.collectAsStateWithLifecycle()

    val room: MatchRoom? = (matchRoomsState as? UiState.Success)?.data?.firstOrNull { it.id == roomId }
    val myUid = viewModel.userId
    val mySavedPayLink = userProfile?.payLink
        ?: (myPetsState as? UiState.Success)?.data?.firstOrNull()?.payLink

    if (room == null) {
        Column(modifier = modifier.fillMaxSize()) {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                navigationIcon = {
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
                },
                title = { Text("Playdate Chat", style = MaterialTheme.typography.titleMedium) }
            )
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                when (val rooms = matchRoomsState) {
                    is UiState.Loading -> CircularProgressIndicator()
                    is UiState.Error -> Text(
                        text = rooms.message,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(24.dp)
                    )
                    is UiState.Success -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Text("Playdate room unavailable", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(8.dp))
                            Button(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                                Text("Back to Matches")
                            }
                        }
                    }
                }
            }
        }
        return
    }

    val messagesFlow = remember(room.id) { viewModel.observeChatMessages(room.id) }
    val messagesState by messagesFlow.collectAsStateWithLifecycle(initialValue = UiState.Loading)

    val proposalsFlow = remember(room.id) { viewModel.observeMeetupProposals(room.id) }
    val proposalsState by proposalsFlow.collectAsStateWithLifecycle(initialValue = UiState.Success(emptyList()))

    MatchChatInterface(
        room = room,
        myUid = myUid,
        messagesState = messagesState,
        proposalsState = proposalsState,
        nearbyParks = nearbyParks,
        mySavedPayLink = mySavedPayLink,
        showBackButton = true,
        onBack = onBack,
        onConfirmMutualMatch = { viewModel.confirmMutualMatch(room.id) },
        onSendMessage = { text, onDone ->
            viewModel.sendMessage(room, text, onSent = onDone)
        },
        onDeleteMessage = { messageId ->
            viewModel.deleteChatMessage(room.id, messageId)
        },
        onSendPayLink = { url, note, saveToProfile, onDone ->
            if (saveToProfile) {
                viewModel.savePayLink(url)
            }
            viewModel.sendPayLinkInChat(room, url, note, onSent = onDone)
        },
        onProposeMeetup = { park, scheduledAtMillis, activity, notes, onDone ->
            viewModel.proposeChatMeetup(room, park, scheduledAtMillis, activity, notes, onComplete = onDone)
        },
        onRespondToProposal = { proposal, accept ->
            viewModel.respondToChatMeetupProposal(room, proposal, accept)
        },
        onOpenFullMeetupSheet = { onPlanMeetup(room.toPetMatch(myUid)) },
        onPayLinkLaunchError = {
            viewModel.showMessageBanner("No browser or payment app found to open this link.")
        },
        modifier = modifier
    )
}
