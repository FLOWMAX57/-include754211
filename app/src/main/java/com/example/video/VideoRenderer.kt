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
import com.example.data.VideoScene
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.min

data class VideoRenderResult(
    val videoFile: File,
    val thumbnailFile: File,
    val durationMs: Long,
    val width: Int,
    val height: Int
)

object VideoRenderer {
    private const val MIME_TYPE = MediaFormat.MIMETYPE_VIDEO_AVC
    private const val FPS = 24
    private const val BIT_RATE = 2_400_000
    private const val I_FRAME_INTERVAL = 1
    private const val TRANSITION_SEC = 0.55f

    suspend fun renderVideo(
        context: Context,
        scenes: List<VideoScene>,
        aspectRatio: StudioAspectRatio,
        transition: SceneTransition,
        filter: VideoFilter,
        onProgress: (Float, String) -> Unit
    ): VideoRenderResult = withContext(Dispatchers.Default) {
        val validScenes = scenes.filter { !it.imagePath.isNullOrBlank() && File(it.imagePath).exists() }
        require(validScenes.isNotEmpty()) { "أضف صورة واحدة على الأقل لتصدير الفيديو." }

        val (width, height) = targetSizeFor(aspectRatio)
        val outDir = MediaStorageHelper.getCreationsDir(context)
        val unique = "${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val outputFile = File(outDir, "video_$unique.mp4")
        val thumbFile = File(outDir, "thumb_$unique.jpg")

        onProgress(0.05f, "جاري تجهيز الصور والمشاهد...")

        // Decode bitmaps sized cleanly to avoid OOM while preserving zoom sharpness
        val loadedBitmaps = validScenes.map { scene ->
            val raw = MediaStorageHelper.decodeFileScaled(scene.imagePath!!, max(width, height) * 2)
                ?: error("تعذر قراءة إحدى صور المشاهد.")
            fitCenterCropBitmap(raw, width, height, bleedScale = 1.18f)
        }

        val totalFrames = validScenes.sumOf { (it.durationSec * FPS).toInt().coerceAtLeast(FPS) }
        val transitionFrames = if (transition == SceneTransition.CUT) 0 else (TRANSITION_SEC * FPS).toInt()
        val font = runCatching { ResourcesCompat.getFont(context, R.font.cairo) }.getOrNull()
            ?: Typeface.DEFAULT_BOLD
        val colorFilter = buildColorFilter(filter)

        val encoderInfo = findAvcEncoderAndColorFormat()
            ?: error("لم يتم العثور على مرمّز فيديو H.264 مدعوم على هذا الجهاز.")
        val (codecName, colorFormat, isSemiPlanar) = encoderInfo

        val format = MediaFormat.createVideoFormat(MIME_TYPE, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, colorFormat)
            setInteger(MediaFormat.KEY_BIT_RATE, BIT_RATE)
            setInteger(MediaFormat.KEY_FRAME_RATE, FPS)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, I_FRAME_INTERVAL)
        }

        val codec = MediaCodec.createByCodecName(codecName)
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        var trackIndex = -1
        val bufferInfo = MediaCodec.BufferInfo()

        val frameBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(frameBitmap)
        val argbPixels = IntArray(width * height)
        val yuvBytes = ByteArray(width * height * 3 / 2)

        val drawPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            this.colorFilter = colorFilter
        }
        val overlayPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = (min(width, height) * 0.056f).coerceIn(26f, 44f)
            typeface = font
            setShadowLayer(8f, 0f, 3f, Color.argb(210, 0, 0, 0))
        }
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(138, 12, 14, 22)
        }
        val scrimPaint = Paint().apply {
            shader = LinearGradient(
                0f, height * 0.58f,
                0f, height.toFloat(),
                intArrayOf(Color.TRANSPARENT, Color.argb(185, 8, 9, 14)),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }

        var thumbnailSaved = false
        try {
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            codec.start()
            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

            var globalFrame = 0
            val sceneStarts = IntArray(validScenes.size)
            val sceneFrameCounts = IntArray(validScenes.size)
            var cursor = 0
            for (i in validScenes.indices) {
                val count = (validScenes[i].durationSec * FPS).toInt().coerceAtLeast(FPS)
                sceneStarts[i] = cursor
                sceneFrameCounts[i] = count
                cursor += count
            }

            fun drainEncoder(endOfStream: Boolean) {
                if (endOfStream) {
                    codec.signalEndOfInputStream()
                }
                while (true) {
                    val outIndex = codec.dequeueOutputBuffer(bufferInfo, if (endOfStream) 10_000L else 0L)
                    when {
                        outIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            if (!endOfStream) break
                        }
                        outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (muxerStarted) error("تغيّر تنسيق الفيديو أثناء التصدير")
                            trackIndex = muxer!!.addTrack(codec.outputFormat)
                            muxer!!.start()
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
                                    muxer!!.writeSampleData(trackIndex, encoded, bufferInfo)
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

            for (sceneIdx in validScenes.indices) {
                val scene = validScenes[sceneIdx]
                val bmp = loadedBitmaps[sceneIdx]
                val framesInScene = sceneFrameCounts[sceneIdx]
                val prevBmp = if (sceneIdx > 0) loadedBitmaps[sceneIdx - 1] else null

                for (f in 0 until framesInScene) {
                    currentCoroutineContext().ensureActive()
                    val t = if (framesInScene <= 1) 0f else f.toFloat() / (framesInScene - 1).toFloat()

                    canvas.drawColor(Color.BLACK)

                    // Draw transition from previous scene if inside transition window
                    val inTransition = prevBmp != null && transitionFrames > 0 && f < transitionFrames
                    if (inTransition) {
                        val tr = (f.toFloat() / transitionFrames.toFloat()).coerceIn(0f, 1f)
                        val eased = tr * tr * (3f - 2f * tr)
                        when (transition) {
                            SceneTransition.CROSSFADE -> {
                                drawPaint.alpha = 255
                                drawTransformedBitmap(canvas, prevBmp!!, 1f, validScenes[sceneIdx - 1].motion, width, height, drawPaint)
                                drawPaint.alpha = (eased * 255).toInt()
                                drawTransformedBitmap(canvas, bmp, t, scene.motion, width, height, drawPaint)
                                drawPaint.alpha = 255
                            }
                            SceneTransition.SLIDE -> {
                                canvas.save()
                                canvas.translate(width * eased, 0f)
                                drawTransformedBitmap(canvas, prevBmp!!, 1f, validScenes[sceneIdx - 1].motion, width, height, drawPaint)
                                canvas.restore()

                                canvas.save()
                                canvas.translate(-width * (1f - eased), 0f)
                                drawTransformedBitmap(canvas, bmp, t, scene.motion, width, height, drawPaint)
                                canvas.restore()
                            }
                            SceneTransition.ZOOM_FADE -> {
                                drawPaint.alpha = ((1f - eased) * 255).toInt()
                                canvas.save()
                                val zoomOut = 1f + eased * 0.14f
                                canvas.scale(zoomOut, zoomOut, width / 2f, height / 2f)
                                drawTransformedBitmap(canvas, prevBmp!!, 1f, validScenes[sceneIdx - 1].motion, width, height, drawPaint)
                                canvas.restore()

                                drawPaint.alpha = (eased * 255).toInt()
                                canvas.save()
                                val zoomIn = 0.92f + eased * 0.08f
                                canvas.scale(zoomIn, zoomIn, width / 2f, height / 2f)
                                drawTransformedBitmap(canvas, bmp, t, scene.motion, width, height, drawPaint)
                                canvas.restore()
                                drawPaint.alpha = 255
                            }
                            SceneTransition.CUT -> {
                                drawTransformedBitmap(canvas, bmp, t, scene.motion, width, height, drawPaint)
                            }
                        }
                    } else {
                        drawPaint.alpha = 255
                        drawTransformedBitmap(canvas, bmp, t, scene.motion, width, height, drawPaint)
                    }

                    // Bottom cinematic scrim + Arabic caption overlay
                    val caption = scene.caption.trim()
                    if (caption.isNotEmpty()) {
                        canvas.drawRect(0f, height * 0.58f, width.toFloat(), height.toFloat(), scrimPaint)
                        val textAlpha = computeCaptionAlpha(f, framesInScene)
                        drawArabicCaption(canvas, caption, width, height, textPaint, badgePaint, textAlpha)
                    }

                    // Subtle thin progress bar at the very bottom
                    val overallProgress = (globalFrame + 1).toFloat() / totalFrames.toFloat()
                    overlayPaint.color = Color.argb(90, 255, 255, 255)
                    canvas.drawRect(0f, height - 6f, width.toFloat(), height.toFloat(), overlayPaint)
                    overlayPaint.color = Color.rgb(255, 138, 61)
                    canvas.drawRect(width * (1f - overallProgress), height - 6f, width.toFloat(), height.toFloat(), overlayPaint)

                    // Save thumbnail from a crisp early frame
                    if (!thumbnailSaved && f == min(6, framesInScene - 1)) {
                        withContext(Dispatchers.IO) {
                            FileOutputStream(thumbFile).use { out ->
                                frameBitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
                            }
                        }
                        thumbnailSaved = true
                    }

                    // Convert ARGB -> YUV420 and queue to codec with exact presentation timestamp
                    frameBitmap.getPixels(argbPixels, 0, width, 0, 0, width, height)
                    encodeArgbToYuv420(argbPixels, yuvBytes, width, height, isSemiPlanar)

                    var queued = false
                    while (!queued) {
                        val inIndex = codec.dequeueInputBuffer(10_000L)
                        if (inIndex >= 0) {
                            val inputBuf = codec.getInputBuffer(inIndex)!!
                            inputBuf.clear()
                            inputBuf.put(yuvBytes)
                            val ptsUs = globalFrame.toLong() * 1_000_000L / FPS
                            codec.queueInputBuffer(inIndex, 0, yuvBytes.size, ptsUs, 0)
                            queued = true
                        } else {
                            drainEncoder(endOfStream = false)
                        }
                    }

                    drainEncoder(endOfStream = false)
                    globalFrame++

                    if (globalFrame % 4 == 0 || globalFrame == totalFrames) {
                        val p = 0.08f + 0.87f * (globalFrame.toFloat() / totalFrames.toFloat())
                        onProgress(p.coerceIn(0f, 0.96f), "جاري تصدير الإطار $globalFrame من $totalFrames...")
                    }
                }
            }

            // Signal EOS via ByteBuffer queue
            var eosSent = false
            while (!eosSent) {
                val inIndex = codec.dequeueInputBuffer(10_000L)
                if (inIndex >= 0) {
                    val ptsUs = totalFrames.toLong() * 1_000_000L / FPS
                    codec.queueInputBuffer(inIndex, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                    eosSent = true
                } else {
                    drainEncoder(endOfStream = false)
                }
            }

            // Final drain
            while (true) {
                val outIndex = codec.dequeueOutputBuffer(bufferInfo, 10_000L)
                if (outIndex == MediaCodec.INFO_TRY_AGAIN_LATER) {
                    break
                } else if (outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    if (!muxerStarted) {
                        trackIndex = muxer!!.addTrack(codec.outputFormat)
                        muxer!!.start()
                        muxerStarted = true
                    }
                } else if (outIndex >= 0) {
                    val encoded = codec.getOutputBuffer(outIndex)
                    if (encoded != null && bufferInfo.size != 0 && muxerStarted &&
                        (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0
                    ) {
                        encoded.position(bufferInfo.offset)
                        encoded.limit(bufferInfo.offset + bufferInfo.size)
                        muxer!!.writeSampleData(trackIndex, encoded, bufferInfo)
                    }
                    codec.releaseOutputBuffer(outIndex, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                }
            }

            onProgress(1f, "اكتمل تصدير الفيديو بنجاح!")
            val durationMs = (totalFrames.toLong() * 1000L) / FPS
            VideoRenderResult(outputFile, thumbFile, durationMs, width, height)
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
        }
    }

    private fun targetSizeFor(ratio: StudioAspectRatio): Pair<Int, Int> = when (ratio) {
        StudioAspectRatio.REELS -> 544 to 960
        StudioAspectRatio.LANDSCAPE -> 960 to 544
        StudioAspectRatio.SQUARE -> 640 to 640
        StudioAspectRatio.PORTRAIT -> 544 to 720
        StudioAspectRatio.CLASSIC -> 720 to 544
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
        t: Float,
        motion: SceneMotion,
        targetW: Int,
        targetH: Int,
        paint: Paint
    ) {
        val extraW = bmp.width - targetW
        val extraH = bmp.height - targetH
        val eased = t * t * (3f - 2f * t)

        val scale: Float
        val offsetX: Float
        val offsetY: Float
        when (motion) {
            SceneMotion.ZOOM_IN -> {
                scale = 1.0f + 0.14f * eased
                offsetX = 0f
                offsetY = 0f
            }
            SceneMotion.ZOOM_OUT -> {
                scale = 1.14f - 0.14f * eased
                offsetX = 0f
                offsetY = 0f
            }
            SceneMotion.PAN_LEFT -> {
                scale = 1.04f
                offsetX = (0.5f - eased) * extraW * 0.85f
                offsetY = 0f
            }
            SceneMotion.PAN_RIGHT -> {
                scale = 1.04f
                offsetX = (eased - 0.5f) * extraW * 0.85f
                offsetY = 0f
            }
            SceneMotion.STATIC -> {
                scale = 1.0f
                offsetX = 0f
                offsetY = 0f
            }
        }

        val baseScale = max(targetW.toFloat() / bmp.width, targetH.toFloat() / bmp.height)
        val finalScale = baseScale * scale
        val drawW = bmp.width * finalScale
        val drawH = bmp.height * finalScale
        val left = (targetW - drawW) / 2f + offsetX
        val top = (targetH - drawH) / 2f + offsetY

        canvas.drawBitmap(bmp, null, RectF(left, top, left + drawW, top + drawH), paint)
    }

    private fun computeCaptionAlpha(frame: Int, totalFrames: Int): Int {
        val fadeFrames = (FPS * 0.35f).toInt().coerceAtLeast(1)
        val alphaFactor = when {
            frame < fadeFrames -> frame.toFloat() / fadeFrames
            frame > totalFrames - fadeFrames -> (totalFrames - frame).toFloat() / fadeFrames
            else -> 1f
        }.coerceIn(0f, 1f)
        return (alphaFactor * 255).toInt()
    }

    private fun drawArabicCaption(
        canvas: Canvas,
        caption: String,
        width: Int,
        height: Int,
        textPaint: TextPaint,
        badgePaint: Paint,
        alpha: Int
    ) {
        val horizontalMargin = (width * 0.08f).toInt()
        val maxTextWidth = (width - horizontalMargin * 2).coerceAtLeast(120)
        textPaint.alpha = alpha
        badgePaint.alpha = (alpha * 0.58f).toInt()

        val layout = StaticLayout.Builder
            .obtain(caption, 0, caption.length, textPaint, maxTextWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(4f, 1.15f)
            .setIncludePad(true)
            .setMaxLines(3)
            .build()

        val bottomPadding = height * 0.085f
        val textTop = height - bottomPadding - layout.height
        val padH = 26f
        val padV = 14f

        val rect = RectF(
            ((width - maxTextWidth) / 2f - padH * 0.4f).coerceAtLeast(18f),
            textTop - padV,
            ((width + maxTextWidth) / 2f + padH * 0.4f).coerceAtMost(width - 18f),
            textTop + layout.height + padV
        )
        canvas.drawRoundRect(rect, 24f, 24f, badgePaint)

        canvas.save()
        canvas.translate(horizontalMargin.toFloat(), textTop)
        layout.draw(canvas)
        canvas.restore()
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

    private fun findAvcEncoderAndColorFormat(): Triple<String, Int, Boolean>? {
        val codecs = MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos
        for (info in codecs) {
            if (!info.isEncoder) continue
            if (!info.supportedTypes.any { it.equals(MIME_TYPE, ignoreCase = true) }) continue
            val caps = runCatching { info.getCapabilitiesForType(MIME_TYPE) }.getOrNull() ?: continue
            val formats = caps.colorFormats
            if (formats.contains(MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420SemiPlanar)) {
                return Triple(info.name, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420SemiPlanar, true)
            }
            if (formats.contains(MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Planar)) {
                return Triple(info.name, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Planar, false)
            }
        }
        return null
    }

    private fun encodeArgbToYuv420(
        argb: IntArray,
        yuv: ByteArray,
        width: Int,
        height: Int,
        semiPlanar: Boolean
    ) {
        val frameSize = width * height
        var yIndex = 0
        var uIndex = frameSize
        var vIndex = frameSize + frameSize / 4
        var uvIndex = frameSize
        var idx = 0

        for (j in 0 until height) {
            for (i in 0 until width) {
                val pixel = argb[idx++]
                val r = (pixel shr 16) and 0xFF
                val g = (pixel shr 8) and 0xFF
                val b = pixel and 0xFF

                val y = ((66 * r + 129 * g + 25 * b + 128) shr 8) + 16
                yuv[yIndex++] = y.coerceIn(0, 255).toByte()

                if ((j and 1) == 0 && (i and 1) == 0) {
                    val u = ((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128
                    val v = ((112 * r - 94 * g - 18 * b + 128) shr 8) + 128
                    if (semiPlanar) {
                        yuv[uvIndex++] = u.coerceIn(0, 255).toByte()
                        yuv[uvIndex++] = v.coerceIn(0, 255).toByte()
                    } else {
                        yuv[uIndex++] = u.coerceIn(0, 255).toByte()
                        yuv[vIndex++] = v.coerceIn(0, 255).toByte()
                    }
                }
            }
        }
    }
}
