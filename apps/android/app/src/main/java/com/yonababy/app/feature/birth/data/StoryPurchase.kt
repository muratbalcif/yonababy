package com.yonababy.app.feature.birth.data

import com.yonababy.core.watchface.localization.localized

import android.app.Activity
import android.content.Context
import com.yonababy.app.api.ApiException
import com.yonababy.app.feature.journal.data.api.JournalApi
import com.yonababy.app.network.networkCall
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

data class StoryReceipt(val productId: String, val transactionId: String, val token: String)

data class StoryAccess(
    val entitled: Boolean = true,
    val configured: Boolean = true,
    val productId: String = "memoir",
    val priceLabel: String = localized("loc_storypurchaseviewmodel_19_90_tl"),
)

sealed interface CheckoutResult {
    data object Cancelled : CheckoutResult
    data object NotConfigured : CheckoutResult
    data object Pending : CheckoutResult
    data object AlreadyOwned : CheckoutResult
    data class Failed(val message: String) : CheckoutResult
    data class Ready(val receipt: StoryReceipt) : CheckoutResult
}

interface StoryCheckout {
    fun attach(activity: Activity) {}
    suspend fun purchase(productId: String): CheckoutResult
    suspend fun restore(productId: String): List<StoryReceipt>
    suspend fun acknowledge(token: String) {}
}

interface StoryBookRepository {
    suspend fun status(): StoryAccess
    suspend fun verify(receipt: StoryReceipt): StoryAccess
    suspend fun restore(receipts: List<StoryReceipt>): StoryAccess
    suspend fun previewPdf(title: String): File = downloadPdf(title)
    suspend fun downloadPdf(title: String): File
    suspend fun entryPhotos(entryId: String): List<ByteArray> = emptyList()
}

@Singleton
class StoryBookRepositoryImpl @Inject constructor(
    private val api: StoryBookApi,
    private val journal: JournalApi,
    @ApplicationContext private val context: Context,
) : StoryBookRepository {
    override suspend fun status(): StoryAccess = networkCall { api.status().access() }

    override suspend fun verify(receipt: StoryReceipt): StoryAccess = networkCall {
        api.verify(receipt.body()).access()
    }

    override suspend fun restore(receipts: List<StoryReceipt>): StoryAccess = networkCall {
        api.restore(StoryRestoreBody("play", receipts.map { it.body() })).access()
    }

    override suspend fun previewPdf(title: String): File = networkCall {
        val body = api.preview(title)
        val directory = File(context.cacheDir, "story-book").apply { mkdirs() }
        val file = File(directory, "yonababy-on-izleme.pdf")
        body.byteStream().use { input -> file.outputStream().use { input.copyTo(it) } }
        file
    }

    override suspend fun downloadPdf(title: String): File = networkCall {
        val body = api.pdf(title)
        val directory = File(context.cacheDir, "story-book").apply { mkdirs() }
        val file = File(directory, "benim-hamilelik-hikayem.pdf")
        body.byteStream().use { input -> file.outputStream().use { input.copyTo(it) } }
        file
    }

    override suspend fun entryPhotos(entryId: String): List<ByteArray> {
        return try {
            journal.journalMedia(entryId).items.mapNotNull { item ->
                runCatching { journal.journalMediaContent(entryId, item.id).bytes() }.getOrNull()?.takeIf { it.isNotEmpty() }
            }
        } catch (_: ApiException) {
            emptyList()
        }
    }
}

private fun StoryAccessWire.access() = StoryAccess(
    entitled = entitled,
    configured = stores.play && !androidProductId.isNullOrBlank(),
    productId = androidProductId.orEmpty(),
    priceLabel = priceLabel.ifBlank { localized("loc_storypurchaseviewmodel_19_90_tl") },
)

private fun StoryReceipt.body() = StoryReceiptBody("play", productId, transactionId, token)

fun storyFailure(error: Throwable): String = when (error) {
    is ApiException -> error.message ?: localized("loc_playstorycheckout_satin_alma_dogrulanamadi")
    else -> localized("loc_playstorycheckout_satin_alma_dogrulanamadi")
}
