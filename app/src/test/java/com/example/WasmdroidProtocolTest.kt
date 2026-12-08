package com.example

import com.example.core.WasmdroidProtocol
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WasmdroidProtocolTest {

    @Test
    fun parseRange_matchesWorkerRules() {
        assertEquals(
            WasmdroidProtocol.RangeSpec.ByteSpan(0L, 100L),
            WasmdroidProtocol.parseRange("bytes=0-99")
        )
        assertEquals(
            WasmdroidProtocol.RangeSpec.ByteSpan(900L, null),
            WasmdroidProtocol.parseRange("bytes=900-")
        )
        assertEquals(
            WasmdroidProtocol.RangeSpec.Suffix(10L),
            WasmdroidProtocol.parseRange("bytes=-10")
        )
        assertEquals(
            WasmdroidProtocol.RangeSpec.Bad,
            WasmdroidProtocol.parseRange("bytes=50-10")
        )
        assertNull(WasmdroidProtocol.parseRange("bytes=0-1,5-6"))
        assertNull(WasmdroidProtocol.parseRange("garbage"))
    }

    @Test
    fun keyFor_blocksTraversalAndValidatesImageIds() {
        assertEquals("distros/android.erofs", WasmdroidProtocol.keyFor("/files/distros/android.erofs"))
        assertEquals(
            "distros/android-0123456789abcdef.erofs",
            WasmdroidProtocol.keyFor("/files/distros/android-0123456789abcdef.erofs")
        )
        assertNull(WasmdroidProtocol.keyFor("/files/distros/other.erofs"))
        assertNull(WasmdroidProtocol.keyFor("/lineage/../secret"))
        assertNull(WasmdroidProtocol.keyFor("/lineage/%2e%2e/secret"))
        assertEquals(
            "lineage/v5/1080/dark/home.kwsnap.gz",
            WasmdroidProtocol.keyFor("/lineage/v5/1080/dark/home.kwsnap.gz")
        )
    }

    @Test
    fun limitKey_normalizesIpv6To64Prefix() {
        assertEquals("203.0.113.7", WasmdroidProtocol.limitKey("203.0.113.7"))
        assertEquals("2001:db8:0:0::/64", WasmdroidProtocol.limitKey("2001:db8::1"))
        assertEquals("2001:db8:1:2::/64", WasmdroidProtocol.limitKey("2001:db8:1:2:aaaa::1"))
        assertEquals("0:0:0:0::/64", WasmdroidProtocol.limitKey("::1"))
    }

    @Test
    fun sessionCookie_signsAndVerifiesExpiry() {
        val now = 1_700_000_000L
        val valid = WasmdroidProtocol.signSessionCookie(now + 3600L)
        assertTrue(WasmdroidProtocol.verifySessionCookie(valid, nowEpochSeconds = now))

        val expired = WasmdroidProtocol.signSessionCookie(now - 10L)
        assertFalse(WasmdroidProtocol.verifySessionCookie(expired, nowEpochSeconds = now))
        assertFalse(WasmdroidProtocol.verifySessionCookie("wd=bad.sig", nowEpochSeconds = now))
    }
}
