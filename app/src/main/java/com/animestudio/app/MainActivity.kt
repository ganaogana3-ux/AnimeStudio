package com.animestudio.app

import android.content.ContentValues
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class MainActivity : AppCompatActivity() {

    private lateinit var canvasView: DrawingView
    private lateinit var photoBar: LinearLayout
    private lateinit var mannequinBar: HorizontalScrollView
    private lateinit var animBar: HorizontalScrollView
    private lateinit var mirrorBtn: Button
    private lateinit var statusLabel: TextView
    private lateinit var frameLabel: TextView
    private lateinit var playBtn: Button
    private lateinit var onionBtn: Button
    private lateinit var mStyleBtn: Button
    private lateinit var mPoseBtn: Button
    private lateinit var mModeBtn: Button
    private lateinit var mPoseABtn: Button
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
                this.text = text; textSize = 11f; setTextColor(Color.WHITE)
                setBackgroundColor(Color.parseColor(bg)); isAllCaps = false; setPadding(14, 6, 14, 6)
                layoutParams = if (fixedW) {
                    LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(5, 0, 5, 0) }
                } else {
                    LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { setMargins(4, 0, 4, 0) }
                }
                setOnClickListener { onClick() }
            }
        }

        statusLabel = TextView(this).apply { text = "Herramienta: Pluma"; setTextColor(Color.parseColor("#A5B4FC")); textSize = 11f }
        frameLabel = TextView(this).apply { text = "1/1"; setTextColor(Color.WHITE); textSize = 12f; setPadding(10, 0, 10, 0); gravity = Gravity.CENTER }

        canvasView = DrawingView(this,
            onStatus = { statusLabel.text = it },
            onFrameChanged = { cur, total -> frameLabel.text = "$cur/$total" }
        )

        val topBar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setBackgroundColor(Color.parseColor("#1E1E2E")); setPadding(8, 8, 8, 8) }
        topBar.addView(makeBtn("Desh.") { canvasView.undo() })
        topBar.addView(makeBtn("Reh.") { canvasView.redo() })
        topBar.addView(makeBtn("Foto", "#3A4F7A") { pickImage.launch("image/*") })
        topBar.addView(makeBtn("Guías", "#6B3FA0") { showGuidesDialog() })
        topBar.addView(makeBtn("Guardar", "#2E7D5B") { saveToGallery() })

        mannequinBar = HorizontalScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#2A1B3D")); setPadding(8, 6, 8, 6); visibility = View.GONE
        }
        val mRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        mStyleBtn = makeBtn("Chica", "#6D28D9", true) {
            val next = AnimeMannequin.BodyStyle.values()[(canvasView.mannequin.style.ordinal + 1) % 3]
            canvasView.mannequin.style = next
            canvasView.mannequin.applyPose(canvasView.width.toFloat(), canvasView.height.toFloat(), canvasView.mannequin.pose)
            mStyleBtn.text = next.label; canvasView.invalidate()
        }
        mPoseBtn = makeBtn("De Pie", "#4C1D95", true) {
            val poses = AnimeMannequin.PosePreset.values()
            val next = poses[(canvasView.mannequin.pose.ordinal + 1) % poses.size]
            canvasView.mannequin.applyPose(canvasView.width.toFloat(), canvasView.height.toFloat(), next)
            mPoseBtn.text = next.label; canvasView.invalidate()
        }
        val mDressBtn = makeBtn("Vestir", "#EA580C", true) { showWardrobeDialog() }
        mModeBtn = makeBtn("Mover", "#DB2777", true) {
            val drag = !canvasView.mannequin.dragMode; canvasView.mannequin.dragMode = drag
            mModeBtn.text = if (drag) "Mover" else "Dibujar"
            mModeBtn.setBackgroundColor(Color.parseColor(if (drag) "#DB2777" else "#0284C7"))
            canvasView.invalidate()
        }
        val mStampBtn = makeBtn("A Tinta", "#10B981", true) {
            canvasView.stampMannequinToLayer()
            Toast.makeText(this, "¡Personaje estampado en este cuadro!", Toast.LENGTH_SHORT).show()
        }
        mPoseABtn = makeBtn("1. Pose A", "#0284C7", true) {
            canvasView.mannequin.savePoseA()
            mPoseABtn.text = "Pose A ✓"
            mPoseABtn.setBackgroundColor(Color.parseColor("#059669"))
            Toast.makeText(this, "Pose A guardada. Ahora mueve el muñeco a la Pose final y toca '2. Auto'", Toast.LENGTH_LONG).show()
        }
        val mAutoBtn = makeBtn("2. Auto", "#F59E0B", true) { showAutoAnimateDialog() }
        val mCloseBtn = makeBtn("X", "#991B1B", true) {
            canvasView.mannequin.visible = false; mannequinBar.visibility = View.GONE; canvasView.invalidate()
        }
        mRow.addView(mStyleBtn); mRow.addView(mPoseBtn); mRow.addView(mDressBtn); mRow.addView(mModeBtn)
        mRow.addView(mStampBtn); mRow.addView(mPoseABtn); mRow.addView(mAutoBtn); mRow.addView(mCloseBtn)
        mannequinBar.addView(mRow)

        animBar = HorizontalScrollView(this).apply { setBackgroundColor(Color.parseColor("#112A2E")); setPadding(8, 6, 8, 6); visibility = View.GONE }
        val animRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        animRow.addView(makeBtn("<", "#1E3A5F", true) { if (canvasView.currentFrameIdx > 0) canvasView.selectFrame(canvasView.currentFrameIdx - 1) })
        animRow.addView(frameLabel)
        animRow.addView(makeBtn(">", "#1E3A5F", true) { if (canvasView.currentFrameIdx < canvasView.frames.size - 1) canvasView.selectFrame(canvasView.currentFrameIdx + 1) })
        animRow.addView(makeBtn("+Cuad", "#0D9488", true) { if (!canvasView.addFrame(false)) Toast.makeText(this, "Máximo 24 cuadros", Toast.LENGTH_SHORT).show() })
        animRow.addView(makeBtn("Clon", "#0284C7", true) { if (!canvasView.addFrame(true)) Toast.makeText(this, "Máximo 24 cuadros", Toast.LENGTH_SHORT).show() })
        onionBtn = makeBtn("Ceb:ON", "#0369A1", true) {
            canvasView.onionSkin = !canvasView.onionSkin; onionBtn.text = if (canvasView.onionSkin) "Ceb:ON" else "Ceb:OFF"; canvasView.invalidate()
        }
        animRow.addView(onionBtn)
        playBtn = makeBtn("Play", "#16A34A", true) {
            val playing = canvasView.togglePlay()
            playBtn.text = if (playing) "Stop" else "Play"
            playBtn.setBackgroundColor(Color.parseColor(if (playing) "#DC2626" else "#16A34A"))
        }
        animRow.addView(playBtn)
        animRow.addView(makeBtn("MP4", "#D97706", true) { exportVideo() })
        animRow.addView(makeBtn("Borrar", "#7F1D1D", true) { canvasView.deleteFrame() })
        animBar.addView(animRow)

        photoBar = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.parseColor("#1A2639")); setPadding(10, 6, 10, 6); visibility = View.GONE }
        val photoBtnRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        photoBtnRow.addView(makeBtn("A Manga", "#111118") { applyPhotoFilter(true) })
        photoBtnRow.addView(makeBtn("A Anime", "#D946EF") { applyPhotoFilter(false) })
        photoBtnRow.addView(makeBtn("Original", "#3B82F6") { originalPhoto?.let { canvasView.setReferencePhoto(it) } })
        photoBtnRow.addView(makeBtn("Fijar", "#10B981") { canvasView.bakePhotoToLayer(); photoBar.visibility = View.GONE })
        photoBtnRow.addView(makeBtn("X", "#991B1B") { canvasView.clearReferencePhoto(); photoBar.visibility = View.GONE })
        val photoAlphaBar = SeekBar(this).apply {
            max = 255; progress = 140
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, u: Boolean) { canvasView.setPhotoAlpha(p) }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }
        photoBar.addView(photoBtnRow); photoBar.addView(photoAlphaBar)

        val bottomBar = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.parseColor("#1E1E2E")); setPadding(12, 6, 12, 10) }
        val paletteScroll = HorizontalScrollView(this)
        val paletteRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(4, 2, 4, 6) }
        paletteRow.addView(makeBtn("+Color", "#4B5563", true) { showColorPickerDialog() })
        val colors = listOf("#000000", "#333344", "#FFFFFF", "#FFDFC4", "#F0B8A0", "#E04F5F", "#FF4D8D", "#FF9900", "#FFD700", "#3DDC84", "#38BDF8", "#8B5CF6")
        for (hex in colors) {
            val dot = View(this).apply {
                val size = (31 * resources.displayMetrics.density).toInt()
                layoutParams = LinearLayout.LayoutParams(size, size).apply { setMargins(7, 0, 7, 0) }
                background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(Color.parseColor(hex)); setStroke(3, Color.parseColor("#8888AA")) }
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
        toolRow.addView(makeBtn("Animar", "#14B8A6", true) {
            animBar.visibility = if (animBar.visibility == View.VISIBLE) View.GONE else View.VISIBLE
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
            AlertDialog.Builder(this).setTitle("¿Limpiar este cuadro?")
                .setPositiveButton("Sí") { _, _ -> canvasView.clearAll() }.setNegativeButton("Cancelar", null).show()
        })
        toolScroll.addView(toolRow)

        val sliderRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val sizeCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) }
        val sizeLabel = TextView(this).apply { text = "Grosor: 12"; setTextColor(Color.LTGRAY); textSize = 11f }
        val sizeBar = SeekBar(this).apply {
            max = 80; progress = 12
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, u: Boolean) { val v = maxOf(2, p); sizeLabel.text = "Grosor: $v"; canvasView.setBrushSize(v.toFloat()) }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }
        sizeCol.addView(sizeLabel); sizeCol.addView(sizeBar)

        val alphaCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) }
        val alphaLabel = TextView(this).apply { text = "Opacidad: 100%"; setTextColor(Color.LTGRAY); textSize = 11f }
        val alphaBar = SeekBar(this).apply {
            max = 255; progress = 255
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, u: Boolean) { val v = maxOf(15, p); alphaLabel.text = "Opacidad: ${(v * 100) / 255}%"; canvasView.setBrushAlpha(v) }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }
        alphaCol.addView(alphaLabel); alphaCol.addView(alphaBar)
        sliderRow.addView(sizeCol); sliderRow.addView(alphaCol)

        bottomBar.addView(paletteScroll); bottomBar.addView(toolScroll); bottomBar.addView(statusLabel); bottomBar.addView(sliderRow)
        root.addView(topBar); root.addView(mannequinBar); root.addView(animBar); root.addView(photoBar)
        root.addView(canvasView, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        root.addView(bottomBar)
        setContentView(root)
    }

    private fun showWardrobeDialog() {
        val m = canvasView.mannequin
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(40, 20, 40, 10) }

        fun addCycleBtn(prefix: String, initial: String, onNext: (Button) -> Unit) {
            val b = Button(this).apply {
                text = "$prefix: $initial"; isAllCaps = false
                setOnClickListener { onNext(this) }
            }
            box.addView(b)
        }

        addCycleBtn("Cabello", m.hair.label) { b ->
            val arr = MannequinWardrobe.HairStyle.values()
            m.hair = arr[(m.hair.ordinal + 1) % arr.size]
            b.text = "Cabello: ${m.hair.label}"; canvasView.invalidate()
        }
        addCycleBtn("Cara", m.face.label) { b ->
            val arr = MannequinWardrobe.FaceExpr.values()
            m.face = arr[(m.face.ordinal + 1) % arr.size]
            b.text = "Cara: ${m.face.label}"; canvasView.invalidate()
        }
        addCycleBtn("Ropa", m.outfit.label) { b ->
            val arr = MannequinWardrobe.OutfitStyle.values()
            m.outfit = arr[(m.outfit.ordinal + 1) % arr.size]
            b.text = "Ropa: ${m.outfit.label}"; canvasView.invalidate()
        }

        val hairPalette = listOf("Negro" to Color.rgb(38, 32, 46), "Rosa" to Color.rgb(244, 114, 182), "Azul" to Color.rgb(56, 189, 248), "Rubio" to Color.rgb(250, 204, 21), "Rojo" to Color.rgb(220, 38, 38), "Blanco" to Color.rgb(240, 244, 255))
        var hIdx = 0
        addCycleBtn("Color Pelo", "Cambiar") { b ->
            hIdx = (hIdx + 1) % hairPalette.size
            m.hairColor = hairPalette[hIdx].second
            b.text = "Color Pelo: ${hairPalette[hIdx].first}"; canvasView.invalidate()
        }

        val outPalette = listOf("Rosa" to Color.rgb(236, 72, 153), "Azul" to Color.rgb(37, 99, 235), "Rojo" to Color.rgb(220, 38, 38), "Verde" to Color.rgb(22, 163, 74), "Morado" to Color.rgb(147, 51, 234), "Negro" to Color.rgb(45, 45, 58))
        var oIdx = 0
        addCycleBtn("Color Ropa", "Cambiar") { b ->
            oIdx = (oIdx + 1) % outPalette.size
            m.outfitColor = outPalette[oIdx].second
            b.text = "Color Ropa: ${outPalette[oIdx].first}"; canvasView.invalidate()
        }

        AlertDialog.Builder(this)
            .setTitle("Vestir Personaje Anime")
            .setView(box)
            .setPositiveButton("¡Listo!") { _, _ -> canvasView.invalidate() }
            .setNeutralButton("Armado Rápido") { _, _ ->
                m.hair = if (m.style == AnimeMannequin.BodyStyle.CHICO) MannequinWardrobe.HairStyle.SPIKY else MannequinWardrobe.HairStyle.LONG
                m.face = MannequinWardrobe.FaceExpr.HAPPY
                m.outfit = MannequinWardrobe.OutfitStyle.UNIFORM
                canvasView.invalidate()
            }
            .show()
    }

    private fun showAutoAnimateDialog() {
        if (!canvasView.mannequin.hasPoseA()) {
            Toast.makeText(this, "Primero toca '1. Pose A' para guardar la pose inicial", Toast.LENGTH_LONG).show()
            return
        }
        val opts = arrayOf(
            "Generar 8 cuadros (nueva escena)",
            "Generar 14 cuadros suaves (nueva escena)",
            "Agregar 6 cuadros al final"
        )
        AlertDialog.Builder(this)
            .setTitle("🪄 Auto-Animar (Pose A → Pose actual)")
            .setItems(opts) { _, w ->
                when (w) {
                    0 -> canvasView.autoAnimate(8, true)
                    1 -> canvasView.autoAnimate(14, true)
                    2 -> canvasView.autoAnimate(6, false)
                }
                canvasView.mannequin.visible = false
                mannequinBar.visibility = View.GONE
                animBar.visibility = View.VISIBLE
                val playing = canvasView.togglePlay()
                playBtn.text = if (playing) "Stop" else "Play"
                playBtn.setBackgroundColor(Color.parseColor(if (playing) "#DC2626" else "#16A34A"))
                Toast.makeText(this, "¡Animación creada! Toca MP4 para guardar el video.", Toast.LENGTH_LONG).show()
            }
            .show()
    }

    private fun exportVideo() {
        if (canvasView.isPlaying) {
            canvasView.togglePlay(); playBtn.text = "Play"; playBtn.setBackgroundColor(Color.parseColor("#16A34A"))
        }
        val copies = canvasView.frames.map { it.copy(Bitmap.Config.ARGB_8888, false) }
        Toast.makeText(this, "Creando video MP4 (${copies.size} cuadros)...", Toast.LENGTH_SHORT).show()
        Thread {
            val savedPath = VideoExporter.exportMp4(this, copies, 6)
            copies.forEach { it.recycle() }
            runOnUiThread {
                if (savedPath != null) Toast.makeText(this, "¡Video guardado en Galería ($savedPath)!", Toast.LENGTH_LONG).show()
                else Toast.makeText(this, "No se pudo exportar el video", Toast.LENGTH_SHORT).show()
            }
        }.start()
    }

    private fun showGuidesDialog() {
        val items = AnimeGuides.GuideType.values().map { it.label }.toMutableList()
        items.add("Estampar Viñetas Manga (Negro)")
        AlertDialog.Builder(this).setTitle("Guías Anime y Manga").setItems(items.toTypedArray()) { _, w ->
            if (w < AnimeGuides.GuideType.values().size) canvasView.setGuide(AnimeGuides.GuideType.values()[w])
            else canvasView.stampPanelsToLayer()
        }.show()
    }

    private fun showStampDialog() {
        val items = AnimeGuides.StampType.values().map { it.label }.toTypedArray()
        AlertDialog.Builder(this).setTitle("Sellos Anime (toca el lienzo para ponerlo)").setItems(items) { _, w ->
            canvasView.setStamp(AnimeGuides.StampType.values()[w])
        }.show()
    }

    private fun showTextBubbleDialog() {
        val input = EditText(this).apply { hint = "Ej: ¡Hola! / ¡Vamos!" }
        AlertDialog.Builder(this).setTitle("Texto del Globo Manga").setView(input)
            .setPositiveButton("Colocar") { _, _ ->
                val txt = input.text.toString().trim()
                if (txt.isNotEmpty()) {
                    canvasView.setPendingBubbleText(txt)
                    Toast.makeText(this, "Toca el lienzo donde quieras el globo", Toast.LENGTH_SHORT).show()
                }
            }.setNegativeButton("Cancelar", null).show()
    }

    private fun showColorPickerDialog() {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(40, 20, 40, 10) }
        val preview = View(this).apply { layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 90) }
        var r = 255; var g = 80; var b = 140
        fun upd() { preview.setBackgroundColor(Color.rgb(r, g, b)) }; upd()
        fun addBar(name: String, init: Int, onChange: (Int) -> Unit) {
            val tv = TextView(this).apply { text = "$name: $init" }
            val sb = SeekBar(this).apply {
                max = 255; progress = init
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(s: SeekBar?, p: Int, u: Boolean) { tv.text = "$name: $p"; onChange(p); upd() }
                    override fun onStartTrackingTouch(s: SeekBar?) {}
                    override fun onStopTrackingTouch(s: SeekBar?) {}
                })
            }
            box.addView(tv); box.addView(sb)
        }
        box.addView(preview); addBar("Rojo", r) { r = it }; addBar("Verde", g) { g = it }; addBar("Azul", b) { b = it }
        AlertDialog.Builder(this).setTitle("Crear cualquier color").setView(box)
            .setPositiveButton("Usar color") { _, _ -> canvasView.setBrushColor(Color.rgb(r, g, b)) }
            .setNegativeButton("Cancelar", null).show()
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
            val bmp = contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            }
            if (bmp != null) { originalPhoto = bmp; canvasView.setReferencePhoto(bmp); canvasView.setPhotoAlpha(140); photoBar.visibility = View.VISIBLE }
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
