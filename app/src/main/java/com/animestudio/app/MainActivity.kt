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
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var canvasView: DrawingView
    private lateinit var photoOpacityBar: SeekBar
    private lateinit var photoControls: LinearLayout

    private val pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let { loadScaledPhoto(it) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#12121A"))
        }

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.parseColor("#1E1E2E"))
            setPadding(8, 12, 8, 12)
        }

        fun makeBtn(text: String, bg: String = "#2D2D44", onClick: () -> Unit): Button {
            return Button(this).apply {
                this.text = text
                textSize = 11f
                setTextColor(Color.WHITE)
                setBackgroundColor(Color.parseColor(bg))
                isAllCaps = false
                setPadding(6, 4, 6, 4)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    setMargins(4, 0, 4, 0)
                }
                setOnClickListener { onClick() }
            }
        }

        canvasView = DrawingView(this)

        topBar.addView(makeBtn("Desh.") { canvasView.undo() })
        topBar.addView(makeBtn("Reh.") { canvasView.redo() })
        topBar.addView(makeBtn("Foto", "#3A4F7A") { pickImage.launch("image/*") })
        topBar.addView(makeBtn("Limp.", "#6E2E3A") { canvasView.clearAll() })
        topBar.addView(makeBtn("Guardar", "#2E7D5B") { saveToGallery() })

        val bottomBar = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#1E1E2E"))
            setPadding(16, 10, 16, 16)
        }

        val paletteScroll = HorizontalScrollView(this)
        val paletteRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 4, 0, 8)
        }

        val colors = listOf(
            "#000000", "#333344", "#FFFFFF", "#FFDFC4", "#F0B8A0",
            "#E04F5F", "#FF4D8D", "#FF9900", "#FFD700", "#3DDC84", "#38BDF8", "#8B5CF6"
        )
        for (hex in colors) {
            val dot = View(this).apply {
                val size = (34 * resources.displayMetrics.density).toInt()
                layoutParams = LinearLayout.LayoutParams(size, size).apply { setMargins(8, 0, 8, 0) }
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.parseColor(hex))
                    setStroke(3, Color.parseColor("#8888AA"))
                }
                setOnClickListener {
                    canvasView.setBrushColor(Color.parseColor(hex))
                }
            }
            paletteRow.addView(dot)
        }
        paletteScroll.addView(paletteRow)

        val toolRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 6, 0, 6)
        }
        toolRow.addView(makeBtn("Pluma", "#FF4D8D") { canvasView.setTool(DrawingView.Tool.INK) })
        toolRow.addView(makeBtn("Suave") { canvasView.setTool(DrawingView.Tool.SOFT) })
        toolRow.addView(makeBtn("Borrador") { canvasView.setTool(DrawingView.Tool.ERASER) })

        val sizeLabel = TextView(this).apply {
            text = "Grosor: 12"
            setTextColor(Color.LTGRAY)
            textSize = 12f
        }
        val sizeBar = SeekBar(this).apply {
            max = 80
            progress = 12
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    val v = maxOf(2, p)
                    sizeLabel.text = "Grosor: $v"
                    canvasView.setBrushSize(v.toFloat())
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }

        val alphaLabel = TextView(this).apply {
            text = "Opacidad: 100%"
            setTextColor(Color.LTGRAY)
            textSize = 12f
        }
        val alphaBar = SeekBar(this).apply {
            max = 255
            progress = 255
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    val v = maxOf(15, p)
                    alphaLabel.text = "Opacidad: ${(v * 100) / 255}%"
                    canvasView.setBrushAlpha(v)
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }

        photoControls = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
        }
        val photoLabel = TextView(this).apply {
            text = "Transparencia de Foto guía:"
            setTextColor(Color.CYAN)
            textSize = 12f
        }
        photoOpacityBar = SeekBar(this).apply {
            max = 255
            progress = 110
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    canvasView.setPhotoAlpha(p)
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }
        photoControls.addView(photoLabel)
        photoControls.addView(photoOpacityBar)

        bottomBar.addView(paletteScroll)
        bottomBar.addView(toolRow)
        bottomBar.addView(sizeLabel)
        bottomBar.addView(sizeBar)
        bottomBar.addView(alphaLabel)
        bottomBar.addView(alphaBar)
        bottomBar.addView(photoControls)

        root.addView(topBar)
        root.addView(canvasView, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        root.addView(bottomBar)

        setContentView(root)
    }

    private fun loadScaledPhoto(uri: Uri) {
        try {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            var sample = 1
            while (opts.outWidth / sample > 1200 || opts.outHeight / sample > 1200) {
                sample *= 2
            }
            val loadOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            val bmp = contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, loadOpts) }
            if (bmp != null) {
                canvasView.setReferencePhoto(bmp)
                photoControls.visibility = View.VISIBLE
                photoOpacityBar.progress = 110
                canvasView.setPhotoAlpha(110)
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
                contentResolver.openOutputStream(uri)?.use { out ->
                    outBmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                Toast.makeText(this, "Guardado en Galería (Pictures/AnimeStudio)", Toast.LENGTH_LONG).show()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Error al guardar: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}

class DrawingView(context: Context) : View(context) {
    enum class Tool { INK, SOFT, ERASER }

    private data class Stroke(val path: Path, val paint: Paint)

    private val strokes = ArrayList<Stroke>()
    private val redoStack = ArrayList<Stroke>()
    private var currentPath = Path()
    private var lastX = 0f
    private var lastY = 0f

    private var currentTool = Tool.INK
    private var brushColor = Color.BLACK
    private var brushSize = 12f
    private var brushAlpha = 255

    private var layerBitmap: Bitmap? = null
    private var layerCanvas: Canvas? = null
    private var refBitmap: Bitmap? = null
    private val refPaint = Paint().apply { alpha = 110; isFilterBitmap = true }

    private fun buildPaint(): Paint {
        return Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            strokeWidth = brushSize
            when (currentTool) {
                Tool.INK -> {
                    color = brushColor
                    alpha = brushAlpha
                }
                Tool.SOFT -> {
                    color = brushColor
                    alpha = brushAlpha
                    maskFilter = BlurMaskFilter(maxOf(2f, brushSize * 0.45f), BlurMaskFilter.Blur.NORMAL)
                }
                Tool.ERASER -> {
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
                }
            }
        }
    }

    private var activePaint = buildPaint()

    fun setBrushColor(c: Int) {
        brushColor = c
        if (currentTool == Tool.ERASER) currentTool = Tool.INK
        activePaint = buildPaint()
    }

    fun setTool(t: Tool) {
        currentTool = t
        activePaint = buildPaint()
    }

    fun setBrushSize(s: Float) {
        brushSize = s
        activePaint = buildPaint()
    }

    fun setBrushAlpha(a: Int) {
        brushAlpha = a
        activePaint = buildPaint()
    }

    fun setReferencePhoto(bmp: Bitmap) {
        refBitmap = bmp
        invalidate()
    }

    fun setPhotoAlpha(a: Int) {
        refPaint.alpha = a
        invalidate()
    }

    fun undo() {
        if (strokes.isNotEmpty()) {
            redoStack.add(strokes.removeAt(strokes.size - 1))
            redrawAll()
        }
    }

    fun redo() {
        if (redoStack.isNotEmpty()) {
            strokes.add(redoStack.removeAt(redoStack.size - 1))
            redrawAll()
        }
    }

    fun clearAll() {
        strokes.clear()
        redoStack.clear()
        redrawAll()
    }

    private fun redrawAll() {
        val c = layerCanvas ?: return
        c.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
        for (s in strokes) {
            c.drawPath(s.path, s.paint)
        }
        invalidate()
    }

    fun exportBitmap(): Bitmap? {
        val layer = layerBitmap ?: return null
        val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        c.drawColor(Color.WHITE)
        c.drawBitmap(layer, 0f, 0f, null)
        return out
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w > 0 && h > 0) {
            layerBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            layerCanvas = Canvas(layerBitmap!!)
            redrawAll()
        }
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(Color.WHITE)
        refBitmap?.let { bmp ->
            val scale = minOf(width.toFloat() / bmp.width, height.toFloat() / bmp.height)
            val dw = bmp.width * scale
            val dh = bmp.height * scale
            val left = (width - dw) / 2f
            val top = (height - dh) / 2f
            canvas.drawBitmap(bmp, null, RectF(left, top, left + dw, top + dh), refPaint)
        }
        layerBitmap?.let { canvas.drawBitmap(it, 0f, 0f, null) }
        if (currentTool != Tool.ERASER) {
            canvas.drawPath(currentPath, activePaint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val x = event.x
        val y = event.y
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                redoStack.clear()
                currentPath = Path()
                currentPath.moveTo(x, y)
                lastX = x
                lastY = y
                activePaint = buildPaint()
            }
            MotionEvent.ACTION_MOVE -> {
                currentPath.quadTo(lastX, lastY, (x + lastX) / 2f, (y + lastY) / 2f)
                lastX = x
                lastY = y
                if (currentTool == Tool.ERASER) {
                    layerCanvas?.drawPath(currentPath, activePaint)
                }
            }
            MotionEvent.ACTION_UP -> {
                currentPath.lineTo(x, y)
                layerCanvas?.drawPath(currentPath, activePaint)
                strokes.add(Stroke(Path(currentPath), Paint(activePaint)))
                currentPath = Path()
            }
        }
        invalidate()
        return true
    }
}
