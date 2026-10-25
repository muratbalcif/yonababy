package com.yonababy.app.feature.birth.data

import android.app.Activity
import android.content.Context
import android.util.Log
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

internal data class UnfetchedProductNote(
    val productId: String,
    val productType: String,
    val statusCode: Int,
)

internal fun billingSetupLine(responseCode: Int, debugMessage: String?): String =
    "connect responseCode=$responseCode debugMessage=${debugMessage.orEmpty().ifBlank { "none" }}"

internal fun billingProductQueryLine(
    productId: String,
    responseCode: Int,
    debugMessage: String?,
    productIds: List<String>,
    unfetched: List<UnfetchedProductNote>,
): String {
    val products = productIds.filter { it.isNotBlank() }.joinToString(",").ifBlank { "none" }
    val missed = unfetched.joinToString(",") { note ->
        "${note.productId.ifBlank { "none" }}:${note.productType.ifBlank { "none" }}:${note.statusCode}"
    }.ifBlank { "none" }
    return "query productId=${productId.ifBlank { "none" }} responseCode=$responseCode debugMessage=${debugMessage.orEmpty().ifBlank { "none" }} products=$products unfetched=$missed"
}

internal fun billingLaunchLine(
    productId: String,
    productType: String?,
    offerTokenEmpty: Boolean,
    responseCode: Int,
    debugMessage: String?,
): String {
    val type = productType.orEmpty().ifBlank { "none" }
    return "launch productId=${productId.ifBlank { "none" }} productType=$type offerTokenEmpty=$offerTokenEmpty responseCode=$responseCode debugMessage=${debugMessage.orEmpty().ifBlank { "none" }}"
}

internal fun billingOfferMissingLine(productId: String, purchaseOptionIds: List<String>): String {
    val options = purchaseOptionIds.filter { it.isNotBlank() }.joinToString(",").ifBlank { "none" }
    return "query productId=${productId.ifBlank { "none" }} offerMissing=true purchaseOptions=$options"
}

private const val BILLING = "BILLING"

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
                    if (result.responseCode != BillingClient.BillingResponseCode.OK) {
                        Log.w(BILLING, billingSetupLine(result.responseCode, result.debugMessage))
                    }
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
        val result = queried.first
        val details = queried.second
        Log.i(
            BILLING,
            billingProductQueryLine(
                productId,
                result.responseCode,
                result.debugMessage,
                details.productDetailsList.map { it.productId },
                details.unfetchedProductList.map { UnfetchedProductNote(it.productId, it.productType, it.statusCode) },
            ),
        )
        if (result.responseCode != BillingClient.BillingResponseCode.OK) return null
        val product = details.productDetailsList.firstOrNull { it.productId == productId } ?: return null
        val oneTime = product.oneTimePurchaseOfferDetailsList.orEmpty()
        val token = playOfferToken(
            product.productType,
            oneTime.mapNotNull { it.offerToken },
            product.subscriptionOfferDetails.orEmpty().mapNotNull { it.offerToken },
        ) ?: product.oneTimePurchaseOfferDetails?.offerToken
        if (token.isNullOrBlank()) {
            Log.w(BILLING, billingOfferMissingLine(productId, oneTime.mapNotNull { it.purchaseOptionId }))
            return null
        }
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
        val launched = client.launchBillingFlow(host, flow)
        Log.i(
            BILLING,
            billingLaunchLine(
                item.productId,
                details.productType,
                item.offerToken.isBlank(),
                launched.responseCode,
                launched.debugMessage,
            ),
        )
        return launched.responseCode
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
