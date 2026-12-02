package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ChatMeetupProposal
import com.example.data.model.ChatMessage
import com.example.data.model.DogPark
import com.example.data.model.MatchRoom
import com.example.data.model.PetAvatarCatalog
import com.example.data.model.PlayActivity
import com.example.data.util.PayLinkHelper
import com.example.ui.theme.GoldenAmber
import com.example.ui.theme.MeadowSage
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class ChatTimelineItem(
    val message: ChatMessage,
    val dayLabel: String,
    val showDayHeader: Boolean
)

object MatchChatHelpers {
    fun formatDayLabel(
        timestampMillis: Long,
        nowMillis: Long = System.currentTimeMillis(),
        locale: Locale = Locale.getDefault()
    ): String {
        val targetCal = Calendar.getInstance().apply { timeInMillis = timestampMillis }
        val todayCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val yesterdayCal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, -1)
        }
        return when {
            isSameDay(targetCal, todayCal) -> "Today"
            isSameDay(targetCal, yesterdayCal) -> "Yesterday"
            else -> SimpleDateFormat("EEE, MMM d", locale).format(Date(timestampMillis))
        }
    }

    private fun isSameDay(a: Calendar, b: Calendar): Boolean =
        a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
            a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)

    fun buildTimelineItems(
        messages: List<ChatMessage>,
        nowMillis: Long = System.currentTimeMillis()
    ): List<ChatTimelineItem> {
        var previousLabel: String? = null
        return messages.map { message ->
            val millis = message.createdAt?.toDate()?.time ?: nowMillis
            val label = formatDayLabel(millis, nowMillis)
            val showHeader = label != previousLabel
            previousLabel = label
            ChatTimelineItem(
                message = message,
                dayLabel = label,
                showDayHeader = showHeader
            )
        }
    }

    fun canConfirmProposal(
        proposal: ChatMeetupProposal,
        myUid: String,
        participantCount: Int
    ): Boolean {
        if (proposal.status != "pending") return false
        return participantCount <= 1 || proposal.proposerId != myUid
    }
}

