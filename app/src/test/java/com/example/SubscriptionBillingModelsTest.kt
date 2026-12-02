package com.example

import com.example.data.billing.ActiveSubscriptionInfo
import com.example.data.billing.BillingUiState
import com.example.data.billing.SubscriptionPlanTier
import com.example.data.billing.defaultSubscriptionOffers
import com.example.data.billing.formatBillingPeriodSuffix
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SubscriptionBillingModelsTest {

    @Test
    fun `fromPlayIdentifiers resolves weekly monthly and yearly tiers across base plans and product IDs`() {
        assertEquals(
            SubscriptionPlanTier.WEEKLY,
            SubscriptionPlanTier.fromPlayIdentifiers(
                productId = SubscriptionPlanTier.SHARED_SUBSCRIPTION_PRODUCT_ID,
                basePlanId = "weekly",
                billingPeriodIso = "P1W"
            )
        )
        assertEquals(
            SubscriptionPlanTier.MONTHLY,
            SubscriptionPlanTier.fromPlayIdentifiers(
                productId = SubscriptionPlanTier.SHARED_SUBSCRIPTION_PRODUCT_ID,
                basePlanId = "monthly",
                billingPeriodIso = "P1M"
            )
        )
        assertEquals(
            SubscriptionPlanTier.YEARLY,
            SubscriptionPlanTier.fromPlayIdentifiers(
                productId = SubscriptionPlanTier.SHARED_SUBSCRIPTION_PRODUCT_ID,
                basePlanId = "yearly",
                billingPeriodIso = "P1Y"
            )
        )
        assertEquals(
            SubscriptionPlanTier.WEEKLY,
            SubscriptionPlanTier.fromPlayIdentifiers("pawmates_plus_weekly")
        )
        assertEquals(
            SubscriptionPlanTier.MONTHLY,
            SubscriptionPlanTier.fromPlayIdentifiers("pawmates_plus_monthly")
        )
        assertEquals(
            SubscriptionPlanTier.YEARLY,
            SubscriptionPlanTier.fromPlayIdentifiers("pawmates_plus_yearly")
        )
        assertNull(SubscriptionPlanTier.fromPlayIdentifiers("unknown_sku"))
    }

    @Test
    fun `defaultSubscriptionOffers includes all three cadences and marks active tier`() {
        val offers = defaultSubscriptionOffers(activeTier = SubscriptionPlanTier.YEARLY)
        assertEquals(3, offers.size)
        assertEquals(
            listOf(
                SubscriptionPlanTier.WEEKLY,
                SubscriptionPlanTier.MONTHLY,
                SubscriptionPlanTier.YEARLY
            ),
            offers.map { it.tier }
        )
        assertFalse(offers[0].isCurrentPlan)
        assertFalse(offers[1].isCurrentPlan)
        assertTrue(offers[2].isCurrentPlan)
    }

    @Test
    fun `billingPeriodSuffix and active entitlement reflect pending vs purchased state`() {
        assertEquals("/ week", formatBillingPeriodSuffix("P1W"))
        assertEquals("/ month", formatBillingPeriodSuffix("P1M"))
        assertEquals("/ year", formatBillingPeriodSuffix("P1Y"))

        val pendingState = BillingUiState(
            activeSubscription = ActiveSubscriptionInfo(
                productId = "pawmates_plus",
                tier = SubscriptionPlanTier.MONTHLY,
                purchaseToken = "tok_pending",
                isAcknowledged = false,
                isAutoRenewing = true,
                isPending = true
            ),
            hasPendingPurchase = true
        )
        assertFalse(pendingState.hasActiveEntitlement)

        val activeState = pendingState.copy(
            activeSubscription = pendingState.activeSubscription?.copy(
                isPending = false,
                isAcknowledged = true
            ),
            hasPendingPurchase = false
        )
        assertTrue(activeState.hasActiveEntitlement)
    }
}
