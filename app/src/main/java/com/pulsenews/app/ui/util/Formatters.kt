package com.pulsenews.app.ui.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.TimeUnit

object Formatters {

    private val shortDateFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())
    private val fullDateFormatter = DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.getDefault())
    private val readerDateFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy · h:mm a", Locale.getDefault())

    fun todayHeaderDate(): String {
        return LocalDate.now().format(fullDateFormatter)
    }

    fun relativeTime(epochMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        if (epochMillis <= 0L) return ""
        val diff = (nowMillis - epochMillis).coerceAtLeast(0L)
        val minutes = TimeUnit.MILLISECONDS.toMinutes(diff)
        val hours = TimeUnit.MILLISECONDS.toHours(diff)
        val days = TimeUnit.MILLISECONDS.toDays(diff)

        return when {
            minutes < 1 -> "Just now"
            minutes < 60 -> "${minutes}m ago"
            hours < 24 -> "${hours}h ago"
            days == 1L -> "Yesterday"
            days < 7L -> "${days}d ago"
            else -> Instant.ofEpochMilli(epochMillis)
                .atZone(ZoneId.systemDefault())
                .format(shortDateFormatter)
        }
    }

    fun readerTimestamp(epochMillis: Long): String {
        if (epochMillis <= 0L) return ""
        return Instant.ofEpochMilli(epochMillis)
            .atZone(ZoneId.systemDefault())
            .format(readerDateFormatter)
    }

    fun formatLatency(latencyMs: Long?): String {
        if (latencyMs == null) return "—"
        return if (latencyMs >= 1000L) {
            String.format(Locale.US, "%.1fs", latencyMs / 1000.0)
        } else {
            "${latencyMs} ms"
        }
    }

    fun openInCustomTab(context: Context, url: String) {
        if (!com.pulsenews.app.data.remote.UrlSecurity.isSafeExternalWebUrl(url)) return
        val uri = runCatching { Uri.parse(url.trim()) }.getOrNull() ?: return
        try {
            val customTabs = CustomTabsIntent.Builder()
                .setShowTitle(true)
                .setShareState(CustomTabsIntent.SHARE_STATE_ON)
                .build()
            customTabs.launchUrl(context, uri)
        } catch (_: Exception) {
            runCatching {
                val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }
        }
    }

    fun shareArticle(context: Context, title: String, url: String) {
        val shareText = if (url.isNotBlank()) "$title\n$url" else title
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        context.startActivity(Intent.createChooser(intent, "Share story"))
    }
}
