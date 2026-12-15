package com.example.media

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.example.data.PhotoBoothStyle
import kotlin.math.min
import kotlin.random.Random

/**
 * Real Android Bitmap/Canvas Cinematic Photo Booth compositor.
 * Preserves the user's real plant photograph authentically without altering biological traits,
 * applying refined editorial framing, subtle color grading, film grain, and studio typography.
 */
object PhotoBoothCompositor {

    fun renderComposition(
        style: PhotoBoothStyle,
        primaryPhoto: Bitmap,
        plantName: String,
        dateLabel: String,
        caption: String,
        secondaryPhoto: Bitmap? = null,
        earlierDateLabel: String = "Earlier"
    ): Bitmap {
        val safeName = plantName.ifBlank { "My Plant" }
        return when (style) {
            PhotoBoothStyle.MODERN_CINEMATIC -> renderModernCinematic(primaryPhoto, safeName, dateLabel, caption)
            PhotoBoothStyle.FOUR_FRAME_STRIP -> renderFourFrameStrip(primaryPhoto, safeName, dateLabel, caption)
            PhotoBoothStyle.BOTANICAL_EDITORIAL -> renderBotanicalEditorial(primaryPhoto, safeName, dateLabel, caption)
            PhotoBoothStyle.FILM_INSPIRED -> renderFilmInspired(primaryPhoto, safeName, dateLabel, caption)
            PhotoBoothStyle.MINIMALIST_STUDIO -> renderMinimalistStudio(primaryPhoto, safeName, dateLabel, caption)
            PhotoBoothStyle.GROWTH_COMPARISON -> renderGrowthComparison(
                earlier = secondaryPhoto ?: primaryPhoto,
                later = primaryPhoto,
                plantName = safeName,
                earlierDate = earlierDateLabel,
                laterDate = dateLabel,
                caption = caption
            )
        }
    }

    private fun renderModernCinematic(
        src: Bitmap,
        plantName: String,
        dateLabel: String,
        caption: String
    ): Bitmap {
        val width = 1280
        val height = 840
        val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(Color.parseColor("#141917"))

        // Letterbox 2.35:1 style cinema viewport
        val frameRect = RectF(44f, 88f, width - 44f, height - 150f)
        val grade = ColorMatrix().apply {
            setSaturation(0.92f)
            postConcat(
                ColorMatrix(
                    floatArrayOf(
                        1.04f, 0f, 0f, 0f, -6f,
                        0f, 1.03f, 0f, 0f, -4f,
                        0f, 0f, 0.96f, 0f, 2f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
        drawCenterCropped(canvas, src, frameRect, grade)

        // Subtle dark vignette for cinema depth
        val vignette = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, frameRect.top, 0f, frameRect.bottom,
                intArrayOf(Color.argb(65, 10, 14, 12), Color.TRANSPARENT, Color.argb(120, 10, 14, 12)),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(frameRect, vignette)

        // Top studio metadata bar
        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B9A879")
            textSize = 22f
            letterSpacing = 0.22f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText("PLANTVISION STUDIO  •  CINEMA PLATE", 48f, 56f, metaPaint)
        val datePaint = Paint(metaPaint).apply {
            textAlign = Paint.Align.RIGHT
            color = Color.parseColor("#9BA8A0")
        }
        canvas.drawText(dateLabel.uppercase(), width - 48f, 56f, datePaint)

        // Bottom cinema title & caption
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F6F5ED")
            textSize = 40f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(plantName, 48f, height - 86f, titlePaint)

        val capPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B8C4BC")
            textSize = 24f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText(
            caption.ifBlank { "Captured in natural studio light" }.take(68),
            48f,
            height - 46f,
            capPaint
        )

        return out
    }

    private fun renderFourFrameStrip(
        src: Bitmap,
        plantName: String,
        dateLabel: String,
        caption: String
    ): Bitmap {
        val width = 620
        val height = 1640
        val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(Color.parseColor("#F6F5ED"))

        // Subtle outer border
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.parseColor("#D8D2C0")
            strokeWidth = 4f
        }
        canvas.drawRect(14f, 14f, width - 14f, height - 14f, borderPaint)

        val frameH = 330f
        val gap = 24f
        val left = 48f
        val right = width - 48f
        var top = 54f

        val grades = listOf(
            ColorMatrix().apply { setSaturation(1.02f) },
            ColorMatrix().apply { setSaturation(0.85f) },
            ColorMatrix().apply {
                setSaturation(0.95f)
                postConcat(ColorMatrix(floatArrayOf(1.06f,0f,0f,0f,6f, 0f,1.02f,0f,0f,2f, 0f,0f,0.92f,0f,-4f, 0f,0f,0f,1f,0f)))
            },
            ColorMatrix().apply { setSaturation(0.25f) } // Soft monochrome closing frame
        )
        val zoomFactors = listOf(1.0f, 1.12f, 1.06f, 1.0f)

        for (i in 0 until 4) {
            val rect = RectF(left, top, right, top + frameH)
            drawCenterCropped(canvas, src, rect, grades[i], zoom = zoomFactors[i])
            val frameNumPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(180, 246, 245, 237)
                textSize = 18f
                typeface = Typeface.MONOSPACE
            }
            canvas.drawText("0${i + 1}", rect.right - 36f, rect.bottom - 14f, frameNumPaint)
            top += frameH + gap
        }

        // Studio footer on strip
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#173D2D")
            textSize = 34f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(plantName, width / 2f, top + 46f, titlePaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#56635C")
            textSize = 21f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            caption.ifBlank { "PlantVision AI Photo Booth" }.take(40),
            width / 2f,
            top + 84f,
            subPaint
        )
        val datePaint = Paint(subPaint).apply {
            color = Color.parseColor("#77A982")
            textSize = 19f
            letterSpacing = 0.15f
        }
        canvas.drawText(dateLabel.uppercase(), width / 2f, top + 122f, datePaint)

        return out
    }

    private fun renderBotanicalEditorial(
        src: Bitmap,
        plantName: String,
        dateLabel: String,
        caption: String
    ): Bitmap {
        val width = 1080
        val height = 1350
        val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(Color.parseColor("#F6F5ED"))

        // Double editorial hairline border
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.parseColor("#77A982")
            strokeWidth = 2.5f
        }
        canvas.drawRect(36f, 36f, width - 36f, height - 36f, linePaint)

        // Header plate
        val kickerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#77A982")
            textSize = 22f
            letterSpacing = 0.25f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("BOTANICAL ARCHIVE  •  SPECIMEN STUDY", width / 2f, 96f, kickerPaint)

        // Framed plant portrait
        val photoRect = RectF(96f, 136f, width - 96f, 1020f)
        drawCenterCropped(canvas, src, photoRect, null)
        val innerBorder = Paint(linePaint).apply {
            color = Color.parseColor("#173D2D")
            strokeWidth = 2f
        }
        canvas.drawRect(photoRect, innerBorder)

        // Specimen label block
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#173D2D")
            textSize = 48f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        canvas.drawText(plantName, width / 2f, 1110f, namePaint)

        val capPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4B5951")
            textSize = 26f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
        }
        canvas.drawText(
            caption.ifBlank { "Cultivated & documented in PlantVision AI" }.take(56),
            width / 2f,
            1165f,
            capPaint
        )

        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B9A879")
            textSize = 22f
            letterSpacing = 0.18f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("DATE RECORDED  —  ${dateLabel.uppercase()}", width / 2f, 1245f, datePaint)

        return out
    }

