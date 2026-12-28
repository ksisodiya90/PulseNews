package com.pulsenews.app.data.remote

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.Jsoup
import java.util.Locale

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

sealed interface DictionaryLookupResult {
    data class Found(val entry: DictionaryEntry) : DictionaryLookupResult
    data class NotFound(val word: String) : DictionaryLookupResult
    data class Error(val word: String, val message: String) : DictionaryLookupResult
}

/**
 * Extracts a clean, lookup-ready English word around a tapped character index inside an article,
 * plus lightweight morphological base-form candidates (plurals, past tense, gerunds, adverbs).
 */
object WordLookupHelper {
    private val NON_ALPHA_EDGE = Regex("^[^\\p{L}]+|[^\\p{L}]+$")
    private val VALID_WORD_REGEX = Regex("^[\\p{L}][\\p{L}'’\\-]{1,42}$")

    fun extractWordAtOffset(text: String, offset: Int): String? {
        if (text.isEmpty() || offset < 0 || offset >= text.length) return null

        // Allow 1-char tolerance if user tapped right on punctuation touching a word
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

        val raw = text.substring(start, end)
            .replace("’", "'")
            .removeSuffix("'s")
            .removeSuffix("'S")
            .replace(NON_ALPHA_EDGE, "")
            .trim()

        if (raw.length < 2 || !VALID_WORD_REGEX.matches(raw)) return null
        if (raw.count { it.isLetter() } < 2) return null
        return raw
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
        return c.isLetter() || c == '\'' || c == '’' || c == '-'
    }
}

/**
 * Instant HTTPS-only dictionary lookup service for Folio's Article Reader.
 * - Primary: Free Dictionary API (rich phonetics, concise meanings, examples & synonyms)
 * - Fallback: Wiktionary REST API (broad news, tech, geopolitical & Indian-English coverage)
 * - Smart morphological stemming for inflected words + 200-entry in-memory LRU cache.
 */
class DictionaryService(
    private val client: OkHttpClient = RssNetworkService.defaultOkHttpClient()
) {
    private val cache = object : LinkedHashMap<String, DictionaryEntry>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, DictionaryEntry>?): Boolean {
            return size > MAX_CACHE_ENTRIES
        }
    }

    suspend fun lookupWord(rawWord: String): DictionaryLookupResult = withContext(Dispatchers.IO) {
        val candidates = WordLookupHelper.candidateLookupForms(rawWord)
        val primaryKey = candidates.firstOrNull() ?: return@withContext DictionaryLookupResult.NotFound(rawWord)

        synchronized(cache) {
            cache[primaryKey]?.let { return@withContext DictionaryLookupResult.Found(it) }
        }

        var hadNetworkFailure = false

        // 1. Try Free Dictionary API across exact form + morphological stems (max 3 attempts)
        for (term in candidates.take(3)) {
            when (val res = fetchFromFreeDictionary(term)) {
                is FetchOutcome.Hit -> {
                    synchronized(cache) {
                        cache[primaryKey] = res.entry
                        cache[term] = res.entry
                    }
                    return@withContext DictionaryLookupResult.Found(res.entry)
                }
                FetchOutcome.NotFound -> Unit
                FetchOutcome.NetworkError -> hadNetworkFailure = true
            }
        }

        // 2. Fallback to Wiktionary REST API for broader modern / technical / regional vocabulary
        for (term in candidates.take(2)) {
            when (val res = fetchFromWiktionary(term)) {
                is FetchOutcome.Hit -> {
                    synchronized(cache) {
                        cache[primaryKey] = res.entry
                        cache[term] = res.entry
                    }
                    return@withContext DictionaryLookupResult.Found(res.entry)
                }
                FetchOutcome.NotFound -> Unit
                FetchOutcome.NetworkError -> hadNetworkFailure = true
            }
        }

        if (hadNetworkFailure) {
            DictionaryLookupResult.Error(
                word = rawWord,
                message = "Could not reach dictionary service. Check your connection and try again."
            )
        } else {
            DictionaryLookupResult.NotFound(rawWord)
        }
    }

    private sealed interface FetchOutcome {
        data class Hit(val entry: DictionaryEntry) : FetchOutcome
        data object NotFound : FetchOutcome
        data object NetworkError : FetchOutcome
    }

    private fun fetchFromFreeDictionary(word: String): FetchOutcome {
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

    private fun fetchFromWiktionary(word: String): FetchOutcome {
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

    companion object {
        private const val MAX_CACHE_ENTRIES = 200
        private const val MAX_RESPONSE_BYTES = 256 * 1024
        private const val USER_AGENT = "Folio/12.1 (Android News Reader; Dictionary Lookup)"
    }
}
