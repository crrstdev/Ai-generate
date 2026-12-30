package com.example.media

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import com.example.data.local.SceneEntity
import com.example.data.model.BgmPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh

object ProceduralBgmGenerator {

    private const val TARGET_SAMPLE_RATE = 44100

    data class WavPcm(val sampleRate: Int, val channels: Int, val samples: ShortArray)

    suspend fun mixTimelineAudio(
        context: Context,
        scenes: List<SceneEntity>,
        bgmPreset: BgmPreset,
        customBgmUri: String?,
        narrationVolume: Float,
        bgmVolume: Float,
        outputWav: File,
    ): File = withContext(Dispatchers.IO) {
        val totalDurationMs = scenes.sumOf { it.durationMs }.coerceAtLeast(1000L)
        val totalSamples = ((totalDurationMs / 1000.0) * TARGET_SAMPLE_RATE).toInt().coerceAtLeast(TARGET_SAMPLE_RATE)
        val mixFloat = FloatArray(totalSamples)

        // 1. Place each scene narration WAV at its exact timeline offset
        var cursorSamples = 0
        for (scene in scenes) {
            val sceneSamplesCount = ((scene.durationMs / 1000.0) * TARGET_SAMPLE_RATE).toInt()
            val audioFile = scene.audioPath?.let { File(it) }?.takeIf { it.exists() && it.length() > 44L }
            if (audioFile != null && narrationVolume > 0.01f) {
                val wav = readWavResampled(audioFile, TARGET_SAMPLE_RATE)
                if (wav != null) {
                    val limit = minOf(wav.size, sceneSamplesCount, totalSamples - cursorSamples)
                    for (i in 0 until limit) {
                        mixFloat[cursorSamples + i] += wav[i] * narrationVolume
                    }
                }
            }
            cursorSamples += sceneSamplesCount
        }

        // 2. Layer background music (custom audio or built-in offline procedural synth)
        if (bgmVolume > 0.01f && bgmPreset != BgmPreset.NONE) {
            val bgmSamples: FloatArray? = if (bgmPreset == BgmPreset.CUSTOM_FILE && !customBgmUri.isNullOrBlank()) {
                decodeAudioUriToFloatMono(context, Uri.parse(customBgmUri), TARGET_SAMPLE_RATE, totalSamples)
            } else {
                synthesizePresetLoop(bgmPreset, TARGET_SAMPLE_RATE)
            }

            if (bgmSamples != null && bgmSamples.isNotEmpty()) {
                val fadeOutStart = (totalSamples - TARGET_SAMPLE_RATE).coerceAtLeast(0)
                for (i in 0 until totalSamples) {
                    val bgmSample = bgmSamples[i % bgmSamples.size]
                    val fade = if (i >= fadeOutStart) {
                        1f - ((i - fadeOutStart).toFloat() / TARGET_SAMPLE_RATE.toFloat()).coerceIn(0f, 1f)
                    } else 1f
                    mixFloat[i] += bgmSample * bgmVolume * fade
                }
            }
        }

        // 3. Soft limiter & write standard 16-bit 44.1kHz mono WAV
        val outShorts = ShortArray(totalSamples)
        for (i in 0 until totalSamples) {
            val limited = tanh(mixFloat[i].toDouble()).toFloat()
            outShorts[i] = (limited * 32000f).roundToInt().coerceIn(-32767, 32767).toShort()
        }

        writeMonoWav(outputWav, TARGET_SAMPLE_RATE, outShorts)
        outputWav
    }