    private fun renderFilmInspired(
        src: Bitmap,
        plantName: String,
        dateLabel: String,
        caption: String
    ): Bitmap {
        val width = 1080
        val height = 1280
        val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(Color.parseColor("#1C1F1D"))

        // Sprocket holes along left and right margins
        val holePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#2E3430") }
        for (i in 0 until 13) {
            val y = 44f + i * 94f
            canvas.drawRoundRect(RectF(22f, y, 54f, y + 48f), 8f, 8f, holePaint)
            canvas.drawRoundRect(RectF(width - 54f, y, width - 22f, y + 48f), 8f, 8f, holePaint)
        }

        val frameRect = RectF(86f, 88f, width - 86f, 1020f)
        val warmFilm = ColorMatrix().apply {
            setSaturation(0.88f)
            postConcat(
                ColorMatrix(
                    floatArrayOf(
                        1.07f, 0.02f, 0f, 0f, 8f,
                        0f, 1.03f, 0f, 0f, 4f,
                        0f, 0f, 0.90f, 0f, -6f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
        drawCenterCropped(canvas, src, frameRect, warmFilm)

        // Subtle organic analog film grain speckles
        val grainPaint = Paint().apply { strokeWidth = 1.5f }
        val rng = Random(42)
        for (i in 0 until 1800) {
            val gx = frameRect.left + rng.nextFloat() * frameRect.width()
            val gy = frameRect.top + rng.nextFloat() * frameRect.height()
            grainPaint.color = if (rng.nextBoolean()) Color.argb(24, 255, 245, 220) else Color.argb(22, 0, 0, 0)
            canvas.drawPoint(gx, gy, grainPaint)
        }

        // Amber film date stamp inside lower right corner
        val stampPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E6B86A")
            textSize = 26f
            typeface = Typeface.MONOSPACE
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("PV-400  $dateLabel", frameRect.right - 20f, frameRect.bottom - 22f, stampPaint)

        // Film strip edge markings
        val edgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E6B86A")
            textSize = 20f
            typeface = Typeface.MONOSPACE
            letterSpacing = 0.14f
        }
        canvas.drawText("36A   PLANTVISION PORTRA 400", 88f, 60f, edgePaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F6F5ED")
            textSize = 38f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(plantName, 88f, 1110f, titlePaint)

        val capPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#9BA8A0")
            textSize = 24f
        }
        canvas.drawText(
            caption.ifBlank { "35mm Botanical Study" }.take(58),
            88f,
            1158f,
            capPaint
        )

        return out
    }

    private fun renderMinimalistStudio(
        src: Bitmap,
        plantName: String,
        dateLabel: String,
        caption: String
    ): Bitmap {
        val width = 1080
        val height = 1320
        val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(Color.parseColor("#FAF9F4"))

        // Museum gallery drop shadow behind photo
        val photoRect = RectF(110f, 120f, width - 110f, 1020f)
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(24, 23, 61, 45)
        }
        canvas.drawRoundRect(
            RectF(photoRect.left + 8f, photoRect.top + 12f, photoRect.right + 8f, photoRect.bottom + 12f),
            12f, 12f, shadowPaint
        )

        drawCenterCropped(canvas, src, photoRect, null)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#252D29")
            textSize = 40f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(plantName, 110f, 1115f, titlePaint)

        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#77A982")
            textSize = 22f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(dateLabel, width - 110f, 1112f, datePaint)

        val capPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#56635C")
            textSize = 24f
        }
        canvas.drawText(
            caption.ifBlank { "Minimalist Studio Portrait • PlantVision AI" }.take(60),
            110f,
            1164f,
            capPaint
        )

        return out
    }

    private fun renderGrowthComparison(
        earlier: Bitmap,
        later: Bitmap,
        plantName: String,
        earlierDate: String,
        laterDate: String,
        caption: String
    ): Bitmap {
        val width = 1280
        val height = 960
        val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(Color.parseColor("#252D29"))

        val leftRect = RectF(44f, 110f, width / 2f - 12f, height - 160f)
        val rightRect = RectF(width / 2f + 12f, 110f, width - 44f, height - 160f)

        drawCenterCropped(canvas, earlier, leftRect, null)
        drawCenterCropped(canvas, later, rightRect, null)

        // Header
        val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E6B86A")
            textSize = 24f
            letterSpacing = 0.2f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("GROWTH COMPARISON  •  $plantName".uppercase(), 48f, 68f, headPaint)

        // Pill badges on each half
        drawPillLabel(canvas, "THEN  •  $earlierDate", leftRect.left + 20f, leftRect.bottom - 56f)
        drawPillLabel(canvas, "NOW  •  $laterDate", rightRect.left + 20f, rightRect.bottom - 56f)

        // Caption bar
        val capPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F6F5ED")
            textSize = 30f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(
            caption.ifBlank { "Watching $plantName grow stronger every week." }.take(68),
            48f,
            height - 86f,
            capPaint
        )
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#9BA8A0")
            textSize = 20f
        }
        canvas.drawText("PlantVision AI — Authentic Botanical Growth Archive", 48f, height - 46f, subPaint)

        return out
    }

