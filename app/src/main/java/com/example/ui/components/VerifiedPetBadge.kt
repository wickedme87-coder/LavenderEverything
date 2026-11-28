package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.MeadowSage

@Composable
fun VerifiedPetBadge(
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onDarkBackdrop: Boolean = false,
    docName: String? = null,
    petName: String? = null,
    interactive: Boolean = true
) {
    var showInfoDialog by remember { mutableStateOf(false) }

    val containerColor = if (onDarkBackdrop) {
        Color(0xFF154930).copy(alpha = 0.88f)
    } else {
        MaterialTheme.colorScheme.secondaryContainer
    }
    val borderColor = if (onDarkBackdrop) {
        Color(0xFF8CD5A9).copy(alpha = 0.7f)
    } else {
        MeadowSage.copy(alpha = 0.45f)
    }
    val contentColor = if (onDarkBackdrop) {
        Color(0xFF9BE7B8)
    } else {
        MeadowSage
    }

    val horizontalPad = if (compact) 7.dp else 10.dp
    val verticalPad = if (compact) 3.dp else 5.dp
    val iconSize = if (compact) 13.dp else 15.dp
    val textStyle = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium

    val semanticText = if (!docName.isNullOrBlank()) {
        "Verified Pet, documentation provided: $docName"
    } else {
        "Verified Pet, vaccination documentation provided"
    }

    val badgeContent: @Composable () -> Unit = {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = horizontalPad, vertical = verticalPad)
        ) {
            Icon(
                imageVector = Icons.Rounded.VerifiedUser,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(iconSize)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "Verified Pet",
                style = textStyle,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }

    if (interactive) {
        Surface(
            onClick = { showInfoDialog = true },
            shape = RoundedCornerShape(50),
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
            modifier = modifier
                .semantics { contentDescription = semanticText }
                .testTag("verified_pet_badge")
        ) {
            badgeContent()
        }
    } else {
        Surface(
            shape = RoundedCornerShape(50),
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
            modifier = modifier
                .semantics { contentDescription = semanticText }
                .testTag("verified_pet_badge")
        ) {
            badgeContent()
        }
    }

    if (showInfoDialog) {
        val displayPet = petName?.takeIf { it.isNotBlank() } ?: "This pet"
        val docSummary = docName?.takeIf { it.isNotBlank() } ?: "Current Rabies & DHPP vaccination record"
        AlertDialog(
            onDismissRequest = { showInfoDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.VerifiedUser,
                    contentDescription = null,
                    tint = MeadowSage,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    text = "Verified Pet Profile",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = "$displayPet has provided vaccination documentation ($docSummary) to help keep neighborhood park playdates safe and trustworthy.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(onClick = { showInfoDialog = false }) {
                    Text("Got it")
                }
            }
        )
    }
}
