package com.pulsenews.app.ui.util

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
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

/**
 * Native on-device Android TextToSpeech audio narration controller for commute-friendly listening.
 * Works 100% offline with zero external audio APIs. Supports paragraph stepping, speed control,
 * and narrating both full articles and multi-story Daily Briefings.
 */
@Stable
class ArticleAudioController(context: Context) {
    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var isInitialized = false
    private var segments: List<String> = emptyList()
    private var pendingAutoPlay = false

    var isPlaying by mutableStateOf(false)
        private set
    var isActive by mutableStateOf(false)
        private set
    var currentTitle by mutableStateOf("")
        private set
    var currentSegmentIndex by mutableIntStateOf(0)
        private set
    var totalSegments by mutableIntStateOf(0)
        private set
    var speechRate by mutableFloatStateOf(1.0f)
        private set

    val progressFraction: Float
        get() = if (totalSegments <= 0) 0f
        else ((currentSegmentIndex + 1).toFloat() / totalSegments.toFloat()).coerceIn(0f, 1f)

    private fun ensureEngine(onReady: () -> Unit) {
        if (isInitialized && tts != null) {
            onReady()
            return
        }
        if (tts != null) {
            pendingAutoPlay = true
            return
        }
        pendingAutoPlay = true
        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                isInitialized = true
                tts?.language = Locale.getDefault()
                tts?.setSpeechRate(speechRate)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) {
                        val finishedIdx = utteranceId?.removePrefix("seg_")?.toIntOrNull() ?: return
                        if (!isPlaying) return
                        val nextIdx = finishedIdx + 1
                        if (nextIdx < segments.size) {
                            currentSegmentIndex = nextIdx
                            speakSegment(nextIdx)
                        } else {
                            isPlaying = false
                            currentSegmentIndex = 0
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        isPlaying = false
                    }
                })
                if (pendingAutoPlay && segments.isNotEmpty()) {
                    pendingAutoPlay = false
                    onReady()
                }
            }
        }
    }

    fun startNarration(title: String, paragraphs: List<String>, startIndex: Int = 0) {
        val clean = paragraphs
            .map { it.replace(Regex("\\s+"), " ").trim() }
            .filter { it.length >= 6 }
        if (clean.isEmpty()) return
        segments = clean
        totalSegments = clean.size
        currentTitle = title
        currentSegmentIndex = startIndex.coerceIn(0, clean.lastIndex)
        isActive = true
        isPlaying = true
        ensureEngine {
            speakSegment(currentSegmentIndex)
        }
    }

    fun togglePlayPause() {
        if (!isActive || segments.isEmpty()) return
        if (isPlaying) {
            isPlaying = false
            tts?.stop()
        } else {
            isPlaying = true
            ensureEngine {
                speakSegment(currentSegmentIndex)
            }
        }
    }

    fun skipNext() {
        if (!isActive || segments.isEmpty()) return
        val next = (currentSegmentIndex + 1).coerceAtMost(segments.lastIndex)
        currentSegmentIndex = next
        if (isPlaying) {
            speakSegment(next)
        }
    }

    fun skipPrevious() {
        if (!isActive || segments.isEmpty()) return
        val prev = (currentSegmentIndex - 1).coerceAtLeast(0)
        currentSegmentIndex = prev
        if (isPlaying) {
            speakSegment(prev)
        }
    }

    fun cycleSpeed() {
        val speeds = listOf(0.85f, 1.0f, 1.25f, 1.5f, 1.75f)
        val nextIdx = (speeds.indexOfFirst { kotlin.math.abs(it - speechRate) < 0.05f } + 1) % speeds.size
        speechRate = speeds[nextIdx]
        tts?.setSpeechRate(speechRate)
        if (isPlaying && segments.isNotEmpty()) {
            speakSegment(currentSegmentIndex)
        }
    }

    fun stop() {
        isPlaying = false
        isActive = false
        pendingAutoPlay = false
        currentSegmentIndex = 0
        tts?.stop()
    }

    fun release() {
        stop()
        tts?.shutdown()
        tts = null
        isInitialized = false
    }

    private fun speakSegment(index: Int) {
        val engine = tts ?: return
        val text = segments.getOrNull(index) ?: return
        val params = Bundle()
        engine.setSpeechRate(speechRate)
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, params, "seg_$index")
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
