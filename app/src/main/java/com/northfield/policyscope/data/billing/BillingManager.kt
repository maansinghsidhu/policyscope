package com.northfield.policyscope.data.billing

import android.app.Activity
import android.content.Context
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

enum class PlanSku(
    val productId: String,
    val isSubscription: Boolean,
    val fallbackPrice: String,
) {
    MONTHLY("policyscope_pro_monthly", true, "$4.99/mo"),
    YEARLY("policyscope_pro_yearly", true, "$29.99/yr"),
    LIFETIME("policyscope_pro_lifetime", false, "$54.99"),
}

data class BillingUiState(
    val hasActivePlayEntitlement: Boolean = false,
    val isBillingConnected: Boolean = false,
    val isPendingPurchase: Boolean = false,
    val productPrices: Map<String, String> = PlanSku.entries.associate { it.productId to it.fallbackPrice },
    val statusMessage: String? = null,
)

class BillingManager(
    context: Context,
) : PurchasesUpdatedListener {

    private val stateFlow = MutableStateFlow(BillingUiState())
    val billingState: StateFlow<BillingUiState> = stateFlow.asStateFlow()

    private val productDetailsMap = mutableMapOf<String, ProductDetails>()

    private val billingClient: BillingClient =
        BillingClient.newBuilder(context.applicationContext)
            .setListener(this)
            .enablePendingPurchases(
                PendingPurchasesParams.newBuilder()
                    .enableOneTimeProducts()
                    .enablePrepaidPlans()
                    .build(),
            )
            .build()

    fun startConnection() {
        if (billingClient.isReady) {
            queryCatalogAndEntitlements()
            return
        }
        runCatching {
            billingClient.startConnection(
                object : BillingClientStateListener {
                    override fun onBillingSetupFinished(result: BillingResult) {
                        val ok = result.responseCode == BillingClient.BillingResponseCode.OK
                        stateFlow.update { it.copy(isBillingConnected = ok) }
                        if (ok) {
                            queryCatalogAndEntitlements()
                        }
                    }

                    override fun onBillingServiceDisconnected() {
                        stateFlow.update { it.copy(isBillingConnected = false) }
                    }
                },
            )
        }
    }

    fun onResumeReconcile() {
        if (billingClient.isReady) {
            refreshEntitlements()
        } else {
            startConnection()
        }
    }

    fun refreshEntitlements() {
        if (!billingClient.isReady) return
        val ownedProducts = mutableSetOf<String>()
        var pendingFound = false

        billingClient.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder()
                .setProductType(BillingClient.ProductType.SUBS)
                .build(),
        ) { subsResult, subsPurchases ->
            if (subsResult.responseCode == BillingClient.BillingResponseCode.OK) {
                processPurchasesList(subsPurchases, ownedProducts) { pendingFound = true }
            }
            billingClient.queryPurchasesAsync(
                QueryPurchasesParams.newBuilder()
                    .setProductType(BillingClient.ProductType.INAPP)
                    .build(),
            ) { inAppResult, inAppPurchases ->
                if (inAppResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    processPurchasesList(inAppPurchases, ownedProducts) { pendingFound = true }
                }
                val hasEntitlement = ownedProducts.any { id ->
                    PlanSku.entries.any { it.productId == id }
                }
                stateFlow.update {
                    it.copy(
                        hasActivePlayEntitlement = hasEntitlement,
                        isPendingPurchase = pendingFound,
                    )
                }
            }
        }
    }

    fun restorePurchases() {
        if (billingClient.isReady) {
            refreshEntitlements()
            stateFlow.update { it.copy(statusMessage = "Purchases refreshed from Google Play.") }
        } else {
            startConnection()
            stateFlow.update { it.copy(statusMessage = "Connecting to Google Play Billing...") }
        }
    }

    fun launchPurchase(
        activity: Activity,
        sku: PlanSku,
    ) {
        val details = productDetailsMap[sku.productId]
        if (!billingClient.isReady || details == null) {
            stateFlow.update {
                it.copy(
                    statusMessage = "Play Store catalog unavailable offline. Use Debug Pro Preview to test Pro features.",
                )
            }
            return
        }

        val productParamsBuilder = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)

        if (sku.isSubscription) {
            val offerToken = details.subscriptionOfferDetails?.firstOrNull()?.offerToken
            if (offerToken != null) {
                productParamsBuilder.setOfferToken(offerToken)
            }
        }

        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParamsBuilder.build()))
            .build()

        billingClient.launchBillingFlow(activity, flowParams)
    }

    fun clearStatusMessage() {
        stateFlow.update { it.copy(statusMessage = null) }
    }

    override fun onPurchasesUpdated(
        result: BillingResult,
        purchases: MutableList<Purchase>?,
    ) {
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                if (purchases != null) {
                    val owned = mutableSetOf<String>()
                    var pending = false
                    processPurchasesList(purchases, owned) { pending = true }
                    stateFlow.update {
                        it.copy(
                            hasActivePlayEntitlement = it.hasActivePlayEntitlement || owned.isNotEmpty(),
                            isPendingPurchase = pending,
                            statusMessage = if (pending) {
                                "Purchase pending verification."
                            } else {
                                "PolicyScope Pro unlocked."
                            },
                        )
                    }
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                stateFlow.update { it.copy(statusMessage = "Purchase canceled.") }
            }
            else -> {
                stateFlow.update { it.copy(statusMessage = "Billing status: ${result.debugMessage}") }
            }
        }
    }

    private fun queryCatalogAndEntitlements() {
        querySubsDetails()
        queryInAppDetails()
        refreshEntitlements()
    }

    private fun querySubsDetails() {
        val products = PlanSku.entries.filter { it.isSubscription }.map { sku ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(sku.productId)
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(products)
            .build()

        billingClient.queryProductDetailsAsync(params) { result, queryResult ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                val updates = mutableMapOf<String, String>()
                for (details in queryResult.productDetailsList) {
                    productDetailsMap[details.productId] = details
                    val price = details.subscriptionOfferDetails
                        ?.firstOrNull()
                        ?.pricingPhases
                        ?.pricingPhaseList
                        ?.firstOrNull()
                        ?.formattedPrice
                    if (price != null) {
                        updates[details.productId] = price
                    }
                }
                if (updates.isNotEmpty()) {
                    stateFlow.update { it.copy(productPrices = it.productPrices + updates) }
                }
            }
        }
    }

    private fun queryInAppDetails() {
        val products = PlanSku.entries.filter { !it.isSubscription }.map { sku ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(sku.productId)
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(products)
            .build()

        billingClient.queryProductDetailsAsync(params) { result, queryResult ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                val updates = mutableMapOf<String, String>()
                for (details in queryResult.productDetailsList) {
                    productDetailsMap[details.productId] = details
                    val price = details.oneTimePurchaseOfferDetails?.formattedPrice
                    if (price != null) {
                        updates[details.productId] = price
                    }
                }
                if (updates.isNotEmpty()) {
                    stateFlow.update { it.copy(productPrices = it.productPrices + updates) }
                }
            }
        }
    }

    private fun processPurchasesList(
        purchases: List<Purchase>,
        ownedOut: MutableSet<String>,
        onPending: () -> Unit,
    ) {
        for (purchase in purchases) {
            when (purchase.purchaseState) {
                Purchase.PurchaseState.PURCHASED -> {
                    ownedOut.addAll(purchase.products)
                    if (!purchase.isAcknowledged) {
                        val ackParams = AcknowledgePurchaseParams.newBuilder()
                            .setPurchaseToken(purchase.purchaseToken)
                            .build()
                        billingClient.acknowledgePurchase(ackParams) { }
                    }
                }
                Purchase.PurchaseState.PENDING -> onPending()
                else -> Unit
            }
        }
    }
}
