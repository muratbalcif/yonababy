package com.yonababy.app.feature.birth.data

import com.yonababy.core.watchface.localization.localized

import okhttp3.ResponseBody
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

interface StoryBookApi {
    @GET("/api/v1/story-book/purchase")
    suspend fun status(): StoryAccessWire

    @POST("/api/v1/story-book/purchase/verify")
    suspend fun verify(@Body body: StoryReceiptBody): StoryAccessWire

    @POST("/api/v1/story-book/purchase/restore")
    suspend fun restore(@Body body: StoryRestoreBody): StoryAccessWire

    @GET("/api/v1/story-book/preview")
    suspend fun preview(@Query("title") title: String): ResponseBody

    @GET("/api/v1/story-book/pdf")
    suspend fun pdf(@Query("title") title: String): ResponseBody
}

data class StoryAccessWire(
    val entitled: Boolean = false,
    val stores: StoryStoresWire = StoryStoresWire(),
    val androidProductId: String? = null,
    val priceLabel: String = localized("loc_storypurchaseviewmodel_19_90_tl"),
)

data class StoryStoresWire(val play: Boolean = false)

data class StoryReceiptBody(
    val store: String,
    val productId: String,
    val transactionId: String,
    val receipt: String,
)

data class StoryRestoreBody(val store: String, val purchases: List<StoryReceiptBody>)
