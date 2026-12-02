package com.animestudio.app

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

object AnimeFilters {

    fun photoToManga(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)

        val gray = IntArray(w * h)
        for (i in pixels.indices) {
            val c = pixels[i]
            val r = (c shr 16) and 0xFF
            val g = (c shr 8) and 0xFF
            val b = c and 0xFF
            gray[i] = (77 * r + 150 * g + 29 * b) shr 8
        }

        val out = IntArray(w * h)
        for (y in 0 until h) {
            for (x in 0 until w) {
                val idx = y * w + x
                if (x == 0 || y == 0 || x == w - 1 || y == h - 1) {
                    out[idx] = Color.WHITE
                    continue
                }
                val gx = -gray[(y - 1) * w + (x - 1)] + gray[(y - 1) * w + (x + 1)] -
                    2 * gray[y * w + (x - 1)] + 2 * gray[y * w + (x + 1)] -
                    gray[(y + 1) * w + (x - 1)] + gray[(y + 1) * w + (x + 1)]
                val gy = -gray[(y - 1) * w + (x - 1)] - 2 * gray[(y - 1) * w + x] - gray[(y - 1) * w + (x + 1)] +
                    gray[(y + 1) * w + (x - 1)] + 2 * gray[(y + 1) * w + x] + gray[(y + 1) * w + (x + 1)]
                val edge = abs(gx) + abs(gy)
                val lum = gray[idx]

                out[idx] = when {
                    edge > 105 -> Color.rgb(18, 18, 24)
                    lum < 58 -> Color.rgb(22, 22, 28)
                    lum < 128 -> {
                        if ((x + y) % 4 == 0 && (x - y).mod(4) == 0) Color.rgb(35, 35, 45)
                        else Color.WHITE
                    }
                    else -> Color.WHITE
                }
            }
        }
        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
    }

    fun photoToAnime(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)

        val smooth = IntArray(w * h)
        val gray = IntArray(w * h)

        for (y in 0 until h) {
            for (x in 0 until w) {
                val idx = y * w + x
                val c = pixels[idx]
                val r0 = (c shr 16) and 0xFF
                val g0 = (c shr 8) and 0xFF
                val b0 = c and 0xFF
                gray[idx] = (77 * r0 + 150 * g0 + 29 * b0) shr 8

                var sr = 0; var sg = 0; var sb = 0; var cnt = 0
                for (dy in -1..1) {
                    val ny = y + dy
                    if (ny !in 0 until h) continue
                    for (dx in -1..1) {
                        val nx = x + dx
                        if (nx !in 0 until w) continue
                        val nc = pixels[ny * w + nx]
                        val nr = (nc shr 16) and 0xFF
                        val ng = (nc shr 8) and 0xFF
                        val nb = nc and 0xFF
                        if (abs(nr - r0) + abs(ng - g0) + abs(nb - b0) < 90) {
                            sr += nr; sg += ng; sb += nb; cnt++
                        }
                    }
                }
                val ar = sr / max(1, cnt)
                val ag = sg / max(1, cnt)
                val ab = sb / max(1, cnt)

                val avg = (ar + ag + ab) / 3f
                val vr = min(255, max(0, (avg + (ar - avg) * 1.32f).toInt()))
                val vg = min(255, max(0, (avg + (ag - avg) * 1.32f).toInt()))
                val vb = min(255, max(0, (avg + (ab - avg) * 1.32f).toInt()))

                val qr = min(255, (vr / 36) * 36 + 18)
                val qg = min(255, (vg / 36) * 36 + 18)
                val qb = min(255, (vb / 36) * 36 + 18)
                smooth[idx] = Color.rgb(qr, qg, qb)
            }
        }

        val out = IntArray(w * h)
        for (y in 0 until h) {
            for (x in 0 until w) {
                val idx = y * w + x
                if (x == 0 || y == 0 || x == w - 1 || y == h - 1) {
                    out[idx] = smooth[idx]
                    continue
                }
                val gx = -gray[(y - 1) * w + (x - 1)] + gray[(y - 1) * w + (x + 1)] -
                    2 * gray[y * w + (x - 1)] + 2 * gray[y * w + (x + 1)] -
                    gray[(y + 1) * w + (x - 1)] + gray[(y + 1) * w + (x + 1)]
                val gy = -gray[(y - 1) * w + (x - 1)] - 2 * gray[(y - 1) * w + x] - gray[(y - 1) * w + (x + 1)] +
                    gray[(y + 1) * w + (x - 1)] + 2 * gray[(y + 1) * w + x] + gray[(y + 1) * w + (x + 1)]
                val edge = sqrt((gx * gx + gy * gy).toDouble()).toInt()
                out[idx] = if (edge > 115) Color.rgb(24, 18, 34) else smooth[idx]
            }
        }
        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
    }

    fun floodFill(bmp: Bitmap, startX: Int, startY: Int, fillColor: Int) {
        val w = bmp.width
        val h = bmp.height
        if (startX !in 0 until w || startY !in 0 until h) return

        val pixels = IntArray(w * h)
        bmp.getPixels(pixels, 0, w, 0, 0, w, h)
        val startIdx = startY * w + startX
        val target = pixels[startIdx]
        if (target == fillColor) return

        val ta = (target ushr 24) and 0xFF
        val tr = (target ushr 16) and 0xFF
        val tg = (target ushr 8) and 0xFF
        val tb = target and 0xFF
        val targetTransparent = ta < 25

        fun matches(c: Int): Boolean {
            val a = (c ushr 24) and 0xFF
            if (targetTransparent) return a < 45
            if (a < 25) return false
            val r = (c ushr 16) and 0xFF
            val g = (c ushr 8) and 0xFF
            val b = c and 0xFF
            return abs(a - ta) + abs(r - tr) + abs(g - tg) + abs(b - tb) <= 72
        }

        val visited = BooleanArray(w * h)
        val queue = IntArray(w * h)
        var head = 0
        var tail = 0
        queue[tail++] = startIdx
        visited[startIdx] = true

        while (head < tail) {
            val idx = queue[head++]
            pixels[idx] = fillColor
            val x = idx % w
            val y = idx / w

            if (x > 0 && !visited[idx - 1] && matches(pixels[idx - 1])) {
                visited[idx - 1] = true; queue[tail++] = idx - 1
            }
            if (x < w - 1 && !visited[idx + 1] && matches(pixels[idx + 1])) {
                visited[idx + 1] = true; queue[tail++] = idx + 1
            }
            if (y > 0 && !visited[idx - w] && matches(pixels[idx - w])) {
                visited[idx - w] = true; queue[tail++] = idx - w
            }
            if (y < h - 1 && !visited[idx + w] && matches(pixels[idx + w])) {
                visited[idx + w] = true; queue[tail++] = idx + w
            }
        }
        bmp.setPixels(pixels, 0, w, 0, 0, w, h)
    }
}
