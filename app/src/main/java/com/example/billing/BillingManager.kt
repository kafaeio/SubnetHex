package com.example.billing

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
import com.example.data.ProPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BillingUiState(
    val isPlayConnected: Boolean = false,
    val isProductAvailable: Boolean = false,
    val formattedPrice: String = "$3.99",
    val isLoading: Boolean = false,
    val statusMessage: String? = null
)

class BillingManager(
    context: Context,
    private val prefsRepo: ProPreferencesRepository
) : PurchasesUpdatedListener {

    companion object {
        const val PRO_PRODUCT_ID = "subnethex_pro_unlock"
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _billingState = MutableStateFlow(BillingUiState())
    val billingState: StateFlow<BillingUiState> = _billingState.asStateFlow()

    private var proProductDetails: ProductDetails? = null

    private val billingClient: BillingClient = BillingClient.newBuilder(context.applicationContext)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build()
        )
        .build()

    init {
        connectAndSync()
    }

    fun connectAndSync() {
        if (billingClient.isReady) {
            queryProductDetails()
            queryExistingPurchases()
            return
        }

        _billingState.update { it.copy(isLoading = true) }
        runCatching {
            billingClient.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(billingResult: BillingResult) {
                    if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                        _billingState.update {
                            it.copy(
                                isPlayConnected = true,
                                isLoading = false,
                                statusMessage = null
                            )
                        }
                        queryProductDetails()
                        queryExistingPurchases()
                    } else {
                        _billingState.update {
                            it.copy(
                                isPlayConnected = false,
                                isLoading = false,
                                statusMessage = "Google Play Billing unavailable (${billingResult.debugMessage.ifBlank { "code ${billingResult.responseCode}" }})."
                            )
                        }
                    }
                }

                override fun onBillingServiceDisconnected() {
                    _billingState.update { it.copy(isPlayConnected = false, isLoading = false) }
                }
            })
        }.onFailure { err ->
            _billingState.update {
                it.copy(
                    isPlayConnected = false,
                    isLoading = false,
                    statusMessage = "Play Billing unavailable in this environment (${err.localizedMessage ?: "unknown"})."
                )
            }
        }
    }

    private fun queryProductDetails() {
        val productList = listOf(
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(PRO_PRODUCT_ID)
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
        )
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        billingClient.queryProductDetailsAsync(params) { billingResult, productDetailsList ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK &&
                productDetailsList.isNotEmpty()
            ) {
                val details = productDetailsList.first()
                proProductDetails = details
                val price = details.oneTimePurchaseOfferDetails?.formattedPrice ?: "$3.99"
                _billingState.update {
                    it.copy(
                        isProductAvailable = true,
                        formattedPrice = price,
                        statusMessage = null
                    )
                }
            } else {
                proProductDetails = null
                _billingState.update {
                    it.copy(
                        isProductAvailable = false,
                        statusMessage = "Publish product '$PRO_PRODUCT_ID' in Google Play Console (Internal Testing) to enable live checkout."
                    )
                }
            }
        }
    }

    fun queryExistingPurchases(showFeedback: Boolean = false) {
        if (!billingClient.isReady) {
            if (showFeedback) connectAndSync()
            return
        }

        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()

        billingClient.queryPurchasesAsync(params) { billingResult, purchases ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                val ownedPro = purchases.any { purchase ->
                    purchase.products.contains(PRO_PRODUCT_ID) &&
                        purchase.purchaseState == Purchase.PurchaseState.PURCHASED
                }
                purchases.forEach { acknowledgeIfNeeded(it) }

                scope.launch {
                    prefsRepo.setProPurchased(ownedPro)
                    if (showFeedback) {
                        _billingState.update {
                            it.copy(
                                statusMessage = if (ownedPro) {
                                    "SubnetHex Pro purchase restored!"
                                } else {
                                    "No prior SubnetHex Pro purchase found for this Google account."
                                }
                            )
                        }
                    }
                }
            } else if (showFeedback) {
                _billingState.update {
                    it.copy(statusMessage = "Could not query purchases (code ${billingResult.responseCode}).")
                }
            }
        }
    }

    fun launchProPurchase(activity: Activity) {
        val details = proProductDetails
        if (!billingClient.isReady || details == null) {
            _billingState.update {
                it.copy(
                    statusMessage = "Play Store checkout requires product '$PRO_PRODUCT_ID' configured in Google Play Console."
                )
            }
            return
        }

        val productDetailsParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
            .build()

        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productDetailsParams))
            .build()

        billingClient.launchBillingFlow(activity, flowParams)
    }

    override fun onPurchasesUpdated(billingResult: BillingResult, purchases: MutableList<Purchase>?) {
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                purchases?.forEach { purchase ->
                    if (purchase.products.contains(PRO_PRODUCT_ID)) {
                        when (purchase.purchaseState) {
                            Purchase.PurchaseState.PURCHASED -> {
                                acknowledgeIfNeeded(purchase)
                                scope.launch { prefsRepo.setProPurchased(true) }
                                _billingState.update {
                                    it.copy(statusMessage = "Welcome to SubnetHex Pro!")
                                }
                            }
                            Purchase.PurchaseState.PENDING -> {
                                _billingState.update {
                                    it.copy(statusMessage = "Purchase is pending payment confirmation.")
                                }
                            }
                        }
                    }
                }
            }

            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _billingState.update { it.copy(statusMessage = "Purchase canceled.") }
            }

            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                queryExistingPurchases(showFeedback = true)
            }

            else -> {
                _billingState.update {
                    it.copy(statusMessage = "Purchase failed (code ${billingResult.responseCode}).")
                }
            }
        }
    }

    private fun acknowledgeIfNeeded(purchase: Purchase) {
        if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED && !purchase.isAcknowledged) {
            val ackParams = AcknowledgePurchaseParams.newBuilder()
                .setPurchaseToken(purchase.purchaseToken)
                .build()
            billingClient.acknowledgePurchase(ackParams) { }
        }
    }

    fun clearMessage() {
        _billingState.update { it.copy(statusMessage = null) }
    }
}
