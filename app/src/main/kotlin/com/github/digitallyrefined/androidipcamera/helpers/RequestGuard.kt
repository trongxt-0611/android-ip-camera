package com.github.digitallyrefined.androidipcamera.helpers

import java.nio.charset.StandardCharsets
import java.security.MessageDigest

/**
 * Request checks for the built-in web server that do not depend on Android, so they can be
 * unit tested: credential comparison, cross-site request blocking and header limits.
 */
internal object RequestGuard {

    /** Most header lines accepted in one request before the connection is refused. */
    const val MAX_HEADER_LINES = 64

    /** Longest request line or header line accepted, in characters. */
    const val MAX_HEADER_LINE_LENGTH = 8 * 1024

    /** Methods that never change server state. */
    private val SAFE_METHODS = setOf("GET", "HEAD", "OPTIONS")

    /** Sec-Fetch-Site values sent by browsers for requests the camera's own page made or the user typed. */
    private val TRUSTED_FETCH_SITES = setOf("same-origin", "none")

    /**
     * Compares two credential strings in time that does not depend on where they first differ,
     * so response timing does not reveal how much of a guess was right.
     */
    fun constantTimeEquals(a: String, b: String): Boolean =
        MessageDigest.isEqual(
            a.toByteArray(StandardCharsets.UTF_8),
            b.toByteArray(StandardCharsets.UTF_8)
        )

    /** First value of [name] among raw "Name: value" header lines, matched case-insensitively. */
    fun headerValue(headers: List<String>, name: String): String? {
        for (line in headers) {
            val idx = line.indexOf(':')
            if (idx <= 0) continue
            if (line.substring(0, idx).trim().equals(name, ignoreCase = true)) {
                return line.substring(idx + 1).trim()
            }
        }
        return null
    }

    /** True for methods that can change state (anything but GET, HEAD and OPTIONS). */
    fun isUnsafeMethod(httpMethod: String): Boolean = httpMethod.uppercase() !in SAFE_METHODS

    /**
     * Returns why a state-changing request must be refused as cross-site, or null to allow it.
     *
     * Browsers send `Sec-Fetch-Site` on every request; only `same-origin` (the camera's own page)
     * and `none` (a URL the user typed or bookmarked) are trusted. Older browsers send only
     * `Origin`, which must then match `Host`. Clients that send neither header, such as Home
     * Assistant, curl or Frigate, are not browsers and cannot be driven by a malicious web page,
     * so they are allowed; they still need valid credentials.
     */
    fun crossSiteRejection(headers: List<String>): String? {
        val fetchSite = headerValue(headers, "Sec-Fetch-Site")?.lowercase()
        if (fetchSite != null) {
            return if (fetchSite in TRUSTED_FETCH_SITES) null else "Sec-Fetch-Site is $fetchSite"
        }
        val origin = headerValue(headers, "Origin") ?: return null
        val host = headerValue(headers, "Host") ?: return "Origin sent without Host"
        val originHost = origin.substringAfter("://", "").trimEnd('/')
        return if (originHost.isNotEmpty() && originHost.equals(host, ignoreCase = true)) {
            null
        } else {
            "Origin $origin does not match Host $host"
        }
    }

    /**
     * Headers that stop other sites from framing the control panel (clickjacking). Same-origin
     * framing stays allowed because the panel embeds /files in its Recordings tab.
     */
    const val FRAME_DENY_HEADERS =
        "X-Frame-Options: SAMEORIGIN\r\nContent-Security-Policy: frame-ancestors 'self'\r\n"
}
