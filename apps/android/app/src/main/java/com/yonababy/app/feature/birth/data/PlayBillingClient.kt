package com.yonababy.app.feature.birth.data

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
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

internal data class PlayCatalogItem(
    val productId: String,
    val offerToken: String,
    val details: ProductDetails? = null,
)

internal data class PlayPurchaseRecord(
    val products: List<String>,
    val state: Int,
    val orderId: String?,
    val token: String,
)

internal data class PlayPurchasePage(
    val responseCode: Int,
    val purchases: List<PlayPurchaseRecord>,
)

internal interface StoryPlayBilling {
    fun setPurchasesListener(listener: (Int, List<PlayPurchaseRecord>?) -> Unit)
    fun canLaunch(): Boolean
    fun attach(activity: Activity)
    suspend fun connect(): Boolean
    suspend fun queryProduct(productId: String): PlayCatalogItem?
    fun launch(item: PlayCatalogItem): Int
    suspend fun queryPurchases(): PlayPurchasePage
    suspend fun acknowledge(token: String): Boolean
}

internal fun playOfferToken(productType: String, oneTime: List<String>, subscription: List<String>): String? {
    val tokens = if (productType == BillingClient.ProductType.SUBS) subscription else oneTime
    return tokens.firstOrNull { it.isNotBlank() }
}

internal class PlayBillingClient(context: Context) : StoryPlayBilling {
    private var listener: (Int, List<PlayPurchaseRecord>?) -> Unit = { _, _ -> }
    private var activity: Activity? = null
    private val client: BillingClient = BillingClient.newBuilder(context)
        .setListener { result, purchases ->
            listener(result.responseCode, purchases?.map { it.toRecord() })
        }
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build()

    override fun setPurchasesListener(listener: (Int, List<PlayPurchaseRecord>?) -> Unit) {
        this.listener = listener
    }

    override fun canLaunch(): Boolean = activity != null

    override fun attach(activity: Activity) {
        this.activity = activity
    }

    override suspend fun connect(): Boolean {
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

    override suspend fun queryProduct(productId: String): PlayCatalogItem? {
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(
                listOf(
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(productId)
                        .setProductType(BillingClient.ProductType.INAPP)
                        .build(),
                ),
            )
            .build()
        val queried = suspendCancellableCoroutine { continuation ->
            client.queryProductDetailsAsync(params) { result, details ->
                if (continuation.isActive) continuation.resume(result to details)
            }
        }
        if (queried.first.responseCode != BillingClient.BillingResponseCode.OK) return null
        val product = queried.second.productDetailsList.firstOrNull { it.productId == productId } ?: return null
        val token = playOfferToken(
            product.productType,
            product.oneTimePurchaseOfferDetailsList.orEmpty().mapNotNull { it.offerToken },
            product.subscriptionOfferDetails.orEmpty().mapNotNull { it.offerToken },
        ) ?: product.oneTimePurchaseOfferDetails?.offerToken
        if (token.isNullOrBlank()) return null
        return PlayCatalogItem(product.productId, token, product)
    }

    override fun launch(item: PlayCatalogItem): Int {
        val host = activity ?: return BillingClient.BillingResponseCode.DEVELOPER_ERROR
        val details = item.details ?: return BillingClient.BillingResponseCode.DEVELOPER_ERROR
        val flow = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(
                listOf(
                    BillingFlowParams.ProductDetailsParams.newBuilder()
                        .setProductDetails(details)
                        .setOfferToken(item.offerToken)
                        .build(),
                ),
            )
            .build()
        return client.launchBillingFlow(host, flow).responseCode
    }

    override suspend fun queryPurchases(): PlayPurchasePage {
        val params = QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build()
        val queried = suspendCancellableCoroutine { continuation ->
            client.queryPurchasesAsync(params) { result, purchases ->
                if (continuation.isActive) continuation.resume(result to purchases)
            }
        }
        return PlayPurchasePage(queried.first.responseCode, queried.second.map { it.toRecord() })
    }

    override suspend fun acknowledge(token: String): Boolean {
        if (!client.isReady) return false
        val result = suspendCancellableCoroutine { continuation ->
            client.acknowledgePurchase(AcknowledgePurchaseParams.newBuilder().setPurchaseToken(token).build()) { billingResult ->
                if (continuation.isActive) continuation.resume(billingResult)
            }
        }
        return result.responseCode == BillingClient.BillingResponseCode.OK
    }
}

private fun Purchase.toRecord() = PlayPurchaseRecord(
    products = products,
    state = purchaseState,
    orderId = orderId,
    token = purchaseToken,
)
