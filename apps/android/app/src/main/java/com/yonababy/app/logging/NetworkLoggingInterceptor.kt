package com.yonababy.app.logging

import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import okio.Buffer
import java.io.IOException

class NetworkLoggingInterceptor(
    private val logger: AppLogger,
    private val verboseBodies: Boolean,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val started = System.nanoTime()
        val requestId = newRequestId()
        val request = chain.request()
        logRequest(requestId, request)
        return try {
            val response = chain.proceed(request)
            val elapsed = elapsedMs(started)
            logResponse(requestId, request, response, elapsed)
            response
        } catch (error: IOException) {
            val elapsed = elapsedMs(started)
            logger.error(
                LogTags.NETWORK,
                "ERROR requestId=$requestId ${request.method} ${pathOf(request)} duration=${elapsed}ms errorType=${transportKind(error)}",
                error,
            )
            throw error
        }
    }

    private fun logRequest(requestId: String, request: Request) {
        val query = request.url.query?.let { "?$it" }.orEmpty()
        logger.info(LogTags.NETWORK, "→ requestId=$requestId ${request.method} ${pathOf(request)}$query")
        if (!verboseBodies) return
        val headers = request.headers.joinToString("\n") { (name, value) ->
            "$name=${if (GsonLogger.isSecretKey(name)) GsonLogger.REDACTED else value}"
        }
        if (headers.isNotBlank()) logger.debug(LogTags.NETWORK, "requestId=$requestId headers:\n$headers")
        requestBody(request)?.let { logger.debug(LogTags.NETWORK, "requestId=$requestId body:\n${GsonLogger.redact(it)}") }
    }

    private fun logResponse(requestId: String, request: Request, response: Response, elapsed: Long) {
        val serverId = response.header("x-request-id") ?: response.header("x-correlation-id") ?: response.header("request-id")
        val correlation = serverId?.let { " correlationId=$it" }.orEmpty()
        val line = "← requestId=$requestId ${request.method} ${pathOf(request)} ${response.code} duration=${elapsed}ms$correlation"
        if (response.code >= 400) {
            val type = httpErrorType(response.code)
            logger.error(LogTags.NETWORK, "ERROR $line errorType=$type")
        } else {
            logger.info(LogTags.NETWORK, line)
        }
        if (!verboseBodies) return
        val body = response.peekBody(MAX_BODY).string()
        if (body.isNotBlank()) logger.debug(LogTags.NETWORK, "requestId=$requestId body:\n${GsonLogger.redact(body)}")
    }

    private fun pathOf(request: Request): String = request.url.encodedPath

    private fun requestBody(request: Request): String? {
        val body = request.body ?: return null
        return runCatching {
            val buffer = Buffer()
            body.writeTo(buffer)
            buffer.readUtf8().take(MAX_BODY.toInt())
        }.getOrNull()
    }

    private fun elapsedMs(started: Long): Long = (System.nanoTime() - started) / 1_000_000

    private companion object {
        const val MAX_BODY = 8_192L
    }
}