    private fun drawPillLabel(canvas: Canvas, text: String, x: Float, y: Float) {
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F6F5ED")
            textSize = 22f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val textW = textPaint.measureText(text)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(190, 23, 61, 45)
        }
        canvas.drawRoundRect(RectF(x, y, x + textW + 32f, y + 40f), 20f, 20f, bgPaint)
        canvas.drawText(text, x + 16f, y + 27f, textPaint)
    }

    private fun drawCenterCropped(
        canvas: Canvas,
        src: Bitmap,
        dst: RectF,
        colorMatrix: ColorMatrix?,
        zoom: Float = 1.0f
    ) {
        val srcRatio = src.width.toFloat() / src.height.toFloat()
        val dstRatio = dst.width() / dst.height()

        var cropW = src.width.toFloat()
        var cropH = src.height.toFloat()
        if (srcRatio > dstRatio) {
            cropW = src.height * dstRatio
        } else {
            cropH = src.width / dstRatio
        }

        cropW /= zoom
        cropH /= zoom

        val left = ((src.width - cropW) / 2f).toInt().coerceAtLeast(0)
        val top = ((src.height - cropH) / 2f).toInt().coerceAtLeast(0)
        val right = min(src.width, (left + cropW).toInt())
        val bottom = min(src.height, (top + cropH).toInt())

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        if (colorMatrix != null) {
            paint.colorFilter = ColorMatrixColorFilter(colorMatrix)
        }
        canvas.drawBitmap(src, Rect(left, top, right, bottom), dst, paint)
    }
}
