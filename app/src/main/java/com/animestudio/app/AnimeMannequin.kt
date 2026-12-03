package com.animestudio.app

import android.graphics.*
import kotlin.math.*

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
    // 0:head, 1:chest, 2:hip, 3:lElbow, 4:lHand, 5:rElbow, 6:rHand, 7:lKnee, 8:lFoot, 9:rKnee, 10:rFoot
    val joints = Array(11) { Joint(0f, 0f) }

    private var initW = 0f
    private var initH = 0f
    private var unit = 50f

    private fun neckLen() = unit * (if (style == BodyStyle.CHIBI) 1.55f else 1.40f)
    private fun torsoLen() = unit * (if (style == BodyStyle.CHIBI) 1.95f else 2.75f)
    private fun shHalfW() = unit * (if (style == BodyStyle.CHICO) 1.30f else if (style == BodyStyle.CHIBI) 0.90f else 1.02f)
    private fun hipHalfW() = unit * (if (style == BodyStyle.CHICO) 0.88f else if (style == BodyStyle.CHIBI) 0.85f else 1.02f)
    private fun upperArmLen() = unit * (if (style == BodyStyle.CHIBI) 1.05f else 1.45f)
    private fun foreArmLen() = unit * (if (style == BodyStyle.CHIBI) 0.95f else 1.38f)
    private fun thighLen() = unit * (if (style == BodyStyle.CHIBI) 1.15f else 1.95f)
    private fun calfLen() = unit * (if (style == BodyStyle.CHIBI) 1.10f else 1.90f)

    fun ensureInit(w: Float, h: Float) {
        if (w <= 0f || h <= 0f) return
        if (initW != w || initH != h) {
            initW = w; initH = h
            applyPose(w, h, pose)
        }
    }

    fun applyPose(w: Float, h: Float, p: PosePreset) {
        pose = p
        if (w <= 0f || h <= 0f) return
        unit = minOf(w, h) * 0.085f
        val cx = w * 0.5f
        val hipY = h * 0.50f
        val chestY = hipY - torsoLen()
        val headY = chestY - neckLen()

        joints[2] = Joint(cx, hipY)
        joints[1] = Joint(cx, chestY)
        joints[0] = Joint(cx, headY)

        val (ls, rs, lh, rh) = anchors()
        val ua = upperArmLen(); val fa = foreArmLen()
        val tl = thighLen(); val cl = calfLen()

        when (p) {
            PosePreset.STAND -> {
                joints[3] = Joint(ls.x - ua * 0.35f, ls.y + ua * 0.93f)
                joints[4] = Joint(joints[3].x - fa * 0.15f, joints[3].y + fa * 0.98f)
                joints[5] = Joint(rs.x + ua * 0.35f, rs.y + ua * 0.93f)
                joints[6] = Joint(joints[5].x + fa * 0.15f, joints[5].y + fa * 0.98f)
                joints[7] = Joint(lh.x - tl * 0.08f, lh.y + tl * 0.99f)
                joints[8] = Joint(joints[7].x - cl * 0.05f, joints[7].y + cl * 0.99f)
                joints[9] = Joint(rh.x + tl * 0.08f, rh.y + tl * 0.99f)
                joints[10] = Joint(joints[9].x + cl * 0.05f, joints[9].y + cl * 0.99f)
            }
            PosePreset.WAVE -> {
                applyPose(w, h, PosePreset.STAND)
                pose = PosePreset.WAVE
                joints[5] = Joint(rs.x + ua * 0.92f, rs.y - ua * 0.38f)
                joints[6] = Joint(joints[5].x - fa * 0.25f, joints[5].y - fa * 0.96f)
            }
            PosePreset.ACTION -> {
                joints[1] = Joint(cx + torsoLen() * 0.18f, hipY - torsoLen() * 0.98f)
                joints[0] = Joint(joints[1].x + neckLen() * 0.2f, joints[1].y - neckLen() * 0.98f)
                val (aLs, aRs, aLh, aRh) = anchors()
                joints[3] = Joint(aLs.x - ua * 0.85f, aLs.y + ua * 0.52f)
                joints[4] = Joint(joints[3].x - fa * 0.7f, joints[3].y - fa * 0.71f)
                joints[5] = Joint(aRs.x + ua * 0.85f, aRs.y + ua * 0.52f)
                joints[6] = Joint(joints[5].x + fa * 0.65f, joints[5].y - fa * 0.75f)
                joints[7] = Joint(aLh.x - tl * 0.75f, aLh.y + tl * 0.66f)
                joints[8] = Joint(joints[7].x - cl * 0.4f, joints[7].y + cl * 0.91f)
                joints[9] = Joint(aRh.x + tl * 0.65f, aRh.y + tl * 0.75f)
                joints[10] = Joint(joints[9].x + cl * 0.25f, joints[9].y + cl * 0.96f)
            }
            PosePreset.SIT -> {
                joints[3] = Joint(ls.x - ua * 0.4f, ls.y + ua * 0.91f)
                joints[4] = Joint(joints[3].x + fa * 0.7f, joints[3].y + fa * 0.71f)
                joints[5] = Joint(rs.x + ua * 0.4f, rs.y + ua * 0.91f)
                joints[6] = Joint(joints[5].x - fa * 0.7f, joints[5].y + fa * 0.71f)
                joints[7] = Joint(lh.x - tl * 0.65f, lh.y + tl * 0.75f)
                joints[8] = Joint(joints[7].x + cl * 0.35f, joints[7].y + cl * 0.93f)
                joints[9] = Joint(rh.x + tl * 0.65f, rh.y + tl * 0.75f)
                joints[10] = Joint(joints[9].x - cl * 0.35f, joints[9].y + cl * 0.93f)
            }
        }
    }

    private data class Anchors(val ls: PointF, val rs: PointF, val lh: PointF, val rh: PointF, val px: Float, val py: Float)

    private fun anchors(): Anchors {
        val cx = joints[1].x; val cy = joints[1].y
        val hx = joints[2].x; val hy = joints[2].y
        val dx = cx - hx; val dy = cy - hy
        val len = maxOf(1f, hypot(dx, dy))
        // Perpendicular derecho del torso (desde cadera hacia pecho)
        val px = -dy / len; val py = dx / len
        val ls = PointF(cx - px * shHalfW(), cy - py * shHalfW())
        val rs = PointF(cx + px * shHalfW(), cy + py * shHalfW())
        val lh = PointF(hx - px * hipHalfW() * 0.56f, hy - py * hipHalfW() * 0.56f)
        val rh = PointF(hx + px * hipHalfW() * 0.56f, hy + py * hipHalfW() * 0.56f)
        return Anchors(ls, rs, lh, rh, px, py)
    }

    fun findClosestJoint(x: Float, y: Float, maxDist: Float = 68f): Int {
        var best = -1; var bestD = maxDist
        for (i in joints.indices) {
            val d = hypot(joints[i].x - x, joints[i].y - y)
            if (d < bestD) { bestD = d; best = i }
        }
        return best
    }

    private fun setAtDist(ax: Float, ay: Float, tx: Float, ty: Float, dist: Float, j: Joint) {
        val dx = tx - ax; val dy = ty - ay
        val d = maxOf(0.001f, hypot(dx, dy))
        j.x = ax + dx / d * dist
        j.y = ay + dy / d * dist
    }

    private fun solveIK(ax: Float, ay: Float, mid: Joint, end: Joint, tx: Float, ty: Float, l1: Float, l2: Float) {
        val dx = tx - ax; val dy = ty - ay
        val rawD = maxOf(0.001f, hypot(dx, dy))
        val minD = abs(l1 - l2) + 4f
        val maxD = l1 + l2 - 2f
        val d = rawD.coerceIn(minD, maxD)
        end.x = ax + dx / rawD * d
        end.y = ay + dy / rawD * d

        val cosA = ((l1 * l1 + d * d - l2 * l2) / (2f * l1 * d)).coerceIn(-1f, 1f)
        val baseAng = atan2(end.y - ay, end.x - ax)
        val bend = acos(cosA)

        val x1 = ax + cos(baseAng + bend) * l1; val y1 = ay + sin(baseAng + bend) * l1
        val x2 = ax + cos(baseAng - bend) * l1; val y2 = ay + sin(baseAng - bend) * l1
        if (hypot(x1 - mid.x, y1 - mid.y) <= hypot(x2 - mid.x, y2 - mid.y)) {
            mid.x = x1; mid.y = y1
        } else {
            mid.x = x2; mid.y = y2
        }
    }

    fun dragJoint(idx: Int, nx: Float, ny: Float) {
        when (idx) {
            2 -> {
                val dx = nx - joints[2].x; val dy = ny - joints[2].y
                for (j in joints) { j.x += dx; j.y += dy }
            }
            1 -> {
                val ox = joints[1].x; val oy = joints[1].y
                setAtDist(joints[2].x, joints[2].y, nx, ny, torsoLen(), joints[1])
                val dx = joints[1].x - ox; val dy = joints[1].y - oy
                joints[0].x += dx; joints[0].y += dy
                val (ls, rs) = anchors()
                solveIK(ls.x, ls.y, joints[3], joints[4], joints[4].x, joints[4].y, upperArmLen(), foreArmLen())
                solveIK(rs.x, rs.y, joints[5], joints[6], joints[6].x, joints[6].y, upperArmLen(), foreArmLen())
            }
            0 -> setAtDist(joints[1].x, joints[1].y, nx, ny, neckLen(), joints[0])
            3 -> {
                val a = anchors()
                setAtDist(a.ls.x, a.ls.y, nx, ny, upperArmLen(), joints[3])
                setAtDist(joints[3].x, joints[3].y, joints[4].x, joints[4].y, foreArmLen(), joints[4])
            }
            4 -> {
                val a = anchors()
                solveIK(a.ls.x, a.ls.y, joints[3], joints[4], nx, ny, upperArmLen(), foreArmLen())
            }
            5 -> {
                val a = anchors()
                setAtDist(a.rs.x, a.rs.y, nx, ny, upperArmLen(), joints[5])
                setAtDist(joints[5].x, joints[5].y, joints[6].x, joints[6].y, foreArmLen(), joints[6])
            }
            6 -> {
                val a = anchors()
                solveIK(a.rs.x, a.rs.y, joints[5], joints[6], nx, ny, upperArmLen(), foreArmLen())
            }
            7 -> {
                val a = anchors()
                setAtDist(a.lh.x, a.lh.y, nx, ny, thighLen(), joints[7])
                setAtDist(joints[7].x, joints[7].y, joints[8].x, joints[8].y, calfLen(), joints[8])
            }
            8 -> {
                val a = anchors()
                solveIK(a.lh.x, a.lh.y, joints[7], joints[8], nx, ny, thighLen(), calfLen())
            }
            9 -> {
                val a = anchors()
                setAtDist(a.rh.x, a.rh.y, nx, ny, thighLen(), joints[9])
                setAtDist(joints[9].x, joints[9].y, joints[10].x, joints[10].y, calfLen(), joints[10])
            }
            10 -> {
                val a = anchors()
                solveIK(a.rh.x, a.rh.y, joints[9], joints[10], nx, ny, thighLen(), calfLen())
            }
        }
    }

    fun draw(canvas: Canvas, w: Float, h: Float, asInkStamp: Boolean) {
        ensureInit(w, h)
        val a = anchors()
        val scale = if (style == BodyStyle.CHIBI) 0.92f else 1.0f
        val ow = if (asInkStamp) 5f else 3f

        val outP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = if (asInkStamp) Color.BLACK else Color.argb(175, 55, 95, 190)
        }
        val fillP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = if (asInkStamp) Color.WHITE else Color.argb(120, 225, 240, 255)
        }

        val armR = unit * 0.24f * scale
        val wristR = unit * 0.16f * scale
        val thighR = unit * (if (style == BodyStyle.CHICA) 0.38f else 0.34f) * scale
        val kneeR = unit * 0.24f * scale
        val ankleR = unit * 0.17f * scale

        fun seg(p: Paint, x1: Float, y1: Float, r1: Float, x2: Float, y2: Float, r2: Float) {
            val dx = x2 - x1; val dy = y2 - y1
            val len = maxOf(1f, hypot(dx, dy))
            val nx = -dy / len; val ny = dx / len
            val path = Path().apply {
                moveTo(x1 + nx * r1, y1 + ny * r1); lineTo(x2 + nx * r2, y2 + ny * r2)
                lineTo(x2 - nx * r2, y2 - ny * r2); lineTo(x1 - nx * r1, y1 - ny * r1); close()
            }
            canvas.drawPath(path, p); canvas.drawCircle(x1, y1, r1, p); canvas.drawCircle(x2, y2, r2, p)
        }

        fun limb(ax: Float, ay: Float, jMid: Joint, jEnd: Joint, r1: Float, r2: Float, r3: Float, foot: Boolean) {
            seg(outP, ax, ay, r1 + ow, jMid.x, jMid.y, r2 + ow)
            seg(outP, jMid.x, jMid.y, r2 + ow, jEnd.x, jEnd.y, r3 + ow)
            if (foot) canvas.drawOval(jEnd.x - r3 * 1.4f - ow, jEnd.y - r3 - ow, jEnd.x + r3 * 1.4f + ow, jEnd.y + r3 * 1.2f + ow, outP)
            else canvas.drawCircle(jEnd.x, jEnd.y, r3 * 1.25f + ow, outP)

            seg(fillP, ax, ay, r1, jMid.x, jMid.y, r2)
            seg(fillP, jMid.x, jMid.y, r2, jEnd.x, jEnd.y, r3)
            if (foot) canvas.drawOval(jEnd.x - r3 * 1.4f, jEnd.y - r3, jEnd.x + r3 * 1.4f, jEnd.y + r3 * 1.2f, fillP)
            else canvas.drawCircle(jEnd.x, jEnd.y, r3 * 1.25f, fillP)
        }

        // Piernas
        limb(a.lh.x, a.lh.y, joints[7], joints[8], thighR, kneeR, ankleR, true)
        limb(a.rh.x, a.rh.y, joints[9], joints[10], thighR, kneeR, ankleR, true)

        // Cuello + Torso Anatómico (Pecho - Cintura - Cadera)
        val chest = joints[1]; val hip = joints[2]
        seg(outP, chest.x, chest.y, unit * 0.22f + ow, joints[0].x, joints[0].y, unit * 0.20f + ow)
        seg(fillP, chest.x, chest.y, unit * 0.22f, joints[0].x, joints[0].y, unit * 0.20f)

        val waistX = hip.x + (chest.x - hip.x) * 0.36f
        val waistY = hip.y + (chest.y - hip.y) * 0.36f
        val waistW = unit * (if (style == BodyStyle.CHICA) 0.56f else if (style == BodyStyle.CHIBI) 0.82f else 0.78f)
        val hw = hipHalfW()

        val torsoPath = Path().apply {
            moveTo(a.ls.x, a.ls.y)
            lineTo(a.rs.x, a.rs.y)
            quadTo(waistX + a.px * waistW, waistY + a.py * waistW, hip.x + a.px * hw, hip.y + a.py * hw)
            quadTo(hip.x, hip.y + unit * 0.55f, hip.x - a.px * hw, hip.y - a.py * hw)
            quadTo(waistX - a.px * waistW, waistY - a.py * waistW, a.ls.x, a.ls.y)
            close()
        }
        val torsoOut = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = ow * 2f; strokeJoin = Paint.Join.ROUND; color = outP.color
        }
        canvas.drawPath(torsoPath, fillP)
        canvas.drawPath(torsoPath, torsoOut)

        // Brazos
        limb(a.ls.x, a.ls.y, joints[3], joints[4], armR, armR * 0.82f, wristR, false)
        limb(a.rs.x, a.rs.y, joints[5], joints[6], armR, armR * 0.82f, wristR, false)

        // Cabeza Anime
        val head = joints[0]
        val hr = unit * (if (style == BodyStyle.CHIBI) 1.32f else 0.88f)
        val ang = Math.toDegrees(atan2((head.y - chest.y).toDouble(), (head.x - chest.x).toDouble())).toFloat() + 90f
        canvas.save()
        canvas.rotate(ang, head.x, head.y)
        val headPath = Path().apply {
            addArc(head.x - hr, head.y - hr, head.x + hr, head.y + hr * 0.85f, 180f, 180f)
            quadTo(head.x + hr * 0.92f, head.y + hr * 0.85f, head.x, head.y + hr * 1.15f)
            quadTo(head.x - hr * 0.92f, head.y + hr * 0.85f, head.x - hr, head.y - hr * 0.08f)
            close()
        }
        val headStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = ow * 1.6f; color = outP.color
        }
        canvas.drawPath(headPath, fillP)
        canvas.drawPath(headPath, headStroke)
        if (!asInkStamp) {
            val cross = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(120, 236, 72, 153); strokeWidth = 2.5f }
            canvas.drawLine(head.x, head.y - hr * 0.9f, head.x, head.y + hr * 1.05f, cross)
            canvas.drawLine(head.x - hr * 0.85f, head.y + hr * 0.15f, head.x + hr * 0.85f, head.y + hr * 0.15f, cross)
        }
        canvas.restore()

        if (!asInkStamp) {
            val dotFill = Paint(Paint.ANTI_ALIAS_FLAG)
            val dotRing = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 3f; color = Color.WHITE }
            for (i in joints.indices) {
                dotFill.color = when {
                    !dragMode -> Color.argb(100, 100, 116, 139)
                    i == 2 -> Color.argb(230, 16, 185, 129) // Cadera verde = mueve todo el cuerpo
                    else -> Color.argb(220, 236, 72, 153)
                }
                val r = if (i == 2) 19f else 14f
                canvas.drawCircle(joints[i].x, joints[i].y, r, dotFill)
                canvas.drawCircle(joints[i].x, joints[i].y, r, dotRing)
            }
        }
    }
}
