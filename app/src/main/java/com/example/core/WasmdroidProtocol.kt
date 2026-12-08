package com.example.core

import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.Base64
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Direct Kotlin port of the wasmdroid Worker protocol and local dev server rules
 * from worker/worker.mjs, local/serve-local.mjs, site/android-kernel.sha256, and deploy/smoke.sh.
 */
object WasmdroidProtocol {
    const val EXPECTED_KERNEL_SHA256 =
        "4cd0fbee874c6b220216569bb3ac8ca6d145cbdac1735f509b606b4289ae1765"

    const val COOKIE_NAME = "wd"
    const val COOKIE_TTL_SECONDS = 43200L
    const val DEFAULT_SET_PREFIX = "lineage/v5"
    const val DEFAULT_BASE_URL = "https://wasmdroid.dev"
    const val LOCAL_DEV_BASE_URL = "http://10.0.2.2:8497"
    const val WISP_UPSTREAM = "https://wisp.wasmdroid.dev/wisp/"
    const val DUMMY_TURNSTILE_TOKEN = "XXXX.DUMMY.TOKEN.XXXX"
    const val LOCAL_COOKIE_KEY = "wasmdroid-local-cookie-key"
    const val PRELOAD_TOTAL_MB = 618
    const val SYSTEM_IMAGE_TOTAL_MB = 900

    private val IMAGE_PATH_REGEX =
        Regex("""^/files/(distros/android(?:-[0-9a-f]{16})?\.erofs)$""")
    private val RANGE_REGEX = Regex("""^bytes=(\d*)-(\d*)$""")
    private val HEX_GROUP_REGEX = Regex("""^[0-9a-f]{1,4}$""")
    private val IPV4_TAIL_REGEX = Regex("""(\d+)\.(\d+)\.(\d+)\.(\d+)$""")

    sealed interface RangeSpec {
        data class ByteSpan(val offset: Long, val length: Long?) : RangeSpec
        data class Suffix(val suffix: Long) : RangeSpec
        data object Bad : RangeSpec
    }

    /**
     * Port of parseRange() from worker/worker.mjs:
     * - Returns ByteSpan(offset, length?) for a-b or a-
     * - Returns Suffix(n) for -n
     * - Returns null when absent, malformed, or multi-range
     * - Returns Bad for a-b where b < a
     */
    fun parseRange(value: String?): RangeSpec? {
        val trimmed = value?.trim().orEmpty()
        val match = RANGE_REGEX.matchEntire(trimmed) ?: return null
        val startStr = match.groupValues[1]
        val endStr = match.groupValues[2]
        if (startStr.isEmpty() && endStr.isEmpty()) return null
        if (startStr.isEmpty()) {
            val suffix = endStr.toLongOrNull() ?: return null
            return RangeSpec.Suffix(suffix)
        }
        val offset = startStr.toLongOrNull() ?: return null
        if (endStr.isEmpty()) return RangeSpec.ByteSpan(offset, null)
        val end = endStr.toLongOrNull() ?: return null
        return if (end < offset) RangeSpec.Bad else RangeSpec.ByteSpan(offset, end - offset + 1L)
    }

    /** Port of needsSession() from worker/worker.mjs. */
    fun needsSession(pathname: String): Boolean =
        pathname.startsWith("/files/") || (pathname.startsWith("/lineage/") && !pathname.endsWith(".json"))

    /** Port of keyFor() from worker/worker.mjs with strict path-traversal rejection. */
    fun keyFor(pathname: String): String? {
        val imageMatch = IMAGE_PATH_REGEX.matchEntire(pathname)
        if (imageMatch != null) return imageMatch.groupValues[1]
        if (!pathname.startsWith("/lineage/")) return null
        val key = try {
            URLDecoder.decode(pathname.substring(1), StandardCharsets.UTF_8.name())
        } catch (_: Exception) {
            return null
        }
        if (!key.startsWith("lineage/")) return null
        val rest = key.substring("lineage/".length).split("/")
        if (rest.any { s -> s.isEmpty() || s == "." || s == ".." || s.contains('\\') || s.contains('\u0000') }) {
            return null
        }
        return key
    }

    /**
     * Port of limitKey(ip) from worker/worker.mjs:
     * IPv4 address as-is, IPv6 address canonicalized to its /64 prefix.
     */
    fun limitKey(ip: String): String {
        if (!ip.contains(":")) return ip
        var text = ip.lowercase()
        val dotted = IPV4_TAIL_REGEX.find(text)
        if (dotted != null) {
            val a = dotted.groupValues[1].toInt()
            val b = dotted.groupValues[2].toInt()
            val c = dotted.groupValues[3].toInt()
            val d = dotted.groupValues[4].toInt()
            text = text.substring(0, dotted.range.first) +
                ((a shl 8) or b).toString(16) + ":" + ((c shl 8) or d).toString(16)
        }
        val halves = text.split("::")
        if (halves.size > 2) return ip
        val head = if (halves[0].isNotEmpty()) halves[0].split(":") else emptyList()
        val tail = if (halves.size == 2 && halves[1].isNotEmpty()) halves[1].split(":") else emptyList()
        val fill = if (halves.size == 2) 8 - head.size - tail.size else 0
        val groups = buildList {
            addAll(head)
            repeat(maxOf(fill, 0)) { add("0") }
            addAll(tail)
        }
        if (groups.size != 8 || groups.any { !HEX_GROUP_REGEX.matches(it) }) return ip
        val prefix = groups.take(4).joinToString(":") { it.toInt(16).toString(16) }
        return "$prefix::/64"
    }

    private fun base64UrlEncode(bytes: ByteArray): String =
        Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)

    private fun base64UrlDecode(text: String): ByteArray? = try {
        Base64.getUrlDecoder().decode(text)
    } catch (_: Exception) {
        null
    }

    private fun hmacSha256(secretKey: String, data: String): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(secretKey.toByteArray(StandardCharsets.UTF_8), "HmacSHA256"))
        return mac.doFinal(data.toByteArray(StandardCharsets.UTF_8))
    }

    fun signSessionCookie(expEpochSeconds: Long, secretKey: String = LOCAL_COOKIE_KEY): String {
        val payloadJson = """{"exp":$expEpochSeconds}"""
        val payload = base64UrlEncode(payloadJson.toByteArray(StandardCharsets.UTF_8))
        val sig = base64UrlEncode(hmacSha256(secretKey, payload))
        return "$COOKIE_NAME=$payload.$sig"
    }

    fun verifySessionCookie(
        cookieHeader: String,
        secretKey: String = LOCAL_COOKIE_KEY,
        nowEpochSeconds: Long = System.currentTimeMillis() / 1000L
    ): Boolean {
        val part = cookieHeader.split(";")
            .map { it.trim() }
            .firstOrNull { it.startsWith("$COOKIE_NAME=") }
            ?: return false
        val segments = part.substring(COOKIE_NAME.length + 1).split(".")
        if (segments.size != 2) return false
        val (payload, sig) = segments
        if (payload.isEmpty() || sig.isEmpty()) return false
        val given = base64UrlDecode(sig) ?: return false
        val expected = hmacSha256(secretKey, payload)
        if (!MessageDigest.isEqual(given, expected)) return false
        val decoded = base64UrlDecode(payload)?.toString(StandardCharsets.UTF_8) ?: return false
        val expMatch = Regex(""""exp"\s*:\s*(\d+)""").find(decoded) ?: return false
        val exp = expMatch.groupValues[1].toLongOrNull() ?: return false
        return exp > nowEpochSeconds
    }

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }
}
