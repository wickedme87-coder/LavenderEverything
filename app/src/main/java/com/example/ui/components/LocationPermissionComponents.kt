package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.location.LocationPermissionLevel
import com.example.ui.theme.MeadowSage

@Composable
fun FineLocationUpgradeBanner(
    permissionLevel: LocationPermissionLevel,
    onRequestFineLocation: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (permissionLevel == LocationPermissionLevel.PRECISE) return

    val isApproxOnly = permissionLevel == LocationPermissionLevel.APPROXIMATE
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("fine_location_prompt_banner")
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.MyLocation,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isApproxOnly) {
                        "Approximate location active"
                    } else {
                        "Find local matches near you"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = if (isApproxOnly) {
                        "Enable precise GPS for accurate neighbor & park distances."
                    } else {
                        "Allow precise location to discover nearby playmates."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                )
            }

            Button(
                onClick = onRequestFineLocation,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .height(40.dp)
                    .testTag("enable_fine_location_banner_button")
            ) {
                Text(if (isApproxOnly) "Upgrade" else "Allow")
            }

            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("dismiss_fine_location_banner_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Dismiss location banner",
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun FineLocationRationaleDialog(
    isUpgradeFromApproximate: Boolean,
    onConfirmAllow: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.MyLocation,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        },
        title = {
            Text(
                text = if (isUpgradeFromApproximate) {
                    stringResource(R.string.fine_location_approx_title)
                } else {
                    stringResource(R.string.fine_location_dialog_title)
                }
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.fine_location_dialog_body),
                    style = MaterialTheme.typography.bodyMedium
                )
                PermissionBenefitRow(
                    icon = Icons.Rounded.GpsFixed,
                    text = "Measure accurate distances to nearby playmates"
                )
                PermissionBenefitRow(
                    icon = Icons.Rounded.Park,
                    text = "Show closest dog parks and fenced meetup spots"
                )
                PermissionBenefitRow(
                    icon = Icons.Rounded.Security,
                    text = "Used only while the app is open—no background tracking"
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmAllow,
                shape = RoundedCornerShape(50),
                modifier = Modifier.testTag("confirm_fine_location_button")
            ) {
                Text(if (isUpgradeFromApproximate) "Allow Precise" else "Enable Precise Location")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("dismiss_fine_location_dialog_button")
            ) {
                Text("Not Now")
            }
        },
        modifier = Modifier.testTag("fine_location_rationale_dialog")
    )
}

@Composable
fun FineLocationDeniedDialog(
    isApproximateOnly: Boolean,
    canRetrySystemPrompt: Boolean,
    onRetryPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isApproximateOnly) Icons.Rounded.LocationOn else Icons.Rounded.Settings,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        },
        title = {
            Text(
                text = if (isApproximateOnly) {
                    "Approximate Location Selected"
                } else {
                    stringResource(R.string.fine_location_denied_title)
                }
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isApproximateOnly) {
                        "You granted approximate location. PawMates can still show local matches in your wider area, or you can switch to Precise in Android Settings for exact distances."
                    } else {
                        "Without location access, PawMates defaults to the Mission Dolores neighborhood. Open App Settings to allow Precise location anytime."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                if (!isApproximateOnly && canRetrySystemPrompt) {
                    OutlinedButton(
                        onClick = onRetryPermission,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("retry_location_permission_button")
                    ) {
                        Text("Ask Permission Again")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onOpenSettings,
                shape = RoundedCornerShape(50),
                modifier = Modifier.testTag("open_location_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("Open Settings")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("dismiss_location_denied_dialog_button")
            ) {
                Text(if (isApproximateOnly) "Keep Approximate" else "Use Default Area")
            }
        },
        modifier = Modifier.testTag("fine_location_denied_dialog")
    )
}

@Composable
private fun PermissionBenefitRow(
    icon: ImageVector,
    text: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MeadowSage,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
