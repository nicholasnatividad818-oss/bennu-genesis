package com.example.billing

import android.app.Activity
import android.content.Context
import androidx.annotation.Keep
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

object BennuBillingProducts {
    const val PRO_MONTHLY = "bennu_pro_monthly"
    const val PRO_ANNUAL = "bennu_pro_annual"
    const val ENTERPRISE_LIFETIME = "bennu_enterprise_lifetime"

    val subscriptionIds = listOf(PRO_MONTHLY, PRO_ANNUAL)
    val inAppIds = listOf(ENTERPRISE_LIFETIME)
}

@Keep
data class BillingPlanCatalogItem(
    val productId: String,
    val title: String,
    val subtitle: String,
    val isSubscription: Boolean,
    val badge: String? = null,
    val features: List<String>,
)

@Keep
data class BillingUiState(
    val isPlayConnected: Boolean = false,
    val isProUnlocked: Boolean = false,
    val activePlanId: String? = null,
    val statusMessage: String = "Connecting to Google Play…",
    val productDetailsById: Map<String, ProductDetails> = emptyMap(),
    val isProcessingPurchase: Boolean = false,
) {
    /** The price Google Play will charge, or null until Play has returned it. */
    fun displayPriceFor(item: BillingPlanCatalogItem): String? {
        val details = productDetailsById[item.productId] ?: return null
        if (!item.isSubscription) {
            return details.oneTimePurchaseOfferDetails?.formattedPrice?.let { "$it once" }
        }
        // The last phase is the renewal price; earlier phases are trials or introductory offers.
        val renewal = details.subscriptionOfferDetails
            ?.firstOrNull()
            ?.pricingPhases
            ?.pricingPhaseList
            ?.lastOrNull()
            ?: return null
        val period = when (renewal.billingPeriod) {
            "P1M" -> " / month"
            "P1Y", "P12M" -> " / year"
            else -> ""
        }
        return renewal.formattedPrice + period
    }

    fun hasLiveStoreProduct(productId: String): Boolean = productDetailsById.containsKey(productId)
}

/** The parts of a Play purchase that decide whether Pro is unlocked. */
internal data class PurchaseRecord(val productIds: List<String>, val isPurchased: Boolean)

/** Everything owned, or null when either query failed and ownership is therefore unknown. */
internal fun <T> combinePurchaseQueries(subscriptions: List<T>?, inApp: List<T>?): List<T>? =
    if (subscriptions == null || inApp == null) null else subscriptions + inApp

/** The plan that unlocks Pro, or null. The lifetime license wins over a subscription. */
internal fun activePlanOf(purchases: List<PurchaseRecord>): String? {
    val owned = purchases.filter { it.isPurchased }.flatMap { it.productIds }
    return listOf(
        BennuBillingProducts.ENTERPRISE_LIFETIME,
        BennuBillingProducts.PRO_ANNUAL,
        BennuBillingProducts.PRO_MONTHLY,
    ).firstOrNull { it in owned }
}

