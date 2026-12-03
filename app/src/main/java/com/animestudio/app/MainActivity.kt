package com.animestudio.app

import android.content.ContentValues
import android.content.Context
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import kotlin.math.hypot

class MainActivity : AppCompatActivity() {

    private lateinit var canvasView: DrawingView
    private lateinit var photoBar: LinearLayout
    private lateinit var mannequinBar: LinearLayout
    private lateinit var mirrorBtn: Button
    private lateinit var statusLabel: TextView
    private lateinit var mStyleBtn: Button
    private lateinit var mPoseBtn: Button
    private lateinit var mModeBtn: Button
    private var originalPhoto: Bitmap? = null

    private val pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let { loadScaledPhoto(it) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#12121A"))
        }

        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        fun makeBtn(text: String, bg: String = "#2D2D44", fixedW: Boolean = false, onClick: () -> Unit): Button {
            return Button(this).apply {
                this.text = text
                textSize = 11f
                setTextColor(Color.WHITE)
                setBackgroundColor(Color.parseColor(bg))
                isAllCaps = false
                setPadding(14, 6, 14, 6)
                layoutParams = if (fixedW) {
                    LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                        setMargins(5, 0, 5, 0)
                    }
                } else {
                    LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                        setMargins(4, 0, 4, 0)
                    }
                }
                setOnClickListener { onClick() }
            }
        }

        statusLabel = TextView(this).apply {
            text = "Herramienta: Pluma"
            setTextColor(Color.parseColor("#A5B4FC"))
            textSize = 11f
        }

        canvasView = DrawingView(this) { msg ->
            statusLabel.text = msg
        }

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.parseColor("#1E1E2E"))
            setPadding(8, 8, 8, 8)
        }
        topBar.addView(makeBtn("Desh.") { canvasView.undo() })
        topBar.addView(makeBtn("Reh.") { canvasView.redo() })
        topBar.addView(makeBtn("Foto", "#3A4F7A") { pickImage.launch("image/*") })
        topBar.addView(makeBtn("Guías", "#6B3FA0") { showGuidesDialog() })
        topBar.addView(makeBtn("Guardar", "#2E7D5B") { saveToGallery() })

        mannequinBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.parseColor("#2A1B3D"))
            setPadding(8, 6, 8, 6)
            visibility = View.GONE
        }
        mStyleBtn = makeBtn("Chica", "#6D28D9") {
            val next = AnimeMannequin.BodyStyle.values()[(canvasView.mannequin.style.ordinal + 1) % 3]
            canvasView.mannequin.style = next
            canvasView.mannequin.applyPose(canvasView.width.toFloat(), canvasView.height.toFloat(), canvasView.mannequin.pose)
            mStyleBtn.text = next.label
            canvasView.invalidate()
        }
        mPoseBtn = makeBtn("De Pie", "#4C1D95") {
            val poses = AnimeMannequin.PosePreset.values()
            val next = poses[(canvasView.mannequin.pose.ordinal + 1) % poses.size]
            canvasView.mannequin.applyPose(canvasView.width.toFloat(), canvasView.height.toFloat(), next)
            mPoseBtn.text = next.label
            canvasView.invalidate()
        }
        mModeBtn = makeBtn("Mover", "#DB2777") {
            val drag = !canvasView.mannequin.dragMode
            canvasView.mannequin.dragMode = drag
            mModeBtn.text = if (drag) "Mover" else "Dibujar"
            mModeBtn.setBackgroundColor(Color.parseColor(if (drag) "#DB2777" else "#0284C7"))
            canvasView.invalidate()
        }
        val mStampBtn = makeBtn("A Tinta", "#10B981") {
            canvasView.stampMannequinToLayer()
            mannequinBar.visibility = View.GONE
            Toast.makeText(this, "¡Cuerpo pasado a tinta! Ahora ponle ojos y cabello.", Toast.LENGTH_LONG).show()
        }
        val mCloseBtn = makeBtn("X", "#991B1B") {
            canvasView.mannequin.visible = false
            mannequinBar.visibility = View.GONE
            canvasView.invalidate()
        }
        mannequinBar.addView(mStyleBtn)
        mannequinBar.addView(mPoseBtn)
        mannequinBar.addView(mModeBtn)
        mannequinBar.addView(mStampBtn)
        mannequinBar.addView(mCloseBtn)

        photoBar = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#1A2639"))
            setPadding(10, 6, 10, 6)
            visibility = View.GONE
        }
        val photoBtnRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        photoBtnRow.addView(makeBtn("A Manga", "#111118") { applyPhotoFilter(true) })
        photoBtnRow.addView(makeBtn("A Anime", "#D946EF") { applyPhotoFilter(false) })
        photoBtnRow.addView(makeBtn("Original", "#3B82F6") { originalPhoto?.let { canvasView.setReferencePhoto(it) } })
        photoBtnRow.addView(makeBtn("Fijar", "#10B981") {
            canvasView.bakePhotoToLayer()
            photoBar.visibility = View.GONE
        })
        photoBtnRow.addView(makeBtn("X", "#991B1B") {
            canvasView.clearReferencePhoto()
            photoBar.visibility = View.GONE
        })
        val photoAlphaBar = SeekBar(this).apply {
            max = 255; progress = 140
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) { canvasView.setPhotoAlpha(p) }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }
        photoBar.addView(photoBtnRow)
        photoBar.addView(photoAlphaBar)

        val bottomBar = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#1E1E2E"))
            setPadding(12, 6, 12, 10)
        }

        val paletteScroll = HorizontalScrollView(this)
        val paletteRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(4, 2, 4, 6)
        }
        paletteRow.addView(makeBtn("+Color", "#4B5563", true) { showColorPickerDialog() })
        val colors = listOf(
            "#000000", "#333344", "#FFFFFF", "#FFDFC4", "#F0B8A0",
            "#E04F5F", "#FF4D8D", "#FF9900", "#FFD700", "#3DDC84", "#38BDF8", "#8B5CF6"
        )
        for (hex in colors) {
            val dot = View(this).apply {
                val size = (31 * resources.displayMetrics.density).toInt()
                layoutParams = LinearLayout.LayoutParams(size, size).apply { setMargins(7, 0, 7, 0) }
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.parseColor(hex))
                    setStroke(3, Color.parseColor("#8888AA"))
                }
                setOnClickListener { canvasView.setBrushColor(Color.parseColor(hex)) }
            }
            paletteRow.addView(dot)
        }
        paletteScroll.addView(paletteRow)

        val toolScroll = HorizontalScrollView(this)
        val toolRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, 4, 0, 4) }
        toolRow.addView(makeBtn("Muñeco", "#F59E0B", true) {
            canvasView.mannequin.visible = !canvasView.mannequin.visible
            mannequinBar.visibility = if (canvasView.mannequin.visible) View.VISIBLE else View.GONE
            canvasView.invalidate()
        })
        toolRow.addView(makeBtn("Sellos", "#7C3AED", true) { showStampDialog() })
        toolRow.addView(makeBtn("Texto", "#EC4899", true) { showTextBubbleDialog() })
        toolRow.addView(makeBtn("Pluma", "#FF4D8D", true) { canvasView.setTool(DrawingView.Tool.INK) })
        toolRow.addView(makeBtn("Suave", "#2D2D44", true) { canvasView.setTool(DrawingView.Tool.SOFT) })
        toolRow.addView(makeBtn("Cubeta", "#0284C7", true) { canvasView.setTool(DrawingView.Tool.BUCKET) })
        toolRow.addView(makeBtn("Borrador", "#2D2D44", true) { canvasView.setTool(DrawingView.Tool.ERASER) })
        mirrorBtn = makeBtn("Espejo: OFF", "#2D2D44", true) {
            val on = canvasView.toggleMirror()
            mirrorBtn.text = if (on) "Espejo: ON" else "Espejo: OFF"
            mirrorBtn.setBackgroundColor(Color.parseColor(if (on) "#0EA5E9" else "#2D2D44"))
        }
        toolRow.addView(mirrorBtn)
        toolRow.addView(makeBtn("Gotero", "#2D2D44", true) { canvasView.setTool(DrawingView.Tool.EYEDROPPER) })
        toolRow.addView(makeBtn("Zoom 1:1", "#2D2D44", true) { canvasView.resetZoom() })
        toolRow.addView(makeBtn("Limpiar", "#6E2E3A", true) {
            AlertDialog.Builder(this)
                .setTitle("¿Limpiar el lienzo?")
                .setPositiveButton("Sí, limpiar") { _, _ -> canvasView.clearAll() }
                .setNegativeButton("Cancelar", null)
                .show()
        })
        toolScroll.addView(toolRow)

        val sliderRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val sizeCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val sizeLabel = TextView(this).apply { text = "Grosor: 12"; setTextColor(Color.LTGRAY); textSize = 11f }
        val sizeBar = SeekBar(this).apply {
            max = 80; progress = 12
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    val v = maxOf(2, p); sizeLabel.text = "Grosor: $v"; canvasView.setBrushSize(v.toFloat())
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }
        sizeCol.addView(sizeLabel); sizeCol.addView(sizeBar)

        val alphaCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val alphaLabel = TextView(this).apply { text = "Opacidad: 100%"; setTextColor(Color.LTGRAY); textSize = 11f }
        val alphaBar = SeekBar(this).apply {
            max = 255; progress = 255
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    val v = maxOf(15, p); alphaLabel.text = "Opacidad: ${(v * 100) / 255}%"; canvasView.setBrushAlpha(v)
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }
        alphaCol.addView(alphaLabel); alphaCol.addView(alphaBar)
        sliderRow.addView(sizeCol); sliderRow.addView(alphaCol)

        bottomBar.addView(paletteScroll)
        bottomBar.addView(toolScroll)
        bottomBar.addView(statusLabel)
        bottomBar.addView(sliderRow)

        root.addView(topBar)
        root.addView(mannequinBar)
        root.addView(photoBar)
        root.addView(canvasView, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        root.addView(bottomBar)
        setContentView(root)
    }

    private fun showGuidesDialog() {
        val items = AnimeGuides.GuideType.values().map { it.label }.toMutableList()
        items.add("Estampar Viñetas Manga (Negro)")
        AlertDialog.Builder(this)
            .setTitle("Guías Anime y Manga")
            .setItems(items.toTypedArray()) { _, which ->
                if (which < AnimeGuides.GuideType.values().size) {
                    canvasView.setGuide(AnimeGuides.GuideType.values()[which])
                } else {
                    canvasView.stampPanelsToLayer()
                }
            }
            .show()
    }

    private fun showStampDialog() {
        val items = AnimeGuides.StampType.values().map { it.label }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Sellos Anime (toca el lienzo para ponerlo)")
            .setItems(items) { _, which ->
                canvasView.setStamp(AnimeGuides.StampType.values()[which])
            }
            .show()
    }

    private fun showTextBubbleDialog() {
        val input = EditText(this).apply { hint = "Ej: ¡Hola! / ¡Vamos!" }
        AlertDialog.Builder(this)
            .setTitle("Texto del Globo Manga")
            .setView(input)
            .setPositiveButton("Colocar") { _, _ ->
                val txt = input.text.toString().trim()
                if (txt.isNotEmpty()) {
                    canvasView.setPendingBubbleText(txt)
                    Toast.makeText(this, "Toca el lienzo donde quieras el globo", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun showColorPickerDialog() {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(40, 20, 40, 10) }
        val preview = View(this).apply { layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 90) }
        var r = 255; var g = 80; var b = 140
        fun updatePreview() { preview.setBackgroundColor(Color.rgb(r, g, b)) }
        updatePreview()
        fun addBar(name: String, init: Int, onChange: (Int) -> Unit) {
            val tv = TextView(this).apply { text = "$name: $init" }
            val sb = SeekBar(this).apply {
                max = 255; progress = init
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(s: SeekBar?, p: Int, u: Boolean) { tv.text = "$name: $p"; onChange(p); updatePreview() }
                    override fun onStartTrackingTouch(s: SeekBar?) {}
                    override fun onStopTrackingTouch(s: SeekBar?) {}
                })
            }
            box.addView(tv); box.addView(sb)
        }
        box.addView(preview); addBar("Rojo", r) { r = it }; addBar("Verde", g) { g = it }; addBar("Azul", b) { b = it }
        AlertDialog.Builder(this)
            .setTitle("Crear cualquier color")
            .setView(box)
            .setPositiveButton("Usar color") { _, _ -> canvasView.setBrushColor(Color.rgb(r, g, b)) }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun applyPhotoFilter(manga: Boolean) {
        val orig = originalPhoto ?: return
        Toast.makeText(this, if (manga) "Convirtiendo a Manga..." else "Convirtiendo a Anime...", Toast.LENGTH_SHORT).show()
        Thread {
            val res = if (manga) AnimeFilters.photoToManga(orig) else AnimeFilters.photoToAnime(orig)
            runOnUiThread { canvasView.setReferencePhoto(res); canvasView.setPhotoAlpha(235) }
        }.start()
    }

    private fun loadScaledPhoto(uri: Uri) {
        try {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            var sample = 1
            while (opts.outWidth / sample > 900 || opts.outHeight / sample > 900) sample *= 2
            val loadOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            val bmp = contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, loadOpts) }
            if (bmp != null) {
                originalPhoto = bmp; canvasView.setReferencePhoto(bmp); canvasView.setPhotoAlpha(140); photoBar.visibility = View.VISIBLE
            }
        } catch (e: Exception) {
            Toast.makeText(this, "No se pudo abrir la foto", Toast.LENGTH_SHORT).show()
        }
    }

    private fun saveToGallery() {
        val outBmp = canvasView.exportBitmap() ?: return
        try {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "AnimeStudio_${System.currentTimeMillis()}.png")
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/AnimeStudio")
                }
            }
            val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                contentResolver.openOutputStream(uri)?.use { outBmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                Toast.makeText(this, "Guardado en Galería (Pictures/AnimeStudio)", Toast.LENGTH_LONG).show()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Error al guardar: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}

