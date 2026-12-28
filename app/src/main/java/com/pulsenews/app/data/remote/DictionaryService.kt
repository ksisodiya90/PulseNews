package com.pulsenews.app.data.remote

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.Jsoup
import java.io.File
import java.util.Locale
import java.util.concurrent.TimeUnit

@Immutable
data class DictionaryDefinition(
    val definition: String,
    val example: String? = null
)

@Immutable
data class DictionaryMeaning(
    val partOfSpeech: String,
    val definitions: List<DictionaryDefinition>
)

@Immutable
data class DictionaryEntry(
    val word: String,
    val phonetic: String? = null,
    val meanings: List<DictionaryMeaning>,
    val synonyms: List<String> = emptyList(),
    val sourceLabel: String = "Dictionary"
)

@Immutable
data class WebLookupEntry(
    val title: String,
    val subtitle: String? = null,
    val summary: String,
    val sourceLabel: String = "Wikipedia",
    val sourceUrl: String? = null
)

data class WordSpan(
    val word: String,
    val start: Int,
    val end: Int,
    val preferWebLookup: Boolean = false
)

sealed interface DictionaryLookupResult {
    data class Found(val entry: DictionaryEntry) : DictionaryLookupResult
    data class NotFound(val word: String) : DictionaryLookupResult
    data class Error(val word: String, val message: String) : DictionaryLookupResult
}

sealed interface WebLookupResult {
    data class Found(val entry: WebLookupEntry) : WebLookupResult
    data class NotFound(val query: String) : WebLookupResult
    data class Error(val query: String, val message: String) : WebLookupResult
}

/**
 * Extracts a clean, lookup-ready word and its exact character span around a pressed offset
 * inside an article, detects acronyms/entities (like MCX, RBI, SEBI, Nifty), and generates
 * morphological base-form candidates.
 */
object WordLookupHelper {
    private val NON_ALPHA_EDGE = Regex("^[^\\p{L}0-9]+|[^\\p{L}0-9]+$")
    private val VALID_WORD_REGEX = Regex("^[\\p{L}][\\p{L}0-9'’\\-]{1,42}$")
    private val CONTEXT_STOP_WORDS = setOf(
        "the", "and", "for", "with", "that", "this", "from", "have", "were", "been",
        "will", "into", "over", "after", "about", "their", "there", "which", "while",
        "where", "what", "when", "they", "said", "says", "also", "more", "than", "then",
        "some", "such", "only", "very", "just", "most", "even", "like", "your", "ours"
    )

    fun extractWordAtOffset(text: String, offset: Int): String? {
        return extractWordSpanAtOffset(text, offset)?.word
    }

    fun extractWordSpanAtOffset(text: String, offset: Int): WordSpan? {
        if (text.isEmpty() || offset < 0 || offset >= text.length) return null

        // Allow 1-char tolerance if user pressed right on punctuation touching a word
        var pivot = offset
        if (!isWordChar(text[pivot])) {
            pivot = when {
                pivot > 0 && isWordChar(text[pivot - 1]) -> pivot - 1
                pivot + 1 < text.length && isWordChar(text[pivot + 1]) -> pivot + 1
                else -> return null
            }
        }

        var start = pivot
        while (start > 0 && isWordChar(text[start - 1])) start--

        var end = pivot + 1
        while (end < text.length && isWordChar(text[end])) end++

        // Trim non-alphanumeric edges while preserving accurate highlight span
        while (start < end && !text[start].isLetterOrDigit()) start++
        while (end > start && !text[end - 1].isLetterOrDigit()) end--
        if (end - start < 2) return null

        val rawSlice = text.substring(start, end)
        val cleanWord = rawSlice
            .replace("’", "'")
            .removeSuffix("'s")
            .removeSuffix("'S")
            .replace(NON_ALPHA_EDGE, "")
            .trim()

        if (cleanWord.length < 2 || !VALID_WORD_REGEX.matches(cleanWord)) return null
        if (cleanWord.count { it.isLetter() } < 2) return null

        val preferWeb = looksLikeAcronymOrEntity(cleanWord, text, start)
        return WordSpan(word = cleanWord, start = start, end = end, preferWebLookup = preferWeb)
    }

