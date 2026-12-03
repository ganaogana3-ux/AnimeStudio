package com.animestudio.app

import android.graphics.*
import kotlin.math.atan2
import kotlin.math.hypot

class AnimeMannequin {

    enum class BodyStyle(val label: String) {
        CHICA("Chica"), CHICO("Chico"), CHIBI("Chibi")
    }

    enum class PosePreset(val label: String) {
        STAND("De Pie"), WAVE("Saludando"), ACTION("Acción"), SIT("Sentado")
    }

    data class Joint(var x: Float, var y: Float)

    var visible = false
    var dragMode = true
    var style = BodyStyle.CHICA
    var pose = PosePreset.STAND
    val joints = Array(13) { Joint(0f, 0f) }
    private var initializedW = 0f
    private var initializedH = 0f

    fun ensureInit(w: Float, h: Float) {
        if (w <= 0f || h <= 0f) return
        if (initializedW != w || initializedH != h) {
            initializedW = w
            initializedH = h
            applyPose(w, h, pose)
        }
    }

    fun applyPose(w: Float, h: Float, p: PosePreset) {
        pose = p
        if (w <= 0f || h <= 0f) return
        val cx = w * 0.5f
        val unit = minOf(w, h) * if (style == BodyStyle.CHIBI) 0.11f else 0.085f
        val headTopY = h * 0.20f

        when (p) {
            PosePreset.STAND -> {
                joints[0] = Joint(cx, headTopY)
                joints[1] = Joint(cx, headTopY + unit * 1.45f)
                joints[2] = Joint(cx, headTopY + unit * 4.2f)
                joints[3] = Joint(cx - unit * 1.15f, headTopY + unit * 1.75f)
                joints[4] = Joint(cx - unit * 1.55f, headTopY + unit * 3.1f)
                joints[5] = Joint(cx - unit * 1.7f, headTopY + unit * 4.4f)
                joints[6] = Joint(cx + unit * 1.15f, headTopY + unit * 1.75f)
                joints[7] = Joint(cx + unit * 1.55f, headTopY + unit * 3.1f)
                joints[8] = Joint(cx + unit * 1.7f, headTopY + unit * 4.4f)
                joints[9] = Joint(cx - unit * 0.7f, headTopY + unit * 6.0f)
                joints[10] = Joint(cx - unit * 0.8f, headTopY + unit * 7.8f)
                joints[11] = Joint(cx + unit * 0.7f, headTopY + unit * 6.0f)
                joints[12] = Joint(cx + unit * 0.8f, headTopY + unit * 7.8f)
            }
            PosePreset.WAVE -> {
                applyPose(w, h, PosePreset.STAND)
                pose = PosePreset.WAVE
                joints[6] = Joint(cx + unit * 1.25f, headTopY + unit * 1.65f)
                joints[7] = Joint(cx + unit * 2.25f, headTopY + unit * 0.85f)
                joints[8] = Joint(cx + unit * 2.0f, headTopY - unit * 0.5f)
                joints[3] = Joint(cx - unit * 1.1f, headTopY + unit * 1.75f)
                joints[4] = Joint(cx - unit * 1.45f, headTopY + unit * 3.15f)
                joints[5] = Joint(cx - unit * 0.85f, headTopY + unit * 4.0f)
            }
            PosePreset.ACTION -> {
                joints[0] = Joint(cx + unit * 0.35f, headTopY + unit * 0.25f)
                joints[1] = Joint(cx + unit * 0.1f, headTopY + unit * 1.6f)
                joints[2] = Joint(cx - unit * 0.25f, headTopY + unit * 4.0f)
                joints[3] = Joint(cx - unit * 1.1f, headTopY + unit * 1.8f)
                joints[4] = Joint(cx - unit * 2.2f, headTopY + unit * 2.4f)
                joints[5] = Joint(cx - unit * 3.1f, headTopY + unit * 1.6f)
                joints[6] = Joint(cx + unit * 1.1f, headTopY + unit * 1.7f)
                joints[7] = Joint(cx + unit * 2.1f, headTopY + unit * 2.3f)
                joints[8] = Joint(cx + unit * 2.9f, headTopY + unit * 1.2f)
                joints[9] = Joint(cx - unit * 1.5f, headTopY + unit * 5.2f)
                joints[10] = Joint(cx - unit * 2.5f, headTopY + unit * 6.8f)
                joints[11] = Joint(cx + unit * 1.2f, headTopY + unit * 5.4f)
                joints[12] = Joint(cx + unit * 1.9f, headTopY + unit * 7.2f)
            }
            PosePreset.SIT -> {
                joints[0] = Joint(cx, headTopY + unit * 0.7f)
                joints[1] = Joint(cx, headTopY + unit * 2.1f)
                joints[2] = Joint(cx - unit * 0.1f, headTopY + unit * 4.6f)
                joints[3] = Joint(cx - unit * 1.1f, headTopY + unit * 2.4f)
                joints[4] = Joint(cx - unit * 1.5f, headTopY + unit * 3.6f)
                joints[5] = Joint(cx - unit * 0.8f, headTopY + unit * 4.4f)
                joints[6] = Joint(cx + unit * 1.1f, headTopY + unit * 2.4f)
                joints[7] = Joint(cx + unit * 1.5f, headTopY + unit * 3.6f)
                joints[8] = Joint(cx + unit * 0.8f, headTopY + unit * 4.4f)
                joints[9] = Joint(cx - unit * 1.2f, headTopY + unit * 5.4f)
                joints[10] = Joint(cx - unit * 1.0f, headTopY + unit * 7.2f)
                joints[11] = Joint(cx + unit * 1.2f, headTopY + unit * 5.4f)
                joints[12] = Joint(cx + unit * 1.0f, headTopY + unit * 7.2f)
            }
        }
    }

