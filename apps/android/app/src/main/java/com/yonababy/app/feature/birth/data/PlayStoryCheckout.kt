package com.yonababy.app.feature.birth.data

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

@Singleton
class PlayStoryCheckout @Inject constructor(
    @ApplicationContext context: Context,
) : StoryCheckout, PurchasesUpdatedListener {
    private var activity: Activity? = null
    private var waiting: ((CheckoutResult) -> Unit)? = null
    private val client: BillingClient = BillingClient.newBuilder(context)
        .setListener(this)
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .build()

    override fun attach(activity: Activity) {
        this.activity = activity
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        val resume = waiting
        waiting = null
        resume?.invoke(mapPurchase(result, purchases))
    }

    override suspend fun purchase(productId: String): CheckoutResult {
        if (productId.isBlank()) return CheckoutResult.NotConfigured
        val host = activity ?: return CheckoutResult.Failed("Satın alma ekranı açılamadı.")
        if (!connect()) return CheckoutResult.NotConfigured
        val details = product(productId) ?: return CheckoutResult.NotConfigured
        return suspendCancellableCoroutine { continuation ->
            waiting = { result ->
                if (continuation.isActive) continuation.resume(result)
            }
            val launched = client.launchBillingFlow(
                host,
                BillingFlowParams.newBuilder()
                    .setProductDetailsParamsList(
                        listOf(BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(details).build()),
                    )
                    .build(),
            )
            if (launched.responseCode != BillingClient.BillingResponseCode.OK && continuation.isActive) {
                waiting = null
                continuation.resume(CheckoutResult.Failed("Satın alma başlatılamadı."))
            }
        }
    }

    override suspend fun restore(productId: String): List<StoryReceipt> {
        if (productId.isBlank() || !connect()) return emptyList()
        val result = client.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build(),
        )
        return result.purchasesList.mapNotNull { purchase ->
            if (purchase.purchaseState != Purchase.PurchaseState.PURCHASED || productId !in purchase.products) null
            else receipt(purchase, productId)
        }
    }

    override suspend fun acknowledge(token: String) {
        if (token.isBlank() || !client.isReady) return
        client.acknowledgePurchase(AcknowledgePurchaseParams.newBuilder().setPurchaseToken(token).build()) { }
    }

    private suspend fun product(productId: String) = client.queryProductDetails(
        QueryProductDetailsParams.newBuilder()
            .setProductList(
                listOf(
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(productId)
                        .setProductType(BillingClient.ProductType.INAPP)
                        .build(),
                ),
            )
            .build(),
    ).productDetailsList?.firstOrNull()

    private fun mapPurchase(result: BillingResult, purchases: List<Purchase>?): CheckoutResult = when (result.responseCode) {
        BillingClient.BillingResponseCode.USER_CANCELED -> CheckoutResult.Cancelled
        BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> CheckoutResult.AlreadyOwned
        BillingClient.BillingResponseCode.OK -> {
            val purchase = purchases?.firstOrNull { it.purchaseState == Purchase.PurchaseState.PURCHASED }
            val pending = purchases?.firstOrNull { it.purchaseState == Purchase.PurchaseState.PENDING }
            when {
                purchase != null -> CheckoutResult.Ready(receipt(purchase, purchase.products.firstOrNull().orEmpty()))
                pending != null -> CheckoutResult.Pending
                else -> CheckoutResult.Failed("Satın alma doğrulanamadı.")
            }
        }
        else -> CheckoutResult.Failed("Satın alma doğrulanamadı.")
    }

    private fun receipt(purchase: Purchase, productId: String) = StoryReceipt(
        productId = productId.ifBlank { purchase.products.firstOrNull().orEmpty() },
        transactionId = purchase.orderId ?: purchase.purchaseToken,
        token = purchase.purchaseToken,
    )

    private suspend fun connect(): Boolean {
        if (client.isReady) return true
        return suspendCancellableCoroutine { continuation ->
            client.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(result: BillingResult) {
                    if (continuation.isActive) continuation.resume(result.responseCode == BillingClient.BillingResponseCode.OK)
                }

                override fun onBillingServiceDisconnected() = Unit
            })
        }
    }
}
