package com.yonababy.app.feature.birth.viewmodel

import com.yonababy.core.watchface.localization.localized

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yonababy.app.feature.birth.data.CheckoutResult
import com.yonababy.app.feature.birth.data.StoryAccess
import com.yonababy.app.feature.birth.data.StoryBookRepository
import com.yonababy.app.feature.birth.data.StoryCheckout
import com.yonababy.app.feature.birth.data.StoryReceipt
import com.yonababy.app.feature.birth.data.storyFailure
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class StoryPurchaseUi(
    val entitled: Boolean = false,
    val configured: Boolean = false,
    val priceLabel: String = localized("loc_storypurchaseviewmodel_19_90_tl"),
    val busy: Boolean = false,
    val notice: String? = null,
    val pdf: File? = null,
    val shareToken: Int = 0,
)

@HiltViewModel
class StoryPurchaseViewModel @Inject constructor(
    private val books: StoryBookRepository,
    private val checkout: StoryCheckout,
) : ViewModel() {
    private val state = MutableStateFlow(StoryPurchaseUi())
    private val photoState = MutableStateFlow<Map<String, List<ByteArray>>>(emptyMap())
    private var productId = ""
    val ui: StateFlow<StoryPurchaseUi> = state
    val photos: StateFlow<Map<String, List<ByteArray>>> = photoState

    fun attach(activity: Activity) {
        checkout.attach(activity)
    }

    fun refresh() {
        viewModelScope.launch {
            state.update { it.copy(busy = true, notice = null) }
            try {
                val access = books.status()
                remember(access)
                if (access.configured && !access.entitled && access.productId.isNotBlank()) {
                    val receipts = checkout.restore(access.productId)
                    if (receipts.isNotEmpty()) {
                        remember(books.restore(receipts))
                        receipts.forEach { checkout.acknowledge(it.token) }
                    }
                }
            } catch (error: Exception) {
                state.update { it.copy(notice = storyFailure(error)) }
            } finally {
                state.update { it.copy(busy = false) }
            }
        }
    }

    fun buy() {
        viewModelScope.launch {
            state.update { it.copy(busy = true, notice = null) }
            try {
                // A tap can arrive before the initial refresh finishes. Load the server
                // configuration here instead of treating the initial UI state as final.
                if (!state.value.configured || productId.isBlank()) {
                    remember(books.status())
                }
                val id = productId
                if (!state.value.configured || id.isBlank()) {
                    state.update { it.copy(notice = localized("purchasing_not_set_up_yet")) }
                    return@launch
                }
                when (val outcome = checkout.purchase(id)) {
                    CheckoutResult.Cancelled -> state.update { it.copy(notice = null) }
                    CheckoutResult.NotConfigured -> state.update { it.copy(notice = localized("purchasing_not_set_up_yet")) }
                    CheckoutResult.Pending -> state.update { it.copy(notice = localized("loc_storypurchaseviewmodel_satin_alma_bekliyor_magaza_islemi_bitince_yeniden_dene")) }
                    CheckoutResult.AlreadyOwned -> restoreNow()
                    is CheckoutResult.Failed -> state.update { it.copy(notice = outcome.message) }
                    is CheckoutResult.Ready -> accept(outcome.receipt)
                }
            } catch (error: Exception) {
                state.update { it.copy(notice = storyFailure(error)) }
            } finally {
                state.update { it.copy(busy = false) }
            }
        }
    }

    fun restore() {
        if (!state.value.configured || productId.isBlank()) {
            state.update { it.copy(notice = localized("purchasing_not_set_up_yet")) }
            return
        }
        viewModelScope.launch {
            state.update { it.copy(busy = true, notice = null) }
            try {
                restoreNow()
            } catch (error: Exception) {
                state.update { it.copy(notice = storyFailure(error)) }
            } finally {
                state.update { it.copy(busy = false) }
            }
        }
    }

    fun loadPhotos(entryIds: List<String>) {
        viewModelScope.launch {
            val loaded = linkedMapOf<String, List<ByteArray>>()
            for (id in entryIds) {
                val images = runCatching { books.entryPhotos(id) }.getOrElse { emptyList() }.filter { it.isNotEmpty() }
                if (images.isNotEmpty()) loaded[id] = images
            }
            photoState.value = loaded
        }
    }

    fun previewPdf(title: String) {
        viewModelScope.launch {
            state.update { it.copy(busy = true, notice = null) }
            try {
                val file = books.previewPdf(title)
                state.update { it.copy(pdf = file, shareToken = it.shareToken + 1) }
            } catch (error: Exception) {
                state.update { it.copy(notice = storyFailure(error)) }
            } finally {
                state.update { it.copy(busy = false) }
            }
        }
    }

    fun createPdf(title: String, trial: Boolean = false) {
        if (!trial && !state.value.entitled) return
        viewModelScope.launch {
            state.update { it.copy(busy = true, notice = null) }
            try {
                val file = books.downloadPdf(title)
                state.update { it.copy(pdf = file, shareToken = it.shareToken + 1) }
            } catch (error: Exception) {
                state.update { it.copy(notice = storyFailure(error)) }
            } finally {
                state.update { it.copy(busy = false) }
            }
        }
    }

    private suspend fun restoreNow() {
        val receipts = checkout.restore(productId)
        if (receipts.isEmpty()) {
            state.update { it.copy(notice = localized("loc_storypurchaseviewmodel_geri_yuklenecek_satin_alma_yok")) }
            return
        }
        remember(books.restore(receipts))
        if (state.value.entitled) receipts.forEach { checkout.acknowledge(it.token) }
    }

    private suspend fun accept(receipt: StoryReceipt) {
        remember(books.verify(receipt))
        if (state.value.entitled) checkout.acknowledge(receipt.token)
    }

    private fun remember(access: StoryAccess) {
        productId = access.productId
        state.update {
            it.copy(entitled = access.entitled, configured = access.configured, priceLabel = access.priceLabel, notice = null)
        }
    }
}
