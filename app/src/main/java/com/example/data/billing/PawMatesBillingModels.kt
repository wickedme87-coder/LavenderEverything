package com.example.data.billing

enum class SubscriptionPlanTier(
    val title: String,
    val subtitle: String,
    val billingPeriodLabel: String,
    val billingCycleIso: String,
    val basePlanId: String,
    val standaloneProductId: String,
    val badge: String?,
    val perks: List<String>
) {
    WEEKLY(
        title = "Weekly Pass",
        subtitle = "Short-term boost for weekend park meetups",
        billingPeriodLabel = "Billed every week",
        billingCycleIso = "P1W",
        basePlanId = "weekly",
        standaloneProductId = "pawmates_plus_weekly",
        badge = "Flexible",
        perks = listOf(
            "Unlimited Super Paws",
            "See who liked your pet nearby",
            "Priority park meetup badges"
        )
    ),
    MONTHLY(
        title = "Monthly Plus",
        subtitle = "Full playmate matching & walk insights every month",
        billingPeriodLabel = "Billed monthly",
        billingCycleIso = "P1M",
        basePlanId = "monthly",
        standaloneProductId = "pawmates_plus_monthly",
        badge = "Most Popular",
        perks = listOf(
            "Everything in Weekly Pass",
            "Unlimited multi-pet profiles & discovery boosts",
            "Full GPS walk history & compatibility breakdowns"
        )
    ),
    YEARLY(
        title = "Yearly Pro",
        subtitle = "Year-round playdates, activity insights & priority visibility",
        billingPeriodLabel = "Billed annually",
        billingCycleIso = "P1Y",
        basePlanId = "yearly",
        standaloneProductId = "pawmates_plus_yearly",
        badge = "Best Value",
        perks = listOf(
            "Everything in Monthly Plus",
            "Lowest equivalent monthly rate",
            "Verified pack leader badge on discovery cards"
        )
    );

    companion object {
        const val SHARED_SUBSCRIPTION_PRODUCT_ID = "pawmates_plus"

        val allQueriedProductIds: List<String> = listOf(
            SHARED_SUBSCRIPTION_PRODUCT_ID,
            WEEKLY.standaloneProductId,
            MONTHLY.standaloneProductId,
            YEARLY.standaloneProductId
        )

        fun fromPlayIdentifiers(
            productId: String,
            basePlanId: String? = null,
            billingPeriodIso: String? = null
        ): SubscriptionPlanTier? {
            val normalizedBase = basePlanId?.trim()?.lowercase()
            val normalizedProduct = productId.trim().lowercase()
            val normalizedPeriod = billingPeriodIso?.trim()?.uppercase()

            entries.firstOrNull { it.standaloneProductId == normalizedProduct }?.let { return it }
            if (!normalizedBase.isNullOrBlank()) {
                entries.firstOrNull {
                    normalizedBase == it.basePlanId || normalizedBase.contains(it.basePlanId)
                }?.let { return it }
            }
            return when (normalizedPeriod) {
                "P1W", "P7D" -> WEEKLY
                "P1M" -> MONTHLY
                "P1Y", "P12M" -> YEARLY
                else -> null
            }
        }
    }
}

enum class BillingConnectionStatus {
    IDLE,
    CONNECTING,
    CONNECTED,
    UNAVAILABLE,
    ERROR
}

data class SubscriptionOfferUi(
    val tier: SubscriptionPlanTier,
    val formattedPrice: String?,
    val introOfferLabel: String?,
    val productId: String,
    val basePlanId: String,
    val isPlayOfferLoaded: Boolean,
    val isCurrentPlan: Boolean
)

data class ActiveSubscriptionInfo(
    val productId: String,
    val tier: SubscriptionPlanTier?,
    val purchaseToken: String,
    val isAcknowledged: Boolean,
    val isAutoRenewing: Boolean,
    val isPending: Boolean
)

data class BillingUiState(
    val connectionStatus: BillingConnectionStatus = BillingConnectionStatus.IDLE,
    val isLoadingOffers: Boolean = false,
    val offers: List<SubscriptionOfferUi> = defaultSubscriptionOffers(),
    val activeSubscription: ActiveSubscriptionInfo? = null,
    val hasPendingPurchase: Boolean = false,
    val statusMessage: String? = null
) {
    val isStoreCatalogReady: Boolean
        get() = offers.any { it.isPlayOfferLoaded }

    val hasActiveEntitlement: Boolean
        get() = activeSubscription != null && !activeSubscription.isPending
}

fun defaultSubscriptionOffers(activeTier: SubscriptionPlanTier? = null): List<SubscriptionOfferUi> {
    return SubscriptionPlanTier.entries.map { tier ->
        SubscriptionOfferUi(
            tier = tier,
            formattedPrice = null,
            introOfferLabel = null,
            productId = SubscriptionPlanTier.SHARED_SUBSCRIPTION_PRODUCT_ID,
            basePlanId = tier.basePlanId,
            isPlayOfferLoaded = false,
            isCurrentPlan = activeTier == tier
        )
    }
}

fun formatBillingPeriodSuffix(billingPeriodIso: String?): String {
    return when (billingPeriodIso?.trim()?.uppercase()) {
        "P1W", "P7D" -> "/ week"
        "P1M" -> "/ month"
        "P1Y", "P12M" -> "/ year"
        else -> ""
    }
}
