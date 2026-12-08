package com.example.core

import com.example.model.SmokeCheckResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class HttpProbeResult(
    val statusCode: Int,
    val bodySnippet: String,
    val headers: Map<String, String>
)

class WasmdroidNetworkClient {

    suspend fun runSmokeSuite(
        rawBaseUrl: String,
        imagePath: String = "/files/distros/android.erofs",
        setPrefix: String = WasmdroidProtocol.DEFAULT_SET_PREFIX,
        resolution: String = "1080",
        look: String = "dark"
    ): List<SmokeCheckResult> = withContext(Dispatchers.IO) {
        val base = rawBaseUrl.trimEnd('/')
        val results = mutableListOf<SmokeCheckResult>()

        // 1. Page 200 & COEP require-corp
        val rootProbe = request(method = "GET", urlString = "$base/")
        results += SmokeCheckResult(
            name = "GET / returns 200",
            expected = "200",
            actual = rootProbe?.statusCode?.toString() ?: "unreachable",
            passed = rootProbe?.statusCode == 200
        )
        val coep = rootProbe?.headers?.get("cross-origin-embedder-policy") ?: "missing"
        results += SmokeCheckResult(
            name = "COEP isolation header",
            expected = "require-corp",
            actual = coep,
            passed = coep.equals("require-corp", ignoreCase = true)
        )

        // 2. set.json 200 without cookie
        val setProbe = request(method = "GET", urlString = "$base/$setPrefix/$resolution/set.json")
        results += SmokeCheckResult(
            name = "GET /$setPrefix/$resolution/set.json",
            expected = "200",
            actual = setProbe?.statusCode?.toString() ?: "unreachable",
            passed = setProbe?.statusCode == 200
        )

        // 3. Image without cookie -> 403 + x-wasmdroid: 1
        val imageProbe = request(
            method = "GET",
            urlString = "$base$imagePath",
            headers = mapOf("Range" to "bytes=0-9")
        )
        results += SmokeCheckResult(
            name = "Image Range without cookie",
            expected = "403",
            actual = imageProbe?.statusCode?.toString() ?: "unreachable",
            passed = imageProbe?.statusCode == 403
        )
        val marker = imageProbe?.headers?.get("x-wasmdroid") ?: "missing"
        results += SmokeCheckResult(
            name = "x-wasmdroid Worker marker",
            expected = "1",
            actual = marker,
            passed = marker == "1"
        )

        // 4. Snapshot without cookie -> 403
        val snapProbe = request(
            method = "GET",
            urlString = "$base/$setPrefix/$resolution/$look/home.kwsnap.gz"
        )
        results += SmokeCheckResult(
            name = "Snapshot without cookie",
            expected = "403",
            actual = snapProbe?.statusCode?.toString() ?: "unreachable",
            passed = snapProbe?.statusCode == 403
        )

        // 5. POST /session made-up token -> 403
        val badSession = request(
            method = "POST",
            urlString = "$base/session",
            headers = mapOf("Content-Type" to "application/json"),
            body = """{"token":"made-up"}"""
        )
        results += SmokeCheckResult(
            name = "POST /session rejects invalid token",
            expected = "403",
            actual = badSession?.statusCode?.toString() ?: "unreachable",
            passed = badSession?.statusCode == 403
        )

        // 6. GET /wisp/ non-WebSocket -> 426
        val wispNonWs = request(method = "GET", urlString = "$base/wisp/")
        results += SmokeCheckResult(
            name = "GET /wisp/ non-WebSocket",
            expected = "426",
            actual = wispNonWs?.statusCode?.toString() ?: "unreachable",
            passed = wispNonWs?.statusCode == 426
        )

        results
    }

    suspend fun requestSession(
        rawBaseUrl: String,
        token: String
    ): HttpProbeResult? = withContext(Dispatchers.IO) {
        val base = rawBaseUrl.trimEnd('/')
        request(
            method = "POST",
            urlString = "$base/session",
            headers = mapOf("Content-Type" to "application/json"),
            body = """{"token":"$token"}"""
        )
    }

    private fun request(
        method: String,
        urlString: String,
        headers: Map<String, String> = emptyMap(),
        body: String? = null
    ): HttpProbeResult? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = method
                connectTimeout = 5000
                readTimeout = 5000
                instanceFollowRedirects = false
                headers.forEach { (k, v) -> setRequestProperty(k, v) }
                if (body != null) {
                    doOutput = true
                    OutputStreamWriter(outputStream, Charsets.UTF_8).use { it.write(body) }
                }
            }
            val status = conn.responseCode
            val stream = if (status in 200..399) conn.inputStream else conn.errorStream
            val snippet = stream?.bufferedReader()?.use { reader ->
                val buf = CharArray(512)
                val read = reader.read(buf)
                if (read > 0) String(buf, 0, read) else ""
            }.orEmpty()
            val normalizedHeaders = buildMap {
                conn.headerFields.forEach { (k, v) ->
                    if (k != null && v.isNotEmpty()) {
                        put(k.lowercase(), v.joinToString("; "))
                    }
                }
            }
            HttpProbeResult(statusCode = status, bodySnippet = snippet, headers = normalizedHeaders)
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }
}
