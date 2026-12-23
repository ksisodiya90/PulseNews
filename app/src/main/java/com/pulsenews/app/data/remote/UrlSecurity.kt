package com.pulsenews.app.data.remote

import okhttp3.ResponseBody
import java.io.ByteArrayOutputStream
import java.net.InetAddress
import java.net.URI
import java.nio.charset.StandardCharsets

/**
 * Centralized URL & payload security validator protecting against:
 * - Unsafe URI schemes (javascript:, file:, content:, intent:, data:)
 * - SSRF to localhost, loopback, link-local, and RFC1918 private LAN addresses
 * - Unbounded response memory exhaustion (OOM DoS from giant feeds/pages)
 */
object UrlSecurity {

    const val MAX_FEED_BYTES: Int = 2 * 1024 * 1024       // 2 MB
    const val MAX_ARTICLE_BYTES: Int = 2 * 1024 * 1024    // 2 MB

    fun isSafeExternalWebUrl(rawUrl: String): Boolean {
        val uri = runCatching { URI(rawUrl.trim()) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase() ?: return false
        if (scheme != "https" && scheme != "http") return false
        val host = uri.host?.lowercase() ?: return false
        if (host.isBlank()) return false
        return !isPrivateOrLocalHost(host)
    }

    fun isSafeNetworkTarget(rawUrl: String, allowLocalhost: Boolean = false): Boolean {
        val uri = runCatching { URI(rawUrl.trim()) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase() ?: return false
        if (scheme != "https" && scheme != "http") return false
        val host = uri.host?.lowercase()?.trim('[', ']') ?: return false
        if (host.isBlank()) return false
        if (allowLocalhost && (host == "localhost" || host == "127.0.0.1" || host == "::1")) {
            return true
        }
        return !isPrivateOrLocalHost(host)
    }

    fun isPrivateOrLocalHost(host: String): Boolean {
        val lower = host.lowercase().trim('[', ']')
        if (lower == "localhost" || lower.endsWith(".local") || lower.endsWith(".internal")) {
            return true
        }
        // Check raw IPv4 / IPv6 literals without blocking DNS on main thread
        if (looksLikeIpLiteral(lower)) {
            val addr = runCatching { InetAddress.getByName(lower) }.getOrNull() ?: return true
            if (addr.isAnyLocalAddress ||
                addr.isLoopbackAddress ||
                addr.isLinkLocalAddress ||
                addr.isSiteLocalAddress ||
                addr.isMulticastAddress
            ) {
                return true
            }
            val bytes = addr.address
            if (bytes.size == 4) {
                val b0 = bytes[0].toInt() and 0xFF
                val b1 = bytes[1].toInt() and 0xFF
                // 100.64.0.0/10 Carrier-Grade NAT & 0.0.0.0/8
                if (b0 == 0 || (b0 == 100 && b1 in 64..127)) return true
            }
            if (bytes.size == 16) {
                val b0 = bytes[0].toInt() and 0xFF
                // Unique local IPv6 fc00::/7
                if ((b0 and 0xFE) == 0xFC) return true
            }
        }
        return false
    }

    private fun looksLikeIpLiteral(host: String): Boolean {
        return host.contains(':') || Regex("^\\d{1,3}(\\.\\d{1,3}){3}$").matches(host)
    }

    /**
     * Reads at most [maxBytes] from an OkHttp [ResponseBody] to prevent OOM crashes from oversized payloads.
     */
    fun readBoundedString(body: ResponseBody?, maxBytes: Int = MAX_FEED_BYTES): String {
        if (body == null) return ""
        val input = body.byteStream()
        val buffer = ByteArray(8192)
        val out = ByteArrayOutputStream()
        var total = 0
        input.use { stream ->
            while (total < maxBytes) {
                val toRead = minOf(buffer.size, maxBytes - total)
                val read = stream.read(buffer, 0, toRead)
                if (read <= 0) break
                out.write(buffer, 0, read)
                total += read
            }
        }
        return out.toString(StandardCharsets.UTF_8.name())
    }
}
