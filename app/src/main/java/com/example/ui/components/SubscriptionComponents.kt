package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.billing.BillingConnectionStatus
import com.example.data.billing.BillingUiState
import com.example.data.billing.SubscriptionOfferUi
import com.example.data.billing.SubscriptionPlanTier
import com.example.data.billing.formatBillingPeriodSuffix
import com.example.ui.theme.MeadowSage

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PawMatesPlusCard(
    billingState: BillingUiState,
    onOpenSignupSheet: () -> Unit,
    onManageInPlay: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeSub = billingState.activeSubscription
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (billingState.hasActiveEntitlement) {
                MeadowSage.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
            }
        ),
        tonalElevation = 2.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f)
                            )
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WorkspacePremium,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(R.string.subscription_card_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (billingState.hasActiveEntitlement) {
                            MeadowSage.copy(alpha = 0.16f)
                        } else {
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                        }
                    ) {
                        Text(
                            text = when {
                                activeSub?.isPending == true -> "Pending"
                                billingState.hasActiveEntitlement -> activeSub?.tier?.title ?: "Active"
                                else -> "Weekly · Monthly · Yearly"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (billingState.hasActiveEntitlement) MeadowSage else MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (billingState.hasActiveEntitlement) {
                        "Your PawMates+ membership is active via Google Play. Switch plans or manage renewals anytime."
                    } else {
                        "Upgrade with Google Play subscriptions for unlimited Super Paws, priority park discovery, and full walk insights."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    billingState.offers.forEach { offer ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (offer.isCurrentPlan) {
                                MeadowSage.copy(alpha = 0.14f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            }
                        ) {
                            Text(
                                text = buildString {
                                    append(
                                        when (offer.tier) {
                                            SubscriptionPlanTier.WEEKLY -> "Weekly"
                                            SubscriptionPlanTier.MONTHLY -> "Monthly"
                                            SubscriptionPlanTier.YEARLY -> "Yearly"
                                        }
                                    )
                                    offer.formattedPrice?.let { price ->
                                        append(" · $price")
                                    }
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (offer.isCurrentPlan) MeadowSage else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (offer.isCurrentPlan) FontWeight.SemiBold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onOpenSignupSheet,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("open_subscription_signup_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (billingState.hasActiveEntitlement) "Change Plan" else "View Plans"
                        )
                    }

                    if (billingState.hasActiveEntitlement) {
                        OutlinedButton(
                            onClick = onManageInPlay,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("manage_subscription_card_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Manage")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionSignupSheet(
    billingState: BillingUiState,
    onDismiss: () -> Unit,
    onSubscribeTier: (SubscriptionPlanTier) -> Unit,
    onRefreshPlans: () -> Unit,
    onRestorePurchases: () -> Unit,
    onManageInPlay: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTierName by rememberSaveable {
        mutableStateOf(
            billingState.activeSubscription?.tier?.name ?: SubscriptionPlanTier.MONTHLY.name
        )
    }
    val selectedTier = SubscriptionPlanTier.entries.firstOrNull { it.name == selectedTierName }
        ?: SubscriptionPlanTier.MONTHLY
    val selectedOffer = billingState.offers.firstOrNull { it.tier == selectedTier }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("subscription_signup_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WorkspacePremium,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.subscription_sheet_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Pick weekly flexibility, monthly balance, or yearly savings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (billingState.isLoadingOffers) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text(
                            text = "Loading Google Play subscription pricing...",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            billingState.offers.forEach { offer ->
                SubscriptionPlanOptionCard(
                    offer = offer,
                    selected = offer.tier == selectedTier,
                    onSelect = { selectedTierName = offer.tier.name }
                )
            }

            // Selected plan perks
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${selectedTier.title} includes",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    selectedTier.perks.forEach { perk ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MeadowSage,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = perk,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }

            if (!billingState.isStoreCatalogReady && !billingState.isLoadingOffers) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = when (billingState.connectionStatus) {
                                BillingConnectionStatus.UNAVAILABLE -> "Google Play Store billing service is unavailable on this device."
                                else -> "Play Console subscription offers not yet returned."
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Publish subscription ID '${SubscriptionPlanTier.SHARED_SUBSCRIPTION_PRODUCT_ID}' with base plans '${SubscriptionPlanTier.WEEKLY.basePlanId}', '${SubscriptionPlanTier.MONTHLY.basePlanId}', and '${SubscriptionPlanTier.YEARLY.basePlanId}' (or standalone IDs pawmates_plus_weekly / _monthly / _yearly) in Google Play Console to enable live Play checkout.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            if (!billingState.statusMessage.isNullOrBlank()) {
                Text(
                    text = billingState.statusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (selectedOffer?.isPlayOfferLoaded == true) {
                Button(
                    onClick = { onSubscribeTier(selectedTier) },
                    enabled = !selectedOffer.isCurrentPlan,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("subscribe_now_button")
                ) {
                    val priceText = selectedOffer.formattedPrice.orEmpty()
                    val suffix = formatBillingPeriodSuffix(selectedTier.billingCycleIso)
                    Text(
                        when {
                            selectedOffer.isCurrentPlan -> "Current Active Plan (${selectedTier.title})"
                            billingState.hasActiveEntitlement -> "Switch to ${selectedTier.title} ($priceText $suffix)"
                            else -> "Subscribe · $priceText $suffix"
                        }
                    )
                }
            } else {
                Button(
                    onClick = onRefreshPlans,
                    enabled = !billingState.isLoadingOffers,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("refresh_play_plans_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Sync Plans with Google Play")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                TextButton(
                    onClick = onRestorePurchases,
                    modifier = Modifier.testTag("restore_purchases_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Restore,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Restore Purchases")
                }

                TextButton(
                    onClick = onManageInPlay,
                    modifier = Modifier.testTag("manage_play_subscription_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Manage in Play")
                }
            }

            Text(
                text = stringResource(R.string.subscription_renewal_disclosure),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SubscriptionPlanOptionCard(
    offer: SubscriptionOfferUi,
    selected: Boolean,
    onSelect: () -> Unit
) {
    val tier = offer.tier
    val tag = when (tier) {
        SubscriptionPlanTier.WEEKLY -> "subscription_tier_weekly"
        SubscriptionPlanTier.MONTHLY -> "subscription_tier_monthly"
        SubscriptionPlanTier.YEARLY -> "subscription_tier_yearly"
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onSelect)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            RadioButton(
                selected = selected,
                onClick = onSelect
            )

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = tier.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    val badgeLabel = if (offer.isCurrentPlan) "Active" else tier.badge
                    if (!badgeLabel.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (offer.isCurrentPlan) {
                                MeadowSage.copy(alpha = 0.16f)
                            } else {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                            }
                        ) {
                            Text(
                                text = badgeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (offer.isCurrentPlan) MeadowSage else MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = tier.billingPeriodLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!offer.introOfferLabel.isNullOrBlank()) {
                    Text(
                        text = offer.introOfferLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MeadowSage,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = offer.formattedPrice ?: "Play Billing",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (offer.formattedPrice != null) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
                Text(
                    text = if (offer.formattedPrice != null) {
                        formatBillingPeriodSuffix(tier.billingCycleIso)
                    } else {
                        "Base: ${tier.basePlanId}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