    fun findClosestJoint(x: Float, y: Float, maxDist: Float = 68f): Int {
        var bestIdx = -1
        var bestD = maxDist
        for (i in joints.indices) {
            val d = hypot(joints[i].x - x, joints[i].y - y)
            if (d < bestD) {
                bestD = d
                bestIdx = i
            }
        }
        return bestIdx
    }

    fun draw(canvas: Canvas, w: Float, h: Float, asInkStamp: Boolean) {
        ensureInit(w, h)
        val base = minOf(w, h) * 0.045f
        val scale = if (style == BodyStyle.CHIBI) 0.9f else 1.0f
        val outlineW = if (asInkStamp) 5.5f else 3.5f

        val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = if (asInkStamp) Color.BLACK else Color.argb(170, 50, 90, 180)
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = if (asInkStamp) Color.WHITE else Color.argb(115, 225, 240, 255)
        }

        val shW = base * (if (style == BodyStyle.CHICO) 1.35f else if (style == BodyStyle.CHIBI) 0.95f else 1.05f)
        val hipW = base * (if (style == BodyStyle.CHICO) 1.0f else if (style == BodyStyle.CHIBI) 1.05f else 1.2f)
        val armR = base * 0.42f * scale
        val wristR = base * 0.28f * scale
        val thighR = base * (if (style == BodyStyle.CHICA) 0.62f else 0.56f) * scale
        val ankleR = base * 0.32f * scale

        fun drawSegment(p: Paint, x1: Float, y1: Float, r1: Float, x2: Float, y2: Float, r2: Float) {
            val dx = x2 - x1; val dy = y2 - y1
            val len = maxOf(1f, hypot(dx, dy))
            val nx = -dy / len; val ny = dx / len
            val path = Path().apply {
                moveTo(x1 + nx * r1, y1 + ny * r1)
                lineTo(x2 + nx * r2, y2 + ny * r2)
                lineTo(x2 - nx * r2, y2 - ny * r2)
                lineTo(x1 - nx * r1, y1 - ny * r1)
                close()
            }
            canvas.drawPath(path, p)
            canvas.drawCircle(x1, y1, r1, p)
            canvas.drawCircle(x2, y2, r2, p)
        }

