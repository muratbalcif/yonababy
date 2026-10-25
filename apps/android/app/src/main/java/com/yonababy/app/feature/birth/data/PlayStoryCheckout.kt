package com.yonababy.app.feature.birth.data

import com.yonababy.core.watchface.localization.localized

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.Purchase
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

@Singleton
class PlayStoryCheckout internal constructor(
    private val billing: StoryPlayBilling,
) : StoryCheckout {
    @Inject constructor(@ApplicationContext context: Context) : this(PlayBillingClient(context))

    private var waiting: ((CheckoutResult) -> Unit)? = null

    init {
        billing.setPurchasesListener(::deliver)
    }

    override fun attach(activity: Activity) {
        billing.attach(activity)
    }

    override suspend fun purchase(productId: String): CheckoutResult {
        if (productId.isBlank()) return CheckoutResult.NotConfigured
        if (waiting != null) return CheckoutResult.Failed(localized("loc_playstorycheckout_satin_alma_zaten_suruyor"))
        if (!billing.canLaunch()) return CheckoutResult.Failed(localized("loc_playstorycheckout_satin_alma_ekrani_acilamadi"))
        if (!billing.connect()) return CheckoutResult.NotConfigured
        val product = billing.queryProduct(productId) ?: return CheckoutResult.NotConfigured
        return suspendCancellableCoroutine { continuation ->
            waiting = { result ->
                if (continuation.isActive) continuation.resume(result)
            }
            continuation.invokeOnCancellation { waiting = null }
            val launched = billing.launch(product)
            if (launched != BillingClient.BillingResponseCode.OK && continuation.isActive) {
                waiting = null
                continuation.resume(CheckoutResult.Failed(localized("loc_playstorycheckout_satin_alma_baslatilamadi")))
            }
        }
    }

    override suspend fun restore(productId: String): List<StoryReceipt> {
        if (productId.isBlank() || !billing.connect()) return emptyList()
        val page = billing.queryPurchases()
        if (page.responseCode != BillingClient.BillingResponseCode.OK) return emptyList()
        return page.purchases.mapNotNull { purchase ->
            if (purchase.state != Purchase.PurchaseState.PURCHASED || productId !in purchase.products) null
            else receipt(purchase, productId)
        }
    }

    override suspend fun acknowledge(token: String) {
        if (token.isBlank() || !billing.connect()) return
        billing.acknowledge(token)
    }

    private fun deliver(responseCode: Int, purchases: List<PlayPurchaseRecord>?) {
        val resume = waiting ?: return
        waiting = null
        resume(mapPurchase(responseCode, purchases))
    }

    private fun mapPurchase(responseCode: Int, purchases: List<PlayPurchaseRecord>?): CheckoutResult = when (responseCode) {
        BillingClient.BillingResponseCode.USER_CANCELED -> CheckoutResult.Cancelled
        BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> CheckoutResult.AlreadyOwned
        BillingClient.BillingResponseCode.OK -> {
            val purchase = purchases?.firstOrNull { it.state == Purchase.PurchaseState.PURCHASED }
            val pending = purchases?.firstOrNull { it.state == Purchase.PurchaseState.PENDING }
            when {
                purchase != null -> CheckoutResult.Ready(receipt(purchase, purchase.products.firstOrNull().orEmpty()))
                pending != null -> CheckoutResult.Pending
                else -> CheckoutResult.Failed(localized("loc_playstorycheckout_satin_alma_dogrulanamadi"))
            }
        }
        else -> CheckoutResult.Failed(localized("loc_playstorycheckout_satin_alma_dogrulanamadi"))
    }

    private fun receipt(purchase: PlayPurchaseRecord, productId: String) = StoryReceipt(
        productId = productId.ifBlank { purchase.products.firstOrNull().orEmpty() },
        transactionId = purchase.orderId ?: purchase.token,
        token = purchase.token,
    )
}
