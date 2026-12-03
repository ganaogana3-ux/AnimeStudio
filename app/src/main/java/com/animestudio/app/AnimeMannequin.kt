package com.animestudio.app

import android.graphics.*
import kotlin.math.*

class AnimeMannequin {

    enum class BodyStyle(val label: String) { CHICA("Chica"), CHICO("Chico"), CHIBI("Chibi") }
    enum class PosePreset(val label: String) { STAND("De Pie"), WAVE("Saludando"), ACTION("Acción"), SIT("Sentado") }
    data class Joint(var x: Float, var y: Float)

    var visible = false
    var dragMode = true
    var style = BodyStyle.CHICA
    var pose = PosePreset.STAND

    var hair = MannequinWardrobe.HairStyle.NONE
    var face = MannequinWardrobe.FaceExpr.NONE
    var outfit = MannequinWardrobe.OutfitStyle.NONE
    var hairColor = Color.rgb(45, 35, 55)
    var eyeColor = Color.rgb(56, 152, 236)
    var outfitColor = Color.rgb(236, 72, 153)

    val joints = Array(11) { Joint(0f, 0f) }
    private var poseA: Array<Joint>? = null
    private var poseB: Array<Joint>? = null

    private var initW = 0f; private var initH = 0f; private var unit = 50f

