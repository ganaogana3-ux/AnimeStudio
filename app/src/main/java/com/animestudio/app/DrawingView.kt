package com.animestudio.app

import android.content.Context
import android.graphics.*
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import kotlin.math.hypot

class DrawingView(
    context: Context,
    private val onStatus: (String) -> Unit,
    private val onFrameChanged: (Int, Int) -> Unit
) : View(context) {

    enum class Tool(val label: String) {
        INK("Pluma"), SOFT("Suave"), ERASER("Borrador"), BUCKET("Cubeta"),
        STAMP("Sello"), TEXT_BUBBLE("Globo Texto"), EYEDROPPER("Gotero")
    }
    private enum class Mode { NONE, DRAW, ZOOM, DRAG_JOINT }

    val mannequin = AnimeMannequin()
    val frames = ArrayList<Bitmap>()
    var currentFrameIdx = 0
    var onionSkin = true
    var isPlaying = false

    private val undoStack = ArrayList<Bitmap>()
    private val redoStack = ArrayList<Bitmap>()
    private var preStrokeSnapshot: Bitmap? = null
    private var dragJointIdx = -1

    private var currentPath = Path()
    private var lastX = 0f; private var lastY = 0f

    private var currentTool = Tool.INK
    private var currentStamp = AnimeGuides.StampType.SHOJO_EYE
    private var currentGuide = AnimeGuides.GuideType.NONE
    private var pendingText = ""
    private var brushColor = Color.BLACK
    private var brushSize = 12f
    private var brushAlpha = 255
    private var mirrorMode = false

    private var layerBitmap: Bitmap? = null
    private var layerCanvas: Canvas? = null
    private var refBitmap: Bitmap? = null
    private val refPaint = Paint().apply { alpha = 140; isFilterBitmap = true }
    private val onionPaint = Paint().apply {
        alpha = 80
        colorFilter = PorterDuffColorFilter(Color.argb(95, 56, 189, 248), PorterDuff.Mode.SRC_ATOP)
    }
    private val mirrorLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(140, 14, 165, 233); strokeWidth = 2.5f; pathEffect = DashPathEffect(floatArrayOf(10f, 10f), 0f)
    }

    private val viewMatrix = Matrix()
    private val invMatrix = Matrix()
    private var mode = Mode.NONE
    private var lastDist = 1f; private var lastMidX = 0f; private var lastMidY = 0f

    private val handler = Handler(Looper.getMainLooper())
    private val playRunnable = object : Runnable {
        override fun run() {
            if (!isPlaying || frames.isEmpty()) return
            selectFrame((currentFrameIdx + 1) % frames.size)
            handler.postDelayed(this, 166L)
        }
    }

    private fun buildPaint(): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND; strokeWidth = brushSize
        when (currentTool) {
            Tool.INK -> { color = brushColor; alpha = brushAlpha }
            Tool.SOFT -> {
                color = brushColor; alpha = brushAlpha
                maskFilter = BlurMaskFilter(maxOf(2f, brushSize * 0.45f), BlurMaskFilter.Blur.NORMAL)
            }
            Tool.ERASER -> xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
            else -> { color = brushColor; alpha = brushAlpha }
        }
    }

    private var activePaint = buildPaint()

    fun setBrushColor(c: Int) {
        brushColor = c
        if (currentTool == Tool.ERASER || currentTool == Tool.EYEDROPPER) setTool(Tool.INK)
        activePaint = buildPaint()
    }

    fun setTool(t: Tool) { currentTool = t; activePaint = buildPaint(); onStatus("Herramienta: ${t.label}") }
    fun setBrushSize(s: Float) { brushSize = s; activePaint = buildPaint() }
    fun setBrushAlpha(a: Int) { brushAlpha = a; activePaint = buildPaint() }
    fun setGuide(g: AnimeGuides.GuideType) { currentGuide = g; invalidate() }
    fun setStamp(s: AnimeGuides.StampType) { currentStamp = s; currentTool = Tool.STAMP; onStatus("Herramienta: Sello (${s.label})") }
    fun setPendingBubbleText(txt: String) { pendingText = txt; currentTool = Tool.TEXT_BUBBLE; onStatus("Herramienta: Globo Texto (toca el lienzo)") }
    fun toggleMirror(): Boolean { mirrorMode = !mirrorMode; invalidate(); return mirrorMode }
    fun resetZoom() { viewMatrix.reset(); invalidate() }
    fun setReferencePhoto(bmp: Bitmap) { refBitmap = bmp; invalidate() }
    fun clearReferencePhoto() { refBitmap = null; invalidate() }
    fun setPhotoAlpha(a: Int) { refPaint.alpha = a; invalidate() }

    fun selectFrame(idx: Int) {
        if (idx !in frames.indices) return
        currentFrameIdx = idx
        layerBitmap = frames[idx]
        layerCanvas = Canvas(layerBitmap!!)
        undoStack.forEach { it.recycle() }; undoStack.clear()
        redoStack.forEach { it.recycle() }; redoStack.clear()
        onFrameChanged(currentFrameIdx + 1, frames.size)
        invalidate()
    }

    fun addFrame(cloneCurrent: Boolean): Boolean {
        if (frames.size >= 24 || width <= 0 || height <= 0) return false
        val newBmp = if (cloneCurrent && layerBitmap != null) {
            layerBitmap!!.copy(Bitmap.Config.ARGB_8888, true)
        } else {
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        }
        frames.add(currentFrameIdx + 1, newBmp)
        selectFrame(currentFrameIdx + 1)
        return true
    }

    fun deleteFrame() {
        if (frames.size <= 1) return
        val removed = frames.removeAt(currentFrameIdx)
        val next = minOf(currentFrameIdx, frames.size - 1)
        selectFrame(next)
        removed.recycle()
    }

    fun togglePlay(): Boolean {
        isPlaying = !isPlaying
        handler.removeCallbacks(playRunnable)
        if (isPlaying) handler.post(playRunnable)
        invalidate()
        return isPlaying
    }

    private fun pushSnapshot(bmp: Bitmap?) {
        val snap = bmp ?: return
        undoStack.add(snap)
        if (undoStack.size > 8) undoStack.removeAt(0).recycle()
        redoStack.forEach { it.recycle() }; redoStack.clear()
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        layerBitmap?.let { cur ->
            redoStack.add(cur.copy(Bitmap.Config.ARGB_8888, true))
            val prev = undoStack.removeAt(undoStack.size - 1)
            layerCanvas?.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
            layerCanvas?.drawBitmap(prev, 0f, 0f, null)
            prev.recycle(); invalidate()
        }
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        layerBitmap?.let { cur ->
            undoStack.add(cur.copy(Bitmap.Config.ARGB_8888, true))
            val next = redoStack.removeAt(redoStack.size - 1)
            layerCanvas?.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
            layerCanvas?.drawBitmap(next, 0f, 0f, null)
            next.recycle(); invalidate()
        }
    }

    fun clearAll() {
        layerBitmap?.let { pushSnapshot(it.copy(Bitmap.Config.ARGB_8888, true)) }
        layerCanvas?.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR); invalidate()
    }

    fun stampPanelsToLayer() {
        val c = layerCanvas ?: return
        layerBitmap?.let { pushSnapshot(it.copy(Bitmap.Config.ARGB_8888, true)) }
        AnimeGuides.stampMangaPanels(c, width.toFloat(), height.toFloat()); invalidate()
    }


    fun autoAnimate(count: Int, replaceAll: Boolean) {
        if (width <= 0 || height <= 0 || !mannequin.hasPoseA()) return
        if (isPlaying) togglePlay()
        mannequin.savePoseB()
        val generated = ArrayList<Bitmap>()
        for (i in 0 until count) {
            val t = if (count <= 1) 1f else i.toFloat() / (count - 1).toFloat()
            mannequin.setInterpolatedPose(t)
            val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            mannequin.draw(c, width.toFloat(), height.toFloat(), true)
            generated.add(bmp)
        }
        mannequin.restorePoseB()
        if (replaceAll) {
            frames.forEach { it.recycle() }
            frames.clear()
            frames.addAll(generated.take(24))
            selectFrame(0)
        } else {
            val room = 24 - frames.size
            val toAdd = generated.take(maxOf(0, room))
            frames.addAll(toAdd)
            generated.drop(toAdd.size).forEach { it.recycle() }
            selectFrame(maxOf(0, frames.size - 1))
        }
        invalidate()
    }

    fun stampMannequinToLayer() {
        val c = layerCanvas ?: return
        layerBitmap?.let { pushSnapshot(it.copy(Bitmap.Config.ARGB_8888, true)) }
        mannequin.draw(c, width.toFloat(), height.toFloat(), true)
        setTool(Tool.INK); invalidate()
    }

    fun bakePhotoToLayer() {
        val c = layerCanvas ?: return; val bmp = refBitmap ?: return
        layerBitmap?.let { pushSnapshot(it.copy(Bitmap.Config.ARGB_8888, true)) }
        val scale = minOf(width.toFloat() / bmp.width, height.toFloat() / bmp.height)
        val dw = bmp.width * scale; val dh = bmp.height * scale
        c.drawBitmap(bmp, null, RectF((width - dw) / 2f, (height - dh) / 2f, (width + dw) / 2f, (height + dh) / 2f), Paint().apply { isFilterBitmap = true })
        refBitmap = null; invalidate()
    }

    fun exportBitmap(): Bitmap? {
        val layer = layerBitmap ?: return null
        val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(out); c.drawColor(Color.WHITE); c.drawBitmap(layer, 0f, 0f, null)
        return out
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w > 0 && h > 0 && frames.isEmpty()) {
            frames.add(Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888))
            selectFrame(0)
        }
    }

    private fun drawMirroredPath(c: Canvas, p: Path, paint: Paint) {
        c.drawPath(p, paint)
        if (mirrorMode) { c.save(); c.scale(-1f, 1f, width / 2f, 0f); c.drawPath(p, paint); c.restore() }
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(Color.parseColor("#181822"))
        canvas.save(); canvas.concat(viewMatrix)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), Paint().apply { color = Color.WHITE })
        refBitmap?.let { bmp ->
            val scale = minOf(width.toFloat() / bmp.width, height.toFloat() / bmp.height)
            val dw = bmp.width * scale; val dh = bmp.height * scale
            canvas.drawBitmap(bmp, null, RectF((width - dw) / 2f, (height - dh) / 2f, (width + dw) / 2f, (height + dh) / 2f), refPaint)
        }
        if (onionSkin && !isPlaying && currentFrameIdx > 0) {
            canvas.drawBitmap(frames[currentFrameIdx - 1], 0f, 0f, onionPaint)
        }
        layerBitmap?.let { canvas.drawBitmap(it, 0f, 0f, null) }
        if (mode == Mode.DRAW && currentTool != Tool.ERASER) drawMirroredPath(canvas, currentPath, activePaint)
        if (!isPlaying) {
            AnimeGuides.drawGuide(canvas, currentGuide, width.toFloat(), height.toFloat())
            if (mannequin.visible) mannequin.draw(canvas, width.toFloat(), height.toFloat(), false)
            if (mirrorMode) canvas.drawLine(width / 2f, 0f, width / 2f, height.toFloat(), mirrorLinePaint)
        }
        canvas.restore()
    }

    private fun mapToCanvas(x: Float, y: Float): Pair<Float, Float> {
        viewMatrix.invert(invMatrix); val pts = floatArrayOf(x, y); invMatrix.mapPoints(pts)
        return pts[0] to pts[1]
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (isPlaying) return true
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                val (cx, cy) = mapToCanvas(event.x, event.y)
                if (mannequin.visible && mannequin.dragMode) {
                    val idx = mannequin.findClosestJoint(cx, cy)
                    if (idx >= 0) { dragJointIdx = idx; mode = Mode.DRAG_JOINT; return true }
                }
                if (currentTool == Tool.EYEDROPPER) {
                    val ix = cx.toInt(); val iy = cy.toInt(); val flat = exportBitmap()
                    if (flat != null && ix in 0 until flat.width && iy in 0 until flat.height) {
                        var picked = flat.getPixel(ix, iy)
                        if (layerBitmap?.getPixel(ix, iy)?.let { Color.alpha(it) < 20 } == true && refBitmap != null) {
                            val temp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                            val tc = Canvas(temp); tc.drawColor(Color.WHITE)
                            refBitmap?.let { bmp ->
                                val s = minOf(width.toFloat() / bmp.width, height.toFloat() / bmp.height)
                                val dw = bmp.width * s; val dh = bmp.height * s
                                tc.drawBitmap(bmp, null, RectF((width - dw) / 2f, (height - dh) / 2f, (width + dw) / 2f, (height + dh) / 2f), null)
                            }
                            picked = temp.getPixel(ix, iy); temp.recycle()
                        }
                        flat.recycle(); setBrushColor(picked); onStatus("Color copiado -> Pluma")
                    }
                    return true
                }
                if (currentTool == Tool.BUCKET) {
                    layerBitmap?.let { bmp ->
                        pushSnapshot(bmp.copy(Bitmap.Config.ARGB_8888, true))
                        val fill = Color.argb(brushAlpha, Color.red(brushColor), Color.green(brushColor), Color.blue(brushColor))
                        AnimeFilters.floodFill(bmp, cx.toInt(), cy.toInt(), fill)
                        if (mirrorMode) AnimeFilters.floodFill(bmp, (width - cx).toInt(), cy.toInt(), fill)
                        invalidate()
                    }
                    return true
                }
                if (currentTool == Tool.TEXT_BUBBLE && pendingText.isNotEmpty()) {
                    val c = layerCanvas ?: return true
                    layerBitmap?.let { pushSnapshot(it.copy(Bitmap.Config.ARGB_8888, true)) }
                    AnimeGuides.drawTextBubble(c, pendingText, cx, cy, brushSize)
                    setTool(Tool.INK); invalidate(); return true
                }
                if (currentTool == Tool.STAMP) {
                    val c = layerCanvas ?: return true
                    layerBitmap?.let { pushSnapshot(it.copy(Bitmap.Config.ARGB_8888, true)) }
                    AnimeGuides.drawStamp(c, currentStamp, cx, cy, brushSize, brushColor)
                    if (mirrorMode) {
                        c.save(); c.scale(-1f, 1f, width / 2f, 0f)
                        AnimeGuides.drawStamp(c, currentStamp, cx, cy, brushSize, brushColor); c.restore()
                    }
                    invalidate(); return true
                }
                mode = Mode.DRAW
                preStrokeSnapshot = layerBitmap?.copy(Bitmap.Config.ARGB_8888, true)
                currentPath = Path(); currentPath.moveTo(cx, cy); lastX = cx; lastY = cy
                activePaint = buildPaint()
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                if (mode == Mode.DRAW) {
                    preStrokeSnapshot?.let { snap ->
                        layerCanvas?.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
                        layerCanvas?.drawBitmap(snap, 0f, 0f, null); snap.recycle()
                    }
                    preStrokeSnapshot = null; currentPath = Path()
                }
                if (event.pointerCount >= 2) {
                    mode = Mode.ZOOM
                    lastDist = maxOf(10f, hypot(event.getX(0) - event.getX(1), event.getY(0) - event.getY(1)))
                    lastMidX = (event.getX(0) + event.getX(1)) / 2f; lastMidY = (event.getY(0) + event.getY(1)) / 2f
                }
            }
            MotionEvent.ACTION_MOVE -> {
                if (mode == Mode.DRAG_JOINT && dragJointIdx >= 0) {
                    val (cx, cy) = mapToCanvas(event.x, event.y)
                    mannequin.dragJoint(dragJointIdx, cx, cy)
                    invalidate()
                } else if (mode == Mode.DRAW) {
                    val (cx, cy) = mapToCanvas(event.x, event.y)
                    currentPath.quadTo(lastX, lastY, (cx + lastX) / 2f, (cy + lastY) / 2f)
                    lastX = cx; lastY = cy
                    if (currentTool == Tool.ERASER) layerCanvas?.let { drawMirroredPath(it, currentPath, activePaint) }
                    invalidate()
                } else if (mode == Mode.ZOOM && event.pointerCount >= 2) {
                    val dist = maxOf(10f, hypot(event.getX(0) - event.getX(1), event.getY(0) - event.getY(1)))
                    val midX = (event.getX(0) + event.getX(1)) / 2f; val midY = (event.getY(0) + event.getY(1)) / 2f
                    val vals = FloatArray(9); viewMatrix.getValues(vals)
                    val curScale = vals[Matrix.MSCALE_X]
                    val targetScale = (curScale * (dist / lastDist)).coerceIn(0.75f, 6.0f)
                    val applied = targetScale / curScale
                    viewMatrix.postTranslate(midX - lastMidX, midY - lastMidY)
                    viewMatrix.postScale(applied, applied, midX, midY)
                    lastDist = dist; lastMidX = midX; lastMidY = midY; invalidate()
                }
            }
            MotionEvent.ACTION_UP -> {
                if (mode == Mode.DRAW) {
                    pushSnapshot(preStrokeSnapshot); preStrokeSnapshot = null
                    currentPath.lineTo(lastX, lastY)
                    layerCanvas?.let { drawMirroredPath(it, currentPath, activePaint) }
                    currentPath = Path(); invalidate()
                }
                dragJointIdx = -1; mode = Mode.NONE
            }
            MotionEvent.ACTION_POINTER_UP -> { if (event.pointerCount <= 2) mode = Mode.NONE }
        }
        return true
    }
}
