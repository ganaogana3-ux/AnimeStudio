package com.animestudio.app

import android.graphics.*

object MannequinWardrobe {

    enum class HairStyle(val label: String) {
        NONE("Sin Pelo"), SPIKY("Puntas Shonen"), LONG("Largo Chica"), BOB("Corto Bob"), PONYTAIL("Coleta")
    }

    enum class FaceExpr(val label: String) {
        NONE("Sin Cara"), HAPPY("Feliz"), SERIOUS("Serio"), WINK("Guiño"), SURPRISED("Sorpresa"), BLINK("Parpadeo")
    }

    enum class OutfitStyle(val label: String) {
        NONE("Base Maniquí"), CASUAL("Casual"), UNIFORM("Uniforme"), JACKET("Chaqueta")
    }

    fun drawBackHair(c: Canvas, style: HairStyle, hx: Float, hy: Float, hr: Float, hairColor: Int, inkColor: Int, alpha: Int) {
        if (style == HairStyle.NONE) return
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = hairColor; this.alpha = alpha; style = Paint.Style.FILL }
        val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = inkColor; this.alpha = alpha; style = Paint.Style.STROKE; strokeWidth = 4.5f; strokeJoin = Paint.Join.ROUND }

        when (style) {
            HairStyle.LONG -> {
                val p = Path().apply {
                    moveTo(hx - hr * 1.15f, hy - hr * 0.2f)
                    quadTo(hx - hr * 1.45f, hy + hr * 1.6f, hx - hr * 1.15f, hy + hr * 2.9f)
                    lineTo(hx + hr * 1.15f, hy + hr * 2.9f)
                    quadTo(hx + hr * 1.45f, hy + hr * 1.6f, hx + hr * 1.15f, hy - hr * 0.2f)
                    close()
                }
                c.drawPath(p, fill); c.drawPath(p, ink)
            }
            HairStyle.PONYTAIL -> {
                val p = Path().apply {
                    moveTo(hx + hr * 0.35f, hy - hr * 0.9f)
                    quadTo(hx + hr * 1.9f, hy - hr * 1.2f, hx + hr * 1.65f, hy + hr * 1.3f)
                    quadTo(hx + hr * 1.15f, hy + hr * 0.8f, hx + hr * 0.85f, hy - hr * 0.3f)
                    close()
                }
                c.drawPath(p, fill); c.drawPath(p, ink)
            }
            HairStyle.BOB -> {
                val p = Path().apply {
                    moveTo(hx - hr * 1.2f, hy - hr * 0.2f)
                    quadTo(hx - hr * 1.3f, hy + hr * 1.1f, hx - hr * 0.85f, hy + hr * 1.45f)
                    lineTo(hx + hr * 0.85f, hy + hr * 1.45f)
                    quadTo(hx + hr * 1.3f, hy + hr * 1.1f, hx + hr * 1.2f, hy - hr * 0.2f)
                    close()
                }
                c.drawPath(p, fill); c.drawPath(p, ink)
            }
            else -> {}
        }
    }

    fun drawFrontHair(c: Canvas, style: HairStyle, hx: Float, hy: Float, hr: Float, hairColor: Int, inkColor: Int, alpha: Int) {
        if (style == HairStyle.NONE) return
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = hairColor; this.alpha = alpha; style = Paint.Style.FILL }
        val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = inkColor; this.alpha = alpha; style = Paint.Style.STROKE; strokeWidth = 4.5f; strokeJoin = Paint.Join.ROUND }

        val p = when (style) {
            HairStyle.SPIKY -> Path().apply {
                moveTo(hx - hr * 1.08f, hy + hr * 0.1f)
                lineTo(hx - hr * 1.28f, hy - hr * 0.45f); lineTo(hx - hr * 0.85f, hy - hr * 0.65f)
                lineTo(hx - hr * 0.95f, hy - hr * 1.25f); lineTo(hx - hr * 0.3f, hy - hr * 1.0f)
                lineTo(hx, hy - hr * 1.45f); lineTo(hx + hr * 0.32f, hy - hr * 1.0f)
                lineTo(hx + hr * 0.95f, hy - hr * 1.25f); lineTo(hx + hr * 0.85f, hy - hr * 0.65f)
                lineTo(hx + hr * 1.28f, hy - hr * 0.45f); lineTo(hx + hr * 1.08f, hy + hr * 0.1f)
                lineTo(hx + hr * 0.75f, hy - hr * 0.25f); lineTo(hx + hr * 0.35f, hy + hr * 0.05f)
                lineTo(hx + hr * 0.12f, hy - hr * 0.32f); lineTo(hx - hr * 0.05f, hy + hr * 0.12f)
                lineTo(hx - hr * 0.35f, hy - hr * 0.3f); lineTo(hx - hr * 0.72f, hy + hr * 0.02f)
                close()
            }
            else -> Path().apply {
                moveTo(hx - hr * 1.12f, hy + hr * 0.35f)
                quadTo(hx - hr * 1.2f, hy - hr * 1.18f, hx, hy - hr * 1.18f)
                quadTo(hx + hr * 1.2f, hy - hr * 1.18f, hx + hr * 1.12f, hy + hr * 0.35f)
                lineTo(hx + hr * 0.85f, hy - hr * 0.15f)
                quadTo(hx + hr * 0.55f, hy - hr * 0.42f, hx + hr * 0.28f, hy + hr * 0.05f)
                lineTo(hx + hr * 0.05f, hy - hr * 0.35f)
                lineTo(hx - hr * 0.18f, hy + hr * 0.08f)
                quadTo(hx - hr * 0.55f, hy - hr * 0.42f, hx - hr * 0.85f, hy - hr * 0.15f)
                close()
            }
        }
        c.drawPath(p, fill)
        c.drawPath(p, ink)
    }

    fun drawFace(c: Canvas, expr: FaceExpr, hx: Float, hy: Float, hr: Float, eyeColor: Int, inkColor: Int, alpha: Int) {
        if (expr == FaceExpr.NONE) return
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; this.alpha = alpha }
        val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor; this.alpha = alpha; style = Paint.Style.STROKE
            strokeWidth = maxOf(2.5f, hr * 0.07f); strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
        }

        val eyeY = hy + hr * 0.12f
        val eyeOffX = hr * 0.38f
        val er = hr * 0.21f

        fun drawOpenEye(ex: Float, big: Boolean) {
            val eh = if (big) er * 1.18f else er * 0.92f
            fill.color = Color.WHITE; fill.alpha = alpha
            c.drawOval(ex - er, eyeY - eh, ex + er, eyeY + eh, fill)
            fill.color = eyeColor; fill.alpha = alpha
            c.drawOval(ex - er * 0.65f, eyeY - eh * 0.82f, ex + er * 0.65f, eyeY + eh * 0.82f, fill)
            fill.color = Color.BLACK; fill.alpha = alpha
            c.drawCircle(ex, eyeY, er * 0.32f, fill)
            fill.color = Color.WHITE; fill.alpha = alpha
            c.drawCircle(ex - er * 0.24f, eyeY - eh * 0.32f, er * 0.22f, fill)
            c.drawCircle(ex + er * 0.22f, eyeY + eh * 0.28f, er * 0.12f, fill)
            ink.strokeWidth = maxOf(3.5f, hr * 0.11f)
            c.drawArc(ex - er * 1.05f, eyeY - eh * 1.05f, ex + er * 1.05f, eyeY + eh * 0.5f, 195f, 150f, false, ink)
            ink.strokeWidth = maxOf(2f, hr * 0.05f)
            c.drawLine(ex - er * 0.6f, eyeY + eh * 0.98f, ex + er * 0.6f, eyeY + eh * 0.98f, ink)
        }

        fun drawClosedEye(ex: Float, curveUp: Boolean) {
            ink.strokeWidth = maxOf(3.5f, hr * 0.1f)
            val p = Path().apply {
                moveTo(ex - er, eyeY)
                if (curveUp) quadTo(ex, eyeY - er * 0.7f, ex + er, eyeY)
                else quadTo(ex, eyeY + er * 0.55f, ex + er, eyeY)
            }
            c.drawPath(p, ink)
        }

        when (expr) {
            FaceExpr.HAPPY -> {
                drawOpenEye(hx - eyeOffX, true); drawOpenEye(hx + eyeOffX, true)
                fill.color = Color.argb((alpha * 0.28f).toInt(), 255, 100, 145)
                c.drawOval(hx - eyeOffX - er, eyeY + er * 1.1f, hx - eyeOffX + er * 0.5f, eyeY + er * 1.6f, fill)
                c.drawOval(hx + eyeOffX - er * 0.5f, eyeY + er * 1.1f, hx + eyeOffX + er, eyeY + er * 1.6f, fill)
                ink.strokeWidth = maxOf(2.5f, hr * 0.06f)
                val smile = Path().apply {
                    moveTo(hx - hr * 0.22f, hy + hr * 0.66f)
                    quadTo(hx, hy + hr * 0.86f, hx + hr * 0.22f, hy + hr * 0.66f)
                }
                c.drawPath(smile, ink)
            }
            FaceExpr.SERIOUS -> {
                drawOpenEye(hx - eyeOffX, false); drawOpenEye(hx + eyeOffX, false)
                ink.strokeWidth = maxOf(3f, hr * 0.08f)
                c.drawLine(hx - eyeOffX - er, eyeY - er * 1.4f, hx - eyeOffX + er * 0.7f, eyeY - er * 0.95f, ink)
                c.drawLine(hx + eyeOffX + er, eyeY - er * 1.4f, hx + eyeOffX - er * 0.7f, eyeY - er * 0.95f, ink)
                c.drawLine(hx - hr * 0.18f, hy + hr * 0.72f, hx + hr * 0.18f, hy + hr * 0.70f, ink)
            }
            FaceExpr.WINK -> {
                drawOpenEye(hx - eyeOffX, true); drawClosedEye(hx + eyeOffX, true)
                ink.strokeWidth = maxOf(2.5f, hr * 0.06f)
                val smile = Path().apply {
                    moveTo(hx - hr * 0.22f, hy + hr * 0.65f)
                    quadTo(hx, hy + hr * 0.88f, hx + hr * 0.22f, hy + hr * 0.65f)
                }
                c.drawPath(smile, ink)
            }
            FaceExpr.SURPRISED -> {
                drawOpenEye(hx - eyeOffX, true); drawOpenEye(hx + eyeOffX, true)
                fill.color = Color.rgb(220, 85, 110); fill.alpha = alpha
                c.drawOval(hx - hr * 0.15f, hy + hr * 0.58f, hx + hr * 0.15f, hy + hr * 0.88f, fill)
                c.drawOval(hx - hr * 0.15f, hy + hr * 0.58f, hx + hr * 0.15f, hy + hr * 0.88f, ink)
            }
            FaceExpr.BLINK -> {
                drawClosedEye(hx - eyeOffX, false); drawClosedEye(hx + eyeOffX, false)
                ink.strokeWidth = maxOf(2.5f, hr * 0.06f)
                c.drawLine(hx - hr * 0.15f, hy + hr * 0.70f, hx + hr * 0.15f, hy + hr * 0.70f, ink)
            }
            else -> {}
        }
        // Naricita sutil
        fill.color = inkColor; fill.alpha = alpha
        c.drawCircle(hx, hy + hr * 0.44f, maxOf(2f, hr * 0.04f), fill)
    }
}
