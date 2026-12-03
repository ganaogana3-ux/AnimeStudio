package com.animestudio.app

import android.graphics.*
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint

object AnimeGuides {

    enum class GuideType(val label: String) {
        NONE("Sin Guía"),
        FACE("Rostro Anime"),
        CHIBI("Chibi Kawaii"),
        BODY("Cuerpo Pose"),
        PANELS("Ver Viñetas Manga")
    }

    enum class StampType(val label: String) {
        SHONEN_EYE("Ojo Shonen"),
        SHOJO_EYE("Ojo Shojo"),
        SMILE("Boca Sonrisa"),
        SURPRISE("Boca Sorpresa"),
        HAIR_SPIKY("Cabello Chico (Puntas)"),
        HAIR_LONG("Cabello Largo Chica"),
        HAIR_BOB("Cabello Corto"),
        SPARKLE("Destello")
    }

    private val guideStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(120, 70, 120, 210)
        style = Paint.Style.STROKE
        strokeWidth = 3.5f
    }

    private val dashStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(100, 180, 90, 160)
        style = Paint.Style.STROKE
        strokeWidth = 2.5f
        pathEffect = DashPathEffect(floatArrayOf(12f, 10f), 0f)
    }

    fun drawGuide(canvas: Canvas, type: GuideType, w: Float, h: Float) {
        val cx = w * 0.5f
        val cy = h * 0.45f
        when (type) {
            GuideType.NONE -> return
            GuideType.FACE -> {
                val r = minOf(w, h) * 0.24f
                canvas.drawCircle(cx, cy - r * 0.2f, r, guideStroke)
                val jaw = Path().apply {
                    moveTo(cx - r * 0.96f, cy - r * 0.05f)
                    quadTo(cx - r * 0.85f, cy + r * 0.95f, cx, cy + r * 1.32f)
                    quadTo(cx + r * 0.85f, cy + r * 0.95f, cx + r * 0.96f, cy - r * 0.05f)
                }
                canvas.drawPath(jaw, guideStroke)
                canvas.drawLine(cx, cy - r * 1.3f, cx, cy + r * 1.45f, dashStroke)
                canvas.drawLine(cx - r * 1.1f, cy + r * 0.15f, cx + r * 1.1f, cy + r * 0.15f, dashStroke)
                canvas.drawLine(cx - r * 0.9f, cy + r * 0.42f, cx + r * 0.9f, cy + r * 0.42f, dashStroke)
                canvas.drawLine(cx - r * 0.35f, cy + r * 0.98f, cx + r * 0.35f, cy + r * 0.98f, dashStroke)
            }
            GuideType.CHIBI -> {
                val r = minOf(w, h) * 0.23f
                val headY = h * 0.36f
                canvas.drawOval(cx - r * 1.08f, headY - r * 0.95f, cx + r * 1.08f, headY + r * 0.95f, guideStroke)
                canvas.drawLine(cx, headY - r, cx, headY + r, dashStroke)
                canvas.drawLine(cx - r * 1.1f, headY + r * 0.15f, cx + r * 1.1f, headY + r * 0.15f, dashStroke)
                val bodyTop = headY + r * 0.98f
                canvas.drawRoundRect(cx - r * 0.45f, bodyTop, cx + r * 0.45f, bodyTop + r * 0.9f, 25f, 25f, guideStroke)
                canvas.drawRoundRect(cx - r * 0.42f, bodyTop + r * 0.92f, cx - r * 0.06f, bodyTop + r * 1.65f, 18f, 18f, guideStroke)
                canvas.drawRoundRect(cx + r * 0.06f, bodyTop + r * 0.92f, cx + r * 0.42f, bodyTop + r * 1.65f, 18f, 18f, guideStroke)
            }
            GuideType.BODY -> {
                val unit = minOf(w, h) * 0.11f
                val headY = h * 0.16f
                canvas.drawOval(cx - unit * 0.75f, headY - unit, cx + unit * 0.75f, headY + unit, guideStroke)
                val shY = headY + unit * 1.4f
                val torso = Path().apply {
                    moveTo(cx - unit * 1.5f, shY)
                    lineTo(cx + unit * 1.5f, shY)
                    lineTo(cx + unit * 0.95f, shY + unit * 2.4f)
                    lineTo(cx - unit * 0.95f, shY + unit * 2.4f)
                    close()
                }
                canvas.drawPath(torso, guideStroke)
                val hipY = shY + unit * 2.5f
                canvas.drawOval(cx - unit * 1.15f, hipY, cx + unit * 1.15f, hipY + unit * 1.1f, guideStroke)
                canvas.drawLine(cx - unit * 1.5f, shY, cx - unit * 2.2f, shY + unit * 2.8f, guideStroke)
                canvas.drawLine(cx + unit * 1.5f, shY, cx + unit * 2.2f, shY + unit * 2.8f, guideStroke)
                canvas.drawLine(cx - unit * 0.65f, hipY + unit * 0.9f, cx - unit * 0.75f, hipY + unit * 4.2f, guideStroke)
                canvas.drawLine(cx + unit * 0.65f, hipY + unit * 0.9f, cx + unit * 0.75f, hipY + unit * 4.2f, guideStroke)
            }
            GuideType.PANELS -> drawMangaPanels(canvas, w, h, guideStroke)
        }
    }

    fun stampMangaPanels(canvas: Canvas, w: Float, h: Float) {
        val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK; style = Paint.Style.STROKE; strokeWidth = 8f
        }
        drawMangaPanels(canvas, w, h, ink)
    }

    private fun drawMangaPanels(canvas: Canvas, w: Float, h: Float, p: Paint) {
        val m = w * 0.05f; val g = w * 0.03f
        canvas.drawRect(m, m, w - m, h * 0.31f, p)
        canvas.drawRect(m, h * 0.31f + g, w * 0.5f - g * 0.5f, h * 0.65f, p)
        canvas.drawRect(w * 0.5f + g * 0.5f, h * 0.31f + g, w - m, h * 0.65f, p)
        canvas.drawRect(m, h * 0.65f + g, w - m, h - m, p)
    }

    fun drawTextBubble(canvas: Canvas, text: String, cx: Float, cy: Float, scaleSize: Float) {
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = maxOf(28f, scaleSize * 1.8f)
            typeface = Typeface.DEFAULT_BOLD
        }
        val maxW = maxOf(180, (scaleSize * 12f).toInt())
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, tp, maxW)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .build()
        val bw = maxOf(110f, layout.width * 0.68f + 36f)
        val bh = maxOf(65f, layout.height * 0.68f + 30f)

        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; style = Paint.Style.FILL }
        val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK; style = Paint.Style.STROKE; strokeWidth = 5f; strokeJoin = Paint.Join.ROUND
        }
        val oval = RectF(cx - bw, cy - bh, cx + bw, cy + bh)
        canvas.drawOval(oval, fill)
        canvas.drawOval(oval, ink)
        val tail = Path().apply {
            moveTo(cx - bw * 0.25f, cy + bh * 0.9f)
            lineTo(cx - bw * 0.55f, cy + bh * 1.48f)
            lineTo(cx + bw * 0.05f, cy + bh * 0.98f)
            close()
        }
        canvas.drawPath(tail, fill)
        canvas.drawLine(cx - bw * 0.25f, cy + bh * 0.9f, cx - bw * 0.55f, cy + bh * 1.48f, ink)
        canvas.drawLine(cx - bw * 0.55f, cy + bh * 1.48f, cx + bw * 0.05f, cy + bh * 0.98f, ink)

        canvas.save()
        canvas.translate(cx - layout.width / 2f, cy - layout.height / 2f)
        layout.draw(canvas)
        canvas.restore()
    }

    fun drawStamp(canvas: Canvas, type: StampType, cx: Float, cy: Float, scaleSize: Float, color: Int) {
        val r = maxOf(26f, scaleSize * 2.8f)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = Color.BLACK; style = Paint.Style.STROKE
            strokeWidth = maxOf(3f, r * 0.08f); strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
        }

        when (type) {
            StampType.SHONEN_EYE -> {
                fill.color = Color.WHITE; canvas.drawOval(cx - r, cy - r * 0.6f, cx + r, cy + r * 0.6f, fill)
                fill.color = color; canvas.drawCircle(cx, cy, r * 0.45f, fill)
                fill.color = Color.BLACK; canvas.drawCircle(cx, cy, r * 0.22f, fill)
                fill.color = Color.WHITE; canvas.drawCircle(cx - r * 0.16f, cy - r * 0.16f, r * 0.13f, fill)
                val lash = Path().apply {
                    moveTo(cx - r * 1.1f, cy - r * 0.1f); quadTo(cx, cy - r * 0.85f, cx + r * 1.05f, cy - r * 0.15f)
                }
                ink.strokeWidth = maxOf(5f, r * 0.14f); canvas.drawPath(lash, ink)
                ink.strokeWidth = maxOf(2.5f, r * 0.06f)
                canvas.drawLine(cx - r * 0.6f, cy + r * 0.58f, cx + r * 0.6f, cy + r * 0.58f, ink)
            }
            StampType.SHOJO_EYE -> {
                fill.color = Color.WHITE; canvas.drawOval(cx - r * 0.9f, cy - r * 0.85f, cx + r * 0.9f, cy + r * 0.85f, fill)
                fill.color = color; canvas.drawOval(cx - r * 0.55f, cy - r * 0.65f, cx + r * 0.55f, cy + r * 0.65f, fill)
                fill.color = Color.BLACK; canvas.drawCircle(cx, cy - r * 0.05f, r * 0.28f, fill)
                fill.color = Color.WHITE
                canvas.drawCircle(cx - r * 0.22f, cy - r * 0.28f, r * 0.18f, fill)
                canvas.drawCircle(cx + r * 0.2f, cy + r * 0.28f, r * 0.1f, fill)
                ink.strokeWidth = maxOf(6f, r * 0.16f)
                canvas.drawArc(cx - r, cy - r * 0.9f, cx + r, cy + r * 0.5f, 195f, 150f, false, ink)
            }
            StampType.SMILE -> {
                val p = Path().apply { moveTo(cx - r * 0.8f, cy - r * 0.1f); quadTo(cx, cy + r * 0.7f, cx + r * 0.8f, cy - r * 0.1f) }
                canvas.drawPath(p, ink)
            }
            StampType.SURPRISE -> {
                fill.color = Color.rgb(220, 90, 110)
                canvas.drawOval(cx - r * 0.45f, cy - r * 0.55f, cx + r * 0.45f, cy + r * 0.55f, fill)
                canvas.drawOval(cx - r * 0.45f, cy - r * 0.55f, cx + r * 0.45f, cy + r * 0.55f, ink)
            }
            StampType.HAIR_SPIKY -> {
                val h = r * 2.2f
                val hp = Path().apply {
                    moveTo(cx - h, cy + h * 0.35f)
                    lineTo(cx - h * 1.15f, cy - h * 0.25f); lineTo(cx - h * 0.7f, cy - h * 0.4f)
                    lineTo(cx - h * 0.8f, cy - h * 0.95f); lineTo(cx - h * 0.2f, cy - h * 0.75f)
                    lineTo(cx, cy - h * 1.15f); lineTo(cx + h * 0.25f, cy - h * 0.75f)
                    lineTo(cx + h * 0.85f, cy - h * 0.95f); lineTo(cx + h * 0.7f, cy - h * 0.4f)
                    lineTo(cx + h * 1.15f, cy - h * 0.2f); lineTo(cx + h, cy + h * 0.35f)
                    lineTo(cx + h * 0.6f, cy - h * 0.05f); lineTo(cx + h * 0.2f, cy + h * 0.2f)
                    lineTo(cx, cy - h * 0.12f); lineTo(cx - h * 0.25f, cy + h * 0.2f)
                    lineTo(cx - h * 0.6f, cy - h * 0.05f); close()
                }
                fill.color = color; canvas.drawPath(hp, fill); canvas.drawPath(hp, ink)
            }
            StampType.HAIR_LONG -> {
                val h = r * 2.2f
                val hp = Path().apply {
                    moveTo(cx - h * 0.95f, cy - h * 0.2f)
                    quadTo(cx, cy - h * 1.25f, cx + h * 0.95f, cy - h * 0.2f)
                    quadTo(cx + h * 1.3f, cy + h * 1.1f, cx + h * 1.0f, cy + h * 2.1f)
                    lineTo(cx + h * 0.65f, cy + h * 1.6f)
                    quadTo(cx + h * 0.75f, cy + h * 0.3f, cx + h * 0.55f, cy - h * 0.2f)
                    lineTo(cx + h * 0.15f, cy + h * 0.12f); lineTo(cx, cy - h * 0.22f); lineTo(cx - h * 0.15f, cy + h * 0.12f)
                    lineTo(cx - h * 0.55f, cy - h * 0.2f)
                    quadTo(cx - h * 0.75f, cy + h * 0.3f, cx - h * 0.65f, cy + h * 1.6f)
                    lineTo(cx - h * 1.0f, cy + h * 2.1f)
                    quadTo(cx - h * 1.3f, cy + h * 1.1f, cx - h * 0.95f, cy - h * 0.2f)
                    close()
                }
                fill.color = color; canvas.drawPath(hp, fill); canvas.drawPath(hp, ink)
            }
            StampType.HAIR_BOB -> {
                val h = r * 2.1f
                val hp = Path().apply {
                    moveTo(cx - h, cy + h * 0.8f)
                    quadTo(cx - h * 1.1f, cy - h * 1.15f, cx, cy - h * 1.15f)
                    quadTo(cx + h * 1.1f, cy - h * 1.15f, cx + h, cy + h * 0.8f)
                    lineTo(cx + h * 0.65f, cy + h * 0.4f)
                    quadTo(cx + h * 0.7f, cy - h * 0.25f, cx + h * 0.2f, cy - h * 0.15f)
                    lineTo(cx, cy + h * 0.1f); lineTo(cx - h * 0.2f, cy - h * 0.15f)
                    quadTo(cx - h * 0.7f, cy - h * 0.25f, cx - h * 0.65f, cy + h * 0.4f)
                    close()
                }
                fill.color = color; canvas.drawPath(hp, fill); canvas.drawPath(hp, ink)
            }
            StampType.SPARKLE -> {
                val sp = Path().apply {
                    moveTo(cx, cy - r); quadTo(cx, cy, cx + r, cy); quadTo(cx, cy, cx, cy + r)
                    quadTo(cx, cy, cx - r, cy); quadTo(cx, cy, cx, cy - r); close()
                }
                fill.color = color; canvas.drawPath(sp, fill); canvas.drawPath(sp, ink)
            }
        }
    }
}
