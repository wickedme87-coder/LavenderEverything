package com.example

import com.example.data.model.ChatMeetupProposal
import com.example.data.model.ChatMessage
import com.example.data.model.MatchRoom
import com.example.ui.components.MatchChatHelpers
import com.google.firebase.Timestamp
import java.util.Date
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatInterfaceLogicTest {

    @Test
    fun `MatchRoom resolves other participant and confirmation eligibility`() {
        val room = MatchRoom(
            id = "room_1",
            participantUids = listOf("uid_alice", "uid_bob"),
            confirmedByUids = listOf("uid_alice"),
            mutualConfirmed = false,
            status = "pending",
            petAId = "pet_a",
            petAName = "Sunny",
            petAOwnerId = "uid_alice",
            petAOwnerName = "Alice",
            petBId = "pet_b",
            petBName = "Waffles",
            petBOwnerId = "uid_bob",
            petBOwnerName = "Bob"
        )

        assertEquals("Waffles", room.otherPetName("uid_alice"))
        assertEquals("Bob", room.otherOwnerName("uid_alice"))
        assertFalse(room.canUserConfirm("uid_alice"))

        assertEquals("Sunny", room.otherPetName("uid_bob"))
        assertEquals("Alice", room.otherOwnerName("uid_bob"))
        assertTrue(room.canUserConfirm("uid_bob"))
    }

    @Test
    fun `formatDayLabel distinguishes Today, Yesterday, and earlier dates`() {
        val now = 1_764_350_000_000L // Nov 28, 2025
        val oneDayMs = 86_400_000L

        assertEquals("Today", MatchChatHelpers.formatDayLabel(now, now, Locale.US))
        assertEquals("Yesterday", MatchChatHelpers.formatDayLabel(now - oneDayMs, now, Locale.US))
        val older = MatchChatHelpers.formatDayLabel(now - 3 * oneDayMs, now, Locale.US)
        assertFalse(older == "Today" || older == "Yesterday")
    }

    @Test
    fun `buildTimelineItems collapses repeated day headers`() {
        val now = 1_764_350_000_000L
        val oneDayMs = 86_400_000L
        val messages = listOf(
            ChatMessage(
                id = "m1",
                text = "Yesterday hi",
                createdAt = Timestamp(Date(now - oneDayMs))
            ),
            ChatMessage(
                id = "m2",
                text = "Today morning",
                createdAt = Timestamp(Date(now - 3600_000L))
            ),
            ChatMessage(
                id = "m3",
                text = "Today afternoon",
                createdAt = Timestamp(Date(now))
            )
        )

        val items = MatchChatHelpers.buildTimelineItems(messages, nowMillis = now)
        assertEquals(3, items.size)
        assertTrue(items[0].showDayHeader)
        assertEquals("Yesterday", items[0].dayLabel)
        assertTrue(items[1].showDayHeader)
        assertEquals("Today", items[1].dayLabel)
        assertFalse(items[2].showDayHeader)
        assertEquals("Today", items[2].dayLabel)
    }

    @Test
    fun `canConfirmProposal enforces mutual two-owner confirmation rules`() {
        val pendingByAlice = ChatMeetupProposal(
            id = "p1",
            proposerId = "uid_alice",
            status = "pending"
        )
        assertFalse(MatchChatHelpers.canConfirmProposal(pendingByAlice, "uid_alice", participantCount = 2))
        assertTrue(MatchChatHelpers.canConfirmProposal(pendingByAlice, "uid_bob", participantCount = 2))
        assertTrue(MatchChatHelpers.canConfirmProposal(pendingByAlice, "uid_alice", participantCount = 1))

        val confirmed = pendingByAlice.copy(status = "confirmed")
        assertFalse(MatchChatHelpers.canConfirmProposal(confirmed, "uid_bob", participantCount = 2))
    }
}
