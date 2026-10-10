package com.yonababy.app

import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.Purchase
import com.yonababy.app.feature.birth.data.CheckoutResult
import com.yonababy.app.feature.birth.data.PlayCatalogItem
import com.yonababy.app.feature.birth.data.PlayPurchasePage
import com.yonababy.app.feature.birth.data.PlayPurchaseRecord
import com.yonababy.app.feature.birth.data.PlayStoryCheckout
import com.yonababy.app.feature.birth.data.StoryPlayBilling
import com.yonababy.app.feature.birth.data.UnfetchedProductNote
import com.yonababy.app.feature.birth.data.billingLaunchLine
import com.yonababy.app.feature.birth.data.billingOfferMissingLine
import com.yonababy.app.feature.birth.data.billingProductQueryLine
import com.yonababy.app.feature.birth.data.billingSetupLine
import com.yonababy.app.feature.birth.data.playOfferToken
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PlayStoryCheckoutTest {
    @Test
    fun billingLogsNameTheFailureWithoutReceiptsOrTokens() {
        val connect = billingSetupLine(BillingClient.BillingResponseCode.BILLING_UNAVAILABLE, "Billing Unavailable")
        assertTrue(connect.contains("responseCode=${BillingClient.BillingResponseCode.BILLING_UNAVAILABLE}"))
        assertTrue(connect.contains("debugMessage=Billing Unavailable"))
        assertEquals("connect responseCode=0 debugMessage=none", billingSetupLine(0, " "))
        val query = billingProductQueryLine(
            "memoir",
            BillingClient.BillingResponseCode.OK,
            "",
            listOf("memoir"),
            listOf(UnfetchedProductNote("memoir", BillingClient.ProductType.INAPP, BillingClient.BillingResponseCode.ITEM_UNAVAILABLE)),
        )
        assertTrue(query.contains("productId=memoir"))
        assertTrue(query.contains("responseCode=${BillingClient.BillingResponseCode.OK}"))
        assertTrue(query.contains("debugMessage=none"))
        assertTrue(query.contains("products=memoir"))
        assertTrue(query.contains("unfetched=memoir:${BillingClient.ProductType.INAPP}:${BillingClient.BillingResponseCode.ITEM_UNAVAILABLE}"))
        assertFalse(query.contains("offerToken"))
        assertFalse(query.contains("purchaseToken"))
        val missing = billingOfferMissingLine("memoir", listOf("pdf-memory-book"))
        assertTrue(missing.contains("purchaseOptions=pdf-memory-book"))
        assertFalse(missing.contains("offerToken"))
        assertFalse(missing.contains("purchaseToken"))
        val launch = billingLaunchLine(
            "memoir",
            BillingClient.ProductType.INAPP,
            offerTokenEmpty = false,
            responseCode = BillingClient.BillingResponseCode.ITEM_UNAVAILABLE,
            debugMessage = "Item not found",
        )
        assertTrue(launch.contains("productId=memoir"))
        assertTrue(launch.contains("productType=${BillingClient.ProductType.INAPP}"))
        assertTrue(launch.contains("offerTokenEmpty=false"))
        assertTrue(launch.contains("responseCode=${BillingClient.BillingResponseCode.ITEM_UNAVAILABLE}"))
        assertTrue(launch.contains("debugMessage=Item not found"))
        assertEquals(
            "launch productId=memoir productType=none offerTokenEmpty=true responseCode=0 debugMessage=none",
            billingLaunchLine("memoir", " ", offerTokenEmpty = true, responseCode = 0, debugMessage = null),
        )
        assertFalse(launch.contains("secret-offer-token"))
        assertFalse(launch.contains("purchaseToken"))
    }

    @Test
    fun offerTokenFollowsTheProductType() {
        assertEquals("once", playOfferToken(BillingClient.ProductType.INAPP, listOf("once"), listOf("sub")))
        assertEquals("sub", playOfferToken(BillingClient.ProductType.SUBS, listOf("once"), listOf("sub")))
        assertEquals("kept", playOfferToken(BillingClient.ProductType.SUBS, listOf("once"), listOf("", "kept")))
        assertNull(playOfferToken(BillingClient.ProductType.INAPP, emptyList(), listOf("sub")))
    }

    @Test
    fun productQueryPassesTheOfferTokenIntoThePurchaseFlow() = runTest {
        val billing = FakePlayBilling()
        billing.product = PlayCatalogItem("story.book", "offer-1")
        val checkout = ready(billing)
        val purchase = async { checkout.purchase("story.book") }
        advanceUntilIdle()
        assertEquals("offer-1", billing.launched?.offerToken)
        billing.emit(BillingClient.BillingResponseCode.OK, listOf(purchased("story.book")))
        val ready = purchase.await()
        assertTrue(ready is CheckoutResult.Ready)
        assertEquals("token-1", (ready as CheckoutResult.Ready).receipt.token)
        assertEquals(0, billing.acknowledgements)
    }

    @Test
    fun missingProductOrClosedSheetDoesNotGrantAReceipt() = runTest {
        val billing = FakePlayBilling()
        val checkout = ready(billing)
        assertTrue(checkout.purchase("story.book") is CheckoutResult.NotConfigured)
        assertEquals(0, billing.launchCount)
        billing.product = PlayCatalogItem("story.book", "offer-1")
        val purchase = async { checkout.purchase("story.book") }
        advanceUntilIdle()
        billing.emit(BillingClient.BillingResponseCode.USER_CANCELED, null)
        assertTrue(purchase.await() is CheckoutResult.Cancelled)
        billing.emit(BillingClient.BillingResponseCode.OK, listOf(purchased("story.book")))
        assertEquals(0, billing.acknowledgements)
    }

    @Test
    fun pendingAndFailedPurchasesStayUnverified() = runTest {
        val billing = FakePlayBilling()
        billing.product = PlayCatalogItem("story.book", "offer-1")
        val checkout = ready(billing)
        val pending = async { checkout.purchase("story.book") }
        advanceUntilIdle()
        billing.emit(BillingClient.BillingResponseCode.OK, listOf(purchased("story.book", Purchase.PurchaseState.PENDING)))
        assertTrue(pending.await() is CheckoutResult.Pending)
        val failed = async { checkout.purchase("story.book") }
        advanceUntilIdle()
        billing.emit(BillingClient.BillingResponseCode.NETWORK_ERROR, null)
        assertTrue(failed.await() is CheckoutResult.Failed)
        assertEquals(0, billing.acknowledgements)
    }

    @Test
    fun restoreReturnsOnlyPurchasedItemsForTheRequestedProduct() = runTest {
        val billing = FakePlayBilling()
        billing.owned = PlayPurchasePage(
            BillingClient.BillingResponseCode.OK,
            listOf(
                purchased("story.book"),
                purchased("other", token = "other-token"),
                purchased("story.book", Purchase.PurchaseState.PENDING, token = "pending-token"),
            ),
        )
        val checkout = PlayStoryCheckout(billing)
        val receipts = checkout.restore("story.book")
        assertEquals(listOf("token-1"), receipts.map { it.token })
        billing.owned = PlayPurchasePage(BillingClient.BillingResponseCode.SERVICE_DISCONNECTED, listOf(purchased("story.book")))
        assertTrue(checkout.restore("story.book").isEmpty())
        billing.connected = false
        assertTrue(checkout.restore("story.book").isEmpty())
    }

    @Test
    fun acknowledgeRunsOnlyWhenAskedAndASecondPurchaseWaits() = runTest {
        val billing = FakePlayBilling()
        billing.product = PlayCatalogItem("story.book", "offer-1")
        val checkout = ready(billing)
        val first = async { checkout.purchase("story.book") }
        advanceUntilIdle()
        val second = checkout.purchase("story.book")
        assertTrue(second is CheckoutResult.Failed)
        assertEquals(1, billing.launchCount)
        billing.emit(BillingClient.BillingResponseCode.OK, listOf(purchased("story.book")))
        assertTrue(first.await() is CheckoutResult.Ready)
        checkout.acknowledge("token-1")
        assertEquals(listOf("token-1"), billing.acknowledged)
        billing.acknowledgeOk = false
        checkout.acknowledge("token-2")
        assertEquals(listOf("token-1", "token-2"), billing.acknowledged)
    }

    @Test
    fun disconnectedBillingDoesNotLaunch() = runTest {
        val billing = FakePlayBilling()
        billing.connected = false
        billing.product = PlayCatalogItem("story.book", "offer-1")
        val checkout = ready(billing)
        assertTrue(checkout.purchase("story.book") is CheckoutResult.NotConfigured)
        assertEquals(0, billing.launchCount)
    }
}