        fun drawLimb(i1: Int, i2: Int, i3: Int, rStart: Float, rMid: Float, rEnd: Float) {
            val a = joints[i1]; val b = joints[i2]; val c = joints[i3]
            drawSegment(outlinePaint, a.x, a.y, rStart + outlineW, b.x, b.y, rMid + outlineW)
            drawSegment(outlinePaint, b.x, b.y, rMid + outlineW, c.x, c.y, rEnd + outlineW)
            drawSegment(fillPaint, a.x, a.y, rStart, b.x, b.y, rMid)
            drawSegment(fillPaint, b.x, b.y, rMid, c.x, c.y, rEnd)
        }

        // Piernas
        drawLimb(2, 9, 10, thighR, thighR * 0.72f, ankleR)
        drawLimb(2, 11, 12, thighR, thighR * 0.72f, ankleR)

        // Torso y Cuello
        val neck = joints[1]; val hip = joints[2]
        drawSegment(outlinePaint, neck.x, neck.y, base * 0.34f + outlineW, joints[0].x, joints[0].y, base * 0.34f + outlineW)
        drawSegment(outlinePaint, neck.x, neck.y + base * 0.3f, shW + outlineW, hip.x, hip.y, hipW + outlineW)
        drawSegment(fillPaint, neck.x, neck.y, base * 0.34f, joints[0].x, joints[0].y, base * 0.34f)
        drawSegment(fillPaint, neck.x, neck.y + base * 0.3f, shW, hip.x, hip.y, hipW)

        // Brazos
        drawLimb(3, 4, 5, armR, armR * 0.82f, wristR)
        drawLimb(6, 7, 8, armR, armR * 0.82f, wristR)

        // Cabeza Anime con mentón
        val head = joints[0]
        val hr = base * (if (style == BodyStyle.CHIBI) 2.25f else 1.55f)
        val ang = Math.toDegrees(atan2((head.y - neck.y).toDouble(), (head.x - neck.x).toDouble())).toFloat() + 90f
        canvas.save()
        canvas.rotate(ang, head.x, head.y)
        val headPath = Path().apply {
            addArc(head.x - hr, head.y - hr, head.x + hr, head.y + hr * 0.85f, 180f, 180f)
            quadTo(head.x + hr * 0.92f, head.y + hr * 0.85f, head.x, head.y + hr * 1.15f)
            quadTo(head.x - hr * 0.92f, head.y + hr * 0.85f, head.x - hr, head.y - hr * 0.08f)
            close()
        }
        val headStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = outlineW * 1.4f
            color = outlinePaint.color
        }
        canvas.drawPath(headPath, fillPaint)
        canvas.drawPath(headPath, headStroke)
        if (!asInkStamp) {
            val cross = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(120, 236, 72, 153)
                strokeWidth = 2.5f
            }
            canvas.drawLine(head.x, head.y - hr * 0.9f, head.x, head.y + hr * 1.05f, cross)
            canvas.drawLine(head.x - hr * 0.85f, head.y + hr * 0.15f, head.x + hr * 0.85f, head.y + hr * 0.15f, cross)
        }
        canvas.restore()

        // Bolitas para arrastrar (solo en modo guía)
        if (!asInkStamp) {
            val dotFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (dragMode) Color.argb(210, 236, 72, 153) else Color.argb(110, 100, 116, 139)
            }
            val dotRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE; strokeWidth = 3f; color = Color.WHITE
            }
            for (j in joints) {
                canvas.drawCircle(j.x, j.y, 15f, dotFill)
                canvas.drawCircle(j.x, j.y, 15f, dotRing)
            }
        }
    }
}
