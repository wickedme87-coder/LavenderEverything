package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.util.PayLinkHelper
import com.example.ui.theme.MeadowSage

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PayLinkSetupCard(
    savedPayLink: String?,
    ownerName: String,
    petName: String,
    onSavePayLink: (String?, (Boolean) -> Unit) -> Unit,
    onStatusMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var draftUrl by remember { mutableStateOf(savedPayLink.orEmpty()) }
    var hydratedUrl by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    LaunchedEffect(savedPayLink) {
        if (savedPayLink != hydratedUrl) {
            draftUrl = savedPayLink.orEmpty()
            hydratedUrl = savedPayLink
        }
    }

    val normalizedDraft = PayLinkHelper.normalizePayLink(draftUrl)
    val isDraftBlank = draftUrl.trim().isEmpty()
    val hasFormatError = !isDraftBlank && normalizedDraft == null
    val activeValidUrl = normalizedDraft ?: PayLinkHelper.normalizePayLink(savedPayLink)
    val isDirty = draftUrl.trim() != savedPayLink.orEmpty().trim()
    val canSave = !isSaving && (
        (normalizedDraft != null && isDirty) ||
            (isDraftBlank && !savedPayLink.isNullOrBlank())
        )

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Payments,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.pay_link_title),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                if (activeValidUrl != null) {
                    val provider = PayLinkHelper.detectProviderLabel(activeValidUrl)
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
                                text = provider,
                                style = MaterialTheme.typography.labelSmall,
                                color = MeadowSage
                            )
                        }
                    }
                }
            }

            Text(
                text = stringResource(R.string.pay_link_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = draftUrl,
                onValueChange = { input ->
                    if (input.length <= 300) {
                        draftUrl = input
                    }
                },
                label = { Text("HTTPS Pay Link") },
                placeholder = { Text("https://paypal.me/yourname") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Link,
                        contentDescription = null
                    )
                },
                singleLine = true,
                isError = hasFormatError,
                supportingText = {
                    when {
                        hasFormatError -> Text("Must start with https:// and use a valid domain.")
                        activeValidUrl != null && !isDirty -> Text("Saved on your profile and ready to share in chat.")
                        else -> Text("Supports Stripe, PayPal.me, Venmo, Cash App, or any HTTPS link.")
                    }
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Done
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pay_link_input")
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        isSaving = true
                        onSavePayLink(normalizedDraft) { ok ->
                            isSaving = false
                            if (ok) {
                                hydratedUrl = normalizedDraft
                                draftUrl = normalizedDraft.orEmpty()
                            }
                        }
                    },
                    enabled = canSave,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("save_pay_link_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(if (isDraftBlank && !savedPayLink.isNullOrBlank()) "Clear Link" else "Save Link")
                }

                if (activeValidUrl != null) {
                    OutlinedButton(
                        onClick = {
                            if (!PayLinkHelper.openPayLink(context, activeValidUrl)) {
                                onStatusMessage("No browser or payment app found to open this link.")
                            }
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("open_pay_link_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = "Open pay link",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Open")
                    }

                    OutlinedButton(
                        onClick = {
                            if (!PayLinkHelper.sharePayLink(context, ownerName, petName, activeValidUrl)) {
                                onStatusMessage("Unable to open Android share sheet.")
                            }
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("share_pay_link_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "Share pay link",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Share")
                    }
                }
            }

            if (!savedPayLink.isNullOrBlank()) {
                TextButton(
                    onClick = {
                        isSaving = true
                        onSavePayLink(null) { ok ->
                            isSaving = false
                            if (ok) {
                                hydratedUrl = null
                                draftUrl = ""
                            }
                        }
                    },
                    enabled = !isSaving,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("remove_pay_link_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Remove Pay Link")
                }
            }
        }
    }
}

@Composable
fun SharePayLinkDialog(
    initialUrl: String?,
    otherOwnerName: String,
    onDismiss: () -> Unit,
    onSend: (url: String, note: String, saveToProfile: Boolean) -> Unit
) {
    var linkText by remember(initialUrl) { mutableStateOf(initialUrl.orEmpty()) }
    var noteText by remember { mutableStateOf("") }
    val normalized = PayLinkHelper.normalizePayLink(linkText)
    val isInvalid = linkText.trim().isNotEmpty() && normalized == null
    val shouldSaveToProfile = initialUrl.isNullOrBlank() || normalized != initialUrl

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Payments,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "Send Pay Link",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Share an HTTPS link with $otherOwnerName for pet sitting, dog walking, or park meetup splits.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = linkText,
                    onValueChange = { if (it.length <= 300) linkText = it },
                    label = { Text("HTTPS Pay Link") },
                    placeholder = { Text("https://paypal.me/yourname") },
                    singleLine = true,
                    isError = isInvalid,
                    supportingText = {
                        if (isInvalid) {
                            Text("Enter a valid https:// link")
                        } else if (normalized != null) {
                            Text("Detected: ${PayLinkHelper.detectProviderLabel(normalized)}")
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_pay_link_input")
                )
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { if (it.length <= 160) noteText = it },
                    label = { Text("Note (optional)") },
                    placeholder = { Text("e.g., Park coffee split / weekend sitting") },
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_pay_link_note_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val safe = normalized ?: return@Button
                    onSend(safe, noteText.trim(), shouldSaveToProfile)
                },
                enabled = normalized != null,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("dialog_send_pay_link_button")
            ) {
                Text("Send Link")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text("Cancel")
            }
        }
    )
}
