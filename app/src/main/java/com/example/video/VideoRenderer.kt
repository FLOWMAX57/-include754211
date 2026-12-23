package com.example.video

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.media.MediaFormat
import android.media.MediaMuxer
import android.os.Build
import android.os.SystemClock
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.MediaStorageHelper
import com.example.data.SceneMotion
import com.example.data.SceneTransition
import com.example.data.StudioAspectRatio
import com.example.data.VideoFilter
import com.example.data.VideoQuality
import com.example.data.VideoScene
import com.example.data.VoicePitch
import com.example.data.VoiceStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.util.UUID
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

data class VideoRenderResult(
    val videoFile: File,
    val thumbnailFile: File,
    val durationMs: Long,
    val width: Int,
    val height: Int
)

private data class CaptionOverlay(
    val bitmap: Bitmap,
    val topY: Float
)

object VideoRenderer {
    private const val MIME_TYPE = MediaFormat.MIMETYPE_VIDEO_AVC
    private const val I_FRAME_INTERVAL = 1
    private const val TRANSITION_SEC = 0.50f
    private const val BLEED_SCALE = 1.16f

    suspend fun renderVideo(
        context: Context,
        scenes: List<VideoScene>,
        aspectRatio: StudioAspectRatio,
        transition: SceneTransition,
        filter: VideoFilter,
        quality: VideoQuality = VideoQuality.BALANCED,
        enableVoiceover: Boolean = false,
        voiceStyle: VoiceStyle = VoiceStyle.NORMAL,
        voicePitch: VoicePitch = VoicePitch.NORMAL,
        onProgress: (Float, String) -> Unit
    ): VideoRenderResult = withContext(Dispatchers.Default) {
        val validScenes = scenes.filter { !it.imagePath.isNullOrBlank() && File(it.imagePath).exists() }
        require(validScenes.isNotEmpty()) { "أضف صورة واحدة على الأقل لتصدير الفيديو." }

        val fps = quality.fps
        val (width, height) = targetSizeFor(aspectRatio, quality)
        val outDir = MediaStorageHelper.getCreationsDir(context)
        val unique = "${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val outputFile = File(outDir, "video_$unique.mp4")
        val thumbFile = File(outDir, "thumb_$unique.jpg")

        onProgress(0.04f, "جاري تجهيز الصور والمشاهد بسرعة...")

        // Decode & crop scene bitmaps in parallel at exact bleed resolution (far faster than 2x decode).
        val decodeTarget = (max(width, height) * BLEED_SCALE).toInt().coerceAtLeast(512)
        val loadedBitmaps = coroutineScope {
            validScenes.map { scene ->
                async(Dispatchers.Default) {
                    val path = requireNotNull(scene.imagePath)
                    val raw = MediaStorageHelper.decodeFileScaled(path, decodeTarget)
                        ?: error("تعذر قراءة إحدى صور المشاهد.")
                    fitCenterCropBitmap(raw, width, height, bleedScale = BLEED_SCALE)
                }
            }.awaitAll()
        }

        val sceneFrameCounts = IntArray(validScenes.size) { i ->
            (validScenes[i].durationSec * fps).toInt().coerceAtLeast(fps)
        }
        val totalFrames = sceneFrameCounts.sum()
        val totalDurationMs = (totalFrames.toLong() * 1000L) / fps
        val transitionFrames = if (transition == SceneTransition.CUT) 0 else (TRANSITION_SEC * fps).toInt()

        // Optional free offline Arabic voiceover via Android TextToSpeech -> AAC track.
        val audioTrack: EncodedAudioTrack? = if (enableVoiceover) {
            val clips = buildList {
                var elapsedMs = 0L
                for (i in validScenes.indices) {
                    val sceneDurationMs = (sceneFrameCounts[i].toLong() * 1000L) / fps
                    val spokenText = validScenes[i].voiceover.trim().ifBlank { validScenes[i].caption.trim() }
                    if (spokenText.isNotEmpty()) {
                        add(SceneVoiceClip(text = spokenText, startMs = elapsedMs + 80L, maxDurationMs = (sceneDurationMs - 100L).coerceAtLeast(500L)))
                    }
                    elapsedMs += sceneDurationMs
                }
            }
            if (clips.isNotEmpty()) {
                onProgress(0.07f, "جاري إنشاء التعليق الصوتي العربي...")
                VoiceoverEngine.buildAacVoiceoverTrack(
                    context = context,
                    clips = clips,
                    totalDurationMs = totalDurationMs,
                    style = voiceStyle,
                    pitch = voicePitch,
                    tempDir = context.cacheDir
                )
            } else null
        } else null
        val font = runCatching { ResourcesCompat.getFont(context, R.font.cairo) }.getOrNull()
            ?: Typeface.DEFAULT_BOLD
        val colorFilter = buildColorFilter(filter)

        // Pre-render each scene's Arabic caption + bottom scrim ONCE instead of running StaticLayout every frame.
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = (min(width, height) * 0.056f).coerceIn(24f, 44f)
            typeface = font
            setShadowLayer(8f, 0f, 3f, Color.argb(210, 0, 0, 0))
        }
        val captionOverlays = Array<CaptionOverlay?>(validScenes.size) { i ->
            val scene = validScenes[i]
            val caption = scene.caption.trim()
            if (caption.isEmpty() || scene.isDesignedSlide) null else buildCaptionOverlay(caption, width, height, textPaint)
        }