    /**
     * Heuristically detects acronyms (e.g. MCX, RBI, SEBI, IPO, ISRO, NATO) and mid-sentence
     * proper nouns (e.g. Sensex, Nvidia, Bengaluru) that are much better served by live
     * Internet / Encyclopedia lookup than a plain English dictionary.
     */
    fun looksLikeAcronymOrEntity(word: String, fullText: String, startIndex: Int): Boolean {
        val lettersOnly = word.filter { it.isLetter() }
        if (lettersOnly.length in 2..6 && lettersOnly.all { it.isUpperCase() }) {
            return true
        }
        // Mixed-case brand/entity (e.g. iPhone, OpenAI, YouTube)
        if (word.length >= 3 && word.drop(1).any { it.isUpperCase() }) {
            return true
        }
        // Capitalized proper noun in the middle of a sentence (preceded by non-sentence-ending char)
        if (word.first().isUpperCase() && startIndex > 1) {
            var prev = startIndex - 1
            while (prev > 0 && fullText[prev].isWhitespace()) prev--
            val prevChar = fullText[prev]
            if (prevChar !in setOf('.', '!', '?', ':', '“', '"', '\n', '•')) {
                return true
            }
        }
        return false
    }

    /**
     * Extracts high-signal keywords from surrounding article headline/paragraph text to disambiguate
     * acronyms like "MCX" (e.g., matching "Multi Commodity Exchange" when article mentions gold/india/exchange).
     */
    fun extractContextKeywords(contextText: String, excludeWord: String): Set<String> {
        if (contextText.isBlank()) return emptySet()
        val excludeLower = excludeWord.lowercase(Locale.ENGLISH)
        return contextText
            .lowercase(Locale.ENGLISH)
            .split(Regex("[^a-z]+"))
            .asSequence()
            .filter { it.length >= 4 && it != excludeLower && it !in CONTEXT_STOP_WORDS }
            .distinct()
            .take(18)
            .toSet()
    }

    /**
     * Produces ordered candidate forms for dictionary lookup (exact word first, then common
     * English morphological stems if an inflected form isn't directly indexed).
     */
    fun candidateLookupForms(rawWord: String): List<String> {
        val clean = rawWord.trim()
            .replace("’", "'")
            .removeSuffix("'s")
            .lowercase(Locale.ENGLISH)
            .replace(NON_ALPHA_EDGE, "")
        if (clean.length < 2) return emptyList()

        val candidates = linkedSetOf(clean)

        if (clean.endsWith("ies") && clean.length > 4) {
            candidates.add(clean.dropLast(3) + "y")
        }
        if (clean.endsWith("ves") && clean.length > 4) {
            candidates.add(clean.dropLast(3) + "f")
            candidates.add(clean.dropLast(3) + "fe")
        }
        if (clean.endsWith("es") && clean.length > 4) {
            candidates.add(clean.dropLast(2))
            candidates.add(clean.dropLast(1))
        }
        if (clean.endsWith("s") && !clean.endsWith("ss") && clean.length > 3) {
            candidates.add(clean.dropLast(1))
        }
        if (clean.endsWith("ied") && clean.length > 4) {
            candidates.add(clean.dropLast(3) + "y")
        }
        if (clean.endsWith("ed") && clean.length > 4) {
            val base = clean.dropLast(2)
            candidates.add(base)
            candidates.add(base + "e")
            if (base.length >= 3 && base.last() == base[base.length - 2]) {
                candidates.add(base.dropLast(1))
            }
        }
        if (clean.endsWith("ing") && clean.length > 5) {
            val base = clean.dropLast(3)
            candidates.add(base)
            candidates.add(base + "e")
            if (base.length >= 3 && base.last() == base[base.length - 2]) {
                candidates.add(base.dropLast(1))
            }
        }
        if (clean.endsWith("ly") && clean.length > 5) {
            candidates.add(clean.dropLast(2))
            if (clean.endsWith("ily")) {
                candidates.add(clean.dropLast(3) + "y")
            }
        }
        if (clean.endsWith("ier") && clean.length > 5) {
            candidates.add(clean.dropLast(3) + "y")
        } else if (clean.endsWith("er") && clean.length > 4) {
            candidates.add(clean.dropLast(2))
            candidates.add(clean.dropLast(1))
        }
        if (clean.endsWith("iest") && clean.length > 6) {
            candidates.add(clean.dropLast(4) + "y")
        } else if (clean.endsWith("est") && clean.length > 5) {
            candidates.add(clean.dropLast(3))
            candidates.add(clean.dropLast(2))
        }

        return candidates.toList()
    }

