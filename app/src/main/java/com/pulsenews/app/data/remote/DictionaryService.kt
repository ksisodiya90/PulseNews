package com.pulsenews.app.data.remote

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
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
    val preferWebLookup: Boolean = false,
    val prevWord: String? = null,
    val nextWord: String? = null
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
 * inside an article, extracts immediate adjacent words so users can expand a single word into
 * a multi-word phrase in 1 tap, detects true acronyms/brands (like MCX, RBI, SEBI, OpenAI),
 * and generates English morphological base-form candidates.
 */
object WordLookupHelper {
    private val NON_ALPHA_EDGE = Regex("^[^\\p{L}0-9]+|[^\\p{L}0-9]+$")
    private val VALID_WORD_REGEX = Regex("^[\\p{L}][\\p{L}0-9'’\\-]{1,42}$")
    private val SENTENCE_BREAK_CHARS = setOf('.', '!', '?', '\n', '\r', ';')
    private val COMMON_UPPERCASE_STOP_WORDS = setOf(
        "IN", "IS", "IT", "TO", "OF", "ON", "AT", "BY", "OR", "AS", "AN",
        "BE", "DO", "GO", "HE", "IF", "ME", "MY", "NO", "SO", "UP", "WE",
        "THE", "AND", "FOR", "ARE", "BUT", "NOT", "YOU", "ALL", "CAN", "HAD",
        "HER", "WAS", "ONE", "OUR", "OUT", "HAS", "HIS", "HOW", "NEW", "NOW"
    )
    private val CONTEXT_STOP_WORDS = setOf(
        "the", "and", "for", "with", "that", "this", "from", "have", "were", "been",
        "will", "into", "over", "after", "about", "their", "there", "which", "while",
        "where", "what", "when", "they", "said", "says", "also", "more", "than", "then",
        "some", "such", "only", "very", "just", "most", "even", "like", "your", "ours",
        "would", "could", "should", "after", "before", "under", "between", "through"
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

        val cleanWord = cleanToken(text.substring(start, end)) ?: return null

        val preferWeb = looksLikeAcronymOrEntity(cleanWord)
        val prevWord = extractAdjacentWord(text, start, direction = -1)
        val nextWord = extractAdjacentWord(text, end, direction = +1)
        return WordSpan(
            word = cleanWord,
            start = start,
            end = end,
            preferWebLookup = preferWeb,
            prevWord = prevWord,
            nextWord = nextWord
        )
    }

    private fun cleanToken(rawSlice: String): String? {
        val cleanWord = rawSlice
            .replace("’", "'")
            .removeSuffix("'s")
            .removeSuffix("'S")
            .replace(NON_ALPHA_EDGE, "")
            .trim()
        if (cleanWord.length < 2 || !VALID_WORD_REGEX.matches(cleanWord)) return null
        if (cleanWord.count { it.isLetter() } < 2) return null
        return cleanWord
    }

    private fun extractAdjacentWord(text: String, boundaryIndex: Int, direction: Int): String? {
        var idx = if (direction < 0) boundaryIndex - 1 else boundaryIndex
        while (idx in text.indices && !isWordChar(text[idx])) {
            if (text[idx] in SENTENCE_BREAK_CHARS) return null
            idx += direction
        }
        if (idx !in text.indices) return null

        var start = idx
        var end = idx + 1
        while (start > 0 && isWordChar(text[start - 1])) start--
        while (end < text.length && isWordChar(text[end])) end++
        while (start < end && !text[start].isLetterOrDigit()) start++
        while (end > start && !text[end - 1].isLetterOrDigit()) end--
        if (end - start < 2) return null
        return cleanToken(text.substring(start, end))
    }

    /**
     * Detects ONLY true ALL-CAPS acronyms/tickers (MCX, RBI, SEBI, IPO, ISRO, NATO),
     * mixed-case brand entities (OpenAI, iPhone, YouTube), or multi-word phrases.
     * Deliberately does NOT route ordinary Title-Case headline words away from Dictionary!
     */
    fun looksLikeAcronymOrEntity(word: String, fullText: String = "", startIndex: Int = 0): Boolean {
        val trimmed = word.trim()
        if (trimmed.contains(' ')) return true
        val lettersOnly = trimmed.filter { it.isLetter() }
        if (lettersOnly.length in 2..6 &&
            lettersOnly.all { it.isUpperCase() } &&
            lettersOnly !in COMMON_UPPERCASE_STOP_WORDS
        ) {
            return true
        }
        // Mixed-case brand/entity (e.g. iPhone, OpenAI, YouTube, ChatGPT)
        if (trimmed.length >= 3 &&
            trimmed.any { it.isLowerCase() } &&
            trimmed.drop(1).any { it.isUpperCase() }
        ) {
            return true
        }
        return false
    }