        val encoderInfo = findAvcEncoderAndColorFormat()
            ?: error("لم يتم العثور على مرمّز فيديو H.264 مدعوم على هذا الجهاز.")
        val (codecName, colorFormat, isSemiPlanar) = encoderInfo

        val format = MediaFormat.createVideoFormat(MIME_TYPE, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, colorFormat)
            setInteger(MediaFormat.KEY_BIT_RATE, quality.bitrate)
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, I_FRAME_INTERVAL)
        }

        val codec = MediaCodec.createByCodecName(codecName)
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        var trackIndex = -1
        var audioTrackIndex = -1
        var audioPacketCursor = 0
        val bufferInfo = MediaCodec.BufferInfo()
        val audioBufferInfo = MediaCodec.BufferInfo()

        val frameBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(frameBitmap)
        val argbPixels = IntArray(width * height)
        val yuvBytes = ByteArray(width * height * 3 / 2)
        val dstRect = RectF()
        val workerCount = Runtime.getRuntime().availableProcessors().coerceIn(2, 4)

        val drawPaint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
            this.colorFilter = colorFilter
        }
        val overlayPaint = Paint(Paint.FILTER_BITMAP_FLAG)
        val progressBgPaint = Paint().apply { color = Color.argb(90, 255, 255, 255) }
        val progressFgPaint = Paint().apply { color = Color.rgb(255, 138, 61) }

        val sceneBaseScales = FloatArray(loadedBitmaps.size) { i ->
            val b = loadedBitmaps[i]
            max(width.toFloat() / b.width, height.toFloat() / b.height)
        }

        var thumbnailSaved = false
        val startMs = SystemClock.elapsedRealtime()
        try {
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            codec.start()
            val activeMuxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            muxer = activeMuxer

            fun flushAudioUpTo(maxPtsUs: Long) {
                if (!muxerStarted || audioTrack == null || audioTrackIndex < 0) return
                val packets = audioTrack.packets
                while (audioPacketCursor < packets.size) {
                    val pkt = packets[audioPacketCursor]
                    if (pkt.ptsUs > maxPtsUs) break
                    val buf = ByteBuffer.wrap(pkt.data)
                    audioBufferInfo.set(0, pkt.data.size, pkt.ptsUs, pkt.flags)
                    activeMuxer.writeSampleData(audioTrackIndex, buf, audioBufferInfo)
                    audioPacketCursor++
                }
            }

            fun drainEncoder(endOfStream: Boolean) {
                if (endOfStream) {
                    codec.signalEndOfInputStream()
                }
                while (true) {
                    val outIndex = codec.dequeueOutputBuffer(bufferInfo, if (endOfStream) 8_000L else 0L)
                    when {
                        outIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            if (!endOfStream) break
                        }
                        outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (muxerStarted) error("تغيّر تنسيق الفيديو أثناء التصدير")
                            trackIndex = activeMuxer.addTrack(codec.outputFormat)
                            if (audioTrack != null) {
                                audioTrackIndex = activeMuxer.addTrack(audioTrack.format)
                            }
                            activeMuxer.start()
                            muxerStarted = true
                        }
                        outIndex >= 0 -> {
                            val encoded = codec.getOutputBuffer(outIndex)
                            if (encoded != null) {
                                if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                                    bufferInfo.size = 0
                                }
                                if (bufferInfo.size != 0 && muxerStarted) {
                                    encoded.position(bufferInfo.offset)
                                    encoded.limit(bufferInfo.offset + bufferInfo.size)
                                    activeMuxer.writeSampleData(trackIndex, encoded, bufferInfo)
                                    flushAudioUpTo(bufferInfo.presentationTimeUs)
                                }
                            }
                            codec.releaseOutputBuffer(outIndex, false)
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                break
                            }
                        }
                    }
                }
            }

            var globalFrame = 0
            val progressStep = max(2, fps / 4)

            for (sceneIdx in validScenes.indices) {
                val scene = validScenes[sceneIdx]
                val bmp = loadedBitmaps[sceneIdx]
                val baseScale = sceneBaseScales[sceneIdx]
                val framesInScene = sceneFrameCounts[sceneIdx]
                val prevBmp = if (sceneIdx > 0) loadedBitmaps[sceneIdx - 1] else null
                val prevBaseScale = if (sceneIdx > 0) sceneBaseScales[sceneIdx - 1] else 1f
                val prevMotion = if (sceneIdx > 0) validScenes[sceneIdx - 1].motion else SceneMotion.STATIC
                val captionOverlay = captionOverlays[sceneIdx]

                for (f in 0 until framesInScene) {
                    currentCoroutineContext().ensureActive()
                    val t = if (framesInScene <= 1) 0f else f.toFloat() / (framesInScene - 1).toFloat()

                    val inTransition = prevBmp != null && transitionFrames > 0 && f < transitionFrames
                    if (inTransition) {
                        canvas.drawColor(Color.BLACK)
                        val tr = (f.toFloat() / transitionFrames.toFloat()).coerceIn(0f, 1f)
                        val eased = tr * tr * (3f - 2f * tr)
                        when (transition) {
                            SceneTransition.CROSSFADE -> {
                                drawPaint.alpha = 255
                                drawTransformedBitmap(canvas, prevBmp, prevBaseScale, 1f, prevMotion, width, height, drawPaint, dstRect)
                                drawPaint.alpha = (eased * 255).toInt()
                                drawTransformedBitmap(canvas, bmp, baseScale, t, scene.motion, width, height, drawPaint, dstRect)
                                drawPaint.alpha = 255
                            }
                            SceneTransition.SLIDE -> {
                                canvas.save()
                                canvas.translate(width * eased, 0f)
                                drawTransformedBitmap(canvas, prevBmp, prevBaseScale, 1f, prevMotion, width, height, drawPaint, dstRect)
                                canvas.restore()

                                canvas.save()
                                canvas.translate(-width * (1f - eased), 0f)
                                drawTransformedBitmap(canvas, bmp, baseScale, t, scene.motion, width, height, drawPaint, dstRect)
                                canvas.restore()
                            }
                            SceneTransition.ZOOM_FADE -> {
                                drawPaint.alpha = ((1f - eased) * 255).toInt()
                                canvas.save()
                                val zoomOut = 1f + eased * 0.14f
                                canvas.scale(zoomOut, zoomOut, width / 2f, height / 2f)
                                drawTransformedBitmap(canvas, prevBmp, prevBaseScale, 1f, prevMotion, width, height, drawPaint, dstRect)
                                canvas.restore()

                                drawPaint.alpha = (eased * 255).toInt()
                                canvas.save()
                                val zoomIn = 0.92f + eased * 0.08f
                                canvas.scale(zoomIn, zoomIn, width / 2f, height / 2f)
                                drawTransformedBitmap(canvas, bmp, baseScale, t, scene.motion, width, height, drawPaint, dstRect)
                                canvas.restore()
                                drawPaint.alpha = 255
                            }
                            SceneTransition.CUT -> {
                                drawTransformedBitmap(canvas, bmp, baseScale, t, scene.motion, width, height, drawPaint, dstRect)
                            }
                        }
                    } else {
                        drawPaint.alpha = 255
                        drawTransformedBitmap(canvas, bmp, baseScale, t, scene.motion, width, height, drawPaint, dstRect)
                    }

                    // Blit pre-rendered Arabic caption + scrim overlay (fast GPU/Skia bitmap copy).
                    if (captionOverlay != null) {
                        overlayPaint.alpha = computeCaptionAlpha(f, framesInScene, fps)
                        canvas.drawBitmap(captionOverlay.bitmap, 0f, captionOverlay.topY, overlayPaint)
                    }

                    // Thin bottom progress indicator bar
                    val overallProgress = (globalFrame + 1).toFloat() / totalFrames.toFloat()
                    canvas.drawRect(0f, height - 6f, width.toFloat(), height.toFloat(), progressBgPaint)
                    canvas.drawRect(width * (1f - overallProgress), height - 6f, width.toFloat(), height.toFloat(), progressFgPaint)

                    // Save thumbnail once from a crisp early frame
                    if (!thumbnailSaved && f == min(4, framesInScene - 1)) {
                        withContext(Dispatchers.IO) {
                            FileOutputStream(thumbFile).use { out ->
                                frameBitmap.compress(Bitmap.CompressFormat.JPEG, 86, out)
                            }
                        }
                        thumbnailSaved = true
                    }

                    // Parallel 2x2 block ARGB -> YUV420 conversion
                    frameBitmap.getPixels(argbPixels, 0, width, 0, 0, width, height)
                    encodeArgbToYuv420Parallel(argbPixels, yuvBytes, width, height, isSemiPlanar, workerCount)

                    var queued = false
                    while (!queued) {
                        val inIndex = codec.dequeueInputBuffer(5_000L)
                        if (inIndex >= 0) {
                            val inputBuf = codec.getInputBuffer(inIndex)
                            if (inputBuf != null) {
                                inputBuf.clear()
                                inputBuf.put(yuvBytes)
                                val ptsUs = globalFrame.toLong() * 1_000_000L / fps
                                codec.queueInputBuffer(inIndex, 0, yuvBytes.size, ptsUs, 0)
                            }
                            queued = true
                        } else {
                            drainEncoder(endOfStream = false)
                        }
                    }

                    drainEncoder(endOfStream = false)
                    globalFrame++

                    if (globalFrame % progressStep == 0 || globalFrame == totalFrames) {
                        val p = 0.06f + 0.90f * (globalFrame.toFloat() / totalFrames.toFloat())
                        val elapsedSec = max(0.2f, (SystemClock.elapsedRealtime() - startMs) / 1000f)
                        val remainingFrames = (totalFrames - globalFrame).coerceAtLeast(0)
                        val etaSec = ((elapsedSec / globalFrame) * remainingFrames).toInt()
                        val etaLabel = if (etaSec > 0 && globalFrame < totalFrames) " • متبقي ~${etaSec}ث" else ""
                        onProgress(p.coerceIn(0f, 0.97f), "إطار $globalFrame / $totalFrames$etaLabel")
                    }
                }
            }

            // Signal EOS via ByteBuffer queue
            var eosSent = false
            while (!eosSent) {
                val inIndex = codec.dequeueInputBuffer(5_000L)
                if (inIndex >= 0) {
                    val ptsUs = totalFrames.toLong() * 1_000_000L / fps
                    codec.queueInputBuffer(inIndex, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                    eosSent = true
                } else {
                    drainEncoder(endOfStream = false)
                }
            }

            // Final drain
            while (true) {
                val outIndex = codec.dequeueOutputBuffer(bufferInfo, 8_000L)
                if (outIndex == MediaCodec.INFO_TRY_AGAIN_LATER) {
                    break
                } else if (outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    if (!muxerStarted) {
                        trackIndex = activeMuxer.addTrack(codec.outputFormat)
                        if (audioTrack != null) {
                            audioTrackIndex = activeMuxer.addTrack(audioTrack.format)
                        }
                        activeMuxer.start()
                        muxerStarted = true
                    }
                } else if (outIndex >= 0) {
                    val encoded = codec.getOutputBuffer(outIndex)
                    if (encoded != null && bufferInfo.size != 0 && muxerStarted &&
                        (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0
                    ) {
                        encoded.position(bufferInfo.offset)
                        encoded.limit(bufferInfo.offset + bufferInfo.size)
                        activeMuxer.writeSampleData(trackIndex, encoded, bufferInfo)
                        flushAudioUpTo(bufferInfo.presentationTimeUs)
                    }
                    codec.releaseOutputBuffer(outIndex, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                }
            }

            // Flush any trailing voiceover audio packets
            flushAudioUpTo(Long.MAX_VALUE)

            val totalSec = ((SystemClock.elapsedRealtime() - startMs) / 1000f)
            val voiceLabel = if (audioTrack != null) " مع التعليق الصوتي" else ""
            onProgress(1f, String.format("اكتمل التصدير%s خلال %.1f ثانية!", voiceLabel, totalSec))
            VideoRenderResult(outputFile, thumbFile, totalDurationMs, width, height)
        } catch (e: Exception) {
            if (outputFile.exists()) outputFile.delete()
            if (thumbFile.exists()) thumbFile.delete()
            throw e
        } finally {
            runCatching { codec.stop() }
            runCatching { codec.release() }
            runCatching { if (muxerStarted) muxer?.stop() }
            runCatching { muxer?.release() }
            frameBitmap.recycle()
            loadedBitmaps.forEach { it.recycle() }
            captionOverlays.forEach { it?.bitmap?.recycle() }
        }
    }

    private fun targetSizeFor(ratio: StudioAspectRatio, quality: VideoQuality): Pair<Int, Int> = when (ratio) {
        StudioAspectRatio.REELS -> quality.shortSide to quality.longSide
        StudioAspectRatio.LANDSCAPE -> quality.longSide to quality.shortSide
        StudioAspectRatio.SQUARE -> quality.squareSide to quality.squareSide
        StudioAspectRatio.PORTRAIT -> quality.portraitShort to quality.portraitLong
        StudioAspectRatio.CLASSIC -> quality.portraitLong to quality.portraitShort
    }

    private fun fitCenterCropBitmap(src: Bitmap, targetW: Int, targetH: Int, bleedScale: Float): Bitmap {
        val outW = (targetW * bleedScale).toInt()
        val outH = (targetH * bleedScale).toInt()
        val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val scale = max(outW.toFloat() / src.width, outH.toFloat() / src.height)
        val dw = src.width * scale
        val dh = src.height * scale
        val left = (outW - dw) / 2f
        val top = (outH - dh) / 2f
        c.drawBitmap(src, null, RectF(left, top, left + dw, top + dh), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        src.recycle()
        return out
    }

    private fun drawTransformedBitmap(
        canvas: Canvas,
        bmp: Bitmap,
        baseScale: Float,
        t: Float,
        motion: SceneMotion,
        targetW: Int,
        targetH: Int,
        paint: Paint,
        dstRect: RectF
    ) {
        val extraW = bmp.width - targetW
        val eased = t * t * (3f - 2f * t)

        val scale: Float
        val offsetX: Float
        when (motion) {
            SceneMotion.ZOOM_IN -> {
                scale = 1.0f + 0.14f * eased
                offsetX = 0f
            }
            SceneMotion.ZOOM_OUT -> {
                scale = 1.14f - 0.14f * eased
                offsetX = 0f
            }
            SceneMotion.PAN_LEFT -> {
                scale = 1.04f
                offsetX = (0.5f - eased) * extraW * 0.85f
            }
            SceneMotion.PAN_RIGHT -> {
                scale = 1.04f
                offsetX = (eased - 0.5f) * extraW * 0.85f
            }
            SceneMotion.STATIC -> {
                scale = 1.0f
                offsetX = 0f
            }
        }

        val finalScale = baseScale * scale
        val drawW = bmp.width * finalScale
        val drawH = bmp.height * finalScale
        val left = (targetW - drawW) / 2f + offsetX
        val top = (targetH - drawH) / 2f
        dstRect.set(left, top, left + drawW, top + drawH)
        canvas.drawBitmap(bmp, null, dstRect, paint)
    }

    private fun computeCaptionAlpha(frame: Int, totalFrames: Int, fps: Int): Int {
        val fadeFrames = (fps * 0.30f).toInt().coerceAtLeast(1)
        val alphaFactor = when {
            frame < fadeFrames -> frame.toFloat() / fadeFrames
            frame > totalFrames - fadeFrames -> (totalFrames - frame).toFloat() / fadeFrames
            else -> 1f
        }.coerceIn(0f, 1f)
        return (alphaFactor * 255).toInt()
    }

    private fun buildCaptionOverlay(
        caption: String,
        width: Int,
        height: Int,
        textPaint: TextPaint
    ): CaptionOverlay {
        val topY = (height * 0.58f).toInt()
        val overlayHeight = (height - topY).coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(width, overlayHeight, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        val scrimPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f,
                0f, overlayHeight.toFloat(),
                intArrayOf(Color.TRANSPARENT, Color.argb(185, 8, 9, 14)),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        c.drawRect(0f, 0f, width.toFloat(), overlayHeight.toFloat(), scrimPaint)

        val horizontalMargin = (width * 0.08f).toInt()
        val maxTextWidth = (width - horizontalMargin * 2).coerceAtLeast(120)
        textPaint.alpha = 255

        val layout = StaticLayout.Builder
            .obtain(caption, 0, caption.length, textPaint, maxTextWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(4f, 1.15f)
            .setIncludePad(true)
            .setMaxLines(3)
            .build()

        val bottomPadding = height * 0.085f
        val textTop = (overlayHeight - bottomPadding - layout.height).coerceAtLeast(12f)
        val padH = 26f
        val padV = 14f
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(148, 12, 14, 22)
        }
        val rect = RectF(
            ((width - maxTextWidth) / 2f - padH * 0.4f).coerceAtLeast(18f),
            textTop - padV,
            ((width + maxTextWidth) / 2f + padH * 0.4f).coerceAtMost(width - 18f),
            (textTop + layout.height + padV).coerceAtMost(overlayHeight - 8f)
        )
        c.drawRoundRect(rect, 24f, 24f, badgePaint)

        c.save()
        c.translate(horizontalMargin.toFloat(), textTop)
        layout.draw(c)
        c.restore()

        return CaptionOverlay(bitmap = bmp, topY = topY.toFloat())
    }

    private fun buildColorFilter(filter: VideoFilter): ColorMatrixColorFilter? {
        return when (filter) {
            VideoFilter.NATURAL -> null
            VideoFilter.WARM_CINEMA -> ColorMatrixColorFilter(
                ColorMatrix(
                    floatArrayOf(
                        1.10f, 0.04f, 0f, 0f, 8f,
                        0.02f, 1.03f, 0f, 0f, 2f,
                        0f, 0f, 0.88f, 0f, -6f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
            VideoFilter.COOL_MOOD -> ColorMatrixColorFilter(
                ColorMatrix(
                    floatArrayOf(
                        0.92f, 0f, 0f, 0f, -4f,
                        0f, 1.01f, 0.03f, 0f, 2f,
                        0.02f, 0.06f, 1.12f, 0f, 10f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
            VideoFilter.VIVID -> ColorMatrixColorFilter(
                ColorMatrix().apply { setSaturation(1.38f) }
            )
            VideoFilter.NOIR -> ColorMatrixColorFilter(
                ColorMatrix().apply { setSaturation(0f) }
            )
        }
    }

    @Suppress("DEPRECATION")
    private fun findAvcEncoderAndColorFormat(): Triple<String, Int, Boolean>? {
        val codecs = MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos
        var softwareFallback: Triple<String, Int, Boolean>? = null

        for (info in codecs) {
            if (!info.isEncoder) continue
            if (!info.supportedTypes.any { it.equals(MIME_TYPE, ignoreCase = true) }) continue
            val caps = runCatching { info.getCapabilitiesForType(MIME_TYPE) }.getOrNull() ?: continue
            val formats = caps.colorFormats
            val selected = when {
                formats.contains(MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420SemiPlanar) ->
                    Triple(info.name, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420SemiPlanar, true)
                formats.contains(MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Planar) ->
                    Triple(info.name, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Planar, false)
                else -> null
            } ?: continue

            val isHardware = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                info.isHardwareAccelerated && !info.isSoftwareOnly
            } else {
                val lower = info.name.lowercase()
                !lower.startsWith("omx.google.") && !lower.startsWith("c2.android.")
            }
            if (isHardware) return selected
            if (softwareFallback == null) softwareFallback = selected
        }
        return softwareFallback
    }

    private suspend fun encodeArgbToYuv420Parallel(
        argb: IntArray,
        yuv: ByteArray,
        width: Int,
        height: Int,
        semiPlanar: Boolean,
        workers: Int
    ) {
        val totalPairs = height / 2
        if (workers <= 1 || totalPairs < 32) {
            encodeStrip(argb, yuv, width, height, 0, totalPairs, semiPlanar)
            return
        }
        val chunk = ceil(totalPairs.toFloat() / workers).toInt()
        coroutineScope {
            val jobs = (0 until workers).mapNotNull { w ->
                val startPair = w * chunk
                if (startPair >= totalPairs) return@mapNotNull null
                val endPair = min(totalPairs, startPair + chunk)
                async(Dispatchers.Default) {
                    encodeStrip(argb, yuv, width, height, startPair, endPair, semiPlanar)
                }
            }
            jobs.awaitAll()
        }
    }

    // Branch-free 2x2 block conversion writes disjoint row slices safely across worker threads.
    private fun encodeStrip(
        argb: IntArray,
        yuv: ByteArray,
        width: Int,
        height: Int,
        startPairRow: Int,
        endPairRow: Int,
        semiPlanar: Boolean
    ) {
        val frameSize = width * height
        val halfWidth = width ushr 1
        val vPlaneStart = frameSize + (frameSize ushr 2)

        for (pairRow in startPairRow until endPairRow) {
            val row0 = pairRow shl 1
            val row1 = row0 + 1
            var p0 = row0 * width
            var p1 = row1 * width
            var y0 = p0
            var y1 = p1
            var uvIdx = frameSize + pairRow * width
            var uIdx = frameSize + pairRow * halfWidth
            var vIdx = vPlaneStart + pairRow * halfWidth

            var x = 0
            while (x < width) {
                val px00 = argb[p0++]
                val r00 = (px00 shr 16) and 0xFF
                val g00 = (px00 shr 8) and 0xFF
                val b00 = px00 and 0xFF
                yuv[y0++] = clampByte(((66 * r00 + 129 * g00 + 25 * b00 + 128) shr 8) + 16)

                val px01 = argb[p0++]
                val r01 = (px01 shr 16) and 0xFF
                val g01 = (px01 shr 8) and 0xFF
                val b01 = px01 and 0xFF
                yuv[y0++] = clampByte(((66 * r01 + 129 * g01 + 25 * b01 + 128) shr 8) + 16)

                val px10 = argb[p1++]
                val r10 = (px10 shr 16) and 0xFF
                val g10 = (px10 shr 8) and 0xFF
                val b10 = px10 and 0xFF
                yuv[y1++] = clampByte(((66 * r10 + 129 * g10 + 25 * b10 + 128) shr 8) + 16)

                val px11 = argb[p1++]
                val r11 = (px11 shr 16) and 0xFF
                val g11 = (px11 shr 8) and 0xFF
                val b11 = px11 and 0xFF
                yuv[y1++] = clampByte(((66 * r11 + 129 * g11 + 25 * b11 + 128) shr 8) + 16)

                val u = clampByte(((-38 * r00 - 74 * g00 + 112 * b00 + 128) shr 8) + 128)
                val v = clampByte(((112 * r00 - 94 * g00 - 18 * b00 + 128) shr 8) + 128)
                if (semiPlanar) {
                    yuv[uvIdx++] = u
                    yuv[uvIdx++] = v
                } else {
                    yuv[uIdx++] = u
                    yuv[vIdx++] = v
                }
                x += 2
            }
        }
    }

    private fun clampByte(value: Int): Byte = when {
        value < 0 -> 0
        value > 255 -> 255.toByte()
        else -> value.toByte()
    }
}