    private fun isWordChar(c: Char): Boolean {
        return c.isLetterOrDigit() || c == '\'' || c == '’' || c == '-'
    }
}

/**
 * Low-latency HTTPS-only Dictionary + Context-Aware Internet Lookup service for Folio's Article Reader.
 * - Dictionary Mode: Races Free Dictionary API, Wiktionary REST API, and morphological base stems
 *   in parallel + persists up to 300 entries on disk for 0ms repeat & offline lookups.
 * - Internet Lookup Mode: Context-aware Wikipedia Search/Summary + DuckDuckGo Instant Answer
 *   raced in parallel so acronyms & real-world terms (e.g. MCX, SEBI, RBI, NIFTY, Repo) resolve
 *   to the exact relevant real-world meaning for the article being read.
 */
class DictionaryService(
    private val client: OkHttpClient = fastDictionaryOkHttpClient(),
    private val diskCacheFile: File? = null
) {
    private val cache = object : LinkedHashMap<String, DictionaryEntry>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, DictionaryEntry>?): Boolean {
            return size > MAX_CACHE_ENTRIES
        }
    }
    private val webCache = object : LinkedHashMap<String, WebLookupEntry>(48, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, WebLookupEntry>?): Boolean {
            return size > 150
        }
    }
    private var diskLoaded = false

    private fun ensureDiskCacheLoaded() {
        synchronized(cache) {
            if (diskLoaded) return
            diskLoaded = true
            val file = diskCacheFile ?: return
            if (!file.exists()) return
            runCatching {
                val raw = file.readText()
                if (raw.isBlank()) return
                val root = JSONObject(raw)
                val keys = root.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val obj = root.optJSONObject(k) ?: continue
                    deserializeCacheEntry(obj)?.let { cache[k] = it }
                }
            }
        }
    }

    private fun persistCacheAsync() {
        val file = diskCacheFile ?: return
        val snapshot: Map<String, DictionaryEntry> = synchronized(cache) { LinkedHashMap(cache) }
        runCatching {
            val root = JSONObject()
            for ((k, entry) in snapshot) {
                root.put(k, serializeCacheEntry(entry))
            }
            file.parentFile?.mkdirs()
            file.writeText(root.toString())
        }
    }

    suspend fun lookupWord(rawWord: String): DictionaryLookupResult = withContext(Dispatchers.IO) {
        ensureDiskCacheLoaded()
        val candidates = WordLookupHelper.candidateLookupForms(rawWord)
        val primaryKey = candidates.firstOrNull() ?: return@withContext DictionaryLookupResult.NotFound(rawWord)

        synchronized(cache) {
            for (key in candidates) {
                cache[key]?.let { return@withContext DictionaryLookupResult.Found(it) }
            }
        }

        // Phase 1: Race exact word on Free Dictionary + Wiktionary + first stem (if inflected) in parallel
        val primaryTasks = buildList<suspend () -> FetchOutcome<DictionaryEntry>> {
            add { fetchFromFreeDictionary(primaryKey) }
            add { fetchFromWiktionary(primaryKey) }
            candidates.getOrNull(1)?.let { stem ->
                add { fetchFromFreeDictionary(stem) }
            }
        }

        val phase1 = raceForFirstHit(primaryTasks)
        if (phase1 is FetchOutcome.Hit) {
            cacheEntry(primaryKey, phase1.value)
            return@withContext DictionaryLookupResult.Found(phase1.value)
        }

        val extraStems = candidates.drop(1).take(2)
        if (extraStems.isNotEmpty()) {
            val secondaryTasks = buildList<suspend () -> FetchOutcome<DictionaryEntry>> {
                extraStems.forEach { stem ->
                    add { fetchFromWiktionary(stem) }
                }
                candidates.getOrNull(2)?.let { stem2 ->
                    add { fetchFromFreeDictionary(stem2) }
                }
            }
            val phase2 = raceForFirstHit(secondaryTasks)
            if (phase2 is FetchOutcome.Hit) {
                cacheEntry(primaryKey, phase2.value)
                return@withContext DictionaryLookupResult.Found(phase2.value)
            }
            if (phase2 == FetchOutcome.NetworkError && phase1 == FetchOutcome.NetworkError) {
                return@withContext DictionaryLookupResult.Error(
                    word = rawWord,
                    message = "Could not reach dictionary. Check your connection and try again."
                )
            }
        }

        if (phase1 == FetchOutcome.NetworkError) {
            DictionaryLookupResult.Error(
                word = rawWord,
                message = "Could not reach dictionary. Check your connection and try again."
            )
        } else {
            DictionaryLookupResult.NotFound(rawWord)
        }
    }

    /**
     * Looks up a word, acronym, exchange, company, or concept on the live internet (Wikipedia +
     * DuckDuckGo Instant Answer raced in parallel) using [articleContext] to disambiguate
     * ambiguous acronyms like "MCX" -> "Multi Commodity Exchange".
     */
    suspend fun lookupWebTerm(rawTerm: String, articleContext: String = ""): WebLookupResult = withContext(Dispatchers.IO) {
        val clean = rawTerm.trim()
        if (clean.length < 2) return@withContext WebLookupResult.NotFound(rawTerm)

        val contextKeywords = WordLookupHelper.extractContextKeywords(articleContext, clean)
        val cacheKey = "${clean.lowercase(Locale.ENGLISH)}|${contextKeywords.take(3).sorted().joinToString(",")}"
        synchronized(webCache) {
            webCache[cacheKey]?.let { return@withContext WebLookupResult.Found(it) }
        }

        val tasks = listOf<suspend () -> FetchOutcome<WebLookupEntry>>(
            { fetchFromWikipediaContextAware(clean, contextKeywords) },
            { fetchFromDuckDuckGoInstant(clean) }
        )

        when (val outcome = raceForFirstHit(tasks)) {
            is FetchOutcome.Hit -> {
                synchronized(webCache) { webCache[cacheKey] = outcome.value }
                WebLookupResult.Found(outcome.value)
            }
            FetchOutcome.NotFound -> WebLookupResult.NotFound(clean)
            FetchOutcome.NetworkError -> WebLookupResult.Error(
                query = clean,
                message = "Could not reach web lookup. Check your connection or try Google Search."
            )
        }
    }

    private fun cacheEntry(primaryKey: String, entry: DictionaryEntry) {
        synchronized(cache) {
            cache[primaryKey] = entry
            cache[entry.word.lowercase(Locale.ENGLISH)] = entry
        }
        persistCacheAsync()
    }

    private suspend fun <T> raceForFirstHit(tasks: List<suspend () -> FetchOutcome<T>>): FetchOutcome<T> = coroutineScope {
        if (tasks.isEmpty()) return@coroutineScope FetchOutcome.NotFound
        val channel = Channel<FetchOutcome<T>>(capacity = tasks.size)
        val jobs = tasks.map { block ->
            launch {
                val result = runCatching { block() }.getOrDefault(FetchOutcome.NetworkError)
                channel.trySend(result)
            }
        }

        var hadNetworkError = false
        var hadNotFound = false

        repeat(tasks.size) {
            val outcome = channel.receive()
            when (outcome) {
                is FetchOutcome.Hit -> {
                    jobs.forEach { it.cancel() }
                    return@coroutineScope outcome
                }
                FetchOutcome.NotFound -> hadNotFound = true
                FetchOutcome.NetworkError -> hadNetworkError = true
            }
        }

        if (hadNotFound) FetchOutcome.NotFound
        else if (hadNetworkError) FetchOutcome.NetworkError
        else FetchOutcome.NotFound
    }

    private sealed interface FetchOutcome<out T> {
        data class Hit<T>(val value: T) : FetchOutcome<T>
        data object NotFound : FetchOutcome<Nothing>
        data object NetworkError : FetchOutcome<Nothing>
    }

    // --- Context-Aware Wikipedia + DuckDuckGo Internet Lookup ---

    private fun fetchFromWikipediaContextAware(term: String, contextKeywords: Set<String>): FetchOutcome<WebLookupEntry> {
        return try {
            // 1. Search Wikipedia (with top 2 context terms if acronym/ambiguous, plus raw term)
            val contextHint = contextKeywords.take(2).joinToString(" ")
            val searchQuery = if (contextHint.isNotBlank() && term.length <= 6 && term.all { it.isUpperCase() || it.isDigit() }) {
                "$term $contextHint"
            } else {
                term
            }

            val bestTitle = searchBestWikipediaTitle(searchQuery, term, contextKeywords)
                ?: (if (searchQuery != term) searchBestWikipediaTitle(term, term, contextKeywords) else null)
                ?: term

            val summaryUrl = "https://en.wikipedia.org/api/rest_v1/page/summary".toHttpUrl()
                .newBuilder()
                .addPathSegment(bestTitle.replace(" ", "_"))
                .build()
            val req = Request.Builder()
                .url(summaryUrl)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .build()

            client.newCall(req).execute().use { response ->
                when {
                    response.code == 404 -> FetchOutcome.NotFound
                    !response.isSuccessful -> FetchOutcome.NetworkError
                    else -> {
                        val body = UrlSecurity.readBoundedString(response.body, MAX_RESPONSE_BYTES)
                        val parsed = parseWikipediaSummaryJson(body)
                        if (parsed != null) FetchOutcome.Hit(parsed) else FetchOutcome.NotFound
                    }
                }
            }
        } catch (_: Exception) {
            FetchOutcome.NetworkError
        }
    }

    private fun searchBestWikipediaTitle(
        query: String,
        originalTerm: String,
        contextKeywords: Set<String>
    ): String? {
        return runCatching {
            val url = "https://en.wikipedia.org/w/api.php".toHttpUrl()
                .newBuilder()
                .addQueryParameter("action", "query")
                .addQueryParameter("list", "search")
                .addQueryParameter("srsearch", query)
                .addQueryParameter("srlimit", "6")
                .addQueryParameter("utf8", "1")
                .addQueryParameter("format", "json")
                .build()
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = UrlSecurity.readBoundedString(resp.body, MAX_RESPONSE_BYTES)
                pickBestWikipediaTitleFromSearchJson(body, originalTerm, contextKeywords)
            }
        }.getOrNull()
    }

    internal fun pickBestWikipediaTitleFromSearchJson(
        json: String,
        originalTerm: String,
        contextKeywords: Set<String>
    ): String? {
        if (json.isBlank()) return null
        return runCatching {
            val results = JSONObject(json)
                .optJSONObject("query")
                ?.optJSONArray("search")
                ?: return null
            if (results.length() == 0) return null

            val termLower = originalTerm.lowercase(Locale.ENGLISH)
            var bestTitle: String? = null
            var bestScore = Double.NEGATIVE_INFINITY

            for (i in 0 until results.length()) {
                val item = results.optJSONObject(i) ?: continue
                val title = item.optString("title", "").trim()
                if (title.isBlank()) continue
                val snippet = Jsoup.parse(item.optString("snippet", "")).text().lowercase(Locale.ENGLISH)
                val titleLower = title.lowercase(Locale.ENGLISH)

                var score = 10.0 - i * 1.1

                // Strongly penalize disambiguation & Roman numeral / trivial ISO pages
                if (titleLower.contains("(disambiguation)") || snippet.contains("may refer to")) {
                    score -= 18.0
                }
                if (snippet.contains("roman numeral") || titleLower.startsWith("iso ")) {
                    score -= 10.0
                }

                // Reward matching context keywords from the article being read (e.g., MCX + commodity/gold/India)
                val combined = "$titleLower $snippet"
                val contextHits = contextKeywords.count { kw -> combined.contains(kw) }
                score += contextHits * 4.5

                // Reward exact title match only when NOT a disambiguation page
                if (titleLower == termLower && !snippet.contains("may refer to")) {
                    score += 5.0
                } else if (snippet.contains("($termLower)") || titleLower.contains(termLower)) {
                    score += 3.0
                }

                if (score > bestScore) {
                    bestScore = score
                    bestTitle = title
                }
            }
            bestTitle
        }.getOrNull()
    }

    internal fun parseWikipediaSummaryJson(json: String): WebLookupEntry? {
        if (json.isBlank()) return null
        return runCatching {
            val obj = JSONObject(json)
            val type = obj.optString("type", "")
            if (type.equals("disambiguation", ignoreCase = true)) return null
            val title = obj.optString("title", "").trim()
            val extract = obj.optString("extract", "").replace(Regex("\\s+"), " ").trim()
            if (title.isBlank() || extract.length < 20) return null
            val description = obj.optString("description", "").trim().takeIf { it.isNotBlank() }
            val pageUrl = obj.optJSONObject("content_urls")
                ?.optJSONObject("mobile")
                ?.optString("page", "")
                ?.takeIf { UrlSecurity.isSafeExternalWebUrl(it) }
                ?: obj.optJSONObject("content_urls")
                    ?.optJSONObject("desktop")
                    ?.optString("page", "")
                    ?.takeIf { UrlSecurity.isSafeExternalWebUrl(it) }

            val conciseSummary = trimToConciseSentences(extract, maxChars = 340)
            WebLookupEntry(
                title = title,
                subtitle = description,
                summary = conciseSummary,
                sourceLabel = "Wikipedia",
                sourceUrl = pageUrl
            )
        }.getOrNull()
    }

    private fun fetchFromDuckDuckGoInstant(term: String): FetchOutcome<WebLookupEntry> {
        return try {
            val url = "https://api.duckduckgo.com/".toHttpUrl()
                .newBuilder()
                .addQueryParameter("q", term)
                .addQueryParameter("format", "json")
                .addQueryParameter("no_html", "1")
                .addQueryParameter("skip_disambig", "1")
                .build()
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return FetchOutcome.NetworkError
                val body = UrlSecurity.readBoundedString(resp.body, MAX_RESPONSE_BYTES)
                val parsed = parseDuckDuckGoJson(body, term)
                if (parsed != null) FetchOutcome.Hit(parsed) else FetchOutcome.NotFound
            }
        } catch (_: Exception) {
            FetchOutcome.NetworkError
        }
    }

    internal fun parseDuckDuckGoJson(json: String, fallbackTerm: String): WebLookupEntry? {
        if (json.isBlank()) return null
        return runCatching {
            val obj = JSONObject(json)
            val abstractText = obj.optString("AbstractText", "").replace(Regex("\\s+"), " ").trim()
            if (abstractText.length < 20) return null
            val heading = obj.optString("Heading", fallbackTerm).trim().ifBlank { fallbackTerm }
            val entity = obj.optString("Entity", "").trim()
                .replaceFirstChar { it.titlecase(Locale.ENGLISH) }
                .takeIf { it.isNotBlank() }
            val source = obj.optString("AbstractSource", "Web").trim().ifBlank { "Web" }
            val url = obj.optString("AbstractURL", "").trim().takeIf { UrlSecurity.isSafeExternalWebUrl(it) }
            WebLookupEntry(
                title = heading,
                subtitle = entity,
                summary = trimToConciseSentences(abstractText, maxChars = 340),
                sourceLabel = source,
                sourceUrl = url
            )
        }.getOrNull()
    }

    private fun trimToConciseSentences(text: String, maxChars: Int): String {
        if (text.length <= maxChars) return text
        val sentences = text.split(Regex("(?<=[.!?])\\s+"))
        val sb = StringBuilder()
        for (s in sentences) {
            if (sb.isNotEmpty() && sb.length + s.length + 1 > maxChars) break
            if (sb.isNotEmpty()) sb.append(' ')
            sb.append(s)
        }
        val built = sb.toString().trim()
        return if (built.length >= 40) built else text.take(maxChars - 1).trimEnd() + "…"
    }

    // --- Dictionary Providers ---

    private fun fetchFromFreeDictionary(word: String): FetchOutcome<DictionaryEntry> {
        return try {
            val url = "https://api.dictionaryapi.dev/api/v2/entries/en".toHttpUrl()
                .newBuilder()
                .addPathSegment(word)
                .build()
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .build()
            client.newCall(request).execute().use { response ->
                when {
                    response.code == 404 -> FetchOutcome.NotFound
                    !response.isSuccessful -> FetchOutcome.NetworkError
                    else -> {
                        val body = UrlSecurity.readBoundedString(response.body, MAX_RESPONSE_BYTES)
                        val parsed = parseFreeDictionaryJson(body, fallbackWord = word)
                        if (parsed != null) FetchOutcome.Hit(parsed) else FetchOutcome.NotFound
                    }
                }
            }
        } catch (_: Exception) {
            FetchOutcome.NetworkError
        }
    }

    private fun fetchFromWiktionary(word: String): FetchOutcome<DictionaryEntry> {
        return try {
            val url = "https://en.wiktionary.org/api/rest_v1/page/definition".toHttpUrl()
                .newBuilder()
                .addPathSegment(word)
                .build()
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .build()
            client.newCall(request).execute().use { response ->
                when {
                    response.code == 404 -> FetchOutcome.NotFound
                    !response.isSuccessful -> FetchOutcome.NetworkError
                    else -> {
                        val body = UrlSecurity.readBoundedString(response.body, MAX_RESPONSE_BYTES)
                        val parsed = parseWiktionaryJson(body, word = word)
                        if (parsed != null) FetchOutcome.Hit(parsed) else FetchOutcome.NotFound
                    }
                }
            }
        } catch (_: Exception) {
            FetchOutcome.NetworkError
        }
    }

    internal fun parseFreeDictionaryJson(json: String, fallbackWord: String): DictionaryEntry? {
        if (json.isBlank()) return null
        return runCatching {
            val array = JSONArray(json)
            if (array.length() == 0) return null

            var resolvedWord = fallbackWord
            var phonetic: String? = null
            val meaningsByPos = linkedMapOf<String, MutableList<DictionaryDefinition>>()
            val synonyms = linkedSetOf<String>()

            for (i in 0 until minOf(array.length(), 2)) {
                val obj = array.optJSONObject(i) ?: continue
                if (i == 0) {
                    resolvedWord = obj.optString("word", fallbackWord).ifBlank { fallbackWord }
                }
                if (phonetic.isNullOrBlank()) {
                    phonetic = obj.optString("phonetic", "").takeIf { it.isNotBlank() }
                        ?: extractPhoneticFromArray(obj.optJSONArray("phonetics"))
                }

                val meaningsArr = obj.optJSONArray("meanings") ?: continue
                for (m in 0 until meaningsArr.length()) {
                    val mObj = meaningsArr.optJSONObject(m) ?: continue
                    val pos = mObj.optString("partOfSpeech", "").trim()
                        .replaceFirstChar { it.titlecase(Locale.ENGLISH) }
                        .ifBlank { "Definition" }

                    val mSyns = mObj.optJSONArray("synonyms")
                    if (mSyns != null) {
                        for (s in 0 until minOf(mSyns.length(), 6)) {
                            mSyns.optString(s).trim().takeIf { it.length in 2..28 && !it.equals(resolvedWord, true) }
                                ?.let { synonyms.add(it) }
                        }
                    }

                    val defsArr = mObj.optJSONArray("definitions") ?: continue
                    val targetList = meaningsByPos.getOrPut(pos) { mutableListOf() }
                    for (d in 0 until defsArr.length()) {
                        if (targetList.size >= 2) break
                        val dObj = defsArr.optJSONObject(d) ?: continue
                        val defText = dObj.optString("definition", "").replace(Regex("\\s+"), " ").trim()
                        if (defText.length < 4) continue
                        val exText = dObj.optString("example", "").replace(Regex("\\s+"), " ").trim()
                            .takeIf { it.isNotBlank() }
                        if (targetList.none { it.definition.equals(defText, ignoreCase = true) }) {
                            targetList.add(DictionaryDefinition(definition = defText, example = exText))
                        }
                    }
                }
            }

            val meanings = meaningsByPos.entries
                .filter { it.value.isNotEmpty() }
                .take(3)
                .map { DictionaryMeaning(partOfSpeech = it.key, definitions = it.value.take(2)) }

            if (meanings.isEmpty()) return null

            DictionaryEntry(
                word = resolvedWord,
                phonetic = phonetic,
                meanings = meanings,
                synonyms = synonyms.take(6),
                sourceLabel = "Dictionary"
            )
        }.getOrNull()
    }

    internal fun parseWiktionaryJson(json: String, word: String): DictionaryEntry? {
        if (json.isBlank()) return null
        return runCatching {
            val root = JSONObject(json)
            val enArray = root.optJSONArray("en") ?: return null
            val meanings = mutableListOf<DictionaryMeaning>()

            for (i in 0 until enArray.length()) {
                if (meanings.size >= 3) break
                val item = enArray.optJSONObject(i) ?: continue
                val pos = item.optString("partOfSpeech", "").trim()
                    .replaceFirstChar { it.titlecase(Locale.ENGLISH) }
                    .ifBlank { "Definition" }
                val defsArr = item.optJSONArray("definitions") ?: continue
                val defs = mutableListOf<DictionaryDefinition>()
                for (d in 0 until defsArr.length()) {
                    if (defs.size >= 2) break
                    val dObj = defsArr.optJSONObject(d) ?: continue
                    val rawHtml = dObj.optString("definition", "")
                    val cleanText = Jsoup.parse(rawHtml).text().replace(Regex("\\s+"), " ").trim()
                    if (cleanText.length < 4) continue

                    val examplesArr = dObj.optJSONArray("examples")
                    val exampleText = examplesArr?.optString(0)?.let { exHtml ->
                        Jsoup.parse(exHtml).text().replace(Regex("\\s+"), " ").trim()
                    }?.takeIf { it.length in 6..180 }

                    defs.add(DictionaryDefinition(definition = cleanText, example = exampleText))
                }
                if (defs.isNotEmpty()) {
                    meanings.add(DictionaryMeaning(partOfSpeech = pos, definitions = defs))
                }
            }

            if (meanings.isEmpty()) return null

            DictionaryEntry(
                word = word,
                phonetic = null,
                meanings = meanings,
                synonyms = emptyList(),
                sourceLabel = "Wiktionary"
            )
        }.getOrNull()
    }

    private fun extractPhoneticFromArray(arr: JSONArray?): String? {
        if (arr == null) return null
        for (i in 0 until arr.length()) {
            val text = arr.optJSONObject(i)?.optString("text", "")?.trim()
            if (!text.isNullOrBlank()) return text
        }
        return null
    }

    private fun serializeCacheEntry(entry: DictionaryEntry): JSONObject {
        val obj = JSONObject()
        obj.put("w", entry.word)
        if (!entry.phonetic.isNullOrBlank()) obj.put("p", entry.phonetic)
        obj.put("s", entry.sourceLabel)
        val mArr = JSONArray()
        entry.meanings.forEach { m ->
            val mObj = JSONObject()
            mObj.put("pos", m.partOfSpeech)
            val dArr = JSONArray()
            m.definitions.forEach { d ->
                val dObj = JSONObject()
                dObj.put("d", d.definition)
                if (!d.example.isNullOrBlank()) dObj.put("e", d.example)
                dArr.put(dObj)
            }
            mObj.put("defs", dArr)
            mArr.put(mObj)
        }
        obj.put("m", mArr)
        if (entry.synonyms.isNotEmpty()) {
            val synArr = JSONArray()
            entry.synonyms.forEach { synArr.put(it) }
            obj.put("syn", synArr)
        }
        return obj
    }

    private fun deserializeCacheEntry(obj: JSONObject): DictionaryEntry? {
        val word = obj.optString("w", "").ifBlank { return null }
        val phonetic = obj.optString("p", "").takeIf { it.isNotBlank() }
        val source = obj.optString("s", "Dictionary").ifBlank { "Dictionary" }
        val mArr = obj.optJSONArray("m") ?: return null
        val meanings = mutableListOf<DictionaryMeaning>()
        for (i in 0 until mArr.length()) {
            val mObj = mArr.optJSONObject(i) ?: continue
            val pos = mObj.optString("pos", "Definition")
            val dArr = mObj.optJSONArray("defs") ?: continue
            val defs = mutableListOf<DictionaryDefinition>()
            for (j in 0 until dArr.length()) {
                val dObj = dArr.optJSONObject(j) ?: continue
                val def = dObj.optString("d", "")
                if (def.isBlank()) continue
                val ex = dObj.optString("e", "").takeIf { it.isNotBlank() }
                defs.add(DictionaryDefinition(def, ex))
            }
            if (defs.isNotEmpty()) meanings.add(DictionaryMeaning(pos, defs))
        }
        if (meanings.isEmpty()) return null
        val syns = mutableListOf<String>()
        obj.optJSONArray("syn")?.let { arr ->
            for (i in 0 until arr.length()) {
                arr.optString(i).takeIf { it.isNotBlank() }?.let(syns::add)
            }
        }
        return DictionaryEntry(word, phonetic, meanings, syns, source)
    }

    companion object {
        private const val MAX_CACHE_ENTRIES = 300
        private const val MAX_RESPONSE_BYTES = 256 * 1024
        private const val USER_AGENT = "Folio/13.0 (Android News Reader; Dictionary & Web Lookup)"

        fun fastDictionaryOkHttpClient(): OkHttpClient = RssNetworkService.defaultOkHttpClient()
            .newBuilder()
            .connectTimeout(4, TimeUnit.SECONDS)
            .readTimeout(4, TimeUnit.SECONDS)
            .callTimeout(6, TimeUnit.SECONDS)
            .build()

        fun buildWebSearchUrl(term: String): String {
            return "https://www.google.com/search".toHttpUrl()
                .newBuilder()
                .addQueryParameter("q", term.trim())
                .build()
                .toString()
        }
    }
}
