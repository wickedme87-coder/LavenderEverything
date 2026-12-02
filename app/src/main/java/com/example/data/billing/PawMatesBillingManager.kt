package com.example.data.billing

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

private const val TAG = "PawMatesBilling"

private data class LoadedPlayOffer(
    val tier: SubscriptionPlanTier,
    val productDetails: ProductDetails,
    val offerToken: String,
    val basePlanId: String,
    val formattedPrice: String,
    val introOfferLabel: String?
)

class PawMatesBillingManager(context: Context) {

    private val appContext = context.applicationContext
    private val _uiState = MutableStateFlow(BillingUiState())
    val uiState: StateFlow<BillingUiState> = _uiState.asStateFlow()

    @Volatile
    private var loadedOffersByTier: Map<SubscriptionPlanTier, LoadedPlayOffer> = emptyMap()

    private val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                handlePurchasesList(purchases.orEmpty(), fromRestore = false)
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _uiState.update { it.copy(statusMessage = "Subscription checkout canceled.") }
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                queryExistingSubscriptions(fromRestore = true)
            }
            else -> {
                val message = billingResult.debugMessage.ifBlank {
                    "Google Play Billing could not complete checkout (code ${billingResult.responseCode})."
                }
                _uiState.update { it.copy(statusMessage = message) }
            }
        }
    }

    private val billingClient: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(purchasesUpdatedListener)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .enablePrepaidPlans()
                .build()
        )
        .enableAutoServiceReconnection()
        .build()

    fun startConnection() {
        if (billingClient.isReady) {
            querySubscriptionCatalog()
            queryExistingSubscriptions(fromRestore = false)
            return
        }
        _uiState.update {
            it.copy(
                connectionStatus = BillingConnectionStatus.CONNECTING,
                isLoadingOffers = true
            )
        }
        runCatching {
            billingClient.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(billingResult: BillingResult) {
                    if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                        _uiState.update {
                            it.copy(
                                connectionStatus = BillingConnectionStatus.CONNECTED,
                                statusMessage = null
                            )
                        }
                        querySubscriptionCatalog()
                        queryExistingSubscriptions(fromRestore = false)
                    } else {
                        val status = if (
                            billingResult.responseCode == BillingClient.BillingResponseCode.BILLING_UNAVAILABLE ||
                            billingResult.responseCode == BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE
                        ) {
                            BillingConnectionStatus.UNAVAILABLE
                        } else {
                            BillingConnectionStatus.ERROR
                        }
                        Log.w(TAG, "Billing setup returned code=${billingResult.responseCode}: ${billingResult.debugMessage}")
                        _uiState.update {
                            it.copy(
                                connectionStatus = status,
                                isLoadingOffers = false,
                                statusMessage = "Google Play Billing unavailable on this device (${billingResult.responseCode})."
                            )
                        }
                    }
                }

                override fun onBillingServiceDisconnected() {
                    Log.w(TAG, "Google Play Billing service disconnected; auto-reconnection enabled.")
                    _uiState.update {
                        it.copy(
                            connectionStatus = BillingConnectionStatus.UNAVAILABLE,
                            isLoadingOffers = false
                        )
                    }
                }
            })
        }.onFailure { err ->
            Log.e(TAG, "Failed to start BillingClient connection", err)
            _uiState.update {
                it.copy(
                    connectionStatus = BillingConnectionStatus.ERROR,
                    isLoadingOffers = false,
                    statusMessage = "Unable to connect to Google Play Billing on this device."
                )
            }
        }
    }

    fun refresh() {
        if (!billingClient.isReady) {
            startConnection()
        } else {
            querySubscriptionCatalog()
            queryExistingSubscriptions(fromRestore = false)
        }
    }

    fun restorePurchases() {
        if (!billingClient.isReady) {
            startConnection()
            return
        }
        queryExistingSubscriptions(fromRestore = true)
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun launchSubscriptionPurchase(activity: Activity, tier: SubscriptionPlanTier): Boolean {
        val loadedOffer = loadedOffersByTier[tier]
        if (loadedOffer == null) {
            _uiState.update {
                it.copy(
                    statusMessage = "Google Play product '${loadedOfferProductHint(tier)}' is not published in Play Console yet."
                )
            }
            return false
        }

        val productParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(loadedOffer.productDetails)
            .setOfferToken(loadedOffer.offerToken)
            .build()

        val flowBuilder = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParams))

        val currentPurchase = _uiState.value.activeSubscription
        if (currentPurchase != null &&
            !currentPurchase.isPending &&
            currentPurchase.purchaseToken.isNotBlank() &&
            currentPurchase.tier != tier
        ) {
            flowBuilder.setSubscriptionUpdateParams(
                BillingFlowParams.SubscriptionUpdateParams.newBuilder()
                    .setOldPurchaseToken(currentPurchase.purchaseToken)
                    .setSubscriptionReplacementMode(
                        BillingFlowParams.SubscriptionUpdateParams.ReplacementMode.WITH_TIME_PRORATION
                    )
                    .build()
            )
        }

        val result = billingClient.launchBillingFlow(activity, flowBuilder.build())
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            _uiState.update {
                it.copy(
                    statusMessage = result.debugMessage.ifBlank {
                        "Could not open Google Play checkout (code ${result.responseCode})."
                    }
                )
            }
            return false
        }
        return true
    }

    fun openPlaySubscriptionsManagement(context: Context) {
        val packageUri = Uri.parse(
            "https://play.google.com/store/account/subscriptions?package=${context.packageName}"
        )
        val intent = Intent(Intent.ACTION_VIEW, packageUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            context.startActivity(intent)
        }.onFailure {
            val fallback = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://play.google.com/store/account/subscriptions")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(fallback) }
        }
    }

    fun destroy() {
        runCatching { billingClient.endConnection() }
    }

    private fun querySubscriptionCatalog() {
        val subsFeatureResult = billingClient.isFeatureSupported(BillingClient.FeatureType.SUBSCRIPTIONS)
        if (subsFeatureResult.responseCode != BillingClient.BillingResponseCode.OK) {
            _uiState.update {
                it.copy(
                    isLoadingOffers = false,
                    statusMessage = "Subscriptions are not supported by this version of Google Play."
                )
            }
            return
        }

        _uiState.update { it.copy(isLoadingOffers = true) }

        val productList = SubscriptionPlanTier.allQueriedProductIds.map { productId ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(productId)
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        }

        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        billingClient.queryProductDetailsAsync(params) { billingResult, queryProductDetailsResult ->
            if (billingResult.responseCode != BillingClient.BillingResponseCode.OK) {
                Log.w(TAG, "queryProductDetailsAsync failed: ${billingResult.responseCode} ${billingResult.debugMessage}")
                _uiState.update {
                    it.copy(
                        isLoadingOffers = false,
                        statusMessage = "Unable to load Google Play subscription plans (${billingResult.responseCode})."
                    )
                }
                return@queryProductDetailsAsync
            }

            val resolvedOffers = mutableMapOf<SubscriptionPlanTier, LoadedPlayOffer>()
            queryProductDetailsResult.productDetailsList.forEach { details ->
                details.subscriptionOfferDetails.orEmpty().forEach { offer ->
                    val phases = offer.pricingPhases.pricingPhaseList
                    val recurringPhase = phases.lastOrNull() ?: return@forEach
                    val tier = SubscriptionPlanTier.fromPlayIdentifiers(
                        productId = details.productId,
                        basePlanId = offer.basePlanId,
                        billingPeriodIso = recurringPhase.billingPeriod
                    ) ?: return@forEach

                    val introPhase = if (phases.size > 1) phases.firstOrNull() else null
                    val introLabel = introPhase?.let { phase ->
                        if (phase.priceAmountMicros == 0L) {
                            "Free trial (${formatBillingPeriodCount(phase.billingPeriod)})"
                        } else {
                            "Intro ${phase.formattedPrice}"
                        }
                    }

                    val existing = resolvedOffers[tier]
                    // Prefer offers with an intro/trial phase if multiple offers match a tier.
                    if (existing == null || (existing.introOfferLabel == null && introLabel != null)) {
                        resolvedOffers[tier] = LoadedPlayOffer(
                            tier = tier,
                            productDetails = details,
                            offerToken = offer.offerToken,
                            basePlanId = offer.basePlanId,
                            formattedPrice = recurringPhase.formattedPrice,
                            introOfferLabel = introLabel
                        )
                    }
                }
            }

            loadedOffersByTier = resolvedOffers
            val activeTier = _uiState.value.activeSubscription?.tier
            val offerUiList = SubscriptionPlanTier.entries.map { tier ->
                val loaded = resolvedOffers[tier]
                SubscriptionOfferUi(
                    tier = tier,
                    formattedPrice = loaded?.formattedPrice,
                    introOfferLabel = loaded?.introOfferLabel,
                    productId = loaded?.productDetails?.productId
                        ?: SubscriptionPlanTier.SHARED_SUBSCRIPTION_PRODUCT_ID,
                    basePlanId = loaded?.basePlanId ?: tier.basePlanId,
                    isPlayOfferLoaded = loaded != null,
                    isCurrentPlan = activeTier == tier
                )
            }

            _uiState.update {
                it.copy(
                    isLoadingOffers = false,
                    offers = offerUiList
                )
            }
        }
    }

    private fun queryExistingSubscriptions(fromRestore: Boolean) {
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        billingClient.queryPurchasesAsync(params) { billingResult, purchases ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                handlePurchasesList(purchases, fromRestore = fromRestore)
            } else if (fromRestore) {
                _uiState.update {
                    it.copy(statusMessage = "Could not check Play Store purchases (${billingResult.responseCode}).")
                }
            }
        }
    }

    private fun handlePurchasesList(purchases: List<Purchase>, fromRestore: Boolean) {
        val purchasedSub = purchases.firstOrNull {
            it.purchaseState == Purchase.PurchaseState.PURCHASED
        }
        val pendingSub = purchases.firstOrNull {
            it.purchaseState == Purchase.PurchaseState.PENDING
        }

        if (purchasedSub != null) {
            if (!purchasedSub.isAcknowledged) {
                val ackParams = AcknowledgePurchaseParams.newBuilder()
                    .setPurchaseToken(purchasedSub.purchaseToken)
                    .build()
                billingClient.acknowledgePurchase(ackParams) { ackResult ->
                    Log.d(TAG, "acknowledgePurchase code=${ackResult.responseCode}")
                }
            }

            val productId = purchasedSub.products.firstOrNull().orEmpty()
            val matchedTier = SubscriptionPlanTier.fromPlayIdentifiers(productId = productId)
                ?: loadedOffersByTier.values.firstOrNull {
                    it.productDetails.productId == productId
                }?.tier

            val info = ActiveSubscriptionInfo(
                productId = productId,
                tier = matchedTier,
                purchaseToken = purchasedSub.purchaseToken,
                isAcknowledged = true,
                isAutoRenewing = purchasedSub.isAutoRenewing,
                isPending = false
            )
            _uiState.update { state ->
                state.copy(
                    activeSubscription = info,
                    hasPendingPurchase = false,
                    offers = state.offers.map { offer ->
                        offer.copy(isCurrentPlan = matchedTier == offer.tier)
                    },
                    statusMessage = if (fromRestore) {
                        "Restored active PawMates+ subscription!"
                    } else {
                        "Welcome to PawMates+! Subscription active."
                    }
                )
            }
        } else if (pendingSub != null) {
            val productId = pendingSub.products.firstOrNull().orEmpty()
            val matchedTier = SubscriptionPlanTier.fromPlayIdentifiers(productId = productId)
            _uiState.update { state ->
                state.copy(
                    activeSubscription = ActiveSubscriptionInfo(
                        productId = productId,
                        tier = matchedTier,
                        purchaseToken = pendingSub.purchaseToken,
                        isAcknowledged = false,
                        isAutoRenewing = pendingSub.isAutoRenewing,
                        isPending = true
                    ),
                    hasPendingPurchase = true,
                    statusMessage = "Purchase is pending Google Play payment confirmation."
                )
            }
        } else {
            _uiState.update { state ->
                state.copy(
                    activeSubscription = null,
                    hasPendingPurchase = false,
                    offers = state.offers.map { it.copy(isCurrentPlan = false) },
                    statusMessage = if (fromRestore) "No active PawMates+ subscription found on this Google Play account." else state.statusMessage
                )
            }
        }
    }

    private fun loadedOfferProductHint(tier: SubscriptionPlanTier): String {
        return "${SubscriptionPlanTier.SHARED_SUBSCRIPTION_PRODUCT_ID} (${tier.basePlanId}) / ${tier.standaloneProductId}"
    }

    private fun formatBillingPeriodCount(isoPeriod: String): String {
        return when (isoPeriod.trim().uppercase()) {
            "P3D" -> "3 days"
            "P7D", "P1W" -> "7 days"
            "P14D", "P2W" -> "2 weeks"
            "P1M" -> "1 month"
            else -> isoPeriod
        }
    }
}
