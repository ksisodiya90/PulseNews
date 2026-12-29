package com.pulsenews.app.ui.util

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

data class NarrationVoiceOption(
    val id: String,
    val displayName: String,
    val regionLabel: String,
    val isHd: Boolean,
    val isOffline: Boolean,
    val qualityScore: Int
)

enum class VoiceTonePreset(val label: String, val pitch: Float) {
    WARM("Warm", 0.90f),
    NATURAL("Natural", 0.95f),
    BALANCED("Balanced", 1.00f),
    CRISP("Crisp", 1.06f)
}

data class SpeechSegment(
    val text: String,
    val trailingPauseMs: Long,
    val isParagraphEnd: Boolean
)

data class AudioQueueItem(
    val id: String,
    val articleId: Long? = null,
    val title: String,
    val subtitle: String = "Article Narration",
    val paragraphs: List<String>
)

enum class SleepTimerOption(val label: String, val minutes: Int?) {
    OFF("Off", null),
    MIN_5("5m", 5),
    MIN_15("15m", 15),
    MIN_30("30m", 30),
    END_OF_STORY("End", 0)
}

/**
 * Pure-Kotlin speech normalizer that cleans news shorthand, currency symbols, abbreviations,
 * and long paragraphs into smooth, anchor-paced sentence utterances with natural breathing pauses.
 */
object SpeechTextNormalizer {
    private val URL_REGEX = Regex("https?://\\S+")
    private val MEDIA_TAG_REGEX = Regex("\\[(GALLERY|VIDEO):[^\\]]*]")
    private val RUPEE_CRORE = Regex("₹\\s*(\\d[\\d.,]*)\\s*(?:cr|crores?)\\b", RegexOption.IGNORE_CASE)
    private val RUPEE_LAKH = Regex("₹\\s*(\\d[\\d.,]*)\\s*lakhs?\\b", RegexOption.IGNORE_CASE)
    private val RUPEE_PLAIN = Regex("₹\\s*(\\d[\\d.,]*)")
    private val RS_PLAIN = Regex("\\bRs\\.?\\s*(\\d[\\d.,]*)", RegexOption.IGNORE_CASE)
    private val USD_BILLION = Regex("\\$\\s*(\\d[\\d.,]*)\\s*[Bb]\\b")
    private val USD_MILLION = Regex("\\$\\s*(\\d[\\d.,]*)\\s*[Mm]\\b")
    private val USD_PLAIN = Regex("\\$\\s*(\\d[\\d.,]*)")
    private val PERCENT_REGEX = Regex("(\\d)\\s*%")
    private val SEPARATOR_REGEX = Regex("\\s*[—–|•]\\s*")
    private val SENTENCE_SPLIT_REGEX = Regex("(?<=[.!?])\\s+(?=[A-Z0-9\"“‘'])")

