package com.yonababy.app.logging

import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import okio.Buffer
import java.io.IOException

class RequestCorrelation(val id: String)

class NetworkLoggingInterceptor(
    private val logger: AppLogger,
    private val verboseBodies: Boolean,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val started = System.nanoTime()
        val incoming = chain.request()
        val requestId = incoming.tag(RequestCorrelation::class.java)?.id ?: newRequestId()
        val request = if (incoming.tag(RequestCorrelation::class.java) == null) {
            incoming.newBuilder().tag(RequestCorrelation::class.java, RequestCorrelation(requestId)).build()
        } else {
            incoming
        }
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
        if (!verboseBodies || GsonLogger.omitsHttpBody(pathOf(request))) return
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
            CrashSignals.http(response.code, request.method, pathOf(request))
        } else {
            logger.info(LogTags.NETWORK, line)
        }
        if (!verboseBodies || GsonLogger.omitsHttpBody(pathOf(request))) return
        val type = response.body?.contentType()?.toString().orEmpty()
        if (isBinary(type)) {
            logger.debug(LogTags.NETWORK, "requestId=$requestId body omitted: binary")
            return
        }
        val body = response.peekBody(MAX_BODY).string()
        if (body.isBlank()) return
        val note = if (body.length.toLong() >= MAX_BODY) "\n…[truncated]" else ""
        logger.debug(LogTags.NETWORK, "requestId=$requestId body:\n${GsonLogger.redact(body)}$note")
    }

    private fun pathOf(request: Request): String = request.url.encodedPath

    private fun requestBody(request: Request): String? {
        val body = request.body ?: return null
        val type = body.contentType()?.toString().orEmpty()
        if (isBinary(type)) return "<body omitted: binary>"
        return runCatching {
            val buffer = Buffer()
            body.writeTo(buffer)
            buffer.readUtf8().take(MAX_BODY.toInt())
        }.getOrNull()
    }

    private fun isBinary(type: String): Boolean {
        val lower = type.lowercase()
        return lower.startsWith("image/") ||
            lower.startsWith("audio/") ||
            lower.startsWith("video/") ||
            lower.contains("octet-stream") ||
            lower.contains("multipart") ||
            lower.contains("pdf")
    }

    private fun elapsedMs(started: Long): Long = (System.nanoTime() - started) / 1_000_000

    private companion object {
        const val MAX_BODY = 8_192L
    }
}