    fun isDressed() = hair != MannequinWardrobe.HairStyle.NONE ||
        face != MannequinWardrobe.FaceExpr.NONE ||
        outfit != MannequinWardrobe.OutfitStyle.NONE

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
        if (initW != w || initH != h) { initW = w; initH = h; applyPose(w, h, pose) }
    }

    fun savePoseA() { poseA = Array(joints.size) { Joint(joints[it].x, joints[it].y) } }
    fun hasPoseA() = poseA != null
    fun savePoseB() { poseB = Array(joints.size) { Joint(joints[it].x, joints[it].y) } }

    fun restorePoseB() {
        val b = poseB ?: return
        for (i in joints.indices) { joints[i].x = b[i].x; joints[i].y = b[i].y }
    }

    fun setInterpolatedPose(t: Float) {
        val a = poseA ?: return; val b = poseB ?: return
        val s = t * t * (3f - 2f * t)
        for (i in joints.indices) {
            joints[i].x = a[i].x + (b[i].x - a[i].x) * s
            joints[i].y = a[i].y + (b[i].y - a[i].y) * s
        }
        enforceBones()
    }

    private fun enforceBones() {
        setAtDist(joints[2].x, joints[2].y, joints[1].x, joints[1].y, torsoLen(), joints[1])
        setAtDist(joints[1].x, joints[1].y, joints[0].x, joints[0].y, neckLen(), joints[0])
        val anc = anchors()
        solveIK(anc.ls.x, anc.ls.y, joints[3], joints[4], joints[4].x, joints[4].y, upperArmLen(), foreArmLen())
        solveIK(anc.rs.x, anc.rs.y, joints[5], joints[6], joints[6].x, joints[6].y, upperArmLen(), foreArmLen())
        solveIK(anc.lh.x, anc.lh.y, joints[7], joints[8], joints[8].x, joints[8].y, thighLen(), calfLen())
        solveIK(anc.rh.x, anc.rh.y, joints[9], joints[10], joints[10].x, joints[10].y, thighLen(), calfLen())
    }

    fun applyPose(w: Float, h: Float, p: PosePreset) {
        pose = p; if (w <= 0f || h <= 0f) return
        unit = minOf(w, h) * 0.085f
        val cx = w * 0.5f; val hipY = h * 0.50f
        joints[2] = Joint(cx, hipY)
        joints[1] = Joint(cx, hipY - torsoLen())
        joints[0] = Joint(cx, joints[1].y - neckLen())
        val (ls, rs, lh, rh) = anchors()
        val ua = upperArmLen(); val fa = foreArmLen(); val tl = thighLen(); val cl = calfLen()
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
                applyPose(w, h, PosePreset.STAND); pose = PosePreset.WAVE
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
        val cx = joints[1].x; val cy = joints[1].y; val hx = joints[2].x; val hy = joints[2].y
        val dx = cx - hx; val dy = cy - hy; val len = maxOf(1f, hypot(dx, dy))
        val px = -dy / len; val py = dx / len
        return Anchors(
            PointF(cx - px * shHalfW(), cy - py * shHalfW()),
            PointF(cx + px * shHalfW(), cy + py * shHalfW()),
            PointF(hx - px * hipHalfW() * 0.56f, hy - py * hipHalfW() * 0.56f),
            PointF(hx + px * hipHalfW() * 0.56f, hy + py * hipHalfW() * 0.56f), px, py
        )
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
        val dx = tx - ax; val dy = ty - ay; val d = maxOf(0.001f, hypot(dx, dy))
        j.x = ax + dx / d * dist; j.y = ay + dy / d * dist
    }

    private fun solveIK(ax: Float, ay: Float, mid: Joint, end: Joint, tx: Float, ty: Float, l1: Float, l2: Float) {
        val dx = tx - ax; val dy = ty - ay; val rawD = maxOf(0.001f, hypot(dx, dy))
        val d = rawD.coerceIn(abs(l1 - l2) + 4f, l1 + l2 - 2f)
        end.x = ax + dx / rawD * d; end.y = ay + dy / rawD * d
        val cosA = ((l1 * l1 + d * d - l2 * l2) / (2f * l1 * d)).coerceIn(-1f, 1f)
        val baseAng = atan2(end.y - ay, end.x - ax); val bend = acos(cosA)
        val x1 = ax + cos(baseAng + bend) * l1; val y1 = ay + sin(baseAng + bend) * l1
        val x2 = ax + cos(baseAng - bend) * l1; val y2 = ay + sin(baseAng - bend) * l1
        if (hypot(x1 - mid.x, y1 - mid.y) <= hypot(x2 - mid.x, y2 - mid.y)) { mid.x = x1; mid.y = y1 } else { mid.x = x2; mid.y = y2 }
    }

    fun dragJoint(idx: Int, nx: Float, ny: Float) {
        val a = anchors()
        when (idx) {
            2 -> { val dx = nx - joints[2].x; val dy = ny - joints[2].y; for (j in joints) { j.x += dx; j.y += dy } }
            1 -> {
                val ox = joints[1].x; val oy = joints[1].y
                setAtDist(joints[2].x, joints[2].y, nx, ny, torsoLen(), joints[1])
                joints[0].x += joints[1].x - ox; joints[0].y += joints[1].y - oy
                val na = anchors()
                solveIK(na.ls.x, na.ls.y, joints[3], joints[4], joints[4].x, joints[4].y, upperArmLen(), foreArmLen())
                solveIK(na.rs.x, na.rs.y, joints[5], joints[6], joints[6].x, joints[6].y, upperArmLen(), foreArmLen())
            }
            0 -> setAtDist(joints[1].x, joints[1].y, nx, ny, neckLen(), joints[0])
            3 -> { setAtDist(a.ls.x, a.ls.y, nx, ny, upperArmLen(), joints[3]); setAtDist(joints[3].x, joints[3].y, joints[4].x, joints[4].y, foreArmLen(), joints[4]) }
            4 -> solveIK(a.ls.x, a.ls.y, joints[3], joints[4], nx, ny, upperArmLen(), foreArmLen())
            5 -> { setAtDist(a.rs.x, a.rs.y, nx, ny, upperArmLen(), joints[5]); setAtDist(joints[5].x, joints[5].y, joints[6].x, joints[6].y, foreArmLen(), joints[6]) }
            6 -> solveIK(a.rs.x, a.rs.y, joints[5], joints[6], nx, ny, upperArmLen(), foreArmLen())
            7 -> { setAtDist(a.lh.x, a.lh.y, nx, ny, thighLen(), joints[7]); setAtDist(joints[7].x, joints[7].y, joints[8].x, joints[8].y, calfLen(), joints[8]) }
            8 -> solveIK(a.lh.x, a.lh.y, joints[7], joints[8], nx, ny, thighLen(), calfLen())
            9 -> { setAtDist(a.rh.x, a.rh.y, nx, ny, thighLen(), joints[9]); setAtDist(joints[9].x, joints[9].y, joints[10].x, joints[10].y, calfLen(), joints[10]) }
            10 -> solveIK(a.rh.x, a.rh.y, joints[9], joints[10], nx, ny, thighLen(), calfLen())
        }
    }

    fun draw(canvas: Canvas, w: Float, h: Float, asInkStamp: Boolean) {
        ensureInit(w, h)
        val a = anchors()
        val dressed = isDressed()
        val alpha = if (asInkStamp) 255 else if (dressed) 225 else 145
        val inkColor = if (asInkStamp || dressed) Color.rgb(24, 20, 34) else Color.rgb(55, 95, 190)
        val skinColor = if (dressed) Color.rgb(255, 224, 200) else if (asInkStamp) Color.WHITE else Color.rgb(225, 240, 255)
        val hasOutfit = outfit != MannequinWardrobe.OutfitStyle.NONE
        val topColor = when (outfit) {
            MannequinWardrobe.OutfitStyle.UNIFORM -> Color.rgb(245, 247, 255)
            MannequinWardrobe.OutfitStyle.JACKET -> outfitColor
            MannequinWardrobe.OutfitStyle.CASUAL -> outfitColor
            else -> skinColor
        }
        val sleeveColor = if (outfit == MannequinWardrobe.OutfitStyle.CASUAL) outfitColor else topColor
        val bottomColor = if (outfit == MannequinWardrobe.OutfitStyle.UNIFORM) Color.rgb(42, 52, 84) else Color.rgb(52, 60, 82)
        val shoeColor = Color.rgb(40, 36, 48)

        val scale = if (style == BodyStyle.CHIBI) 0.92f else 1.0f
        val ow = if (asInkStamp || dressed) 4.5f else 3f
        val outP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = inkColor; this.alpha = alpha }
        val fillP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; this.alpha = alpha }

        val armR = unit * 0.24f * scale; val wristR = unit * 0.16f * scale
        val thighR = unit * (if (style == BodyStyle.CHICA) 0.38f else 0.34f) * scale
        val kneeR = unit * 0.24f * scale; val ankleR = unit * 0.17f * scale

        fun seg(p: Paint, x1: Float, y1: Float, r1: Float, x2: Float, y2: Float, r2: Float) {
            val dx = x2 - x1; val dy = y2 - y1; val len = maxOf(1f, hypot(dx, dy))
            val nx = -dy / len; val ny = dx / len
            val path = Path().apply {
                moveTo(x1 + nx * r1, y1 + ny * r1); lineTo(x2 + nx * r2, y2 + ny * r2)
                lineTo(x2 - nx * r2, y2 - ny * r2); lineTo(x1 - nx * r1, y1 - ny * r1); close()
            }
            canvas.drawPath(path, p); canvas.drawCircle(x1, y1, r1, p); canvas.drawCircle(x2, y2, r2, p)
        }

        fun drawLeg(ax: Float, ay: Float, jMid: Joint, jEnd: Joint) {
            seg(outP, ax, ay, thighR + ow, jMid.x, jMid.y, kneeR + ow)
            seg(outP, jMid.x, jMid.y, kneeR + ow, jEnd.x, jEnd.y, ankleR + ow)
            canvas.drawOval(jEnd.x - ankleR * 1.4f - ow, jEnd.y - ankleR - ow, jEnd.x + ankleR * 1.4f + ow, jEnd.y + ankleR * 1.2f + ow, outP)

            fillP.color = if (hasOutfit && !(outfit == MannequinWardrobe.OutfitStyle.UNIFORM && style == BodyStyle.CHICA)) bottomColor else skinColor
            fillP.alpha = alpha
            seg(fillP, ax, ay, thighR, jMid.x, jMid.y, kneeR)
            fillP.color = if (outfit == MannequinWardrobe.OutfitStyle.UNIFORM && style == BodyStyle.CHICA) Color.rgb(245, 245, 252) else if (hasOutfit) bottomColor else skinColor
            fillP.alpha = alpha
            seg(fillP, jMid.x, jMid.y, kneeR, jEnd.x, jEnd.y, ankleR)
            fillP.color = if (hasOutfit) shoeColor else skinColor; fillP.alpha = alpha
            canvas.drawOval(jEnd.x - ankleR * 1.4f, jEnd.y - ankleR, jEnd.x + ankleR * 1.4f, jEnd.y + ankleR * 1.2f, fillP)
        }

        fun drawArm(ax: Float, ay: Float, jMid: Joint, jEnd: Joint) {
            seg(outP, ax, ay, armR + ow, jMid.x, jMid.y, armR * 0.82f + ow)
            seg(outP, jMid.x, jMid.y, armR * 0.82f + ow, jEnd.x, jEnd.y, wristR + ow)
            canvas.drawCircle(jEnd.x, jEnd.y, wristR * 1.25f + ow, outP)

            fillP.color = if (hasOutfit) sleeveColor else skinColor; fillP.alpha = alpha
            seg(fillP, ax, ay, armR, jMid.x, jMid.y, armR * 0.82f)
            fillP.color = if (outfit == MannequinWardrobe.OutfitStyle.JACKET || outfit == MannequinWardrobe.OutfitStyle.UNIFORM) sleeveColor else skinColor
            fillP.alpha = alpha
            seg(fillP, jMid.x, jMid.y, armR * 0.82f, jEnd.x, jEnd.y, wristR)
            fillP.color = skinColor; fillP.alpha = alpha
            canvas.drawCircle(jEnd.x, jEnd.y, wristR * 1.25f, fillP)
        }

        // 1. Pelo trasero (detrás del cuello y hombros)
        val head = joints[0]; val chest = joints[1]; val hip = joints[2]
        val hr = unit * (if (style == BodyStyle.CHIBI) 1.32f else 0.88f)
        val ang = Math.toDegrees(atan2((head.y - chest.y).toDouble(), (head.x - chest.x).toDouble())).toFloat() + 90f
        canvas.save(); canvas.rotate(ang, head.x, head.y)
        MannequinWardrobe.drawBackHair(canvas, hair, head.x, head.y, hr, hairColor, inkColor, alpha)
        canvas.restore()

        // 2. Piernas
        drawLeg(a.lh.x, a.lh.y, joints[7], joints[8])
        drawLeg(a.rh.x, a.rh.y, joints[9], joints[10])

        // 3. Cuello y Torso
        seg(outP, chest.x, chest.y, unit * 0.22f + ow, head.x, head.y, unit * 0.20f + ow)
        fillP.color = skinColor; fillP.alpha = alpha
        seg(fillP, chest.x, chest.y, unit * 0.22f, head.x, head.y, unit * 0.20f)

        val waistX = hip.x + (chest.x - hip.x) * 0.36f; val waistY = hip.y + (chest.y - hip.y) * 0.36f
        val waistW = unit * (if (style == BodyStyle.CHICA) 0.56f else if (style == BodyStyle.CHIBI) 0.82f else 0.78f)
        val hw = hipHalfW()
        val torsoPath = Path().apply {
            moveTo(a.ls.x, a.ls.y); lineTo(a.rs.x, a.rs.y)
            quadTo(waistX + a.px * waistW, waistY + a.py * waistW, hip.x + a.px * hw, hip.y + a.py * hw)
            quadTo(hip.x, hip.y + unit * 0.55f, hip.x - a.px * hw, hip.y - a.py * hw)
            quadTo(waistX - a.px * waistW, waistY - a.py * waistW, a.ls.x, a.ls.y); close()
        }
        fillP.color = topColor; fillP.alpha = alpha
        val torsoOut = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = ow * 2f; strokeJoin = Paint.Join.ROUND; color = inkColor; this.alpha = alpha }
        canvas.drawPath(torsoPath, fillP); canvas.drawPath(torsoPath, torsoOut)

        // Detalles de ropa (moño de uniforme o falda o camiseta interior de chaqueta)
        if (outfit == MannequinWardrobe.OutfitStyle.UNIFORM) {
            fillP.color = outfitColor; fillP.alpha = alpha
            canvas.drawCircle(chest.x, chest.y + unit * 0.35f, unit * 0.24f, fillP)
            if (style == BodyStyle.CHICA) {
                val skirt = Path().apply {
                    moveTo(waistX - a.px * waistW, waistY - a.py * waistW)
                    lineTo(waistX + a.px * waistW, waistY + a.py * waistW)
                    lineTo(hip.x + a.px * hw * 1.45f - (chest.x - hip.x) * 0.3f, hip.y + a.py * hw * 1.45f - (chest.y - hip.y) * 0.3f)
                    lineTo(hip.x - a.px * hw * 1.45f - (chest.x - hip.x) * 0.3f, hip.y - a.py * hw * 1.45f - (chest.y - hip.y) * 0.3f)
                    close()
                }
                fillP.color = bottomColor; fillP.alpha = alpha
                canvas.drawPath(skirt, fillP); canvas.drawPath(skirt, torsoOut)
            }
        } else if (outfit == MannequinWardrobe.OutfitStyle.JACKET) {
            val tee = Path().apply {
                moveTo(chest.x - a.px * shHalfW() * 0.38f, chest.y - a.py * shHalfW() * 0.38f)
                lineTo(chest.x + a.px * shHalfW() * 0.38f, chest.y + a.py * shHalfW() * 0.38f)
                lineTo(hip.x + a.px * hw * 0.35f, hip.y + a.py * hw * 0.35f)
                lineTo(hip.x - a.px * hw * 0.35f, hip.y - a.py * hw * 0.35f)
                close()
            }
            fillP.color = Color.WHITE; fillP.alpha = alpha
            canvas.drawPath(tee, fillP); canvas.drawPath(tee, torsoOut)
        }

        // 4. Brazos
        drawArm(a.ls.x, a.ls.y, joints[3], joints[4])
        drawArm(a.rs.x, a.rs.y, joints[5], joints[6])

        // 5. Cabeza + Expresión + Flequillo
        canvas.save(); canvas.rotate(ang, head.x, head.y)
        val headPath = Path().apply {
            addArc(head.x - hr, head.y - hr, head.x + hr, head.y + hr * 0.85f, 180f, 180f)
            quadTo(head.x + hr * 0.92f, head.y + hr * 0.85f, head.x, head.y + hr * 1.15f)
            quadTo(head.x - hr * 0.92f, head.y + hr * 0.85f, head.x - hr, head.y - hr * 0.08f)
            close()
        }
        fillP.color = skinColor; fillP.alpha = alpha
        val headStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = ow * 1.6f; color = inkColor; this.alpha = alpha }
        canvas.drawPath(headPath, fillP); canvas.drawPath(headPath, headStroke)
        if (!asInkStamp && !dressed) {
            val cross = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(120, 236, 72, 153); strokeWidth = 2.5f }
            canvas.drawLine(head.x, head.y - hr * 0.9f, head.x, head.y + hr * 1.05f, cross)
            canvas.drawLine(head.x - hr * 0.85f, head.y + hr * 0.15f, head.x + hr * 0.85f, head.y + hr * 0.15f, cross)
        }
        MannequinWardrobe.drawFace(canvas, face, head.x, head.y, hr, eyeColor, inkColor, alpha)
        MannequinWardrobe.drawFrontHair(canvas, hair, head.x, head.y, hr, hairColor, inkColor, alpha)
        canvas.restore()

        if (!asInkStamp) {
            val dotFill = Paint(Paint.ANTI_ALIAS_FLAG)
            val dotRing = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 3f; color = Color.WHITE }
            for (i in joints.indices) {
                dotFill.color = when {
                    !dragMode -> Color.argb(90, 100, 116, 139)
                    i == 2 -> Color.argb(230, 16, 185, 129)
                    else -> Color.argb(200, 236, 72, 153)
                }
                val r = if (i == 2) 18f else 13f
                canvas.drawCircle(joints[i].x, joints[i].y, r, dotFill)
                canvas.drawCircle(joints[i].x, joints[i].y, r, dotRing)
            }
        }
    }
}
