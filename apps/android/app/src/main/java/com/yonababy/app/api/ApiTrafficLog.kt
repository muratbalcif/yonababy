package com.yonababy.app.api

import android.util.Log
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import java.io.IOException

internal class ApiTrafficLog : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val started = System.nanoTime()
        return try {
            val response = chain.proceed(request)
            val elapsedMs = (System.nanoTime() - started) / 1_000_000
            Log.i(TAG, "${request.method} ${target(request)} ${response.code} ${elapsedMs}ms")
            response
        } catch (error: IOException) {
            Log.i(TAG, "${request.method} ${target(request)} bağlantı kurulamadı")
            throw error
        }
    }

    private fun target(request: Request): String {
        return request.url.newBuilder().query(null).fragment(null).build().toString()
    }

    private companion object {
        const val TAG = "YonababyApi"
    }
}
