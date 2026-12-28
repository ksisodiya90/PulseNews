package com.pulsenews.app.domain.engine

import androidx.compose.runtime.Immutable
import com.pulsenews.app.data.local.ArticleEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.exp

@Immutable
data class StoryCluster(
    val id: String,
    val lead: ArticleEntity,
    val related: List<ArticleEntity> = emptyList()
) {
    val allArticles: List<ArticleEntity> get() = listOf(lead) + related
    val outletCount: Int get() = allArticles.map { it.sourceTitle }.distinct().size
    val outletNames: List<String> get() = allArticles.map { it.sourceTitle }.distinct()
}

@Immutable
data class DigestItem(
    val article: ArticleEntity,
    val conciseSummary: String,
    val outletCount: Int
)

@Immutable
data class DailyBriefingArchive(
    val dayKey: String,
    val dayLabel: String,
    val dateSubtitle: String,
    val totalStories: Int,
    val unreadCount: Int,
    val topCategories: List<String>,
    val highlights: List<DigestItem>,
    val allArticles: List<ArticleEntity>
)

/**
 * Pure Kotlin intelligence engine powering:
 * 1. Multi-source story clustering (grouping coverage of the same event from distinct outlets)
 * 2. Transparent interest-based ranking mixed with manual follows, mutes, and source-diversity balance
 * 3. Daily Quick Digests & past date Archives with extractive key-takeaway summaries
 * 4. Tracking-parameter stripping for clean quote/excerpt sharing
 */
object NewsIntelligenceEngine {

    private val STOP_WORDS = setOf(
        "a", "an", "the", "and", "or", "but", "in", "on", "at", "to", "for", "of", "with", "by",
        "from", "up", "about", "into", "over", "after", "under", "again", "further", "then",
        "once", "here", "there", "when", "where", "why", "how", "all", "any", "both", "each",
        "few", "more", "most", "other", "some", "such", "no", "nor", "not", "only", "own",
        "same", "so", "than", "too", "very", "can", "will", "just", "should", "now", "is",
        "are", "was", "were", "be", "been", "being", "have", "has", "had", "do", "does", "did",
        "says", "said", "say", "new", "news", "latest", "live", "updates", "update", "report",
        "reports", "watch", "video", "amid", "after", "before", "during", "first", "india",
        "world", "today", "year", "years", "day", "days", "week", "month", "their", "they",
        "this", "that", "these", "those", "its", "it", "as", "if", "out", "off", "his", "her",
        "who", "what", "which", "while", "also", "may", "could", "would", "might", "must"
    )

    private val TRACKING_QUERY_PREFIXES = listOf(
        "utm_", "fbclid", "gclid", "mc_cid", "mc_eid", "ref", "source", "cmpid", "ocid", "ns_mchannel", "ns_source"
    )

    val defaultSuggestedTopics: List<String> = listOf(
        "AI", "Markets", "Gold", "Startups", "Space", "Cricket",
        "Climate", "Policy", "Android", "Cybersecurity", "EVs", "Health"
    )

    val defaultReadingLists: List<String> = listOf(
        "Saved", "Weekend Deep Reads", "Work & Tech", "Finance & Research"
    )

