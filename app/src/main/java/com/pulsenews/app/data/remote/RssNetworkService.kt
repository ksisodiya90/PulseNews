package com.pulsenews.app.data.remote

import com.pulsenews.app.domain.model.FeedFetchResult
import com.pulsenews.app.domain.model.FeedHealthReport
import com.pulsenews.app.domain.model.HealthStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLException

class RssNetworkService(
    private val client: OkHttpClient = defaultOkHttpClient(),
    private val allowLocalhostForTests: Boolean = false
) {
    companion object {
        private const val DEGRADED_LATENCY_MS = 3500L
        private const val USER_AGENT = "Folio/15.0 (Android; RSS/Atom/JSONFeed Reader)"

        fun defaultOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .dns(UrlSecurity.safePublicDns)
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()

        fun normalizeUrl(raw: String): String {
            val trimmed = raw.trim()
            if (trimmed.isBlank()) return ""
            return if (trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true)
            ) {
                trimmed
            } else {
                "https://$trimmed"
            }
        }
    }

    /**
     * Fetches and parses an RSS 2.0, Atom 1.0, or JSON Feed 1.1 document with RFC 9110 Conditional GET
     * (`If-None-Match` / `If-Modified-Since`) support for fast, bandwidth-saving refreshes.
     */
    suspend fun fetchFeed(
        rawUrl: String,
        allowAutoDiscovery: Boolean = true,
        ifNoneMatch: String? = null,
        ifModifiedSince: String? = null
    ): FeedFetchResult = withContext(Dispatchers.IO) {
        val targetUrl = normalizeUrl(rawUrl)
        if (targetUrl.isBlank() || !UrlSecurity.isSafeNetworkTarget(targetUrl, allowLocalhostForTests)) {
            return@withContext FeedFetchResult(
                resolvedFeedUrl = rawUrl,
                parsedFeed = null,
                healthReport = FeedHealthReport(
                    feedUrl = rawUrl,
                    status = HealthStatus.ERROR,
                    httpCode = null,
                    latencyMs = 0L,
                    articleCount = 0,
                    errorMessage = "Blocked or invalid URL (must be a public HTTP/HTTPS address)"
                )
            )
        }

        val startNanos = System.nanoTime()
        try {
            val reqBuilder = Request.Builder()
                .url(targetUrl)
                .header("User-Agent", USER_AGENT)
                .header(
                    "Accept",
                    "application/rss+xml, application/atom+xml, application/feed+json, application/xml, text/xml;q=0.9, text/html;q=0.8"
                )
            if (!ifNoneMatch.isNullOrBlank()) {
                reqBuilder.header("If-None-Match", ifNoneMatch)
            }
            if (!ifModifiedSince.isNullOrBlank()) {
                reqBuilder.header("If-Modified-Since", ifModifiedSince)
            }

            client.newCall(reqBuilder.build()).execute().use { response ->
                val latencyMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos)
                val code = response.code
                val finalUrl = response.request.url.toString()
                val respEtag = response.header("ETag")
                val respLastModified = response.header("Last-Modified")

                if (!UrlSecurity.isSafeNetworkTarget(finalUrl, allowLocalhostForTests)) {
                    return@withContext FeedFetchResult(
                        resolvedFeedUrl = finalUrl,
                        parsedFeed = null,
                        healthReport = FeedHealthReport(
                            feedUrl = finalUrl,
                            status = HealthStatus.ERROR,
                            httpCode = code,
                            latencyMs = latencyMs,
                            articleCount = 0,
                            errorMessage = "Redirect to private or unsafe address blocked"
                        )
                    )
                }

                // RFC 9110 HTTP 304 Not Modified — feed unchanged, zero bytes parsed!
                if (code == 304) {
                    return@withContext FeedFetchResult(
                        resolvedFeedUrl = finalUrl,
                        parsedFeed = null,
                        healthReport = FeedHealthReport(
                            feedUrl = finalUrl,
                            status = if (latencyMs > DEGRADED_LATENCY_MS) HealthStatus.DEGRADED else HealthStatus.HEALTHY,
                            httpCode = 304,
                            latencyMs = latencyMs,
                            articleCount = -1,
                            errorMessage = null
                        ),
                        notModified = true,
                        etag = respEtag ?: ifNoneMatch,
                        lastModified = respLastModified ?: ifModifiedSince
                    )
                }

                if (!response.isSuccessful) {
                    return@withContext FeedFetchResult(
                        resolvedFeedUrl = finalUrl,
                        parsedFeed = null,
                        healthReport = FeedHealthReport(
                            feedUrl = finalUrl,
                            status = HealthStatus.ERROR,
                            httpCode = code,
                            latencyMs = latencyMs,
                            articleCount = 0,
                            errorMessage = "HTTP $code ${response.message.ifBlank { "Error" }}"
                        )
                    )
                }

                val bodyString = UrlSecurity.readBoundedString(response.body, UrlSecurity.MAX_FEED_BYTES)
                if (bodyString.isBlank()) {
                    return@withContext FeedFetchResult(
                        resolvedFeedUrl = finalUrl,
                        parsedFeed = null,
                        healthReport = FeedHealthReport(
                            feedUrl = finalUrl,
                            status = HealthStatus.ERROR,
                            httpCode = code,
                            latencyMs = latencyMs,
                            articleCount = 0,
                            errorMessage = "Server returned an empty response"
                        )
                    )
                }

                val parsed = RssParser.parse(bodyString, finalUrl)
                if (parsed != null) {
                    val status = classifyHealth(code, latencyMs, parsed.articles.size)
                    val warning = when {
                        parsed.articles.isEmpty() -> "Valid feed, but currently has 0 articles"
                        latencyMs > DEGRADED_LATENCY_MS -> "Slow response (${latencyMs} ms)"
                        else -> null
                    }
                    return@withContext FeedFetchResult(
                        resolvedFeedUrl = finalUrl,
                        parsedFeed = parsed,
                        healthReport = FeedHealthReport(
                            feedUrl = finalUrl,
                            status = status,
                            httpCode = code,
                            latencyMs = latencyMs,
                            articleCount = parsed.articles.size,
                            errorMessage = warning
                        ),
                        notModified = false,
                        etag = respEtag,
                        lastModified = respLastModified
                    )
                }

                // Not a valid RSS/Atom/JSON Feed document — try HTML <link rel="alternate"> auto-discovery once
                if (allowAutoDiscovery) {
                    val discovered = RssParser.discoverFeedLinksFromHtml(bodyString, finalUrl)
                    val firstFeed = discovered.firstOrNull()
                    if (firstFeed != null && firstFeed.second != finalUrl) {
                        return@withContext fetchFeed(firstFeed.second, allowAutoDiscovery = false)
                    }
                }

                FeedFetchResult(
                    resolvedFeedUrl = finalUrl,
                    parsedFeed = null,
                    healthReport = FeedHealthReport(
                        feedUrl = finalUrl,
                        status = HealthStatus.ERROR,
                        httpCode = code,
                        latencyMs = latencyMs,
                        articleCount = 0,
                        errorMessage = "Not a valid RSS, Atom, or JSON Feed"
                    )
                )
            }
        } catch (e: UnknownHostException) {
            errorResult(targetUrl, startNanos, "Host not found (check connection or URL)")
        } catch (e: SocketTimeoutException) {
            errorResult(targetUrl, startNanos, "Connection timed out")
        } catch (e: SSLException) {
            errorResult(targetUrl, startNanos, "SSL/TLS certificate error")
        } catch (e: IllegalArgumentException) {
            errorResult(targetUrl, startNanos, "Malformed URL format")
        } catch (e: IOException) {
            errorResult(targetUrl, startNanos, e.message ?: "Network error")
        } catch (e: Exception) {
            errorResult(targetUrl, startNanos, e.message ?: "Unexpected parse error")
        }
    }

    suspend fun checkHealth(feedUrl: String): FeedHealthReport {
        return fetchFeed(feedUrl, allowAutoDiscovery = false).healthReport
    }

    fun classifyHealth(httpCode: Int, latencyMs: Long, articleCount: Int): HealthStatus {
        if (httpCode !in 200..299) return HealthStatus.ERROR
        if (articleCount == 0 || latencyMs > DEGRADED_LATENCY_MS) return HealthStatus.DEGRADED
        return HealthStatus.HEALTHY
    }

    private fun errorResult(url: String, startNanos: Long, message: String): FeedFetchResult {
        val latencyMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos)
        return FeedFetchResult(
            resolvedFeedUrl = url,
            parsedFeed = null,
            healthReport = FeedHealthReport(
                feedUrl = url,
                status = HealthStatus.ERROR,
                httpCode = null,
                latencyMs = latencyMs,
                articleCount = 0,
                errorMessage = message
            )
        )
    }
}