class PlayBillingManager(
    context: Context,
    private val onEntitlementChanged: (isPro: Boolean, activePlanId: String?) -> Unit = { _, _ -> },
) {
    private val _billingState = MutableStateFlow(BillingUiState())
    val billingState: StateFlow<BillingUiState> = _billingState.asStateFlow()

    private val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                handleNewPurchases(purchases.orEmpty())
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _billingState.update {
                    it.copy(
                        isProcessingPurchase = false,
                        statusMessage = "Purchase canceled.",
                    )
                }
            }
            else -> {
                _billingState.update {
                    it.copy(
                        isProcessingPurchase = false,
                        statusMessage = "Google Play couldn't complete the purchase. Please try again.",
                    )
                }
            }
        }
    }

    private val billingClient: BillingClient = BillingClient.newBuilder(context.applicationContext)
        .setListener(purchasesUpdatedListener)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build(),
        )
        .enableAutoServiceReconnection()
        .build()

    fun startConnection() {
        if (billingClient.isReady) {
            queryCatalogAndPurchases()
            return
        }
        billingClient.startConnection(
            object : BillingClientStateListener {
                override fun onBillingSetupFinished(billingResult: BillingResult) {
                    if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                        _billingState.update {
                            it.copy(
                                isPlayConnected = true,
                                statusMessage = "Connected to Google Play.",
                            )
                        }
                        queryCatalogAndPurchases()
                    } else {
                        _billingState.update {
                            it.copy(
                                isPlayConnected = false,
                                statusMessage = "Google Play purchases aren't available on this device right now.",
                            )
                        }
                    }
                }

                override fun onBillingServiceDisconnected() {
                    _billingState.update {
                        it.copy(
                            isPlayConnected = false,
                            statusMessage = "Disconnected from Google Play. Tap Restore Purchases to reconnect.",
                        )
                    }
                }
            },
        )
    }

    fun restorePurchases() {
        if (!billingClient.isReady) {
            startConnection()
            return
        }
        _billingState.update { it.copy(statusMessage = "Checking Google Play purchases...") }
        queryActivePurchases()
    }

    fun launchPurchase(activity: Activity, productId: String) {
        if (!billingClient.isReady) {
            startConnection()
            _billingState.update {
                it.copy(statusMessage = "Connecting to Google Play. Please try again in a moment.")
            }
            return
        }
        val details = _billingState.value.productDetailsById[productId]
        if (details == null) {
            _billingState.update {
                it.copy(
                    statusMessage = "This plan isn't available right now. Please try again later.",
                )
            }
            return
        }

        val productParamsBuilder = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)

        if (details.productType == BillingClient.ProductType.SUBS) {
            val offerToken = details.subscriptionOfferDetails?.firstOrNull()?.offerToken
            if (offerToken.isNullOrBlank()) {
                _billingState.update {
                    it.copy(statusMessage = "This plan isn't available right now. Please try again later.")
                }
                return
            }
            productParamsBuilder.setOfferToken(offerToken)
        }

        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParamsBuilder.build()))
            .build()

        _billingState.update { it.copy(isProcessingPurchase = true) }
        val result = billingClient.launchBillingFlow(activity, flowParams)
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            _billingState.update {
                it.copy(
                    isProcessingPurchase = false,
                    statusMessage = "Couldn't open Google Play checkout. Please try again.",
                )
            }
        }
    }

    fun endConnection() {
        if (billingClient.isReady) {
            billingClient.endConnection()
        }
    }

    private fun queryCatalogAndPurchases() {
        queryProducts(BennuBillingProducts.subscriptionIds, BillingClient.ProductType.SUBS)
        queryProducts(BennuBillingProducts.inAppIds, BillingClient.ProductType.INAPP)
        queryActivePurchases()
    }

    private fun queryProducts(productIds: List<String>, productType: String) {
        val productList = productIds.map { id ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(id)
                .setProductType(productType)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        billingClient.queryProductDetailsAsync(params) { billingResult, productDetailsResult ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                val productDetailsList = productDetailsResult.productDetailsList
                val updatedMap = _billingState.value.productDetailsById.toMutableMap()
                productDetailsList.forEach { pd -> updatedMap[pd.productId] = pd }
                val message = if (updatedMap.isEmpty()) {
                    "Plans aren't available right now. Please try again later."
                } else {
                    "Connected to Google Play."
                }
                _billingState.update {
                    it.copy(
                        productDetailsById = updatedMap,
                        statusMessage = message,
                    )
                }
            }
        }
    }

    private fun queryActivePurchases() {
        queryPurchases(BillingClient.ProductType.SUBS) { subs ->
            queryPurchases(BillingClient.ProductType.INAPP) { inApp ->
                val owned = combinePurchaseQueries(subs, inApp)
                if (owned == null) {
                    // Play couldn't answer (offline, service error). That isn't proof that nothing
                    // was bought, so the saved entitlement stays as it is until a check succeeds.
                    _billingState.update {
                        it.copy(
                            isProcessingPurchase = false,
                            statusMessage = "Couldn't check your purchases with Google Play. Tap Restore to try again.",
                        )
                    }
                } else {
                    acknowledge(owned)
                    applyEntitlement(activePlanOf(owned.toRecords()))
                }
            }
        }
    }

    /** Calls [onResult] with the purchases, or null if Google Play returned an error. */
    private fun queryPurchases(productType: String, onResult: (List<Purchase>?) -> Unit) {
        val params = QueryPurchasesParams.newBuilder().setProductType(productType).build()
        billingClient.queryPurchasesAsync(params) { result, purchases ->
            onResult(purchases.takeIf { result.responseCode == BillingClient.BillingResponseCode.OK })
        }
    }

    /**
     * Purchases reported right after checkout. Play lists only what just changed, so this can turn
     * Pro on but never off.
     */
    private fun handleNewPurchases(purchases: List<Purchase>) {
        acknowledge(purchases)
        val plan = activePlanOf(purchases.toRecords())
        when {
            plan != null -> applyEntitlement(plan)
            purchases.any { it.purchaseState == Purchase.PurchaseState.PENDING } -> _billingState.update {
                it.copy(
                    isProcessingPurchase = false,
                    statusMessage = "Payment pending. Bennu Pro unlocks when Google Play confirms it.",
                )
            }
            else -> _billingState.update { it.copy(isProcessingPurchase = false) }
        }
    }

    private fun acknowledge(purchases: List<Purchase>) {
        purchases
            .filter { it.purchaseState == Purchase.PurchaseState.PURCHASED && !it.isAcknowledged }
            .forEach { purchase ->
                val params = AcknowledgePurchaseParams.newBuilder()
                    .setPurchaseToken(purchase.purchaseToken)
                    .build()
                // If this fails, the next purchase check finds it unacknowledged and retries.
                billingClient.acknowledgePurchase(params) { }
            }
    }

    private fun applyEntitlement(activePlanId: String?) {
        val isUnlocked = activePlanId != null
        _billingState.update { current ->
            current.copy(
                isProUnlocked = isUnlocked,
                activePlanId = activePlanId,
                isProcessingPurchase = false,
                statusMessage = if (isUnlocked) "Bennu Pro is active." else "No active Bennu Pro purchase found.",
            )
        }
        onEntitlementChanged(isUnlocked, activePlanId)
    }

    private fun List<Purchase>.toRecords() = map {
        PurchaseRecord(it.products, it.purchaseState == Purchase.PurchaseState.PURCHASED)
    }

    companion object {
        val catalogItems: List<BillingPlanCatalogItem> = listOf(
            BillingPlanCatalogItem(
                productId = BennuBillingProducts.PRO_MONTHLY,
                title = "Bennu Pro Monthly",
                subtitle = "Project Engineers & Coastal Analysts",
                isSubscription = true,
                features = listOf(
                    "4-page PDF dossier with your organization's name",
                    "CSV & JSON exports of the 24-hour and 12-month model results",
                    "Finance & Tornado Studio and Auto-Optimize sizing",
                ),
            ),
            BillingPlanCatalogItem(
                productId = BennuBillingProducts.PRO_ANNUAL,
                title = "Bennu Pro Annual",
                subtitle = "Billed once a year • Project Sponsors",
                isSubscription = true,
                badge = "BEST VALUE",
                features = listOf(
                    "Everything in Bennu Pro Monthly",
                    "Use your exports in grant and investor documents",
                ),
            ),
            BillingPlanCatalogItem(
                productId = BennuBillingProducts.ENTERPRISE_LIFETIME,
                title = "Enterprise Site License",
                subtitle = "One-time purchase • EPCs, Utilities & Port Authorities",
                isSubscription = false,
                badge = "ONE-TIME",
                features = listOf(
                    "Everything in Bennu Pro, with no renewal",
                    "Use your exports in grant and investor documents",
                ),
            ),
        )
    }
}