@Composable
fun ChatDateSeparator(
    label: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
fun SafetyReminderBanner(
    otherPetName: String,
    mutualConfirmed: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = null,
                tint = MeadowSage,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = if (mutualConfirmed) {
                    "Mutually confirmed with $otherPetName! Coordinate vaccinations and a fenced park meetup."
                } else {
                    "Mutual confirmation required before messaging."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

@Composable
fun EmptyChatGuidance(
    room: MatchRoom,
    myUid: String,
    onSendIcebreaker: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val otherPet = room.otherPetName(myUid)
    val otherOwner = room.otherOwnerName(myUid)
    val firstActivity = room.activities.firstOrNull() ?: "park walk"

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 460.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(PetAvatarCatalog.drawableForKey(room.otherAvatarKey(myUid))),
                contentDescription = otherPet,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = if (room.mutualConfirmed) {
                    "You and $otherOwner matched!"
                } else {
                    "Awaiting Confirmation"
                },
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (room.mutualConfirmed) {
                    "Break the ice to organize a safe $firstActivity playdate for $otherPet."
                } else {
                    "Messages will appear here as soon as both pet owners confirm the match."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (room.mutualConfirmed) {
                Spacer(Modifier.height(14.dp))
                val starter = "Hi $otherOwner! Want to plan a safe $firstActivity meetup with $otherPet this weekend?"
                Button(
                    onClick = { onSendIcebreaker(starter) },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("chat_icebreaker_cta")
                ) {
                    Text("Say Hi to $otherOwner")
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatMessageBubble(
    message: ChatMessage,
    isMine: Boolean,
    onRequestDelete: (() -> Unit)? = null,
    onPayLinkLaunchError: () -> Unit = {}
) {
    val context = LocalContext.current
    val isPending = message.createdAt == null
    val timeText = remember(message.createdAt) {
        val date = message.createdAt?.toDate() ?: Date()
        SimpleDateFormat("h:mm a", Locale.getDefault()).format(date)
    }

    if (message.messageType == "pay_link") {
        val validPayUrl = PayLinkHelper.normalizePayLink(message.payLink)
        val providerLabel = validPayUrl?.let { PayLinkHelper.detectProviderLabel(it) } ?: "Payment Link"
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.38f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Payments,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "$providerLabel · Pet Care & Meetup Split",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${message.senderName} · $timeText",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (validPayUrl != null) {
                    Text(
                        text = validPayUrl,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Button(
                        onClick = {
                            if (!PayLinkHelper.openPayLink(context, validPayUrl)) {
                                onPayLinkLaunchError()
                            }
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("chat_message_open_pay_link_${message.id}")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Open $providerLabel")
                    }
                }
            }
        }
        return
    }

    if (message.messageType == "meetup_invite") {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
            border = BorderStroke(1.dp, MeadowSage.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MeadowSage.copy(alpha = 0.2f),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Park,
                            contentDescription = null,
                            tint = MeadowSage
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = message.parkName ?: "Park Meetup Invite",
                        style = MaterialTheme.typography.labelLarge,
                        color = MeadowSage,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${message.senderName} · $timeText",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        return
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomStart = if (isMine) 20.dp else 6.dp,
                bottomEnd = if (isMine) 6.dp else 20.dp
            ),
            color = if (isMine) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.surface
            },
            border = if (isMine) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 1.dp,
            modifier = Modifier
                .widthIn(max = 296.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = 20.dp,
                        topEnd = 20.dp,
                        bottomStart = if (isMine) 20.dp else 6.dp,
                        bottomEnd = if (isMine) 6.dp else 20.dp
                    )
                )
                .then(
                    if (isMine && onRequestDelete != null) {
                        Modifier.combinedClickable(
                            onClick = {},
                            onLongClick = onRequestDelete,
                            onLongClickLabel = "Delete message"
                        )
                    } else {
                        Modifier
                    }
                )
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                if (!isMine) {
                    Text(
                        text = message.senderName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(2.dp))
                }
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isMine) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (isPending && isMine) "Sending…" else timeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isMine) {
                            MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    if (isMine) {
                        Icon(
                            imageVector = if (isPending) Icons.Rounded.Schedule else Icons.Rounded.DoneAll,
                            contentDescription = if (isPending) "Sending message" else "Delivered",
                            tint = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun InChatMeetupProposalCard(
    proposal: ChatMeetupProposal,
    myUid: String,
    participantCount: Int,
    otherOwnerName: String,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    modifier: Modifier = Modifier
) {
    val canConfirm = MatchChatHelpers.canConfirmProposal(proposal, myUid, participantCount)
    val whenFormatted = remember(proposal.scheduledAtMillis) {
        SimpleDateFormat("EEE, MMM d · h:mm a", Locale.getDefault())
            .format(Date(proposal.scheduledAtMillis))
    }

    val badgeColor = when (proposal.status) {
        "confirmed" -> MeadowSage.copy(alpha = 0.16f)
        "declined" -> MaterialTheme.colorScheme.errorContainer
        else -> GoldenAmber.copy(alpha = 0.18f)
    }
    val badgeInk = when (proposal.status) {
        "confirmed" -> MeadowSage
        "declined" -> MaterialTheme.colorScheme.error
        else -> GoldenAmber
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (proposal.status == "confirmed") {
                MeadowSage.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("chat_proposal_card_${proposal.id}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(badgeColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when (proposal.status) {
                            "confirmed" -> Icons.Rounded.CheckCircle
                            "declined" -> Icons.Rounded.Close
                            else -> Icons.Rounded.CalendarMonth
                        },
                        contentDescription = null,
                        tint = badgeInk,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = proposal.parkName,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$whenFormatted · ${proposal.activity}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = badgeColor
                ) {
                    Text(
                        text = when (proposal.status) {
                            "confirmed" -> "Confirmed"
                            "declined" -> "Declined"
                            else -> "Pending"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = badgeInk,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (proposal.notes.isNotBlank()) {
                Text(
                    text = proposal.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (proposal.status == "pending") {
                if (canConfirm) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onAccept,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = MeadowSage),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("chat_proposal_accept_${proposal.id}")
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Confirm")
                        }
                        OutlinedButton(
                            onClick = onDecline,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("chat_proposal_decline_${proposal.id}")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Decline")
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.HourglassTop,
                                contentDescription = null,
                                tint = GoldenAmber,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Waiting for $otherOwnerName to confirm",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(
                            onClick = onDecline,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("chat_proposal_withdraw_${proposal.id}")
                        ) {
                            Text("Withdraw")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProposeChatMeetupDialog(
    otherPetName: String,
    nearbyParks: List<DogPark>,
    suggestedActivities: List<String>,
    onDismiss: () -> Unit,
    onSubmit: (park: DogPark, scheduledAtMillis: Long, activity: String, notes: String) -> Unit
) {
    val parks = remember(nearbyParks) { nearbyParks.take(6) }
    var selectedParkIndex by remember { mutableIntStateOf(0) }
    val slotOptions = remember {
        val baseCal = Calendar.getInstance()
        listOf(
            "Today 5:30 PM" to (baseCal.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, 17)
                set(Calendar.MINUTE, 30)
                set(Calendar.SECOND, 0)
                if (timeInMillis < System.currentTimeMillis() + 1800_000L) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }.timeInMillis,
            "Tomorrow 10:00 AM" to (baseCal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, 10)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
            }.timeInMillis,
            "Tomorrow 4:00 PM" to (baseCal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, 16)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
            }.timeInMillis,
            "In 3 Days · 11:00 AM" to (baseCal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, 3)
                set(Calendar.HOUR_OF_DAY, 11)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
            }.timeInMillis
        )
    }
    var selectedSlotIndex by remember { mutableIntStateOf(0) }
    val activityChoices = remember(suggestedActivities) {
        (suggestedActivities + PlayActivity.allLabels).distinct().take(6)
    }
    var selectedActivity by remember {
        mutableStateOf(activityChoices.firstOrNull() ?: PlayActivity.OFF_LEASH_PLAY.label)
    }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(R.string.chat_propose_meetup_title))
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Suggest a fenced dog park and time to meet $otherPetName.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (parks.isNotEmpty()) {
                    Text(
                        text = "Dog Park",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        parks.forEachIndexed { idx, park ->
                            FilterChip(
                                selected = idx == selectedParkIndex,
                                onClick = { selectedParkIndex = idx },
                                label = { Text(park.name) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                        }
                    }
                }

                Text(
                    text = "Time Slot",
                    style = MaterialTheme.typography.labelLarge
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    slotOptions.forEachIndexed { idx, (label, _) ->
                        FilterChip(
                            selected = idx == selectedSlotIndex,
                            onClick = { selectedSlotIndex = idx },
                            label = { Text(label) }
                        )
                    }
                }

                Text(
                    text = "Playdate Activity",
                    style = MaterialTheme.typography.labelLarge
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    activityChoices.forEach { act ->
                        FilterChip(
                            selected = act == selectedActivity,
                            onClick = { selectedActivity = act },
                            label = { Text(act) }
                        )
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { if (it.length <= 160) notes = it },
                    label = { Text("Note (optional)") },
                    placeholder = { Text("Bring water & favorite ball") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val chosenPark = parks.getOrNull(selectedParkIndex) ?: return@Button
                    val chosenTime = slotOptions.getOrNull(selectedSlotIndex)?.second
                        ?: (System.currentTimeMillis() + 86_400_000L)
                    onSubmit(chosenPark, chosenTime, selectedActivity, notes)
                },
                enabled = parks.isNotEmpty(),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("chat_submit_proposal_button")
            ) {
                Text("Send Proposal")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text("Cancel")
            }
        },
        modifier = Modifier.testTag("propose_chat_meetup_dialog")
    )
}
