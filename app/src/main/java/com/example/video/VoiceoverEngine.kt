package com.example.video

import android.content.Context
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.data.VoicePitch
import com.example.data.VoiceStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.math.min
import kotlin.math.roundToInt

private const val TAG = "VoiceoverEngine"
private const val TARGET_SAMPLE_RATE = 22050
private const val AAC_BIT_RATE = 64_000
private const val AAC_MIME = MediaFormat.MIMETYPE_AUDIO_AAC

data class SceneVoiceClip(
    val text: String,
    val startMs: Long,
    val maxDurationMs: Long
)

data class EncodedAudioPacket(
    val data: ByteArray,
    val ptsUs: Long,
    val flags: Int
)

data class EncodedAudioTrack(
    val format: MediaFormat,
    val packets: List<EncodedAudioPacket>
)

object VoiceoverEngine {
    private var previewTts: TextToSpeech? = null
    private var previewReady = false

    fun previewSpeak(
        context: Context,
        text: String,
        style: VoiceStyle,
        pitch: VoicePitch,
        onError: (String) -> Unit = {}
    ) {
        val clean = text.trim()
        if (clean.isEmpty()) {
            onError("اكتب نص التعليق الصوتي أولاً للاستماع.")
            return
        }
        val appCtx = context.applicationContext
        val existing = previewTts
        if (existing != null && previewReady) {
            existing.setSpeechRate(style.speechRate)
            existing.setPitch(pitch.pitchValue)
            existing.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "preview_${UUID.randomUUID()}")
            return
        }
        previewTts = TextToSpeech(appCtx) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val tts = previewTts ?: return@TextToSpeech
                configureArabicVoice(tts)
                tts.setSpeechRate(style.speechRate)
                tts.setPitch(pitch.pitchValue)
                previewReady = true
                tts.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "preview_${UUID.randomUUID()}")
            } else {
                previewReady = false
                onError("محرك النطق الصوتي غير متاح على هذا الجهاز.")
            }
        }
    }

    fun stopPreview() {
        runCatching { previewTts?.stop() }
    }

    /**
     * Synthesizes Arabic voiceover clips via device TextToSpeech (100% free & offline),
     * aligns them on the exact scene timeline, and encodes an AAC-LC track ready for MediaMuxer.
     * Returns null gracefully when TTS is unavailable or no clips contain text.
     */
    suspend fun buildAacVoiceoverTrack(
        context: Context,
        clips: List<SceneVoiceClip>,
        totalDurationMs: Long,
        style: VoiceStyle,
        pitch: VoicePitch,
        tempDir: File
    ): EncodedAudioTrack? = withContext(Dispatchers.Default) {
        val nonEmpty = clips.filter { it.text.isNotBlank() }
        if (nonEmpty.isEmpty() || totalDurationMs <= 0L) return@withContext null

        val tts = initTts(context.applicationContext) ?: run {
            Log.w(TAG, "TTS initialization failed; exporting video without voiceover.")
            return@withContext null
        }

        val tempFiles = mutableListOf<File>()
        try {
            configureArabicVoice(tts)
            tts.setSpeechRate(style.speechRate)
            tts.setPitch(pitch.pitchValue)

            val totalSamples = ((totalDurationMs * TARGET_SAMPLE_RATE) / 1000L).toInt().coerceAtLeast(1)
            val mixedPcm = ShortArray(totalSamples)
            var wroteAnyAudio = false

            for ((idx, clip) in nonEmpty.withIndex()) {
                val wavFile = File(tempDir, "tts_${System.currentTimeMillis()}_$idx.wav")
                tempFiles.add(wavFile)

                val ok = synthesizeToWav(tts, clip.text.trim(), wavFile)
                if (!ok || !wavFile.exists() || wavFile.length() <= 44L) continue

                val wavData = readWavMonoPcm16(wavFile, TARGET_SAMPLE_RATE) ?: continue
                if (wavData.isEmpty()) continue

                val startSample = ((clip.startMs * TARGET_SAMPLE_RATE) / 1000L).toInt().coerceIn(0, totalSamples - 1)
                val maxEnd = (((clip.startMs + clip.maxDurationMs) * TARGET_SAMPLE_RATE) / 1000L)
                    .toInt()
                    .coerceIn(startSample, totalSamples)
                val available = (maxEnd - startSample).coerceAtLeast(0)
                val count = min(wavData.size, available)
                val fadeSamples = min(TARGET_SAMPLE_RATE / 40, count / 4) // gentle 25ms anti-click fade

                for (i in 0 until count) {
                    var sample = wavData[i].toInt()
                    if (fadeSamples > 0) {
                        if (i < fadeSamples) {
                            sample = (sample * i) / fadeSamples
                        } else if (i >= count - fadeSamples) {
                            sample = (sample * (count - 1 - i)) / fadeSamples
                        }
                    }
                    val sum = mixedPcm[startSample + i].toInt() + sample
                    mixedPcm[startSample + i] = sum.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                if (count > 0) wroteAnyAudio = true
            }

            if (!wroteAnyAudio) return@withContext null
            encodePcm16ToAac(mixedPcm, TARGET_SAMPLE_RATE)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to build AAC voiceover track", e)
            null
        } finally {
            runCatching { tts.stop() }
            runCatching { tts.shutdown() }
            tempFiles.forEach { runCatching { if (it.exists()) it.delete() } }
        }
    }

    private suspend fun initTts(appContext: Context): TextToSpeech? = withTimeoutOrNull(5_000L) {
        suspendCancellableCoroutine { cont ->
            var holder: TextToSpeech? = null
            holder = TextToSpeech(appContext) { status ->
                if (cont.isActive) {
                    if (status == TextToSpeech.SUCCESS) {
                        cont.resume(holder)
                    } else {
                        runCatching { holder?.shutdown() }
                        cont.resume(null)
                    }
                } else {
                    runCatching { holder?.shutdown() }
                }
            }
            cont.invokeOnCancellation {
                runCatching { holder?.shutdown() }
            }
        }
    }

    private fun configureArabicVoice(tts: TextToSpeech) {
        val arabicCandidates = listOf(
            Locale.forLanguageTag("ar-SA"),
            Locale.forLanguageTag("ar-EG"),
            Locale.forLanguageTag("ar")
        )
        for (locale in arabicCandidates) {
            val result = runCatching { tts.setLanguage(locale) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
            if (result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED) {
                return
            }
        }
        runCatching { tts.language = Locale.getDefault() }
    }

    private suspend fun synthesizeToWav(tts: TextToSpeech, text: String, outFile: File): Boolean {
        val utteranceId = "utt_${UUID.randomUUID()}"
        val result = withTimeoutOrNull(12_000L) {
            suspendCancellableCoroutine<Boolean> { cont ->
                tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(id: String?) {}
                    override fun onDone(id: String?) {
                        if (id == utteranceId && cont.isActive) cont.resume(true)
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(id: String?) {
                        if (id == utteranceId && cont.isActive) cont.resume(false)
                    }
                    override fun onError(id: String?, errorCode: Int) {
                        if (id == utteranceId && cont.isActive) cont.resume(false)
                    }
                })
                val params = Bundle()
                val code = tts.synthesizeToFile(text, params, outFile, utteranceId)
                if (code != TextToSpeech.SUCCESS && cont.isActive) {
                    cont.resume(false)
                }
            }
        }
        return result == true
    }

    private fun readWavMonoPcm16(wavFile: File, targetRate: Int): ShortArray? {
        val bytes = runCatching { wavFile.readBytes() }.getOrNull() ?: return null
        if (bytes.size < 44) return null
        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)

        if (String(bytes, 0, 4) != "RIFF" || String(bytes, 8, 4) != "WAVE") return null

        var offset = 12
        var channels = 1
        var sampleRate = targetRate
        var bitsPerSample = 16
        var dataStart = -1
        var dataSize = 0

        while (offset + 8 <= bytes.size) {
            val chunkId = String(bytes, offset, 4)
            val chunkSize = buf.getInt(offset + 4).coerceAtLeast(0)
            val payloadStart = offset + 8
            if (chunkId == "fmt " && payloadStart + 16 <= bytes.size) {
                channels = buf.getShort(payloadStart + 2).toInt().coerceAtLeast(1)
                sampleRate = buf.getInt(payloadStart + 4).coerceAtLeast(8000)
                bitsPerSample = buf.getShort(payloadStart + 14).toInt()
            } else if (chunkId == "data") {
                dataStart = payloadStart
                dataSize = min(chunkSize, bytes.size - payloadStart)
                break
            }
            offset = payloadStart + chunkSize + (chunkSize and 1)
        }

        if (dataStart < 0 || dataSize <= 0 || bitsPerSample != 16) return null
        val frameBytes = channels * 2
        val totalFrames = dataSize / frameBytes
        if (totalFrames <= 0) return null

        val mono = ShortArray(totalFrames) { i ->
            val pos = dataStart + i * frameBytes
            var sum = 0
            for (ch in 0 until channels) {
                sum += buf.getShort(pos + ch * 2).toInt()
            }
            (sum / channels).toShort()
        }

        if (sampleRate == targetRate) return mono

        // Linear resample to target sample rate
        val outLen = ((mono.size.toLong() * targetRate) / sampleRate).toInt().coerceAtLeast(1)
        val ratio = mono.size.toDouble() / outLen.toDouble()
        return ShortArray(outLen) { i ->
            val srcPos = i * ratio
            val idx0 = srcPos.toInt().coerceIn(0, mono.lastIndex)
            val idx1 = (idx0 + 1).coerceIn(0, mono.lastIndex)
            val frac = srcPos - idx0
            (mono[idx0] * (1.0 - frac) + mono[idx1] * frac).roundToInt().toShort()
        }
    }

    private fun encodePcm16ToAac(pcm: ShortArray, sampleRate: Int): EncodedAudioTrack? {
        val format = MediaFormat.createAudioFormat(AAC_MIME, sampleRate, 1).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, AAC_BIT_RATE)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16_384)
        }
        val codec = MediaCodec.createEncoderByType(AAC_MIME)
        val packets = mutableListOf<EncodedAudioPacket>()
        var outputFormat: MediaFormat? = null

        try {
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            codec.start()

            val info = MediaCodec.BufferInfo()
            var sampleCursor = 0
            var inputDone = false
            val chunkSamples = 1024

            fun drain(endOfStream: Boolean) {
                while (true) {
                    val outIdx = codec.dequeueOutputBuffer(info, if (endOfStream) 8_000L else 0L)
                    when {
                        outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            if (!endOfStream) break
                        }
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            outputFormat = codec.outputFormat
                        }
                        outIdx >= 0 -> {
                            val outBuf = codec.getOutputBuffer(outIdx)
                            if (outBuf != null && info.size > 0 &&
                                (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0
                            ) {
                                val data = ByteArray(info.size)
                                outBuf.position(info.offset)
                                outBuf.limit(info.offset + info.size)
                                outBuf.get(data)
                                packets.add(EncodedAudioPacket(data = data, ptsUs = info.presentationTimeUs, flags = info.flags))
                            }
                            codec.releaseOutputBuffer(outIdx, false)
                            if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                        }
                    }
                }
            }

            while (!inputDone) {
                val inIdx = codec.dequeueInputBuffer(8_000L)
                if (inIdx >= 0) {
                    val inBuf = codec.getInputBuffer(inIdx)
                    if (sampleCursor >= pcm.size) {
                        val ptsUs = (sampleCursor.toLong() * 1_000_000L) / sampleRate
                        codec.queueInputBuffer(inIdx, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        inputDone = true
                    } else if (inBuf != null) {
                        inBuf.clear()
                        val remaining = pcm.size - sampleCursor
                        val maxSamplesByBuf = inBuf.remaining() / 2
                        val count = minOf(chunkSamples, remaining, maxSamplesByBuf)
                        val ptsUs = (sampleCursor.toLong() * 1_000_000L) / sampleRate
                        inBuf.order(ByteOrder.LITTLE_ENDIAN)
                        for (i in 0 until count) {
                            inBuf.putShort(pcm[sampleCursor + i])
                        }
                        codec.queueInputBuffer(inIdx, 0, count * 2, ptsUs, 0)
                        sampleCursor += count
                    }
                }
                drain(endOfStream = false)
            }

            drain(endOfStream = true)

            val finalFormat = outputFormat ?: return null
            if (packets.isEmpty()) return null
            return EncodedAudioTrack(format = finalFormat, packets = packets)
        } finally {
            runCatching { codec.stop() }
            runCatching { codec.release() }
        }
    }
}
