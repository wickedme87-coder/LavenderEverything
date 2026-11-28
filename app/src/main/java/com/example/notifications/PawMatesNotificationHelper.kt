package com.example.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.MatchRoom

data class NotificationPreferences(
    val notifyChatMessages: Boolean = true,
    val notifyPlaydateRequests: Boolean = true
)

object PawMatesNotificationHelper {
    const val CHANNEL_PLAYDATE_REQUESTS = "pawmates_playdate_requests"
    const val CHANNEL_CHAT_MESSAGES = "pawmates_chat_messages"
    const val CHANNEL_BIRTHDAYS = "pawmates_birthdays"

    const val EXTRA_TARGET_ROUTE = "pawmates_target_route"
    const val EXTRA_ROOM_ID = "pawmates_room_id"

    private const val PREFS_NAME = "pawmates_notification_prefs"
    private const val KEY_CHAT_ENABLED = "notify_chat_messages"
    private const val KEY_REQUESTS_ENABLED = "notify_playdate_requests"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        val requestsChannel = NotificationChannel(
            CHANNEL_PLAYDATE_REQUESTS,
            "Playdate Requests & Matches",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts when a neighbor requests a playdate or confirms a mutual match."
            enableVibration(true)
        }

        val chatChannel = NotificationChannel(
            CHANNEL_CHAT_MESSAGES,
            "Playdate Chat Messages",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Real-time notifications for new messages from matched pet owners."
            enableVibration(true)
        }

        val birthdayChannel = NotificationChannel(
            CHANNEL_BIRTHDAYS,
            "Pet Birthdays & Milestones",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Celebratory birthday greetings and cake alerts for your pet and favorite playmates."
            enableVibration(false)
        }

        manager.createNotificationChannel(requestsChannel)
        manager.createNotificationChannel(chatChannel)
        manager.createNotificationChannel(birthdayChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun loadPreferences(context: Context): NotificationPreferences {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return NotificationPreferences(
            notifyChatMessages = prefs.getBoolean(KEY_CHAT_ENABLED, true),
            notifyPlaydateRequests = prefs.getBoolean(KEY_REQUESTS_ENABLED, true)
        )
    }

    fun savePreferences(context: Context, updated: NotificationPreferences) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_CHAT_ENABLED, updated.notifyChatMessages)
            .putBoolean(KEY_REQUESTS_ENABLED, updated.notifyPlaydateRequests)
            .apply()
    }

    @SuppressLint("MissingPermission")
    fun notifyPlaydateRequest(context: Context, room: MatchRoom, myUid: String) {
        if (!hasNotificationPermission(context)) return
        if (!loadPreferences(context).notifyPlaydateRequests) return
        ensureChannels(context)

        val petName = room.otherPetName(myUid)
        val ownerName = room.otherOwnerName(myUid)
        val title = "New Playdate Request from $petName!"
        val body = "$ownerName wants to match for a safe local playdate. Tap to confirm and unlock chat."
        val pendingIntent = buildDeepLinkPendingIntent(
            context = context,
            targetRoute = "matches",
            roomId = room.id,
            requestCode = ("req_${room.id}").hashCode()
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_PLAYDATE_REQUESTS)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(("req_${room.id}").hashCode(), notification)
        }
    }

    @SuppressLint("MissingPermission")
    fun notifyMutualMatchConfirmed(context: Context, room: MatchRoom, myUid: String) {
        if (!hasNotificationPermission(context)) return
        if (!loadPreferences(context).notifyPlaydateRequests) return
        ensureChannels(context)

        val petName = room.otherPetName(myUid)
        val ownerName = room.otherOwnerName(myUid)
        val title = "Mutual PawMatch with $petName!"
        val body = "$ownerName confirmed your playdate request. Tap to open real-time chat."
        val pendingIntent = buildDeepLinkPendingIntent(
            context = context,
            targetRoute = "chat/${room.id}",
            roomId = room.id,
            requestCode = ("match_${room.id}").hashCode()
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_PLAYDATE_REQUESTS)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(("match_${room.id}").hashCode(), notification)
        }
    }

    @SuppressLint("MissingPermission")
    fun notifyNewChatMessage(context: Context, room: MatchRoom, myUid: String) {
        if (!hasNotificationPermission(context)) return
        if (!loadPreferences(context).notifyChatMessages) return
        ensureChannels(context)

        val petName = room.otherPetName(myUid)
        val ownerName = room.otherOwnerName(myUid)
        val messagePreview = room.lastMessage.orEmpty().ifBlank { "Sent you a new playdate message" }
        val title = "$ownerName ($petName)"
        val pendingIntent = buildDeepLinkPendingIntent(
            context = context,
            targetRoute = "chat/${room.id}",
            roomId = room.id,
            requestCode = ("chat_${room.id}").hashCode()
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_CHAT_MESSAGES)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(title)
            .setContentText(messagePreview)
            .setStyle(NotificationCompat.BigTextStyle().bigText(messagePreview))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(("chat_${room.id}").hashCode(), notification)
        }
    }

    @SuppressLint("MissingPermission")
    fun notifyPetBirthday(context: Context, petId: String, petName: String, isOwnerPet: Boolean) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val todayKey = java.time.LocalDate.now().toString()
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val dedupeKey = "bday_${petId}_$todayKey"
        if (prefs.getBoolean(dedupeKey, false)) return

        val title = if (isOwnerPet) "🎂 Happy Birthday, $petName!" else "🎂 It's $petName's Birthday Today!"
        val body = if (isOwnerPet) {
            "Wishing $petName a wonderful birthday filled with playdates and treats!"
        } else {
            "Your playdate buddy $petName celebrates their birthday today. Send a playdate invite to celebrate!"
        }
        val targetRoute = if (isOwnerPet) "my_pet" else "discover"
        val pendingIntent = buildDeepLinkPendingIntent(
            context = context,
            targetRoute = targetRoute,
            roomId = "",
            requestCode = ("bday_$petId").hashCode()
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_BIRTHDAYS)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        val posted = runCatching {
            NotificationManagerCompat.from(context).notify(("bday_$petId").hashCode(), notification)
            true
        }.getOrDefault(false)

        if (posted) {
            prefs.edit().putBoolean(dedupeKey, true).apply()
        }
    }

    private fun buildDeepLinkPendingIntent(
        context: Context,
        targetRoute: String,
        roomId: String,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_TARGET_ROUTE, targetRoute)
            putExtra(EXTRA_ROOM_ID, roomId)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
