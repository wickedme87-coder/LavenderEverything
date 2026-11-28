package com.example.data.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri

object PayLinkHelper {

    private val HOST_REGEX = Regex("^[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$")
    private val IPV4_PRIVATE_PREFIXES = listOf(
        "127.",
        "10.",
        "192.168.",
        "169.254.",
        "0."
    )

    fun normalizePayLink(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty() || trimmed.length > 300) return null
        if (trimmed.any { it.isWhitespace() }) return null

        val parsed = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return null
        val scheme = parsed.scheme?.lowercase() ?: return null
        if (scheme != "https") return null
        if (!parsed.userInfo.isNullOrEmpty()) return null

        val host = parsed.host?.lowercase()?.trimEnd('.') ?: return null
        if (host.isEmpty() || host == "localhost" || host == "[::1]") return null
        if (IPV4_PRIVATE_PREFIXES.any { host.startsWith(it) }) return null
        if (isPrivate172Range(host)) return null
        if (!HOST_REGEX.matches(host)) return null

        return trimmed
    }

    fun isValidPayLink(raw: String?): Boolean = normalizePayLink(raw) != null

    fun detectProviderLabel(rawUrl: String): String {
        val host = runCatching { Uri.parse(rawUrl.trim()).host?.lowercase() }.getOrNull().orEmpty()
        return when {
            host.contains("stripe.com") -> "Stripe"
            host.contains("paypal.me") || host.contains("paypal.com") -> "PayPal"
            host.contains("venmo.com") -> "Venmo"
            host.contains("cash.app") -> "Cash App"
            host.contains("buymeacoffee.com") -> "Buy Me a Coffee"
            host.contains("ko-fi.com") -> "Ko-fi"
            host.contains("square.link") || host.contains("squareup.com") -> "Square"
            else -> "Payment Link"
        }
    }

    fun openPayLink(context: Context, rawUrl: String): Boolean {
        val safeUrl = normalizePayLink(rawUrl) ?: return false
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }

    fun sharePayLink(
        context: Context,
        ownerName: String,
        petName: String,
        rawUrl: String
    ): Boolean {
        val safeUrl = normalizePayLink(rawUrl) ?: return false
        val subjectLabel = petName.trim().ifBlank { "PawMates" }
        val senderLabel = ownerName.trim().ifBlank { "Pet Owner" }
        val shareText = "Hi! Here is $senderLabel's $subjectLabel pet-care & meetup payment link: $safeUrl"
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "$subjectLabel Pay Link")
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        return try {
            val chooser = Intent.createChooser(sendIntent, "Share Pay Link").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }

    private fun isPrivate172Range(host: String): Boolean {
        if (!host.startsWith("172.")) return false
        val secondOctet = host.removePrefix("172.").substringBefore('.').toIntOrNull() ?: return false
        return secondOctet in 16..31
    }
}
