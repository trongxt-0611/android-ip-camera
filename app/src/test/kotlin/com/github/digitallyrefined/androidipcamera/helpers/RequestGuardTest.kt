package com.github.digitallyrefined.androidipcamera.helpers

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RequestGuardTest {

    @Test
    fun `constant time comparison matches only identical strings`() {
        assertTrue(RequestGuard.constantTimeEquals("admin:secret", "admin:secret"))
        assertFalse(RequestGuard.constantTimeEquals("admin:secret", "admin:secreT"))
        assertFalse(RequestGuard.constantTimeEquals("admin:secret", "admin:secret2"))
        assertFalse(RequestGuard.constantTimeEquals("", "admin:secret"))
    }

    @Test
    fun `header lookup is case insensitive and trims values`() {
        val headers = listOf("Host: 192.168.1.10:4444", "sec-fetch-site:  same-origin ")
        assertEquals("192.168.1.10:4444", RequestGuard.headerValue(headers, "host"))
        assertEquals("same-origin", RequestGuard.headerValue(headers, "Sec-Fetch-Site"))
        assertNull(RequestGuard.headerValue(headers, "Origin"))
    }

    @Test
    fun `only GET HEAD and OPTIONS are safe methods`() {
        assertFalse(RequestGuard.isUnsafeMethod("GET"))
        assertFalse(RequestGuard.isUnsafeMethod("head"))
        assertFalse(RequestGuard.isUnsafeMethod("OPTIONS"))
        assertTrue(RequestGuard.isUnsafeMethod("POST"))
        assertTrue(RequestGuard.isUnsafeMethod("DELETE"))
        assertTrue(RequestGuard.isUnsafeMethod("PUT"))
    }

    @Test
    fun `requests from the camera page or a typed URL are allowed`() {
        assertNull(RequestGuard.crossSiteRejection(listOf("Sec-Fetch-Site: same-origin")))
        assertNull(RequestGuard.crossSiteRejection(listOf("Sec-Fetch-Site: none")))
    }

    @Test
    fun `cross-site and same-site browser requests are refused`() {
        assertNotNull(RequestGuard.crossSiteRejection(listOf("Sec-Fetch-Site: cross-site")))
        // Same site but another origin, e.g. a different port on the phone.
        assertNotNull(RequestGuard.crossSiteRejection(listOf("Sec-Fetch-Site: same-site")))
    }

    @Test
    fun `Sec-Fetch-Site wins over a matching Origin`() {
        val headers = listOf(
            "Host: 192.168.1.10:4444",
            "Origin: https://192.168.1.10:4444",
            "Sec-Fetch-Site: cross-site",
        )
        assertNotNull(RequestGuard.crossSiteRejection(headers))
    }

    @Test
    fun `older browsers are judged by Origin against Host`() {
        assertNull(
            RequestGuard.crossSiteRejection(
                listOf("Host: 192.168.1.10:4444", "Origin: https://192.168.1.10:4444")
            )
        )
        assertNotNull(
            RequestGuard.crossSiteRejection(
                listOf("Host: 192.168.1.10:4444", "Origin: https://evil.example")
            )
        )
        assertNotNull(
            RequestGuard.crossSiteRejection(listOf("Host: 192.168.1.10:4444", "Origin: null"))
        )
        assertNotNull(RequestGuard.crossSiteRejection(listOf("Origin: https://192.168.1.10:4444")))
    }

    @Test
    fun `non-browser clients without fetch metadata are allowed`() {
        // Home Assistant, curl and Frigate send neither Sec-Fetch-Site nor Origin.
        assertNull(RequestGuard.crossSiteRejection(listOf("Host: 192.168.1.10:4444")))
        assertNull(RequestGuard.crossSiteRejection(emptyList()))
    }
}
