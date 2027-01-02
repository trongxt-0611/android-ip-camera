package com.github.digitallyrefined.androidipcamera.helpers

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ListenInterfaceTest {

    @Test
    fun `IP literals are told apart from interface names`() {
        assertTrue(ListenInterface.isIpLiteral("192.168.1.10"))
        assertTrue(ListenInterface.isIpLiteral("100.64.0.1"))
        assertTrue(ListenInterface.isIpLiteral("fd7a:115c:a1e0::1"))
        assertFalse(ListenInterface.isIpLiteral("tun0"))
        assertFalse(ListenInterface.isIpLiteral("wlan0"))
    }

    @Test
    fun `the all-interfaces value stays as is`() {
        assertEquals(ListenInterface.DEFAULT, ListenInterface.normalize(ListenInterface.DEFAULT))
    }

    @Test
    fun `an interface that is down is kept instead of widening to all interfaces`() {
        // For example tun0 before Tailscale connects.
        assertEquals("tun-missing9", ListenInterface.normalize("tun-missing9"))
    }

    @Test
    fun `an address not assigned to this device is kept instead of widening`() {
        // RFC 5737 documentation address, never assigned to a real interface.
        assertEquals("192.0.2.55", ListenInterface.normalize("192.0.2.55"))
    }
}
