package com.yonababy.app.feature.hospitalbag.data.api

import com.yonababy.app.feature.hospitalbag.model.HospitalBag
import com.yonababy.app.feature.hospitalbag.model.HospitalBagApply
import com.yonababy.app.feature.hospitalbag.model.HospitalBagApplyBody
import com.yonababy.app.feature.hospitalbag.model.HospitalBagGuides
import com.yonababy.app.feature.hospitalbag.model.HospitalBagListDetail
import com.yonababy.app.feature.hospitalbag.model.HospitalBagLists
import com.yonababy.app.feature.hospitalbag.model.HospitalBagWrite
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path

interface HospitalBagApi {
    @GET("/api/v1/hospital-bag")
    suspend fun bag(): HospitalBag

    @POST("/api/v1/hospital-bag/items")
    suspend fun add(@Body body: HospitalBagWrite): HospitalBag

    @PATCH("/api/v1/hospital-bag/items/{id}")
    suspend fun update(@Path("id") id: String, @Body body: HospitalBagWrite): HospitalBag

    @DELETE("/api/v1/hospital-bag/items/{id}")
    suspend fun remove(@Path("id") id: String): HospitalBag

    @POST("/api/v1/hospital-bag/reset")
    suspend fun reset(): HospitalBag

    @GET("/api/v1/hospital-bag/lists")
    suspend fun lists(): HospitalBagLists

    @GET("/api/v1/hospital-bag/lists/{code}")
    suspend fun list(@Path("code") code: String): HospitalBagListDetail

    @POST("/api/v1/hospital-bag/lists/{code}")
    suspend fun applyList(@Path("code") code: String, @Body body: HospitalBagApplyBody): HospitalBagApply

    @GET("/api/v1/hospital-bag/guides")
    suspend fun guides(): HospitalBagGuides
}