class DrawingView(context: Context, private val onStatus: (String) -> Unit) : View(context) {
    enum class Tool(val label: String) {
        INK("Pluma"), SOFT("Suave"), ERASER("Borrador"), BUCKET("Cubeta"),
        STAMP("Sello"), TEXT_BUBBLE("Globo Texto"), EYEDROPPER("Gotero")
    }
    private enum class Mode { NONE, DRAW, ZOOM, DRAG_JOINT }

    val mannequin = AnimeMannequin()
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
    private val mirrorLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(140, 14, 165, 233); strokeWidth = 2.5f; pathEffect = DashPathEffect(floatArrayOf(10f, 10f), 0f)
    }

    private val viewMatrix = Matrix()
    private val invMatrix = Matrix()
    private var mode = Mode.NONE
    private var lastDist = 1f; private var lastMidX = 0f; private var lastMidY = 0f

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

    fun setTool(t: Tool) {
        currentTool = t; activePaint = buildPaint()
        onStatus("Herramienta: ${t.label}")
    }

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

    private fun pushSnapshot(bmp: Bitmap?) {
        val snap = bmp ?: return
        undoStack.add(snap)
        if (undoStack.size > 10) undoStack.removeAt(0).recycle()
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

    fun stampMannequinToLayer() {
        val c = layerCanvas ?: return
        layerBitmap?.let { pushSnapshot(it.copy(Bitmap.Config.ARGB_8888, true)) }
        mannequin.draw(c, width.toFloat(), height.toFloat(), true)
        mannequin.visible = false
        setTool(Tool.INK)
        invalidate()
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
        if (w > 0 && h > 0 && layerBitmap == null) {
            layerBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            layerCanvas = Canvas(layerBitmap!!)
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
        layerBitmap?.let { canvas.drawBitmap(it, 0f, 0f, null) }
        if (mode == Mode.DRAW && currentTool != Tool.ERASER) drawMirroredPath(canvas, currentPath, activePaint)
        AnimeGuides.drawGuide(canvas, currentGuide, width.toFloat(), height.toFloat())
        if (mannequin.visible) mannequin.draw(canvas, width.toFloat(), height.toFloat(), false)
        if (mirrorMode) canvas.drawLine(width / 2f, 0f, width / 2f, height.toFloat(), mirrorLinePaint)
        canvas.restore()
    }

    private fun mapToCanvas(x: Float, y: Float): Pair<Float, Float> {
        viewMatrix.invert(invMatrix); val pts = floatArrayOf(x, y); invMatrix.mapPoints(pts)
        return pts[0] to pts[1]
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                val (cx, cy) = mapToCanvas(event.x, event.y)
                if (mannequin.visible && mannequin.dragMode) {
                    val idx = mannequin.findClosestJoint(cx, cy)
                    if (idx >= 0) { dragJointIdx = idx; mode = Mode.DRAG_JOINT; return true }
                }
                if (currentTool == Tool.EYEDROPPER) {
                    val ix = cx.toInt(); val iy = cy.toInt()
                    val flat = exportBitmap()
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
                    mannequin.joints[dragJointIdx].x = cx; mannequin.joints[dragJointIdx].y = cy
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