    fun normalizeForSpeech(raw: String): String {
        var text = raw
            .replace(MEDIA_TAG_REGEX, " ")
            .replace(URL_REGEX, " ")
            .replace(Regex("<[^>]+>"), " ")
            .replace(RUPEE_CRORE, "$1 crore rupees")
            .replace(RUPEE_LAKH, "$1 lakh rupees")
            .replace(RUPEE_PLAIN, "$1 rupees")
            .replace(RS_PLAIN, "$1 rupees")
            .replace(USD_BILLION, "$1 billion dollars")
            .replace(USD_MILLION, "$1 million dollars")
            .replace(USD_PLAIN, "$1 dollars")
            .replace(PERCENT_REGEX, "$1 percent")
            .replace(" & ", " and ")
            .replace(Regex("\\bvs\\.?\\b", RegexOption.IGNORE_CASE), "versus")
            .replace(Regex("\\bDr\\."), "Doctor")
            .replace(Regex("\\bMr\\."), "Mister")
            .replace(Regex("\\bMrs\\."), "Missus")
            .replace(Regex("\\bMs\\."), "Miss")
            .replace(Regex("\\bGovt\\.", RegexOption.IGNORE_CASE), "Government")
            .replace(Regex("\\bSt\\."), "Saint")
            .replace(SEPARATOR_REGEX, ", ")
            .replace(Regex("[“”\"]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
        // Ensure clean terminal punctuation so TTS drops inflection naturally
        if (text.isNotEmpty() && text.last() !in setOf('.', '!', '?')) {
            text = "$text."
        }
        return text
    }

    fun splitIntoNaturalSegments(paragraphs: List<String>): List<SpeechSegment> {
        val out = mutableListOf<SpeechSegment>()
        for (rawParagraph in paragraphs) {
            val cleaned = normalizeForSpeech(rawParagraph)
            if (cleaned.length < 6) continue

            val sentences = cleaned.split(SENTENCE_SPLIT_REGEX)
                .map { it.trim() }
                .filter { it.length >= 4 }

            if (sentences.isEmpty()) {
                out.add(SpeechSegment(text = cleaned, trailingPauseMs = 420L, isParagraphEnd = true))
                continue
            }

            // Group very short adjacent sentences smoothly, keep long ones crisp (~220 chars)
            val buffer = StringBuilder()
            sentences.forEachIndexed { idx, sentence ->
                val isLast = idx == sentences.lastIndex
                if (buffer.isNotEmpty() && buffer.length + sentence.length > 220) {
                    out.add(
                        SpeechSegment(
                            text = buffer.toString().trim(),
                            trailingPauseMs = 240L,
                            isParagraphEnd = false
                        )
                    )
                    buffer.clear()
                }
                if (buffer.isNotEmpty()) buffer.append(' ')
                buffer.append(sentence)
                if (isLast && buffer.isNotEmpty()) {
                    out.add(
                        SpeechSegment(
                            text = buffer.toString().trim(),
                            trailingPauseMs = 440L,
                            isParagraphEnd = true
                        )
                    )
                    buffer.clear()
                }
            }
        }
        return out
    }
}

/**
 * Natural Neural Audio Narration Controller for Folio.
 * Automatically discovers and ranks on-device neural/HD voices (e.g., Google Speech Services
 * Studio & Neural voices), applies news-anchor text normalization and natural breathing pauses,
 * manages Android Audio Focus, and supports live voice audition & warm tone tuning — 100% offline.
 */
@Stable
class ArticleAudioController(context: Context) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val prefs = appContext.getSharedPreferences("pulsenews_prefs", Context.MODE_PRIVATE)
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private var tts: TextToSpeech? = null
    private var isInitialized = false
    private var isInitializing = false
    private var segments: List<SpeechSegment> = emptyList()
    private var pendingAction: (() -> Unit)? = null
    private var voiceMap: Map<String, Voice> = emptyMap()
    private var audioFocusRequest: AudioFocusRequest? = null

    var isPlaying by mutableStateOf(false)
        private set
    var isActive by mutableStateOf(false)
        private set
    var currentArticleId by mutableStateOf<Long?>(null)
        private set
    var currentTitle by mutableStateOf("")
        private set
    var currentSubtitle by mutableStateOf("Article Narration")
        private set
    var currentSegmentIndex by mutableIntStateOf(0)
        private set
    var totalSegments by mutableIntStateOf(0)
        private set
    var currentSegmentText by mutableStateOf("")
        private set
    var queue by mutableStateOf<List<AudioQueueItem>>(emptyList())
        private set
    var sleepTimerOption by mutableStateOf(SleepTimerOption.OFF)
        private set
    var sleepTimerRemainingSec by mutableIntStateOf(0)
        private set
    var speechRate by mutableFloatStateOf(prefs.getFloat(KEY_SPEECH_RATE, 0.98f).coerceIn(0.75f, 1.85f))
        private set
    var speechPitch by mutableFloatStateOf(prefs.getFloat(KEY_SPEECH_PITCH, 0.95f).coerceIn(0.80f, 1.15f))
        private set
    var selectedVoiceId by mutableStateOf(prefs.getString(KEY_VOICE_ID, null))
        private set
    var selectedVoiceLabel by mutableStateOf(prefs.getString(KEY_VOICE_LABEL, "Auto Neural") ?: "Auto Neural")
        private set
    var availableVoices by mutableStateOf<List<NarrationVoiceOption>>(emptyList())
        private set
    var isLoadingVoices by mutableStateOf(false)
        private set

    val progressFraction: Float
        get() = if (totalSegments <= 0) 0f
        else ((currentSegmentIndex + 1).toFloat() / totalSegments.toFloat()).coerceIn(0f, 1f)

    val sleepTimerBadge: String?
        get() = when (sleepTimerOption) {
            SleepTimerOption.OFF -> null
            SleepTimerOption.END_OF_STORY -> "End"
            else -> {
                val mins = sleepTimerRemainingSec / 60
                val secs = sleepTimerRemainingSec % 60
                String.format(Locale.US, "%d:%02d", mins, secs)
            }
        }

    private val sleepTimerTicker = object : Runnable {
        override fun run() {
            val mins = sleepTimerOption.minutes ?: return
            if (mins <= 0) return
            if (sleepTimerRemainingSec <= 1) {
                sleepTimerRemainingSec = 0
                sleepTimerOption = SleepTimerOption.OFF
                if (isPlaying) {
                    isPlaying = false
                    tts?.stop()
                    abandonAudioFocus()
                }
                return
            }
            if (isPlaying) {
                sleepTimerRemainingSec -= 1
            }
            mainHandler.postDelayed(this, 1000L)
        }
    }

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                mainHandler.post {
                    if (isPlaying) {
                        isPlaying = false
                        tts?.stop()
                    }
                }
            }
        }
    }

    /** Pre-loads available device TTS neural voices so the Audio Hub Voice Studio is populated right away. */
    fun loadAvailableVoices() {
        if (isInitialized && availableVoices.isNotEmpty()) return
        isLoadingVoices = true
        ensureEngine {
            mainHandler.post {
                refreshVoiceCatalog()
                isLoadingVoices = false
            }
        }
    }

    private fun ensureEngine(onReady: () -> Unit) {
        if (isInitialized && tts != null) {
            onReady()
            return
        }
        pendingAction = onReady
        if (isInitializing) return
        isInitializing = true
        tts = TextToSpeech(appContext) { status ->
            isInitializing = false
            if (status == TextToSpeech.SUCCESS) {
                isInitialized = true
                tts?.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                refreshVoiceCatalog()
                applySelectedVoiceAndTuning()
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) {
                        val id = utteranceId ?: return
                        if (id.startsWith("preview_") || id.startsWith("dict_word_")) return
                        val finishedIdx = when {
                            id.startsWith("pause_") -> id.removePrefix("pause_").toIntOrNull()
                            id.startsWith("seg_end_") -> id.removePrefix("seg_end_").toIntOrNull()
                            else -> null
                        } ?: return

                        mainHandler.post {
                            if (!isPlaying) return@post
                            val nextIdx = finishedIdx + 1
                            if (nextIdx < segments.size) {
                                currentSegmentIndex = nextIdx
                                currentSegmentText = segments.getOrNull(nextIdx)?.text.orEmpty()
                                speakSegment(nextIdx)
                            } else if (sleepTimerOption == SleepTimerOption.END_OF_STORY) {
                                sleepTimerOption = SleepTimerOption.OFF
                                sleepTimerRemainingSec = 0
                                isPlaying = false
                                currentSegmentIndex = 0
                                currentSegmentText = segments.firstOrNull()?.text.orEmpty()
                                abandonAudioFocus()
                            } else if (queue.isNotEmpty()) {
                                playFromQueue(0)
                            } else {
                                isPlaying = false
                                currentSegmentIndex = 0
                                currentSegmentText = segments.firstOrNull()?.text.orEmpty()
                                abandonAudioFocus()
                            }
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        mainHandler.post {
                            if (utteranceId?.startsWith("preview_") != true &&
                                utteranceId?.startsWith("dict_word_") != true
                            ) {
                                isPlaying = false
                                abandonAudioFocus()
                            }
                        }
                    }
                })
                val action = pendingAction
                pendingAction = null
                mainHandler.post {
                    isLoadingVoices = false
                    action?.invoke()
                }
            } else {
                mainHandler.post {
                    isLoadingVoices = false
                    isPlaying = false
                }
            }
        }
    }

    private fun refreshVoiceCatalog() {
        val engine = tts ?: return
        val rawVoices = runCatching { engine.voices }.getOrNull().orEmpty()
        val deviceLocale = Locale.getDefault()

        val eligible = rawVoices.filter { voice ->
            val lang = voice.locale?.language?.lowercase(Locale.ROOT) ?: ""
            val features = runCatching { voice.features }.getOrNull().orEmpty()
            val notInstalled = features.any { it.contains("notInstalled", ignoreCase = true) }
            !notInstalled && (lang == "en" || lang == deviceLocale.language.lowercase(Locale.ROOT))
        }

        val scored = eligible.map { voice ->
            val nameLower = voice.name.lowercase(Locale.ROOT)
            val isOffline = !voice.isNetworkConnectionRequired
            val isNeuralHint = nameLower.contains("-x-") ||
                nameLower.contains("neural") ||
                nameLower.contains("studio") ||
                nameLower.contains("wavenet") ||
                nameLower.contains("natural") ||
                nameLower.contains("journey")
            val isHd = voice.quality >= Voice.QUALITY_HIGH || isNeuralHint

            var score = voice.quality
            if (isOffline) score += 85 // Instant zero-stutter offline neural voices first
            if (isNeuralHint) score += 50
            if (voice.locale?.country.equals(deviceLocale.country, ignoreCase = true)) score += 30
            if (voice.locale?.country.equals("IN", ignoreCase = true) ||
                voice.locale?.country.equals("US", ignoreCase = true) ||
                voice.locale?.country.equals("GB", ignoreCase = true)
            ) {
                score += 18
            }
            voice to Triple(score, isHd, isOffline)
        }.sortedByDescending { it.second.first }

        // Group clean friendly labels by region (e.g. "Indian English · Studio 1")
        val regionCounters = mutableMapOf<String, Int>()
        val options = mutableListOf<NarrationVoiceOption>()
        val map = mutableMapOf<String, Voice>()

        for ((voice, meta) in scored.take(28)) {
            val (score, isHd, isOffline) = meta
            val regionLabel = friendlyRegionName(voice.locale)
            val idx = (regionCounters[regionLabel] ?: 0) + 1
            regionCounters[regionLabel] = idx
            val styleTag = if (isHd) "Studio $idx" else "Voice $idx"
            val option = NarrationVoiceOption(
                id = voice.name,
                displayName = "$regionLabel · $styleTag",
                regionLabel = regionLabel,
                isHd = isHd,
                isOffline = isOffline,
                qualityScore = score
            )
            options.add(option)
            map[voice.name] = voice
        }

        voiceMap = map
        availableVoices = options

        // Auto-pick the #1 highest-quality neural voice if user hasn't explicitly chosen one
        val existing = selectedVoiceId?.let { id -> options.firstOrNull { it.id == id } }
        if (existing != null) {
            selectedVoiceLabel = existing.displayName
        } else if (options.isNotEmpty()) {
            val best = options.first()
            selectedVoiceId = best.id
            selectedVoiceLabel = best.displayName
        }
    }

    private fun applySelectedVoiceAndTuning() {
        val engine = tts ?: return
        val voice = selectedVoiceId?.let { voiceMap[it] }
        if (voice != null) {
            runCatching { engine.voice = voice }
        } else {
            runCatching { engine.language = Locale.getDefault() }
        }
        engine.setSpeechRate(speechRate)
        engine.setPitch(speechPitch)
    }

    fun selectVoice(option: NarrationVoiceOption, previewNow: Boolean = true) {
        selectedVoiceId = option.id
        selectedVoiceLabel = option.displayName
        prefs.edit()
            .putString(KEY_VOICE_ID, option.id)
            .putString(KEY_VOICE_LABEL, option.displayName)
            .apply()
        ensureEngine {
            applySelectedVoiceAndTuning()
            if (isPlaying && segments.isNotEmpty()) {
                speakSegment(currentSegmentIndex)
            } else if (previewNow) {
                previewVoice(option)
            }
        }
    }

    fun previewVoice(option: NarrationVoiceOption) {
        if (isPlaying) {
            isPlaying = false
        }
        ensureEngine {
            val engine = tts ?: return@ensureEngine
            val voice = voiceMap[option.id]
            if (voice != null) runCatching { engine.voice = voice }
            engine.setSpeechRate(speechRate)
            engine.setPitch(speechPitch)
            requestAudioFocus()
            val sample = "Good day. This is Folio, reading your news with a smooth, natural voice."
            engine.speak(sample, TextToSpeech.QUEUE_FLUSH, Bundle(), "preview_${option.id}")
        }
    }

    fun setTonePitch(pitch: Float) {
        val clamped = pitch.coerceIn(0.80f, 1.15f)
        speechPitch = clamped
        prefs.edit().putFloat(KEY_SPEECH_PITCH, clamped).apply()
        tts?.setPitch(clamped)
        if (isPlaying && segments.isNotEmpty()) {
            speakSegment(currentSegmentIndex)
        }
    }

    fun setSpeed(rate: Float) {
        val clamped = rate.coerceIn(0.75f, 1.85f)
        speechRate = clamped
        prefs.edit().putFloat(KEY_SPEECH_RATE, clamped).apply()
        tts?.setSpeechRate(clamped)
        if (isPlaying && segments.isNotEmpty()) {
            speakSegment(currentSegmentIndex)
        }
    }

    fun setSleepTimer(option: SleepTimerOption) {
        mainHandler.removeCallbacks(sleepTimerTicker)
        sleepTimerOption = option
        val mins = option.minutes
        if (mins != null && mins > 0) {
            sleepTimerRemainingSec = mins * 60
            mainHandler.postDelayed(sleepTimerTicker, 1000L)
        } else {
            sleepTimerRemainingSec = 0
        }
    }

    fun startNarration(
        title: String,
        paragraphs: List<String>,
        startIndex: Int = 0,
        articleId: Long? = null,
        subtitle: String = "Article Narration"
    ) {
        val prepared = SpeechTextNormalizer.splitIntoNaturalSegments(paragraphs)
        if (prepared.isEmpty()) return
        segments = prepared
        totalSegments = prepared.size
        currentArticleId = articleId
        currentTitle = title
        currentSubtitle = subtitle
        val clampedIndex = startIndex.coerceIn(0, prepared.lastIndex)
        currentSegmentIndex = clampedIndex
        currentSegmentText = prepared[clampedIndex].text
        isActive = true
        isPlaying = true
        requestAudioFocus()
        ensureEngine {
            applySelectedVoiceAndTuning()
            speakSegment(currentSegmentIndex)
        }
    }

    /**
     * Adds a story to Up Next. If nothing is currently playing, starts playing immediately.
     * Returns true if added to queue (or started), false if already present in queue or playing.
     */
    fun enqueue(item: AudioQueueItem): Boolean {
        if (!isActive) {
            startNarration(
                title = item.title,
                paragraphs = item.paragraphs,
                articleId = item.articleId,
                subtitle = item.subtitle
            )
            return true
        }
        val alreadyPlaying = (item.articleId != null && item.articleId == currentArticleId) ||
            item.title.equals(currentTitle, ignoreCase = true)
        val alreadyQueued = queue.any { existing ->
            (item.articleId != null && existing.articleId == item.articleId) ||
                existing.id == item.id ||
                existing.title.equals(item.title, ignoreCase = true)
        }
        if (alreadyPlaying || alreadyQueued) return false
        queue = queue + item
        return true
    }

    fun isArticleQueued(articleId: Long): Boolean {
        return queue.any { it.articleId == articleId }
    }

    fun playFromQueue(index: Int) {
        if (index !in queue.indices) return
        val target = queue[index]
        queue = queue.toMutableList().apply { removeAt(index) }
        startNarration(
            title = target.title,
            paragraphs = target.paragraphs,
            articleId = target.articleId,
            subtitle = target.subtitle
        )
    }

    fun removeFromQueue(index: Int) {
        if (index !in queue.indices) return
        queue = queue.toMutableList().apply { removeAt(index) }
    }

    fun clearQueue() {
        queue = emptyList()
    }

    fun seekToSegment(index: Int) {
        if (!isActive || segments.isEmpty()) return
        val target = index.coerceIn(0, segments.lastIndex)
        currentSegmentIndex = target
        currentSegmentText = segments[target].text
        if (isPlaying) {
            speakSegment(target)
        }
    }

    fun togglePlayPause() {
        if (!isActive || segments.isEmpty()) return
        if (isPlaying) {
            isPlaying = false
            tts?.stop()
            abandonAudioFocus()
        } else {
            isPlaying = true
            requestAudioFocus()
            ensureEngine {
                applySelectedVoiceAndTuning()
                speakSegment(currentSegmentIndex)
            }
        }
    }

    fun skipNext() {
        if (!isActive || segments.isEmpty()) return
        if (currentSegmentIndex < segments.lastIndex) {
            seekToSegment(currentSegmentIndex + 1)
        } else if (queue.isNotEmpty()) {
            playFromQueue(0)
        }
    }

    fun skipPrevious() {
        if (!isActive || segments.isEmpty()) return
        seekToSegment((currentSegmentIndex - 1).coerceAtLeast(0))
    }

    fun cycleSpeed() {
        val speeds = listOf(0.85f, 0.98f, 1.15f, 1.35f, 1.55f)
        val nextIdx = (speeds.indexOfFirst { kotlin.math.abs(it - speechRate) < 0.06f } + 1) % speeds.size
        setSpeed(speeds[nextIdx])
    }

    fun pronounceWord(word: String) {
        val clean = word.trim()
        if (clean.isBlank()) return
        // Cleanly pause active narration so playback state never drifts out of sync
        if (isPlaying) {
            isPlaying = false
        }
        requestAudioFocus()
        ensureEngine {
            applySelectedVoiceAndTuning()
            val engine = tts ?: return@ensureEngine
            engine.setSpeechRate(0.90f)
            engine.speak(clean, TextToSpeech.QUEUE_FLUSH, Bundle(), "dict_word_${System.currentTimeMillis()}")
            // Restore user's configured narration speed right after queuing
            engine.setSpeechRate(speechRate)
        }
    }

    fun stop() {
        mainHandler.removeCallbacks(sleepTimerTicker)
        sleepTimerOption = SleepTimerOption.OFF
        sleepTimerRemainingSec = 0
        isPlaying = false
        isActive = false
        pendingAction = null
        currentArticleId = null
        currentSegmentIndex = 0
        currentSegmentText = ""
        tts?.stop()
        abandonAudioFocus()
    }

    fun release() {
        stop()
        clearQueue()
        tts?.shutdown()
        tts = null
        isInitialized = false
        isInitializing = false
    }

    private fun speakSegment(index: Int) {
        val engine = tts ?: return
        val segment = segments.getOrNull(index) ?: return
        applySelectedVoiceAndTuning()
        val hasPause = segment.trailingPauseMs > 0L && index < segments.lastIndex
        val speakUtteranceId = if (hasPause) "seg_$index" else "seg_end_$index"
        engine.speak(segment.text, TextToSpeech.QUEUE_FLUSH, Bundle(), speakUtteranceId)
        if (hasPause) {
            // Scale breathing pause inversely with speech speed so fast listening stays crisp
            val scaledPause = (segment.trailingPauseMs / speechRate.coerceAtLeast(0.8f)).toLong().coerceIn(140L, 520L)
            engine.playSilentUtterance(scaledPause, TextToSpeech.QUEUE_ADD, "pause_$index")
        }
    }

    private fun requestAudioFocus() {
        val am = audioManager ?: return
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
        val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(attrs)
            .setOnAudioFocusChangeListener(focusChangeListener)
            .build()
        audioFocusRequest = req
        runCatching { am.requestAudioFocus(req) }
    }

    private fun abandonAudioFocus() {
        val am = audioManager ?: return
        audioFocusRequest?.let { req ->
            runCatching { am.abandonAudioFocusRequest(req) }
        }
        audioFocusRequest = null
    }

    companion object {
        private const val KEY_VOICE_ID = "pref_audio_voice_id"
        private const val KEY_VOICE_LABEL = "pref_audio_voice_label"
        private const val KEY_SPEECH_RATE = "pref_audio_speech_rate"
        private const val KEY_SPEECH_PITCH = "pref_audio_speech_pitch"

        fun openInstallTtsVoices(context: Context) {
            val installIntent = Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val started = runCatching { context.startActivity(installIntent); true }.getOrDefault(false)
            if (!started) {
                val settingsIntent = Intent("com.android.settings.TTS_SETTINGS").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                runCatching { context.startActivity(settingsIntent) }
            }
        }

        private fun friendlyRegionName(locale: Locale?): String {
            if (locale == null) return "English"
            val lang = locale.language.lowercase(Locale.ROOT)
            val country = locale.country.uppercase(Locale.ROOT)
            if (lang == "en") {
                return when (country) {
                    "IN" -> "Indian English"
                    "US" -> "US English"
                    "GB" -> "British English"
                    "AU" -> "Australian English"
                    "CA" -> "Canadian English"
                    "IE" -> "Irish English"
                    "NG" -> "Nigerian English"
                    "SG" -> "Singapore English"
                    else -> "English"
                }
            }
            val displayLang = locale.getDisplayLanguage(Locale.ENGLISH).ifBlank { lang.uppercase(Locale.ROOT) }
            val displayCountry = locale.getDisplayCountry(Locale.ENGLISH)
            return if (displayCountry.isNotBlank()) "$displayLang ($displayCountry)" else displayLang
        }
    }
}

@Composable
fun rememberArticleAudioController(): ArticleAudioController {
    val context = LocalContext.current
    val controller = remember { ArticleAudioController(context) }
    DisposableEffect(controller) {
        onDispose { controller.release() }
    }
    return controller
}
