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
    val fallbackPriceLabel: String,
    val liveFormattedPrice: String? = null,
    val isSubscription: Boolean,
    val badge: String? = null,
    val features: List<String>,
)

@Keep
data class BillingUiState(
    val isPlayConnected: Boolean = false,
    val isProUnlocked: Boolean = false,
    val activePlanId: String? = null,
    val statusMessage: String = "Connecting to Google Play Billing...",
    val productDetailsById: Map<String, ProductDetails> = emptyMap(),
    val isProcessingPurchase: Boolean = false,
) {
    fun displayPriceFor(item: BillingPlanCatalogItem): String {
        val details = productDetailsById[item.productId] ?: return item.fallbackPriceLabel
        return if (item.isSubscription) {
            details.subscriptionOfferDetails
                ?.firstOrNull()
                ?.pricingPhases
                ?.pricingPhaseList
                ?.firstOrNull()
                ?.formattedPrice
                ?: item.fallbackPriceLabel
        } else {
            details.oneTimePurchaseOfferDetails?.formattedPrice ?: item.fallbackPriceLabel
        }
    }

    fun hasLiveStoreProduct(productId: String): Boolean = productDetailsById.containsKey(productId)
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
                if (purchases != null) {
                    handlePurchases(purchases)
                }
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
                        statusMessage = "Play Billing returned ${billingResult.debugMessage.ifBlank { "code ${billingResult.responseCode}" }}.",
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
                                statusMessage = "Connected to Google Play Billing.",
                            )
                        }
                        queryCatalogAndPurchases()
                    } else {
                        _billingState.update {
                            it.copy(
                                isPlayConnected = false,
                                statusMessage = "Play Store billing unavailable on this device/build (${billingResult.debugMessage.ifBlank { "code ${billingResult.responseCode}" }}).",
                            )
                        }
                    }
                }

                override fun onBillingServiceDisconnected() {
                    _billingState.update {
                        it.copy(
                            isPlayConnected = false,
                            statusMessage = "Disconnected from Google Play Billing. Tap Restore Purchases to reconnect.",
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
                it.copy(statusMessage = "Connecting to Google Play Billing. Please try again in a moment.")
            }
            return
        }
        val details = _billingState.value.productDetailsById[productId]
        if (details == null) {
            _billingState.update {
                it.copy(
                    statusMessage = "SKU '$productId' is not live in Play Console yet. Create it under Monetize > Products / Subscriptions to enable checkout.",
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
                    it.copy(statusMessage = "No active base plan / offer token found for $productId in Play Console.")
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
                    statusMessage = "Could not open Play checkout: ${result.debugMessage}",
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
                    "Play Billing connected. Add SKUs (bennu_pro_monthly, bennu_pro_annual, bennu_enterprise_lifetime) in Play Console to activate checkout."
                } else {
                    "Play Billing ready (${updatedMap.size} live products loaded)."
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
        val allActive = mutableListOf<Purchase>()
        val subsParams = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        val inAppParams = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()

        billingClient.queryPurchasesAsync(subsParams) { subsResult, subsList ->
            if (subsResult.responseCode == BillingClient.BillingResponseCode.OK) {
                allActive.addAll(subsList)
            }
            billingClient.queryPurchasesAsync(inAppParams) { inAppResult, inAppList ->
                if (inAppResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    allActive.addAll(inAppList)
                }
                handlePurchases(allActive)
            }
        }
    }

    private fun handlePurchases(purchases: List<Purchase>) {
        val owned = purchases.filter { it.purchaseState == Purchase.PurchaseState.PURCHASED }
        owned.forEach { purchase ->
            if (!purchase.isAcknowledged) {
                val ackParams = AcknowledgePurchaseParams.newBuilder()
                    .setPurchaseToken(purchase.purchaseToken)
                    .build()
                billingClient.acknowledgePurchase(ackParams) { }
            }
        }

        val activeProductId = owned
            .flatMap { it.products }
            .firstOrNull { id ->
                id == BennuBillingProducts.ENTERPRISE_LIFETIME ||
                    id == BennuBillingProducts.PRO_ANNUAL ||
                    id == BennuBillingProducts.PRO_MONTHLY
            }

        val isUnlocked = activeProductId != null
        _billingState.update { current ->
            current.copy(
                isProUnlocked = isUnlocked,
                activePlanId = activeProductId,
                isProcessingPurchase = false,
                statusMessage = if (isUnlocked) {
                    "Active Bennu Pro license verified ($activeProductId)."
                } else {
                    current.statusMessage
                },
            )
        }
        onEntitlementChanged(isUnlocked, activeProductId)
    }

    companion object {
        val catalogItems: List<BillingPlanCatalogItem> = listOf(
            BillingPlanCatalogItem(
                productId = BennuBillingProducts.PRO_MONTHLY,
                title = "Bennu Pro Monthly",
                subtitle = "Project Engineers & Coastal Analysts",
                fallbackPriceLabel = "$29.00 / mo",
                isSubscription = true,
                features = listOf(
                    "Custom sponsor / organization header on 4-page PDF dossiers",
                    "Unlimited CSV & JSON 8,760-hr SCADA telemetry exports",
                    "Priority access to AI Engineering & Permitting Advisor templates",
                ),
            ),
            BillingPlanCatalogItem(
                productId = BennuBillingProducts.PRO_ANNUAL,
                title = "Bennu Pro Annual",
                subtitle = "Save ~28% vs. monthly • Best for Project Sponsors",
                fallbackPriceLabel = "$249.00 / yr",
                isSubscription = true,
                badge = "BEST VALUE",
                features = listOf(
                    "Everything in Bennu Pro Monthly",
                    "Licensed commercial use for grant & investor data rooms",
                    "Multi-site Kona vs. La Jolla due diligence exports",
                ),
            ),
            BillingPlanCatalogItem(
                productId = BennuBillingProducts.ENTERPRISE_LIFETIME,
                title = "Enterprise Site License",
                subtitle = "One-time purchase • EPCs, Utilities & Port Authorities",
                fallbackPriceLabel = "$499.00 one-time",
                isSubscription = false,
                badge = "ONE-TIME",
                features = listOf(
                    "Perpetual commercial license for white-label PDF dossiers",
                    "Priority onboarding for bespoke site bathymetry & offtake modeling",
                    "Includes full engineering & finance tornado sensitivity packs",
                ),
            ),
        )
    }
}
