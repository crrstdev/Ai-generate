package com.example.media

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume
import kotlin.math.abs

data class TtsVoiceOption(
    val name: String,
    val label: String,
    val languageTag: String,
    val isOffline: Boolean,
)

class TtsVoiceEngine(context: Context) {

    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private val readyDeferred = CompletableDeferred<Boolean>()
    private val synthesisWaiters = ConcurrentHashMap<String, (Boolean) -> Unit>()

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _voices = MutableStateFlow<List<TtsVoiceOption>>(emptyList())
    val voices: StateFlow<List<TtsVoiceOption>> = _voices.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    init {
        initEngine()
    }

    private fun initEngine() {
        tts = TextToSpeech(appContext) { status ->
            val ok = status == TextToSpeech.SUCCESS
            if (ok) {
                val idLocale = Locale.forLanguageTag("id-ID")
                val res = tts?.setLanguage(idLocale)
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts?.setLanguage(Locale.US)
                }
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        if (utteranceId?.startsWith("preview_") == true) {
                            _isSpeaking.value = true
                        }
                    }

                    override fun onDone(utteranceId: String?) {
                        if (utteranceId?.startsWith("preview_") == true) {
                            _isSpeaking.value = false
                        }
                        utteranceId?.let { synthesisWaiters.remove(it)?.invoke(true) }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        if (utteranceId?.startsWith("preview_") == true) {
                            _isSpeaking.value = false
                        }
                        utteranceId?.let { synthesisWaiters.remove(it)?.invoke(false) }
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        if (utteranceId?.startsWith("preview_") == true) {
                            _isSpeaking.value = false
                        }
                        utteranceId?.let { synthesisWaiters.remove(it)?.invoke(false) }
                    }
                })
                refreshVoices()
            }
            _isReady.value = ok
            if (!readyDeferred.isCompleted) readyDeferred.complete(ok)
        }
    }

    fun refreshVoices() {
        val rawVoices: Set<Voice> = runCatching { tts?.voices ?: emptySet() }.getOrDefault(emptySet())
        val mapped = rawVoices
            .filter { v ->
                val lang = v.locale.language.lowercase()
                lang == "id" || lang == "in" || lang == "en"
            }
            .sortedWith(
                compareByDescending<Voice> { it.locale.language.lowercase() in setOf("id", "in") }
                    .thenBy { it.isNetworkConnectionRequired }
                    .thenBy { it.name }
            )
            .take(24)
            .map { v ->
                val langName = v.locale.displayLanguage.ifBlank { v.locale.toLanguageTag() }
                val tag = if (v.isNetworkConnectionRequired) "Online" else "Offline"
                val shortId = v.name.substringAfterLast("-").take(14)
                TtsVoiceOption(
                    name = v.name,
                    label = "$langName ($shortId · $tag)",
                    languageTag = v.locale.toLanguageTag(),
                    isOffline = !v.isNetworkConnectionRequired,
                )
            }
        _voices.value = mapped
    }

    fun applyVoiceConfig(voiceName: String?, pitch: Float, rate: Float) {
        val engine = tts ?: return
        engine.setPitch(pitch.coerceIn(0.5f, 2.0f))
        engine.setSpeechRate(rate.coerceIn(0.5f, 2.0f))
        if (!voiceName.isNullOrBlank()) {
            val match = runCatching { engine.voices?.firstOrNull { it.name == voiceName } }.getOrNull()
            if (match != null) {
                engine.voice = match
            }
        }
    }

    fun speakPreview(text: String, voiceName: String? = null, pitch: Float = 1.0f, rate: Float = 1.0f) {
        val engine = tts ?: return
        if (!_isReady.value) return
        applyVoiceConfig(voiceName, pitch, rate)
        val uid = "preview_${UUID.randomUUID()}"
        engine.speak(text.take(600), TextToSpeech.QUEUE_FLUSH, null, uid)
    }

    fun stopSpeaking() {
        tts?.stop()
        _isSpeaking.value = false
    }

    suspend fun synthesizeToWav(
        text: String,
        outputFile: File,
        voiceName: String? = null,
        pitch: Float = 1.0f,
        rate: Float = 1.0f,
    ): Boolean = withContext(Dispatchers.Main) {
        val ready = withTimeoutOrNull(4500L) { readyDeferred.await() } ?: false
        val engine = tts
        if (!ready || engine == null || text.isBlank()) {
            return@withContext false
        }
        outputFile.parentFile?.mkdirs()
        if (outputFile.exists()) outputFile.delete()

        applyVoiceConfig(voiceName, pitch, rate)
        val uid = "synth_${UUID.randomUUID()}"
        val params = Bundle()

        val result = withTimeoutOrNull(18_000L) {
            suspendCancellableCoroutine { cont ->
                synthesisWaiters[uid] = { ok ->
                    if (cont.isActive) cont.resume(ok)
                }
                val code = engine.synthesizeToFile(text.take(800), params, outputFile, uid)
                if (code != TextToSpeech.SUCCESS) {
                    synthesisWaiters.remove(uid)
                    if (cont.isActive) cont.resume(false)
                }
                cont.invokeOnCancellation { synthesisWaiters.remove(uid) }
            }
        } ?: false

        result && outputFile.exists() && outputFile.length() > 64L
    }

    fun readWavDurationMs(file: File): Long {
        if (!file.exists() || file.length() < 44L) return 0L
        return runCatching {
            RandomAccessFile(file, "r").use { raf ->
                val header = ByteArray(44)
                raf.readFully(header)
                val bb = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN)
                val channels = bb.getShort(22).toInt().coerceAtLeast(1)
                val sampleRate = bb.getInt(24).coerceAtLeast(8000)
                val bitsPerSample = bb.getShort(34).toInt().coerceAtLeast(8)
                val bytesPerSec = sampleRate * channels * (bitsPerSample / 8)
                if (bytesPerSec <= 0) 0L else ((file.length() - 44L) * 1000L) / bytesPerSec
            }
        }.getOrDefault(0L)
    }

    fun extractWaveformBars(file: File, barCount: Int = 40): List<Float> {
        if (!file.exists() || file.length() <= 64L) return List(barCount) { 0.12f }
        return runCatching {
            val bytes = file.readBytes()
            val dataStart = findWavDataOffset(bytes).coerceAtLeast(44)
            val totalSamples = (bytes.size - dataStart) / 2
            if (totalSamples <= 0) return List(barCount) { 0.15f }
            val step = (totalSamples / barCount).coerceAtLeast(1)
            val bars = MutableList(barCount) { 0.1f }
            for (b in 0 until barCount) {
                val startSample = b * step
                val endSample = minOf(totalSamples, startSample + step)
                var peak = 0
                var s = startSample
                while (s < endSample) {
                    val idx = dataStart + s * 2
                    if (idx + 1 < bytes.size) {
                        val sample = ((bytes[idx + 1].toInt() shl 8) or (bytes[idx].toInt() and 0xFF)).toShort().toInt()
                        val a = abs(sample)
                        if (a > peak) peak = a
                    }
                    s += maxOf(1, step / 32)
                }
                bars[b] = (peak / 32768f).coerceIn(0.08f, 1.0f)
            }
            bars
        }.getOrDefault(List(barCount) { 0.15f })
    }

    fun shutdown() {
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
    }

    companion object {
        fun findWavDataOffset(bytes: ByteArray): Int {
            var pos = 12
            while (pos + 8 <= bytes.size) {
                val id = String(bytes, pos, 4, Charsets.US_ASCII)
                val size = ByteBuffer.wrap(bytes, pos + 4, 4).order(ByteOrder.LITTLE_ENDIAN).int
                if (id == "data") return pos + 8
                pos += 8 + size.coerceAtLeast(0)
            }
            return 44
        }
    }
}