    /**
     * Extracts significant normalized keywords from a headline for clustering & matching.
     */
    fun significantTokens(text: String): Set<String> {
        return text.lowercase(Locale.US)
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.length >= 3 && it !in STOP_WORDS && !it.all { ch -> ch.isDigit() } }
            .toSet()
    }

    /**
     * Filters out articles matching any muted keyword or outlet name.
     */
    fun applyMutes(
        articles: List<ArticleEntity>,
        mutedKeywords: Set<String>
    ): Pair<List<ArticleEntity>, Int> {
        val activeMutes = mutedKeywords.map { it.trim().lowercase(Locale.US) }.filter { it.isNotBlank() }
        if (activeMutes.isEmpty()) return articles to 0
        val kept = mutableListOf<ArticleEntity>()
        var hidden = 0
        for (article in articles) {
            val haystack = "${article.title} ${article.summary} ${article.sourceTitle} ${article.sourceCategory}"
                .lowercase(Locale.US)
            if (activeMutes.any { haystack.contains(it) }) {
                hidden++
            } else {
                kept.add(article)
            }
        }
        return kept to hidden
    }

    /**
     * Transparent, bubble-resistant interest-based ranking:
     * Combines recency decay, followed topic boosts, offline-ready & unread freshness,
     * and an outlet-diversity dampener so a single high-volume feed never dominates the top.
     */
    fun rankForYou(
        articles: List<ArticleEntity>,
        followedTopics: Set<String>,
        nowMs: Long = System.currentTimeMillis()
    ): List<ArticleEntity> {
        if (articles.size <= 1) return articles
        val cleanTopics = followedTopics.map { it.trim().lowercase(Locale.US) }.filter { it.isNotBlank() }

        // First score every article individually
        val scored = articles.map { article ->
            val ageHours = ((nowMs - article.publishedAt).coerceAtLeast(0L)).toDouble() / 3_600_000.0
            // Smooth recency curve (half-life ~14h)
            val recencyScore = 50.0 * exp(-ageHours / 20.0)

            val haystack = "${article.title} ${article.summary} ${article.sourceCategory}".lowercase(Locale.US)
            val topicMatches = cleanTopics.count { haystack.contains(it) }
            val topicBoost = (topicMatches * 18.0).coerceAtMost(36.0)

            val unreadBoost = if (!article.isRead) 8.0 else -6.0
            val qualityBoost = (if (!article.imageUrl.isNullOrBlank()) 4.0 else 0.0) +
                (if (article.fullContentFetched) 3.0 else 0.0) +
                (if (article.summary.length >= 60) 2.0 else 0.0)

            article to (recencyScore + topicBoost + unreadBoost + qualityBoost)
        }.sortedByDescending { it.second }

        // Apply gentle source-diversity reranking so users aren't trapped in one outlet's spam burst
        val result = ArrayList<ArticleEntity>(scored.size)
        val remaining = scored.toMutableList()
        val recentSources = ArrayDeque<Long>()

        while (remaining.isNotEmpty()) {
            var bestIdx = 0
            var bestAdjusted = Double.NEGATIVE_INFINITY
            val window = remaining.size.coerceAtMost(12)
            for (i in 0 until window) {
                val (art, baseScore) = remaining[i]
                val penalty = recentSources.count { it == art.sourceId } * 14.0
                val adj = baseScore - penalty
                if (adj > bestAdjusted) {
                    bestAdjusted = adj
                    bestIdx = i
                }
            }
            val chosen = remaining.removeAt(bestIdx).first
            result.add(chosen)
            recentSources.addLast(chosen.sourceId)
            if (recentSources.size > 4) recentSources.removeFirst()
        }
        return result
    }

    /**
     * Groups articles from DIFFERENT outlets covering the same news event within a 48-hour window.
     * Preserves the input ordering of lead stories so ranking & sort order remain intact.
     */
    fun clusterStories(articles: List<ArticleEntity>): List<StoryCluster> {
        if (articles.size <= 1) {
            return articles.map { StoryCluster(id = "cluster_${it.id}", lead = it) }
        }
        val windowMs = TimeUnit.HOURS.toMillis(48)
        val tokenCache = HashMap<Long, Set<String>>(articles.size)
        articles.forEach { tokenCache[it.id] = significantTokens(it.title) }

        val clusters = mutableListOf<MutableList<ArticleEntity>>()
        val clusterTokens = mutableListOf<MutableSet<String>>()

        for (article in articles) {
            val tokens = tokenCache[article.id].orEmpty()
            var matchedIndex = -1
            if (tokens.size >= 3) {
                var bestSimilarity = 0.0
                for (i in clusters.indices) {
                    val existing = clusters[i]
                    val lead = existing.first()
                    // Must be within 48h window
                    if (kotlin.math.abs(lead.publishedAt - article.publishedAt) > windowMs) continue
                    // Only cluster coverage from DIFFERENT outlets (prevents collapsing same-outlet series)
                    if (existing.any { it.sourceId == article.sourceId || it.sourceTitle.equals(article.sourceTitle, true) }) {
                        continue
                    }
                    val cTokens = clusterTokens[i]
                    val intersection = tokens.count { it in cTokens }
                    if (intersection < 3) continue
                    val union = (tokens.size + cTokens.size - intersection).coerceAtLeast(1)
                    val jaccard = intersection.toDouble() / union.toDouble()
                    val overlapCoeff = intersection.toDouble() / minOf(tokens.size, cTokens.size).coerceAtLeast(1).toDouble()
                    val combined = maxOf(jaccard, overlapCoeff * 0.82)
                    if ((jaccard >= 0.36 || (intersection >= 4 && overlapCoeff >= 0.55)) && combined > bestSimilarity) {
                        bestSimilarity = combined
                        matchedIndex = i
                    }
                }
            }

            if (matchedIndex >= 0) {
                clusters[matchedIndex].add(article)
                clusterTokens[matchedIndex].addAll(tokens)
            } else {
                clusters.add(mutableListOf(article))
                clusterTokens.add(tokens.toMutableSet())
            }
        }

        return clusters.map { group ->
            val lead = group.first()
            StoryCluster(
                id = "cluster_${lead.id}",
                lead = lead,
                related = group.drop(1)
            )
        }
    }

    /**
     * Distills an article into a crisp 1–2 sentence extractive takeaway for Quick Digests & Audio Briefings.
     */
    fun conciseTakeaway(article: ArticleEntity): String {
        val rawBody = article.readableBody
            .lines()
            .filterNot { it.startsWith("[IMG]") || it.startsWith("## ") }
            .map { it.removePrefix("> ").removePrefix("• ").trim() }
            .filter { it.length >= 35 }
            .joinToString(" ")
        val candidate = if (article.summary.length >= 55) article.summary else rawBody.ifBlank { article.summary }
        if (candidate.isBlank()) return article.title

        val sentences = candidate
            .replace(Regex("\\s+"), " ")
            .split(Regex("(?<=[.!?])\\s+"))
            .map { it.trim() }
            .filter { it.length >= 20 }

        if (sentences.isEmpty()) return candidate.take(210).trim()
        val picked = buildString {
            append(sentences.first())
            if (sentences.size >= 2 && length < 145) {
                append(" ")
                append(sentences[1])
            }
        }
        return if (picked.length > 260) picked.take(257).trimEnd() + "…" else picked
    }

    /**
     * Builds a concise Quick Digest (top 6 diverse stories across clusters & topics).
     */
    fun buildQuickDigest(
        articles: List<ArticleEntity>,
        followedTopics: Set<String>,
        maxItems: Int = 6
    ): List<DigestItem> {
        val ranked = rankForYou(articles, followedTopics)
        val clusters = clusterStories(ranked)
        // Prioritize multi-source top events + diverse categories
        val prioritized = clusters.sortedWith(
            compareByDescending<StoryCluster> { it.outletCount >= 2 }
                .thenByDescending { it.lead.publishedAt }
        )
        return prioritized.take(maxItems).map { cluster ->
            DigestItem(
                article = cluster.lead,
                conciseSummary = conciseTakeaway(cluster.lead),
                outletCount = cluster.outletCount
            )
        }
    }

    /**
     * Groups articles into past day-by-day Archive briefings (Today, Yesterday, Dec 24, ...).
     */
    fun buildDailyArchives(
        articles: List<ArticleEntity>,
        followedTopics: Set<String>,
        nowMs: Long = System.currentTimeMillis()
    ): List<DailyBriefingArchive> {
        if (articles.isEmpty()) return emptyList()
        val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val subtitleFmt = SimpleDateFormat("EEE, MMM d", Locale.getDefault())

        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        val todayKey = keyFmt.format(cal.time)
        cal.add(Calendar.DAY_OF_YEAR, -1)
        val yesterdayKey = keyFmt.format(cal.time)

        return articles
            .sortedByDescending { it.publishedAt }
            .groupBy { keyFmt.format(Date(it.publishedAt)) }
            .entries
            .sortedByDescending { it.key }
            .take(14)
            .map { (dayKey, dayArticles) ->
                val sampleDate = Date(dayArticles.first().publishedAt)
                val dayLabel = when (dayKey) {
                    todayKey -> "Today's Briefing"
                    yesterdayKey -> "Yesterday's Briefing"
                    else -> subtitleFmt.format(sampleDate)
                }
                val topCats = dayArticles
                    .groupingBy { it.sourceCategory }
                    .eachCount()
                    .entries
                    .sortedByDescending { it.value }
                    .take(3)
                    .map { it.key }

                DailyBriefingArchive(
                    dayKey = dayKey,
                    dayLabel = dayLabel,
                    dateSubtitle = subtitleFmt.format(sampleDate),
                    totalStories = dayArticles.size,
                    unreadCount = dayArticles.count { !it.isRead },
                    topCategories = topCats,
                    highlights = buildQuickDigest(dayArticles, followedTopics, maxItems = 4),
                    allArticles = dayArticles
                )
            }
    }

    /**
     * Strips noisy ad/tracking query parameters (`utm_*`, `fbclid`, `gclid`, etc.) so shared links are clean.
     */
    fun cleanShareUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        if (!trimmed.contains("?")) return trimmed
        val base = trimmed.substringBefore("?")
        val query = trimmed.substringAfter("?").substringBefore("#")
        val fragment = if (trimmed.contains("#")) "#" + trimmed.substringAfter("#") else ""
        val keptParams = query.split("&")
            .filter { param ->
                val key = param.substringBefore("=").lowercase(Locale.US)
                key.isNotBlank() && TRACKING_QUERY_PREFIXES.none { prefix ->
                    key == prefix || key.startsWith(prefix)
                }
            }
        return if (keptParams.isEmpty()) base + fragment else "$base?${keptParams.joinToString("&")}$fragment"
    }

    /**
     * Formats a clean, editorial quote/excerpt for sharing without dumping messy tracking URLs.
     */
    fun formatCleanQuoteShare(
        quoteText: String,
        articleTitle: String,
        sourceTitle: String,
        articleUrl: String,
        includeCleanLink: Boolean = true
    ): String = buildString {
        append("“").append(quoteText.trim()).append("”")
        append("\n\n— ")
        append(articleTitle.trim())
        append(" (").append(sourceTitle.trim()).append(")")
        if (includeCleanLink && articleUrl.isNotBlank()) {
            append("\n").append(cleanShareUrl(articleUrl))
        }
    }

    /**
     * Particle-style 100% on-device 3-point extractive TL;DR generator.
     * Scores candidate sentences by headline keyword overlap, factual numeric/entity density,
     * and lead-position weighting, returning up to [maxBullets] distinct key takeaways.
     */
    fun extractKeyTakeaways(article: ArticleEntity, maxBullets: Int = 3): List<String> {
        val body = article.readableBody
            .split("\n\n")
            .map { it.trim() }
            .filter { it.length >= 40 && !it.startsWith("[GALLERY:") && !it.startsWith("[VIDEO:") && !it.startsWith("http") }
            .joinToString(" ")
            .ifBlank { article.summary }
            .replace(Regex("\\s+"), " ")
            .trim()
        if (body.length < 90) return emptyList()

        val titleTokens = significantTokens(article.title)
        val sentences = body.split(Regex("(?<=[.!?])\\s+"))
            .map { it.trim() }
            .filter { it.length in 45..260 && !it.equals(article.title.trim(), ignoreCase = true) }

        if (sentences.size < 2) return emptyList()

        val scored = sentences.mapIndexed { idx, s ->
            val tokens = significantTokens(s)
            val titleOverlap = if (titleTokens.isEmpty()) 0.0
            else tokens.intersect(titleTokens).size.toDouble() / titleTokens.size.coerceAtLeast(1)
            val hasNumbers = if (s.any { it.isDigit() }) 0.35 else 0.0
            val positionBonus = when (idx) {
                0 -> 0.55
                1 -> 0.35
                else -> 0.15 / (1.0 + idx * 0.18)
            }
            val lengthSweetSpot = if (s.length in 75..190) 0.25 else 0.0
            Triple(idx, s, titleOverlap * 1.4 + hasNumbers + positionBonus + lengthSweetSpot)
        }.sortedByDescending { it.third }

        val chosen = mutableListOf<Pair<Int, String>>()
        val chosenTokens = mutableListOf<Set<String>>()
        for ((idx, sentence, _) in scored) {
            if (chosen.size >= maxBullets) break
            val tokens = significantTokens(sentence)
            val isRedundant = chosenTokens.any { existing ->
                val union = existing.union(tokens).size
                union > 0 && existing.intersect(tokens).size.toDouble() / union > 0.45
            }
            if (!isRedundant) {
                chosen.add(idx to sentence)
                chosenTokens.add(tokens)
            }
        }
        return chosen.sortedBy { it.first }.map { it.second }
    }
}
