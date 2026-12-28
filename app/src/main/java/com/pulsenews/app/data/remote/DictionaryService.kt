package com.pulsenews.app.data.remote

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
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

data class WordSpan(
    val word: String,
    val start: Int,
    val end: Int
)

sealed interface DictionaryLookupResult {
    data class Found(val entry: DictionaryEntry) : DictionaryLookupResult
    data class NotFound(val word: String) : DictionaryLookupResult
    data class Error(val word: String, val message: String) : DictionaryLookupResult
}

/**
 * Extracts a clean, lookup-ready English word and its exact character span around a pressed
 * offset inside an article, plus morphological base-form candidates.
 */
object WordLookupHelper {
    private val NON_ALPHA_EDGE = Regex("^[^\\p{L}]+|[^\\p{L}]+$")
    private val VALID_WORD_REGEX = Regex("^[\\p{L}][\\p{L}'’\\-]{1,42}$")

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

        // Trim non-letter edges while preserving accurate highlight span
        while (start < end && !text[start].isLetter()) start++
        while (end > start && !text[end - 1].isLetter()) end--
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
        return WordSpan(word = cleanWord, start = start, end = end)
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
 * Low-latency HTTPS-only dictionary lookup service for Folio's Article Reader.
 * - Races Free Dictionary API, Wiktionary REST API, and morphological base stem IN PARALLEL
 *   so definitions arrive in a single network RTT instead of a multi-second sequential waterfall.
 * - Persists up to 300 looked-up words in a compact local JSON disk cache for 0ms repeat & offline lookups.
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

        // Phase 1: Race exact word on Free Dictionary + Wiktionary + first stem (if inflected) in parallel!
        val primaryTasks = buildList<suspend () -> FetchOutcome> {
            add { fetchFromFreeDictionary(primaryKey) }
            add { fetchFromWiktionary(primaryKey) }
            candidates.getOrNull(1)?.let { stem ->
                add { fetchFromFreeDictionary(stem) }
            }
        }

        val phase1 = raceForFirstHit(primaryTasks)
        if (phase1 is FetchOutcome.Hit) {
            cacheEntry(primaryKey, phase1.entry)
            return@withContext DictionaryLookupResult.Found(phase1.entry)
        }

        // Phase 2 (only if inflected word had extra candidate stems not tried in Phase 1)
        val extraStems = candidates.drop(1).take(2)
        if (extraStems.isNotEmpty()) {
            val secondaryTasks = buildList<suspend () -> FetchOutcome> {
                extraStems.forEach { stem ->
                    add { fetchFromWiktionary(stem) }
                }
                candidates.getOrNull(2)?.let { stem2 ->
                    add { fetchFromFreeDictionary(stem2) }
                }
            }
            val phase2 = raceForFirstHit(secondaryTasks)
            if (phase2 is FetchOutcome.Hit) {
                cacheEntry(primaryKey, phase2.entry)
                return@withContext DictionaryLookupResult.Found(phase2.entry)
            }
            if (phase2 == FetchOutcome.NetworkError && phase1 == FetchOutcome.NetworkError) {
                return@withContext DictionaryLookupResult.Error(
                    word = rawWord,
                    message = "Could not reach dictionary service. Check your connection and try again."
                )
            }
        }

        if (phase1 == FetchOutcome.NetworkError) {
            DictionaryLookupResult.Error(
                word = rawWord,
                message = "Could not reach dictionary service. Check your connection and try again."
            )
        } else {
            DictionaryLookupResult.NotFound(rawWord)
        }
    }

    private fun cacheEntry(primaryKey: String, entry: DictionaryEntry) {
        synchronized(cache) {
            cache[primaryKey] = entry
            cache[entry.word.lowercase(Locale.ENGLISH)] = entry
        }
        persistCacheAsync()
    }

    private suspend fun raceForFirstHit(tasks: List<suspend () -> FetchOutcome>): FetchOutcome = coroutineScope {
        if (tasks.isEmpty()) return@coroutineScope FetchOutcome.NotFound
        val channel = Channel<FetchOutcome>(capacity = tasks.size)
        val jobs = tasks.map { block ->
            launch {
                val result = runCatching { block() }.getOrDefault(FetchOutcome.NetworkError)
                channel.trySend(result)
            }
        }

        var hadNetworkError = false
        var hadNotFound = false
        var hit: FetchOutcome.Hit? = null

        repeat(tasks.size) {
            val outcome = channel.receive()
            when (outcome) {
                is FetchOutcome.Hit -> {
                    hit = outcome
                    jobs.forEach { it.cancel() }
                    return@coroutineScope outcome
                }
                FetchOutcome.NotFound -> hadNotFound = true
                FetchOutcome.NetworkError -> hadNetworkError = true
            }
        }

        hit ?: if (hadNotFound) FetchOutcome.NotFound
        else if (hadNetworkError) FetchOutcome.NetworkError
        else FetchOutcome.NotFound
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
        private const val USER_AGENT = "Folio/12.2 (Android News Reader; Dictionary Lookup)"

        fun fastDictionaryOkHttpClient(): OkHttpClient = RssNetworkService.defaultOkHttpClient()
            .newBuilder()
            .connectTimeout(4, TimeUnit.SECONDS)
            .readTimeout(4, TimeUnit.SECONDS)
            .callTimeout(6, TimeUnit.SECONDS)
            .build()
    }
}