    /**
     * Extracts high-signal keywords from surrounding article headline/paragraph text strictly as a
     * tie-breaker for disambiguating ambiguous acronyms (e.g. MCX -> Multi Commodity Exchange).
     */
    fun extractContextKeywords(contextText: String, excludeWord: String): Set<String> {
        if (contextText.isBlank()) return emptySet()
        val excludeTokens = excludeWord.lowercase(Locale.ENGLISH)
            .split(Regex("[^a-z0-9]+"))
            .filter { it.isNotBlank() }
            .toSet()
        return contextText
            .lowercase(Locale.ENGLISH)
            .split(Regex("[^a-z]+"))
            .asSequence()
            .filter { it.length >= 4 && it !in excludeTokens && it !in CONTEXT_STOP_WORDS }
            .distinct()
            .take(18)
            .toSet()
    }

    /**
     * Produces ordered candidate forms for dictionary lookup (exact word/phrase first, then common
     * English morphological base stems for single words).
     */
    fun candidateLookupForms(rawWord: String): List<String> {
        val normalized = rawWord.trim()
            .replace("’", "'")
            .replace(Regex("\\s+"), " ")
            .lowercase(Locale.ENGLISH)
        if (normalized.length < 2) return emptyList()

        // Multi-word phrase: look up exact phrase without mangling suffixes
        if (normalized.contains(' ')) {
            return listOf(normalized)
        }

        val clean = normalized
            .removeSuffix("'s")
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
 * Low-latency HTTPS-only Dictionary + Exact/Context-Disambiguated Web Lookup service for Folio.
 *
 * - Dictionary Mode:
 *   Prefers clean English definitions from Free Dictionary API (with IPA phonetics & synonyms),
 *   strictly strips Wiktionary embedded quotations/example sentences & grammar-only stubs
 *   (e.g. "plural of X", "past tense of X"), follows irregular base forms automatically, and
 *   caches verified v2 entries on disk for instant repeat/offline lookups.
 *
 * - Web Lookup Mode:
 *   Always prioritizes the EXACT word or multi-word phrase requested (direct Wikipedia summary
 *   first, then strict relevance-gated Wikipedia search, then validated DuckDuckGo Instant Answer).
 *   Article context is ONLY used as a capped tie-breaker for disambiguating ambiguous acronyms
 *   like MCX -> Multi Commodity Exchange, never hijacking lookups to unrelated articles.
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
                // Invalidate legacy v1 cache entries that may have stored Wiktionary stubs/quotes
                if (root.optInt("_schema", 1) < CACHE_SCHEMA_VERSION) return
                val entries = root.optJSONObject("entries") ?: return
                val keys = entries.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val obj = entries.optJSONObject(k) ?: continue
                    deserializeCacheEntry(obj)?.let { cache[k] = it }
                }
            }
        }
    }

    private fun persistCacheAsync() {
        val file = diskCacheFile ?: return
        val snapshot: Map<String, DictionaryEntry> = synchronized(cache) { LinkedHashMap(cache) }
        runCatching {
            val entriesObj = JSONObject()
            for ((k, entry) in snapshot) {
                entriesObj.put(k, serializeCacheEntry(entry))
            }
            val root = JSONObject()
            root.put("_schema", CACHE_SCHEMA_VERSION)
            root.put("entries", entriesObj)
            file.parentFile?.mkdirs()
            file.writeText(root.toString())
        }
    }

    suspend fun lookupWord(rawWord: String): DictionaryLookupResult = withContext(Dispatchers.IO) {
        ensureDiskCacheLoaded()
        val candidates = WordLookupHelper.candidateLookupForms(rawWord)
        val primaryKey = candidates.firstOrNull() ?: return@withContext DictionaryLookupResult.NotFound(rawWord)

        synchronized(cache) {
            cache[primaryKey]?.let { return@withContext DictionaryLookupResult.Found(it) }
        }

        // Phase 1: Fetch Free Dictionary (exact), Free Dictionary (primary stem), and Wiktionary (exact) concurrently,
        // then choose strictly by definition quality so grammar stubs never beat real meanings.
        val phase1 = coroutineScope {
            val freePrimary = async { fetchFromFreeDictionary(primaryKey) }
            val wiktPrimary = async { fetchFromWiktionaryWithRedirect(primaryKey) }
            val stem1 = candidates.getOrNull(1)
            val freeStem1 = stem1?.let { async { fetchFromFreeDictionary(it) } }

            val freePrimaryRes = freePrimary.await()
            if (freePrimaryRes is FetchOutcome.Hit) {
                return@coroutineScope Phase1Outcome.Resolved(freePrimaryRes.value)
            }

            val wiktPrimaryRes = wiktPrimary.await()
            val freeStem1Res = freeStem1?.await()

            // Prefer clean Free Dictionary base-word definition if Wiktionary only had a form-of stub
            val wiktEntry = (wiktPrimaryRes as? WiktOutcome.Hit)?.entry
            val wiktBaseWord = (wiktPrimaryRes as? WiktOutcome.FormOfRedirect)?.baseWord

            when {
                wiktEntry != null -> Phase1Outcome.Resolved(wiktEntry)
                freeStem1Res is FetchOutcome.Hit -> Phase1Outcome.Resolved(
                    annotateBaseForm(freeStem1Res.value, rawWord)
                )
                !wiktBaseWord.isNullOrBlank() -> Phase1Outcome.FollowBaseWord(wiktBaseWord)
                else -> {
                    val anyNetworkError = freePrimaryRes == FetchOutcome.NetworkError ||
                        wiktPrimaryRes == WiktOutcome.NetworkError ||
                        freeStem1Res == FetchOutcome.NetworkError
                    Phase1Outcome.Unresolved(anyNetworkError)
                }
            }
        }

        when (phase1) {
            is Phase1Outcome.Resolved -> {
                cacheEntry(primaryKey, phase1.entry)
                return@withContext DictionaryLookupResult.Found(phase1.entry)
            }
            is Phase1Outcome.FollowBaseWord -> {
                val baseEntry = fetchCleanDefinitionForBase(phase1.baseWord, rawWord)
                if (baseEntry != null) {
                    cacheEntry(primaryKey, baseEntry)
                    return@withContext DictionaryLookupResult.Found(baseEntry)
                }
            }
            is Phase1Outcome.Unresolved -> {
                // Continue to secondary stems below
            }
        }

        // Phase 2: Try remaining morphological stems (e.g. rallied -> rally, dropped -> drop)
        val extraStems = candidates.drop(1).take(3)
        if (extraStems.isNotEmpty()) {
            val resolved = coroutineScope {
                val jobs = extraStems.map { stem ->
                    async { fetchCleanDefinitionForBase(stem, rawWord) }
                }
                jobs.firstNotNullOfOrNull { it.await() }
            }
            if (resolved != null) {
                cacheEntry(primaryKey, resolved)
                return@withContext DictionaryLookupResult.Found(resolved)
            }
        }

        if (phase1 is Phase1Outcome.Unresolved && phase1.hadNetworkError) {
            DictionaryLookupResult.Error(
                word = rawWord,
                message = "Could not reach dictionary. Check your connection and try again."
            )
        } else {
            DictionaryLookupResult.NotFound(rawWord)
        }
    }

    private suspend fun fetchCleanDefinitionForBase(baseWord: String, originalWord: String): DictionaryEntry? = coroutineScope {
        val cleanBase = baseWord.trim().lowercase(Locale.ENGLISH)
        if (cleanBase.length < 2) return@coroutineScope null
        synchronized(cache) {
            cache[cleanBase]?.let { return@coroutineScope annotateBaseForm(it, originalWord) }
        }
        val freeJob = async { fetchFromFreeDictionary(cleanBase) }
        val wiktJob = async { fetchFromWiktionaryWithRedirect(cleanBase) }
        val freeRes = freeJob.await()
        if (freeRes is FetchOutcome.Hit) {
            return@coroutineScope annotateBaseForm(freeRes.value, originalWord)
        }
        val wiktRes = wiktJob.await()
        if (wiktRes is WiktOutcome.Hit) {
            return@coroutineScope annotateBaseForm(wiktRes.entry, originalWord)
        }
        null
    }

    private fun annotateBaseForm(entry: DictionaryEntry, originalWord: String): DictionaryEntry {
        val origClean = originalWord.trim()
        if (entry.word.equals(origClean, ignoreCase = true)) return entry
        return entry.copy(sourceLabel = "${entry.sourceLabel} · base form of “$origClean”")
    }

    /**
     * Looks up the exact word or multi-word phrase on the web (Wikipedia exact summary first,
     * then relevance-gated Wikipedia search, then validated DuckDuckGo Instant Answer).
     * Article context is used ONLY as a bounded tie-breaker for ambiguous acronyms (like MCX).
     */
    suspend fun lookupWebTerm(rawTerm: String, articleContext: String = ""): WebLookupResult = withContext(Dispatchers.IO) {
        val clean = rawTerm.trim().replace(Regex("\\s+"), " ")
        if (clean.length < 2) return@withContext WebLookupResult.NotFound(rawTerm)

        val isAcronym = isAllCapsAcronym(clean)
        val contextKeywords = if (isAcronym) {
            WordLookupHelper.extractContextKeywords(articleContext, clean)
        } else {
            emptySet()
        }
        val cacheKey = "${clean.lowercase(Locale.ENGLISH)}|${contextKeywords.take(3).sorted().joinToString(",")}"
        synchronized(webCache) {
            webCache[cacheKey]?.let { return@withContext WebLookupResult.Found(it) }
        }

        val outcome = coroutineScope {
            val wikiJob = async { fetchFromWikipediaExactOrRelevant(clean, contextKeywords, isAcronym) }
            val ddgJob = async { fetchFromDuckDuckGoInstant(clean) }

            val wikiRes = wikiJob.await()
            if (wikiRes is FetchOutcome.Hit) {
                return@coroutineScope wikiRes
            }
            val ddgRes = ddgJob.await()
            if (ddgRes is FetchOutcome.Hit) {
                return@coroutineScope ddgRes
            }
            if (wikiRes == FetchOutcome.NetworkError && ddgRes == FetchOutcome.NetworkError) {
                FetchOutcome.NetworkError
            } else {
                FetchOutcome.NotFound
            }
        }

        when (outcome) {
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

    private fun isAllCapsAcronym(term: String): Boolean {
        if (term.contains(' ')) return false
        val letters = term.filter { it.isLetter() }
        return letters.length in 2..6 && letters.all { it.isUpperCase() }
    }

    private fun cacheEntry(primaryKey: String, entry: DictionaryEntry) {
        synchronized(cache) {
            cache[primaryKey] = entry
            cache[entry.word.lowercase(Locale.ENGLISH)] = entry
        }
        persistCacheAsync()
    }

    private sealed interface FetchOutcome<out T> {
        data class Hit<T>(val value: T) : FetchOutcome<T>
        data object NotFound : FetchOutcome<Nothing>
        data object NetworkError : FetchOutcome<Nothing>
    }

    private sealed interface WiktOutcome {
        data class Hit(val entry: DictionaryEntry) : WiktOutcome
        data class FormOfRedirect(val baseWord: String) : WiktOutcome
        data object NotFound : WiktOutcome
        data object NetworkError : WiktOutcome
    }

    private sealed interface Phase1Outcome {
        data class Resolved(val entry: DictionaryEntry) : Phase1Outcome
        data class FollowBaseWord(val baseWord: String) : Phase1Outcome
        data class Unresolved(val hadNetworkError: Boolean) : Phase1Outcome
    }

    // --- Exact-First + Relevance-Gated + Media-Filtered Wikipedia & DuckDuckGo Web Lookup ---

    private fun fetchFromWikipediaExactOrRelevant(
        term: String,
        contextKeywords: Set<String>,
        isAcronym: Boolean
    ): FetchOutcome<WebLookupEntry> {
        return try {
            val allowMedia = userExplicitlyAskedForMedia(term)

            // 1. Direct exact Wikipedia summary first (zero chance of unrelated articles!)
            // Skip if it's a trivial Roman numeral/ISO page for an acronym, OR a movie/song/book when user didn't ask for media.
            val directOutcome = fetchWikipediaSummaryByTitle(term)
            if (directOutcome is FetchOutcome.Hit) {
                val entry = directOutcome.value
                val looksTrivialAcronym = isAcronym && (
                    entry.summary.contains("roman numeral", ignoreCase = true) ||
                        entry.title.startsWith("ISO ", ignoreCase = true)
                    )
                val blockedMedia = !allowMedia && isEntertainmentMediaEntry(entry)
                if (!looksTrivialAcronym && !blockedMedia && isSummaryRelevantToTerm(entry, term)) {
                    return directOutcome
                }
            }

            // 2. Search Wikipedia using ONLY the user's exact word/phrase (filtering out movies/songs/books unless requested)
            var bestTitle = searchBestWikipediaTitle(
                query = term,
                originalTerm = term,
                contextKeywords = contextKeywords
            )

            // 3. Invisible fallback if bare search only surfaced disambiguation or entertainment media:
            //    - Acronyms: pair with top context keyword (e.g. MCX + gold)
            //    - Normal words/phrases: silently bias toward real-world concept/meaning without changing UI input
            if (bestTitle == null && isAcronym && contextKeywords.isNotEmpty()) {
                val hint = contextKeywords.first()
                bestTitle = searchBestWikipediaTitle(
                    query = "$term $hint",
                    originalTerm = term,
                    contextKeywords = contextKeywords
                )
            } else if (bestTitle == null && !isAcronym && !allowMedia) {
                bestTitle = searchBestWikipediaTitle(
                    query = "$term meaning",
                    originalTerm = term,
                    contextKeywords = emptySet()
                )
            }

            if (bestTitle == null) return FetchOutcome.NotFound

            val summaryOutcome = fetchWikipediaSummaryByTitle(bestTitle)
            if (summaryOutcome is FetchOutcome.Hit &&
                isSummaryRelevantToTerm(summaryOutcome.value, term) &&
                (allowMedia || !isEntertainmentMediaEntry(summaryOutcome.value))
            ) {
                summaryOutcome
            } else {
                FetchOutcome.NotFound
            }
        } catch (_: Exception) {
            FetchOutcome.NetworkError
        }
    }

    private fun fetchWikipediaSummaryByTitle(title: String): FetchOutcome<WebLookupEntry> {
        return try {
            val summaryUrl = "https://en.wikipedia.org/api/rest_v1/page/summary".toHttpUrl()
                .newBuilder()
                .addPathSegment(title.trim().replace(" ", "_"))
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
                .addQueryParameter("srlimit", "10")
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

            val termClean = originalTerm.trim().replace(Regex("\\s+"), " ")
            val termLower = termClean.lowercase(Locale.ENGLISH)
            val termTokens = termLower.split(Regex("[^a-z0-9]+")).filter { it.length >= 2 }
            val isAcronym = isAllCapsAcronym(termClean)
            val allowMedia = userExplicitlyAskedForMedia(termClean)

            var bestTitle: String? = null
            var bestScore = Double.NEGATIVE_INFINITY

            for (i in 0 until results.length()) {
                val item = results.optJSONObject(i) ?: continue
                val title = item.optString("title", "").trim()
                if (title.isBlank()) continue
                val snippet = Jsoup.parse(item.optString("snippet", "")).text().lowercase(Locale.ENGLISH)
                val titleLower = title.lowercase(Locale.ENGLISH)

                // Always skip disambiguation pages outright
                if (titleLower.contains("(disambiguation)") ||
                    snippet.contains("may refer to") ||
                    snippet.contains("can refer to")
                ) {
                    continue
                }

                // Silently skip movies, songs, albums, books, TV shows, and video games unless user asked for media
                if (!allowMedia && isEntertainmentMediaText(titleLower, null, snippet)) {
                    continue
                }

                // Strict relevance check: NEVER pick an unrelated article that isn't actually about originalTerm!
                if (!isCandidateRelevantToTerm(titleLower, snippet, termLower, termTokens, isAcronym)) {
                    continue
                }

                var score = 10.0 - i * 0.9

                if (snippet.contains("roman numeral") || (isAcronym && titleLower.startsWith("iso "))) {
                    score -= 18.0
                }

                // Exact or parenthetical title match is unbeatable
                val titleWithoutParen = titleLower.substringBefore(" (").trim()
                when {
                    titleLower == termLower || titleWithoutParen == termLower -> score += 50.0
                    termTokens.size > 1 && termTokens.all { containsWholeWord(titleLower, it) } -> score += 34.0
                    containsWholeWord(titleLower, termLower) -> score += 18.0
                }

                // Acronym explicitly defined in snippet (e.g. "Multi Commodity Exchange of India Limited (MCX)")
                if (isAcronym && (snippet.contains("($termLower)") || snippet.startsWith("$termLower "))) {
                    score += 24.0
                }
                if (isAcronym && titleInitialsMatchAcronym(titleLower, termLower)) {
                    score += 18.0
                }

                // Multi-word token coverage bonus
                if (termTokens.size > 1) {
                    val combined = "$titleLower $snippet"
                    val tokenHits = termTokens.count { containsWholeWord(combined, it) }
                    score += tokenHits * 8.0
                }

                // Capped context tie-breaker ONLY for disambiguating acronyms (max +9.0, can never beat exact title!)
                if (isAcronym && contextKeywords.isNotEmpty()) {
                    val combined = "$titleLower $snippet"
                    val contextHits = contextKeywords.count { kw -> combined.contains(kw) }.coerceAtMost(3)
                    score += contextHits * 3.0
                }

                if (score > bestScore) {
                    bestScore = score
                    bestTitle = title
                }
            }
            if (bestScore > 0.0) bestTitle else null
        }.getOrNull()
    }

    internal fun userExplicitlyAskedForMedia(term: String): Boolean {
        val tokens = term.lowercase(Locale.ENGLISH)
            .split(Regex("[^a-z0-9]+"))
            .filter { it.isNotBlank() }
        return tokens.any { it in EXPLICIT_MEDIA_QUERY_TOKENS }
    }

    internal fun isEntertainmentMediaEntry(entry: WebLookupEntry): Boolean {
        return isEntertainmentMediaText(
            titleLower = entry.title.lowercase(Locale.ENGLISH),
            subtitleLower = entry.subtitle?.lowercase(Locale.ENGLISH),
            bodyLower = entry.summary.lowercase(Locale.ENGLISH)
        )
    }

    private fun isEntertainmentMediaText(
        titleLower: String,
        subtitleLower: String?,
        bodyLower: String
    ): Boolean {
        if (MEDIA_TITLE_PAREN_REGEX.containsMatchIn(titleLower)) return true
        if (!subtitleLower.isNullOrBlank() && MEDIA_SUBTITLE_REGEX.containsMatchIn(subtitleLower)) return true
        if (MEDIA_BODY_REGEX.containsMatchIn(bodyLower)) return true
        return false
    }

    private fun isCandidateRelevantToTerm(
        titleLower: String,
        snippetLower: String,
        termLower: String,
        termTokens: List<String>,
        isAcronym: Boolean
    ): Boolean {
        val titleWithoutParen = titleLower.substringBefore(" (").trim()
        if (titleLower == termLower || titleWithoutParen == termLower) return true
        if (containsWholeWord(titleLower, termLower)) return true

        if (isAcronym) {
            if (snippetLower.contains("($termLower)")) return true
            if (titleInitialsMatchAcronym(titleLower, termLower)) return true
            if (containsWholeWord(snippetLower, termLower)) return true
            return false
        }

        if (termTokens.size > 1) {
            val combined = "$titleLower $snippetLower"
            val matched = termTokens.count { containsWholeWord(combined, it) }
            val titleMatched = termTokens.count { containsWholeWord(titleLower, it) }
            return titleMatched >= 1 && matched >= ((termTokens.size + 1) / 2)
        }

        // Single non-acronym word: title must start with or contain the stem (e.g. "inflation" -> "Inflation" / "Monetary inflation")
        val stem = termLower.trimEnd('s')
        return titleLower.startsWith(stem) || containsWholeWord(titleLower, stem)
    }

    private fun isSummaryRelevantToTerm(entry: WebLookupEntry, term: String): Boolean {
        val clean = term.trim().replace(Regex("\\s+"), " ")
        val termLower = clean.lowercase(Locale.ENGLISH)
        val termTokens = termLower.split(Regex("[^a-z0-9]+")).filter { it.length >= 2 }
        val isAcronym = isAllCapsAcronym(clean)
        val titleLower = entry.title.lowercase(Locale.ENGLISH)
        val summaryLower = entry.summary.lowercase(Locale.ENGLISH)
        return isCandidateRelevantToTerm(titleLower, summaryLower, termLower, termTokens, isAcronym)
    }

    private fun titleInitialsMatchAcronym(titleLower: String, acronymLower: String): Boolean {
        if (acronymLower.length !in 2..6) return false
        val ignoreWords = setOf("of", "the", "and", "in", "for", "on", "to")
        val allWords = titleLower.split(Regex("[^a-z0-9]+")).filter { it.isNotBlank() }
        if (allWords.size < 2) return false
        val initialsAll = allWords.map { it.first() }.joinToString("")
        val initialsFiltered = allWords.filterNot { it in ignoreWords }.map { it.first() }.joinToString("")
        if (initialsAll.startsWith(acronymLower) || initialsFiltered.startsWith(acronymLower)) return true
        // Also support abbreviations like MCX -> Multi Commodity Exchange (m-c-ex)
        if (acronymLower.endsWith("x") && initialsFiltered.startsWith(acronymLower.dropLast(1)) &&
            allWords.any { it.startsWith("exch") || it.contains('x') }
        ) {
            return true
        }
        return false
    }

    private fun containsWholeWord(haystack: String, needle: String): Boolean {
        if (needle.isBlank()) return false
        val pattern = Regex("(?<![a-z0-9])${Regex.escape(needle)}(?![a-z0-9])")
        return pattern.containsMatchIn(haystack)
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
            if (extract.contains("may refer to:", ignoreCase = true)) return null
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
            val allowMedia = userExplicitlyAskedForMedia(term)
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
                if (parsed != null &&
                    isSummaryRelevantToTerm(parsed, term) &&
                    (allowMedia || !isEntertainmentMediaEntry(parsed))
                ) {
                    FetchOutcome.Hit(parsed)
                } else {
                    FetchOutcome.NotFound
                }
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

    // --- Dictionary Providers (Clean Real Meanings Only — Never Grammar Stubs or Quotations!) ---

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

    private fun fetchFromWiktionaryWithRedirect(word: String): WiktOutcome {
        return try {
            val url = "https://en.wiktionary.org/api/rest_v1/page/definition".toHttpUrl()
                .newBuilder()
                .addPathSegment(word.replace(" ", "_"))
                .build()
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .build()
            client.newCall(request).execute().use { response ->
                when {
                    response.code == 404 -> WiktOutcome.NotFound
                    !response.isSuccessful -> WiktOutcome.NetworkError
                    else -> {
                        val body = UrlSecurity.readBoundedString(response.body, MAX_RESPONSE_BYTES)
                        val parsed = parseWiktionaryJson(body, word = word)
                        if (parsed != null) {
                            WiktOutcome.Hit(parsed)
                        } else {
                            val redirectBase = extractWiktionaryFormOfBase(body)
                            if (!redirectBase.isNullOrBlank() && !redirectBase.equals(word, ignoreCase = true)) {
                                WiktOutcome.FormOfRedirect(redirectBase)
                            } else {
                                WiktOutcome.NotFound
                            }
                        }
                    }
                }
            }
        } catch (_: Exception) {
            WiktOutcome.NetworkError
        }
    }

    internal fun isStubOrQuoteDefinition(text: String): Boolean {
        val trimmed = text.trim()
        if (trimmed.length < 6) return true
        val lower = trimmed.lowercase(Locale.ENGLISH)

        // Reject grammar-only cross-reference stubs (e.g. "plural of market", "simple past of surge")
        if (FORM_OF_STUB_REGEX.containsMatchIn(lower)) return true

        // Reject bare quotations / literary citations that aren't actual definitions
        if (trimmed.startsWith("\"") || trimmed.startsWith("“") || trimmed.startsWith("'")) return true
        if (CITATION_YEAR_REGEX.containsMatchIn(trimmed)) return true
        return false
    }

    internal fun extractFormOfBaseWord(text: String): String? {
        val match = FORM_OF_BASE_REGEX.find(text.trim()) ?: return null
        val candidate = match.groupValues.getOrNull(1)?.trim()?.trimEnd('.', ',', ';', ')') ?: return null
        return candidate.takeIf { it.length in 2..36 && it.all { ch -> ch.isLetter() || ch == '-' || ch == '\'' } }
    }

    private fun extractWiktionaryFormOfBase(json: String): String? {
        if (json.isBlank()) return null
        return runCatching {
            val enArray = JSONObject(json).optJSONArray("en") ?: return null
            for (i in 0 until enArray.length()) {
                val defsArr = enArray.optJSONObject(i)?.optJSONArray("definitions") ?: continue
                for (d in 0 until defsArr.length()) {
                    val rawHtml = defsArr.optJSONObject(d)?.optString("definition", "") ?: continue
                    val doc = Jsoup.parseBodyFragment(rawHtml)
                    doc.select("dl, ul, ol, .h-usage-example, .e-example, .citation").remove()
                    val clean = doc.text().replace(Regex("\\s+"), " ").trim()
                    extractFormOfBaseWord(clean)?.let { return it }
                }
            }
            null
        }.getOrNull()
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
                        if (isStubOrQuoteDefinition(defText)) continue
                        val exText = dObj.optString("example", "").replace(Regex("\\s+"), " ").trim()
                            .takeIf { it.length in 8..130 }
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
                    // Strip embedded usage examples, quotations, and citation lists from definition HTML!
                    val doc = Jsoup.parseBodyFragment(rawHtml)
                    doc.select("dl, ul, ol, .h-usage-example, .e-example, .citation, .nyms").remove()
                    val cleanText = doc.text().replace(Regex("\\s+"), " ").trim()
                    if (isStubOrQuoteDefinition(cleanText)) continue

                    val examplesArr = dObj.optJSONArray("examples")
                    val exampleText = examplesArr?.optString(0)?.let { exHtml ->
                        Jsoup.parseBodyFragment(exHtml).text().replace(Regex("\\s+"), " ").trim()
                    }?.takeIf { it.length in 8..130 && !CITATION_YEAR_REGEX.containsMatchIn(it) }

                    if (defs.none { it.definition.equals(cleanText, ignoreCase = true) }) {
                        defs.add(DictionaryDefinition(definition = cleanText, example = exampleText))
                    }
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
                if (isStubOrQuoteDefinition(def)) continue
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
        private const val CACHE_SCHEMA_VERSION = 2
        private const val MAX_CACHE_ENTRIES = 300
        private const val MAX_RESPONSE_BYTES = 256 * 1024
        private const val USER_AGENT = "Folio/13.1 (Android News Reader; Dictionary & Web Lookup)"

        private val FORM_OF_STUB_REGEX = Regex(
            "^(\\(.*?\\)\\s*)?(plural|simple past|past tense|past participle|present participle|gerund|" +
                "third-person singular|second-person singular|first-person|comparative|superlative|" +
                "inflection|alternative spelling|alternative form|archaic form|obsolete spelling|" +
                "obsolete form|dated form|misspelling|eye dialect|clipping|contraction|" +
                "diminutive|feminine|masculine|synonym|short) (form |tense |and past participle |and gerund |simple present indicative )?of\\b"
        )
        private val FORM_OF_BASE_REGEX = Regex(
            "(?:plural|simple past|past tense|past participle|present participle|gerund|" +
                "third-person singular(?: simple present indicative)?|comparative(?: form)?|" +
                "superlative(?: form)?|inflection|alternative spelling|alternative form) of ([A-Za-z][A-Za-z'\\-]{1,35})",
            RegexOption.IGNORE_CASE
        )
        private val CITATION_YEAR_REGEX = Regex("\\b(1[5-9]\\d{2}|20[0-2]\\d),\\s+[A-Z]")

        private val EXPLICIT_MEDIA_QUERY_TOKENS = setOf(
            "movie", "movies", "film", "films", "cinema", "song", "songs", "album", "albums",
            "book", "books", "novel", "novels", "series", "show", "tv", "band", "singer",
            "actor", "actress", "director", "game", "games", "anime", "manga", "soundtrack",
            "episode", "comic", "comics", "musical", "play", "poem", "lyrics", "cast"
        )
        private val MEDIA_TITLE_PAREN_REGEX = Regex(
            "\\((?:\\d{4}\\s+)?(?:film|movie|song|album|ep|novel|book|band|tv series|television series|" +
                "miniseries|video game|soundtrack|play|comic|comics|manga|anime|musical|single|" +
                "franchise|episode|web series|short film|documentary|poem|poetry|sitcom|novella)\\b"
        )
        private val MEDIA_SUBTITLE_REGEX = Regex(
            "\\b(?:film|movie|song|album|single|novel|book|tv series|television series|miniseries|" +
                "video game|rock band|pop band|musical|soundtrack|manga|anime|comic book|web series|" +
                "sitcom|fictional character|novella|short story|studio album|debut album|drama series)\\b"
        )
        private val MEDIA_BODY_REGEX = Regex(
            "(?:\\bis an? (?:\\d{4}\\s+)?(?:[a-z\\-]+\\s+){0,3}(?:film|movie|song|album|novel|book|" +
                "television series|tv series|miniseries|video game|studio album|debut album|soundtrack|" +
                "animated|web series|sitcom|manga|anime|comic book|musical|play)\\b|" +
                "\\b(?:directed by|starring\\s+[a-z]|recorded by|sung by|released as a single|" +
                "studio album by|debut album by|soundtrack album|music video|box office|fictional character)\\b)"
        )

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
