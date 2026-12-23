package com.example.design

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.PosterFrameStyle
import com.example.data.PosterTheme
import com.example.data.StudioAspectRatio
import kotlin.math.max
import kotlin.math.min

object PosterRenderer {

    fun renderPoster(
        context: Context,
        headline: String,
        subtitle: String,
        badge: String,
        theme: PosterTheme,
        aspectRatio: StudioAspectRatio,
        frameStyle: PosterFrameStyle,
        alignCenter: Boolean,
        backgroundPhoto: Bitmap? = null
    ): Bitmap {
        val (width, height) = dimensionsFor(aspectRatio)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val startCol = theme.startColor.toInt()
        val endCol = theme.endColor.toInt()
        val accentCol = theme.accentColor.toInt()
        val textCol = theme.textColor.toInt()
        val subCol = theme.subtitleColor.toInt()

        // 1. Background gradient or user-picked photo with atmospheric tint
        if (backgroundPhoto != null && !backgroundPhoto.isRecycled) {
            val scale = max(width.toFloat() / backgroundPhoto.width, height.toFloat() / backgroundPhoto.height)
            val dw = backgroundPhoto.width * scale
            val dh = backgroundPhoto.height * scale
            val left = (width - dw) / 2f
            val top = (height - dh) / 2f
            canvas.drawBitmap(
                backgroundPhoto,
                null,
                RectF(left, top, left + dw, top + dh),
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            )
            // Deep gradient scrim so Arabic typography stays razor sharp over any photo
            val scrimPaint = Paint().apply {
                shader = LinearGradient(
                    0f, 0f,
                    0f, height.toFloat(),
                    intArrayOf(
                        Color.argb(120, Color.red(startCol), Color.green(startCol), Color.blue(startCol)),
                        Color.argb(205, Color.red(startCol), Color.green(startCol), Color.blue(startCol)),
                        Color.argb(235, Color.red(endCol), Color.green(endCol), Color.blue(endCol))
                    ),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), scrimPaint)
        } else {
            val bgPaint = Paint().apply {
                shader = LinearGradient(
                    0f, 0f,
                    width.toFloat(), height.toFloat(),
                    intArrayOf(startCol, endCol),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

            // Modern soft ambient glow orbs
            val glowPaint1 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    width * 0.85f, height * 0.16f, width * 0.58f,
                    intArrayOf(withAlpha(accentCol, 85), Color.TRANSPARENT),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(width * 0.85f, height * 0.16f, width * 0.58f, glowPaint1)

            val glowPaint2 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    width * 0.12f, height * 0.88f, width * 0.50f,
                    intArrayOf(withAlpha(accentCol, 55), Color.TRANSPARENT),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(width * 0.12f, height * 0.88f, width * 0.50f, glowPaint2)
        }

        // 2. Decorative frame
        val inset = min(width, height) * 0.06f
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(accentCol, 150)
            style = Paint.Style.STROKE
            strokeWidth = max(3f, min(width, height) * 0.0045f)
        }
        when (frameStyle) {
            PosterFrameStyle.NONE -> Unit
            PosterFrameStyle.SLIM -> {
                canvas.drawRoundRect(
                    RectF(inset, inset, width - inset, height - inset),
                    28f, 28f, framePaint
                )
            }
            PosterFrameStyle.CORNERS -> {
                val len = min(width, height) * 0.09f
                // Top-left
                canvas.drawLine(inset, inset, inset + len, inset, framePaint)
                canvas.drawLine(inset, inset, inset, inset + len, framePaint)
                // Top-right
                canvas.drawLine(width - inset, inset, width - inset - len, inset, framePaint)
                canvas.drawLine(width - inset, inset, width - inset, inset + len, framePaint)
                // Bottom-left
                canvas.drawLine(inset, height - inset, inset + len, height - inset, framePaint)
                canvas.drawLine(inset, height - inset, inset, height - inset - len, framePaint)
                // Bottom-right
                canvas.drawLine(width - inset, height - inset, width - inset - len, height - inset, framePaint)
                canvas.drawLine(width - inset, height - inset, width - inset, height - inset - len, framePaint)
            }
        }

        val cairo = runCatching { ResourcesCompat.getFont(context, R.font.cairo) }.getOrNull() ?: Typeface.DEFAULT_BOLD
        val tajawal = runCatching { ResourcesCompat.getFont(context, R.font.tajawal) }.getOrNull() ?: Typeface.DEFAULT

        val padX = width * 0.11f
        val maxTextW = (width - padX * 2f).toInt().coerceAtLeast(160)
        val alignment = if (alignCenter) Layout.Alignment.ALIGN_CENTER else Layout.Alignment.ALIGN_OPPOSITE

        val headlineSize = (min(width, height) * 0.088f).coerceIn(52f, 108f)
        val subtitleSize = (min(width, height) * 0.042f).coerceIn(28f, 52f)
        val badgeSize = (min(width, height) * 0.032f).coerceIn(22f, 38f)

        val headPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textCol
            textSize = headlineSize
            typeface = Typeface.create(cairo, Typeface.BOLD)
            setShadowLayer(12f, 0f, 4f, Color.argb(90, 0, 0, 0))
        }
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = subCol
            textSize = subtitleSize
            typeface = tajawal
        }
        val badgePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isLightColor(accentCol)) Color.rgb(18, 16, 22) else Color.WHITE
            textSize = badgeSize
            typeface = Typeface.create(cairo, Typeface.BOLD)
        }

        val safeHead = headline.trim().ifBlank { "اكتب عنوانك هنا" }
        val headLayout = StaticLayout.Builder
            .obtain(safeHead, 0, safeHead.length, headPaint, maxTextW)
            .setAlignment(alignment)
            .setLineSpacing(8f, 1.15f)
            .setMaxLines(4)
            .build()

        val cleanSub = subtitle.trim()
        val subLayout = if (cleanSub.isNotEmpty()) {
            StaticLayout.Builder
                .obtain(cleanSub, 0, cleanSub.length, subPaint, maxTextW)
                .setAlignment(alignment)
                .setLineSpacing(6f, 1.2f)
                .setMaxLines(3)
                .build()
        } else null

        val cleanBadge = badge.trim()
        val badgeH = if (cleanBadge.isNotEmpty()) badgeSize * 2.1f else 0f
        val gapAfterBadge = if (cleanBadge.isNotEmpty()) min(width, height) * 0.045f else 0f
        val gapAfterHead = if (subLayout != null) min(width, height) * 0.045f else 0f
        val totalBlockH = badgeH + gapAfterBadge + headLayout.height + gapAfterHead + (subLayout?.height ?: 0)
        var cursorY = (height - totalBlockH) / 2f

        // 3. Badge pill
        if (cleanBadge.isNotEmpty()) {
            val bw = badgePaint.measureText(cleanBadge) + badgeSize * 1.9f
            val left = if (alignCenter) (width - bw) / 2f else (width - padX - bw)
            val rect = RectF(left, cursorY, left + bw, cursorY + badgeH)
            val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentCol }
            canvas.drawRoundRect(rect, badgeH / 2f, badgeH / 2f, pillPaint)
            val textY = cursorY + (badgeH - (badgePaint.descent() + badgePaint.ascent())) / 2f
            canvas.drawText(cleanBadge, left + badgeSize * 0.95f, textY, badgePaint)
            cursorY += badgeH + gapAfterBadge
        }

        // 4. Accent bar above headline
        val barW = min(width, height) * 0.12f
        val barH = max(6f, min(width, height) * 0.008f)
        val barLeft = if (alignCenter) (width - barW) / 2f else (width - padX - barW)
        canvas.drawRoundRect(
            RectF(barLeft, cursorY - barH * 2.4f, barLeft + barW, cursorY - barH * 1.4f),
            barH / 2f, barH / 2f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentCol }
        )

        // 5. Headline
        canvas.save()
        canvas.translate(padX, cursorY)
        headLayout.draw(canvas)
        canvas.restore()
        cursorY += headLayout.height + gapAfterHead

        // 6. Subtitle
        if (subLayout != null) {
            canvas.save()
            canvas.translate(padX, cursorY)
            subLayout.draw(canvas)
            canvas.restore()
        }

        // 7. Subtle watermark dot mark bottom
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(textCol, 120)
            textSize = (min(width, height) * 0.025f).coerceIn(18f, 30f)
            typeface = tajawal
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("ستوديو إبداع", width / 2f, height - inset * 1.4f, footerPaint)

        return bitmap
    }

    private fun dimensionsFor(ratio: StudioAspectRatio): Pair<Int, Int> = when (ratio) {
        StudioAspectRatio.SQUARE -> 1080 to 1080
        StudioAspectRatio.REELS -> 1080 to 1920
        StudioAspectRatio.LANDSCAPE -> 1920 to 1080
        StudioAspectRatio.PORTRAIT -> 1080 to 1440
        StudioAspectRatio.CLASSIC -> 1440 to 1080
    }

    private fun withAlpha(color: Int, alpha: Int): Int =
        Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

    private fun isLightColor(color: Int): Boolean {
        val luminance = (0.299 * Color.red(color) + 0.587 * Color.green(color) + 0.114 * Color.blue(color)) / 255.0
        return luminance > 0.58
    }
}
