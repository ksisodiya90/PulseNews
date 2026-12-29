package com.pulsenews.app.data.remote

import okhttp3.Dns
import okhttp3.ResponseBody
import java.io.ByteArrayOutputStream
import java.net.InetAddress
import java.net.URI
import java.net.UnknownHostException
import java.nio.charset.StandardCharsets

/**
 * Centralized URL, DNS & payload security validator protecting against:
 * - Unsafe URI schemes (javascript:, file:, content:, intent:, data:)
 * - Credential-bearing phishing URLs (user:pass@host) and control-character injection
 * - SSRF and DNS rebinding to localhost, loopback, link-local, CGNAT, and RFC1918 private LANs
 * - Unbounded response memory exhaustion (OOM DoS from giant feeds/pages)
 */
object UrlSecurity {

    const val MAX_FEED_BYTES: Int = 2 * 1024 * 1024       // 2 MB
    const val MAX_ARTICLE_BYTES: Int = 2 * 1024 * 1024    // 2 MB
    private const val MAX_URL_LENGTH: Int = 2048

    /**
     * OkHttp [Dns] implementation that validates every resolved IP address BEFORE a socket
     * connection is established — blocking DNS rebinding and HTTP 302 redirect SSRF attacks.
     */
    val safePublicDns: Dns = object : Dns {
        override fun lookup(hostname: String): List<InetAddress> {
            if (isPrivateOrLocalHost(hostname)) {
                throw UnknownHostException("Blocked private or local host: $hostname")
            }
            val resolved = Dns.SYSTEM.lookup(hostname)
            val safe = resolved.filterNot { isPrivateAddress(it) }
            if (safe.isEmpty()) {
                throw UnknownHostException("Resolved address is private or non-routable: $hostname")
            }
            return safe
        }
    }

    fun isSafeExternalWebUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty() || trimmed.length > MAX_URL_LENGTH) return false
        if (trimmed.any { it.code < 0x20 || it.code == 0x7F }) return false
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase() ?: return false
        if (scheme != "https" && scheme != "http") return false
        if (!uri.rawUserInfo.isNullOrEmpty()) return false
        val host = uri.host?.lowercase() ?: return false
        if (host.isBlank()) return false
        return !isPrivateOrLocalHost(host)
    }

    fun isSafeNetworkTarget(rawUrl: String, allowLocalhost: Boolean = false): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty() || trimmed.length > MAX_URL_LENGTH) return false
        if (trimmed.any { it.code < 0x20 || it.code == 0x7F }) return false
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase() ?: return false
        if (scheme != "https" && scheme != "http") return false
        if (!uri.rawUserInfo.isNullOrEmpty()) return false
        val host = uri.host?.lowercase()?.trim('[', ']') ?: return false
        if (host.isBlank()) return false
        if (allowLocalhost && (host == "localhost" || host == "127.0.0.1" || host == "::1")) {
            return true
        }
        return !isPrivateOrLocalHost(host)
    }

    fun isPrivateOrLocalHost(host: String): Boolean {
        val lower = host.lowercase().trim('[', ']')
        if (lower == "localhost" ||
            lower.endsWith(".localhost") ||
            lower.endsWith(".local") ||
            lower.endsWith(".internal")
        ) {
            return true
        }
        // Check raw IPv4 / IPv6 literals without blocking DNS on main thread
        if (looksLikeIpLiteral(lower)) {
            val addr = runCatching { InetAddress.getByName(lower) }.getOrNull() ?: return true
            return isPrivateAddress(addr)
        }
        return false
    }

    fun isPrivateAddress(addr: InetAddress): Boolean {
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
            // 0.0.0.0/8, 100.64.0.0/10 (CGNAT), 169.254.0.0/16 (link-local/cloud metadata), 198.18.0.0/15, 240.0.0.0/4
            if (b0 == 0 ||
                (b0 == 100 && b1 in 64..127) ||
                (b0 == 169 && b1 == 254) ||
                (b0 == 198 && (b1 == 18 || b1 == 19)) ||
                b0 >= 224
            ) {
                return true
            }
        }
        if (bytes.size == 16) {
            val b0 = bytes[0].toInt() and 0xFF
            // Unique local IPv6 fc00::/7
            if ((b0 and 0xFE) == 0xFC) return true
            // IPv4-mapped IPv6 ::ffff:0:0/96 — inspect embedded IPv4 address!
            val isV4Mapped = (0..9).all { bytes[it].toInt() == 0 } &&
                (bytes[10].toInt() and 0xFF) == 0xFF &&
                (bytes[11].toInt() and 0xFF) == 0xFF
            if (isV4Mapped) {
                val v4 = InetAddress.getByAddress(bytes.copyOfRange(12, 16))
                return isPrivateAddress(v4)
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