private fun ready(billing: FakePlayBilling): PlayStoryCheckout {
    billing.launchable = true
    return PlayStoryCheckout(billing)
}

private fun purchased(
    productId: String,
    state: Int = Purchase.PurchaseState.PURCHASED,
    token: String = "token-1",
) = PlayPurchaseRecord(listOf(productId), state, "order-1", token)

private class FakePlayBilling : StoryPlayBilling {
    var connected = true
    var launchable = false
    var product: PlayCatalogItem? = null
    var owned = PlayPurchasePage(BillingClient.BillingResponseCode.OK, emptyList())
    var acknowledgeOk = true
    var launchCount = 0
    var launched: PlayCatalogItem? = null
    var acknowledgements = 0
    val acknowledged = mutableListOf<String>()
    private var listener: (Int, List<PlayPurchaseRecord>?) -> Unit = { _, _ -> }

    override fun setPurchasesListener(listener: (Int, List<PlayPurchaseRecord>?) -> Unit) {
        this.listener = listener
    }

    override fun canLaunch(): Boolean = launchable

    override fun attach(activity: android.app.Activity) {
        launchable = true
    }

    override suspend fun connect(): Boolean = connected

    override suspend fun queryProduct(productId: String): PlayCatalogItem? = product?.takeIf { it.productId == productId }

    override fun launch(item: PlayCatalogItem): Int {
        launchCount += 1
        launched = item
        return BillingClient.BillingResponseCode.OK
    }

    override suspend fun queryPurchases(): PlayPurchasePage = owned

    override suspend fun acknowledge(token: String): Boolean {
        acknowledgements += 1
        acknowledged += token
        return acknowledgeOk
    }

    fun emit(responseCode: Int, purchases: List<PlayPurchaseRecord>?) {
        listener(responseCode, purchases)
    }
}
