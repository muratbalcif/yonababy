package com.yonababy.app

import com.yonababy.app.api.ApiException
import com.yonababy.app.feature.birth.data.CheckoutResult
import com.yonababy.app.feature.birth.data.StoryAccess
import com.yonababy.app.feature.birth.data.StoryBookRepository
import com.yonababy.app.feature.birth.data.StoryCheckout
import com.yonababy.app.feature.birth.data.StoryReceipt
import com.yonababy.app.feature.birth.viewmodel.StoryPurchaseViewModel
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class StoryPurchaseViewModelTest {
    private val books = FakeStoryBooks()
    private val checkout = FakeStoryCheckout()

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun unavailablePhotosDoNotAnnounceSuccessOrUnlockThePdf() {
        books.photoError = ApiException(404, "Anı bulunamadı.")
        val model = StoryPurchaseViewModel(books, checkout)
        model.loadPhotos(listOf("entry-1"))
        assertTrue(model.photos.value.isEmpty())
        assertNull(model.ui.value.notice)
        assertFalse(model.ui.value.entitled)
    }

    @Test
    fun loadedPhotoBytesStayWithTheEntryAndDoNotGrantThePdf() {
        books.entryPhotos = mapOf("entry-1" to listOf(byteArrayOf(1, 2, 3)))
        val model = StoryPurchaseViewModel(books, checkout)
        model.loadPhotos(listOf("entry-1", "entry-2"))
        assertEquals(1, model.photos.value["entry-1"]?.size)
        assertNull(model.photos.value["entry-2"])
        assertNull(model.ui.value.notice)
        assertFalse(model.ui.value.entitled)
    }

    @Test
    fun unconfiguredPurchaseDoesNotUnlockThePreview() {
        books.access = StoryAccess(entitled = false, configured = false)
        val model = StoryPurchaseViewModel(books, checkout)
        model.refresh()
        model.buy()
        assertFalse(model.ui.value.entitled)
        assertEquals("Satın alma henüz yapılandırılmadı.", model.ui.value.notice)
        assertEquals(0, books.verifies)
    }

    @Test
    fun buyLoadsConfigurationIfTappedBeforeRefreshCompletes() {
        books.access = StoryAccess(entitled = false, configured = true, productId = "memoir")
        checkout.result = CheckoutResult.Cancelled
        val model = StoryPurchaseViewModel(books, checkout)

        model.buy()

        assertEquals("memoir", checkout.lastProductId)
        assertNull(model.ui.value.notice)
        assertFalse(model.ui.value.entitled)
    }

    @Test
    fun pendingPurchaseDoesNotVerifyOrAcknowledge() {
        books.access = StoryAccess(entitled = false, configured = true, productId = "story.book")
        checkout.result = CheckoutResult.Pending
        val model = StoryPurchaseViewModel(books, checkout)
        model.refresh()
        model.buy()
        assertFalse(model.ui.value.entitled)
        assertEquals("Satın alma bekliyor. Mağaza işlemi bitince yeniden dene.", model.ui.value.notice)
        assertEquals(0, books.verifies)
        assertTrue(checkout.acked.isEmpty())
    }

    @Test
    fun alreadyOwnedWithoutAServerPurchaseStaysLocked() {
        books.access = StoryAccess(entitled = false, configured = true, productId = "story.book")
        checkout.result = CheckoutResult.AlreadyOwned
        val model = StoryPurchaseViewModel(books, checkout)
        model.refresh()
        model.buy()
        assertFalse(model.ui.value.entitled)
        assertEquals("Geri yüklenecek satın alma yok.", model.ui.value.notice)
        assertEquals(0, books.verifies)
    }

    @Test
    fun cancelledPurchaseStaysLocked() {
        books.access = StoryAccess(entitled = false, configured = true, productId = "story.book", priceLabel = "19,90 TL")
        checkout.result = CheckoutResult.Cancelled
        val model = StoryPurchaseViewModel(books, checkout)
        model.refresh()
        model.buy()
        assertFalse(model.ui.value.entitled)
        assertNull(model.ui.value.notice)
        assertEquals(0, books.verifies)
    }

    @Test
    fun failedVerificationDoesNotGrantThePdf() {
        books.access = StoryAccess(entitled = false, configured = true, productId = "story.book")
        books.failVerify = true
        checkout.result = CheckoutResult.Ready(StoryReceipt("story.book", "order-1", "token-1"))
        val model = StoryPurchaseViewModel(books, checkout)
        model.refresh()
        model.buy()
        assertFalse(model.ui.value.entitled)
        assertEquals("Satın alma doğrulanamadı.", model.ui.value.notice)
        assertTrue(checkout.acked.isEmpty())
    }

    @Test
    fun verifiedPurchaseCreatesThePdfAndAFailureKeepsTheRight() {
        books.access = StoryAccess(entitled = false, configured = true, productId = "story.book", priceLabel = "19,90 TL")
        books.verified = StoryAccess(entitled = true, configured = true, productId = "story.book", priceLabel = "19,90 TL")
        checkout.result = CheckoutResult.Ready(StoryReceipt("story.book", "order-1", "token-1"))
        val model = StoryPurchaseViewModel(books, checkout)
        model.refresh()
        model.buy()
        assertTrue(model.ui.value.entitled)
        assertEquals(listOf("token-1"), checkout.acked)
        model.createPdf("Benim Hamilelik Hikâyem")
        assertTrue(model.ui.value.pdf?.name == "hikaye.pdf")
        books.pdfError = ApiException(500, "PDF oluşturulamadı. Satın alma hakkın duruyor.")
        model.createPdf("Benim Hamilelik Hikâyem")
        assertTrue(model.ui.value.entitled)
        assertEquals("PDF oluşturulamadı. Satın alma hakkın duruyor.", model.ui.value.notice)
    }

    @Test
    fun relaunchReadsTheStoredEntitlement() {
        books.access = StoryAccess(entitled = true, configured = true, productId = "story.book", priceLabel = "19,90 TL")
        val model = StoryPurchaseViewModel(books, checkout)
        model.refresh()
        assertTrue(model.ui.value.entitled)
        assertEquals(0, books.verifies)
    }
}

private class FakeStoryBooks : StoryBookRepository {
    var access = StoryAccess()
    var verified = StoryAccess(entitled = true, configured = true, productId = "story.book")
    var verifies = 0
    var failVerify = false
    var pdfError: Exception? = null
    var entryPhotos = mapOf<String, List<ByteArray>>()
    var photoError: Exception? = null

    override suspend fun status(): StoryAccess = access

    override suspend fun verify(receipt: StoryReceipt): StoryAccess {
        verifies += 1
        if (failVerify) throw ApiException(400, "Satın alma doğrulanamadı.")
        access = verified
        return verified
    }

    override suspend fun restore(receipts: List<StoryReceipt>): StoryAccess = access

    override suspend fun downloadPdf(title: String): File {
        pdfError?.let { throw it }
        return File("hikaye.pdf")
    }

    override suspend fun entryPhotos(entryId: String): List<ByteArray> {
        photoError?.let { throw it }
        return entryPhotos[entryId].orEmpty()
    }
}

private class FakeStoryCheckout : StoryCheckout {
    var result: CheckoutResult = CheckoutResult.NotConfigured
    var lastProductId: String? = null
    val acked = mutableListOf<String>()

    override suspend fun purchase(productId: String): CheckoutResult {
        lastProductId = productId
        return result
    }
    override suspend fun restore(productId: String): List<StoryReceipt> = emptyList()
    override suspend fun acknowledge(token: String) {
        acked += token
    }
}