    fun synthesizePresetLoop(preset: BgmPreset, sampleRate: Int = TARGET_SAMPLE_RATE): FloatArray {
        val durationSec = 8
        val count = durationSec * sampleRate
        val out = FloatArray(count)
        if (preset == BgmPreset.NONE || preset == BgmPreset.CUSTOM_FILE) return out

        val chords: List<DoubleArray> = when (preset) {
            BgmPreset.CYBER_PULSE -> listOf(
                doubleArrayOf(110.0, 164.81, 220.0, 261.63),
                doubleArrayOf(98.0, 146.83, 196.0, 246.94),
                doubleArrayOf(87.31, 130.81, 174.61, 220.0),
                doubleArrayOf(130.81, 196.0, 261.63, 329.63),
            )
            BgmPreset.NEWS_TENSION -> listOf(
                doubleArrayOf(146.83, 220.0, 293.66, 349.23),
                doubleArrayOf(146.83, 220.0, 293.66, 329.63),
                doubleArrayOf(130.81, 196.0, 261.63, 311.13),
                doubleArrayOf(116.54, 174.61, 233.08, 293.66),
            )
            BgmPreset.CINEMATIC_AMBIENT -> listOf(
                doubleArrayOf(130.81, 196.0, 246.94, 329.63),
                doubleArrayOf(110.0, 164.81, 220.0, 293.66),
                doubleArrayOf(87.31, 130.81, 174.61, 261.63),
                doubleArrayOf(98.0, 146.83, 196.0, 293.66),
            )
            BgmPreset.VIRAL_BEAT -> listOf(
                doubleArrayOf(146.83, 220.0, 261.63, 329.63),
                doubleArrayOf(174.61, 261.63, 329.63, 392.0),
                doubleArrayOf(130.81, 196.0, 246.94, 329.63),
                doubleArrayOf(196.0, 246.94, 293.66, 392.0),
            )
            BgmPreset.DARK_HORROR -> listOf(
                doubleArrayOf(65.41, 98.0, 138.59, 196.0),
                doubleArrayOf(61.74, 92.50, 130.81, 185.0),
                doubleArrayOf(55.0, 82.41, 116.54, 164.81),
                doubleArrayOf(58.27, 87.31, 123.47, 174.61),
            )
            else -> listOf(doubleArrayOf(110.0, 220.0))
        }

        val samplesPerChord = count / chords.size
        val pulseHz = when (preset) {
            BgmPreset.VIRAL_BEAT -> 2.0
            BgmPreset.CYBER_PULSE -> 2.0
            BgmPreset.NEWS_TENSION -> 4.0
            BgmPreset.DARK_HORROR -> 0.5
            else -> 1.0
        }

        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val chordIdx = (i / samplesPerChord).coerceIn(0, chords.lastIndex)
            val chord = chords[chordIdx]
            val localPos = (i % samplesPerChord).toDouble() / samplesPerChord

            // Smooth cross-envelope inside each chord bar
            val chordEnv = sin(PI * localPos).coerceAtLeast(0.15)

            var pad = 0.0
            for ((idx, freq) in chord.withIndex()) {
                val detune = 1.0 + (idx - 1.5) * 0.0025
                pad += sin(2.0 * PI * freq * detune * t) * (0.24 / (idx + 1))
            }

            // Rhythmic pulse / kick-bass accent
            val beatPhase = (t * pulseHz) % 1.0
            val pulseEnv = exp(-beatPhase * 6.5)
            val bassFreq = chord[0] * 0.5
            val pulse = sin(2.0 * PI * bassFreq * t) * pulseEnv * when (preset) {
                BgmPreset.VIRAL_BEAT, BgmPreset.CYBER_PULSE -> 0.34
                BgmPreset.NEWS_TENSION -> 0.25
                BgmPreset.DARK_HORROR -> 0.22
                else -> 0.14
            }

            // Subtle shimmer arpeggio for high-energy presets
            val arp = if (preset == BgmPreset.CYBER_PULSE || preset == BgmPreset.VIRAL_BEAT) {
                val arpNote = chord[((t * 4.0).toInt()) % chord.size] * 2.0
                val arpEnv = exp(-((t * 4.0) % 1.0) * 8.0)
                sin(2.0 * PI * arpNote * t) * arpEnv * 0.10
            } else 0.0

            out[i] = ((pad * chordEnv + pulse + arp) * 0.65).toFloat()
        }
        return out
    }

    private fun readWavResampled(file: File, targetRate: Int): FloatArray? {
        return runCatching {
            val bytes = file.readBytes()
            if (bytes.size < 44) return null
            val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            val channels = bb.getShort(22).toInt().coerceIn(1, 2)
            val srcRate = bb.getInt(24).coerceIn(8000, 96000)
            val bits = bb.getShort(34).toInt().coerceAtLeast(16)
            val dataOffset = TtsVoiceEngine.findWavDataOffset(bytes)
            val bytesPerFrame = channels * (bits / 8)
            val frameCount = ((bytes.size - dataOffset) / bytesPerFrame).coerceAtLeast(0)
            if (frameCount == 0) return null

            val mono = FloatArray(frameCount)
            for (f in 0 until frameCount) {
                var sum = 0f
                for (c in 0 until channels) {
                    val idx = dataOffset + f * bytesPerFrame + c * 2
                    if (idx + 1 < bytes.size) {
                        val s = ((bytes[idx + 1].toInt() shl 8) or (bytes[idx].toInt() and 0xFF)).toShort()
                        sum += s / 32768f
                    }
                }
                mono[f] = sum / channels
            }

            if (srcRate == targetRate) return mono
            val ratio = srcRate.toDouble() / targetRate.toDouble()
            val outLen = (frameCount / ratio).toInt().coerceAtLeast(1)
            FloatArray(outLen) { i ->
                val srcPos = i * ratio
                val idx0 = srcPos.toInt().coerceIn(0, frameCount - 1)
                val idx1 = (idx0 + 1).coerceIn(0, frameCount - 1)
                val frac = (srcPos - idx0).toFloat()
                mono[idx0] * (1f - frac) + mono[idx1] * frac
            }
        }.getOrNull()
    }

    private fun decodeAudioUriToFloatMono(
        context: Context,
        uri: Uri,
        targetRate: Int,
        maxSamples: Int,
    ): FloatArray? {
        return runCatching {
            val extractor = MediaExtractor()
            extractor.setDataSource(context, uri, null)
            var audioTrackIndex = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i)
                val mime = f.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    format = f
                    break
                }
            }
            if (audioTrackIndex == -1 || format == null) {
                extractor.release()
                return null
            }
            extractor.selectTrack(audioTrackIndex)
            val mime = format.getString(MediaFormat.KEY_MIME)!!
            val srcRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            val channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
            val codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val decoded = ArrayList<Float>(minOf(maxSamples, targetRate * 30))
            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            val step = srcRate.toDouble() / targetRate.toDouble()
            var accum = 0.0

            while (!outputDone && decoded.size < maxSamples) {
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(10_000)
                    if (inIdx >= 0) {
                        val buf = codec.getInputBuffer(inIdx)!!
                        val sampleSize = extractor.readSampleData(buf, 0)
                        if (sampleSize < 0) {
                            codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            codec.queueInputBuffer(inIdx, 0, sampleSize, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }
                val outIdx = codec.dequeueOutputBuffer(info, 10_000)
                if (outIdx >= 0) {
                    val outBuf = codec.getOutputBuffer(outIdx)
                    if (outBuf != null && info.size > 0) {
                        outBuf.position(info.offset)
                        outBuf.limit(info.offset + info.size)
                        val shortBuf = outBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                        val frameCount = shortBuf.remaining() / channels
                        for (f in 0 until frameCount) {
                            var sum = 0f
                            for (c in 0 until channels) {
                                sum += shortBuf.get(f * channels + c) / 32768f
                            }
                            accum += 1.0
                            if (accum >= step) {
                                accum -= step
                                decoded.add(sum / channels)
                                if (decoded.size >= maxSamples) break
                            }
                        }
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        outputDone = true
                    }
                }
            }
            codec.stop()
            codec.release()
            extractor.release()
            decoded.toFloatArray()
        }.getOrNull()
    }

    fun writeMonoWav(file: File, sampleRate: Int, samples: ShortArray) {
        file.parentFile?.mkdirs()
        val dataSize = samples.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + dataSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16)
            putShort(1) // PCM
            putShort(1) // Mono
            putInt(sampleRate)
            putInt(sampleRate * 2)
            putShort(2)
            putShort(16)
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }.array()

        val pcmBytes = ByteArray(dataSize)
        val pcmBuf = ByteBuffer.wrap(pcmBytes).order(ByteOrder.LITTLE_ENDIAN)
        for (s in samples) pcmBuf.putShort(s)

        FileOutputStream(file).use { fos ->
            fos.write(header)
            fos.write(pcmBytes)
        }
    }
}
