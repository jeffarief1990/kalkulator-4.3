package com.example.catatan

import android.app.Activity
import android.app.AlertDialog
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.graphics.*
import android.os.Bundle
import android.text.InputFilter
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.*
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import kotlin.math.*

/** Pengaturan tampilan widget. Catatan lama tidak disentuh saat pengaturan di-reset. */
class SettingsActivity : Activity() {
    private lateinit var previewBox: LinearLayout
    private lateinit var previewText: TextView
    private lateinit var previewOp: TextView
    private val basicPalette = intArrayOf(0x000000, 0xFFFFFF, 0x212121, 0x424242, 0x757575, 0x9E9E9E, 0xBDBDBD, 0x7F93A0, 0xB0BEC5, 0x8D6E63, 0xA5D6A7, 0x90CAF9, 0xD6DBDF)
    private val keyOptions = listOf(
        "Angka 0" to "0", "Angka 00" to "00", "Angka 1" to "1", "Angka 2" to "2", "Angka 3" to "3", "Angka 4" to "4", "Angka 5" to "5", "Angka 6" to "6", "Angka 7" to "7", "Angka 8" to "8", "Angka 9" to "9", "Titik ." to "dot",
        "Tambah +" to "add", "Kurang −" to "subtract", "Kali ×" to "multiply", "Bagi ÷" to "divide", "Hapus ⌫" to "backspace", "Enter ↵" to "enter", "Kursor kiri" to "left", "Kursor kanan" to "right"
    )
    private var selectedKey = "0"
    private var selectedColor = Color.BLUE
    private var brightness = 1f
    private lateinit var wheel: ColorWheelView
    private lateinit var hexInput: EditText
    private lateinit var selectedColorChip: View
    private lateinit var brightnessLabel: TextView
    private lateinit var brightnessSeek: SeekBar

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun label(s: String, size: Float, bold: Boolean): TextView = TextView(this).apply {
        text = s; textSize = size; if (bold) setTypeface(null, Typeface.BOLD); setPadding(0, dp(14), 0, dp(4))
    }
    private fun hex(c: Int) = String.format("#FF%06X", c and 0xFFFFFF)
    private fun parseHex(s: String): Int? {
        val t = s.trim().removePrefix("#")
        if (t.length != 6 && t.length != 8) return null
        val parsed = t.toLongOrNull(16) ?: return null
        return if (t.length == 8) (parsed and 0xFFFFFF).toInt() else parsed.toInt()
    }
    private fun fallbackFor(key: String) = if (key in listOf("0", "00", "1", "2", "3", "4", "5", "6", "7", "8", "9", "dot")) Store.textColor(this) else Store.opColor(this)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val widgetId = intent?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID) ?: AppWidgetManager.INVALID_APPWIDGET_ID
        if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))

        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(32)) }
        root.addView(label("Pengaturan Tampilan Catatan", 22f, true))
        root.addView(label("Pratinjau", 12f, false))
        val frame = FrameLayout(this).apply { setBackgroundColor(Color.rgb(119, 119, 119)) }
        previewBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12), dp(10), dp(12), dp(10)) }
        previewText = TextView(this).apply { text = "110 + 40 = 150"; textSize = 16f }
        previewOp = TextView(this).apply { text = "+   −   ×   ÷   %"; textSize = 16f }
        previewBox.addView(previewText); previewBox.addView(previewOp); frame.addView(previewBox)
        root.addView(frame)

        addSizeSlider(root, "Ukuran Angka (0–9 dan titik)", Store.numberKeySize(this), true)
        addSizeSlider(root, "Ukuran Simbol / Operator", Store.operatorKeySize(this), false)

        root.addView(label("Warna setiap tombol (Color Wheel)", 17f, true))
        addKeyColorSection(root)

        addColorSection(root, "Warna latar widget", Store.bgColor(this)) { Store.setBgColor(this, it); changed() }
        val transLabel = label("Transparansi latar: ${Store.bgTransp(this)}%  (100% = tembus penuh)", 14f, false)
        root.addView(transLabel)
        val transSeek = SeekBar(this).apply { max = 100; progress = Store.bgTransp(this) }
        transSeek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) { Store.setBgTransp(this@SettingsActivity, p); transLabel.text = "Transparansi latar: $p%  (100% = tembus penuh)"; refreshPreview() }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) { CatatanWidget.updateAll(this@SettingsActivity) }
        })
        root.addView(transSeek)
        addColorSection(root, "Warna teks catatan", Store.textColor(this)) { Store.setTextColor(this, it); changed() }
        addColorSection(root, "Warna operator pada catatan", Store.opColor(this)) { Store.setOpColor(this, it); changed() }
        addColorSection(root, "Warna latar tombol angka", Store.leftBgColor(this)) { Store.setLeftBgColor(this, it); changed() }
        addColorSection(root, "Warna latar tombol operator/fungsi", Store.rightBgColor(this)) { Store.setRightBgColor(this, it); changed() }

        val cb = CheckBox(this).apply { text = "Tampilkan nomor baris"; isChecked = Store.showNumbers(this@SettingsActivity) }
        cb.setOnCheckedChangeListener { _, b -> Store.setShowNumbers(this, b); CatatanWidget.updateAll(this) }
        root.addView(label("Nomor baris", 15f, true)); root.addView(cb)
        root.addView(label("Lainnya", 15f, true))
        root.addView(Button(this).apply { text = "Reset pengaturan (catatan tidak dihapus)"; setOnClickListener { Store.resetSettings(this@SettingsActivity); CatatanWidget.updateAll(this@SettingsActivity); recreate() } })
        root.addView(Button(this).apply { text = "Hapus seluruh catatan"; setOnClickListener {
            AlertDialog.Builder(this@SettingsActivity).setMessage("Hapus semua isi catatan? Ini tidak bisa dibatalkan.")
                .setPositiveButton("Hapus") { _, _ -> Store.setNote(this@SettingsActivity, "", 0); CatatanWidget.updateAll(this@SettingsActivity); Toast.makeText(this@SettingsActivity, "Catatan dihapus", Toast.LENGTH_SHORT).show() }
                .setNegativeButton("Batal", null).show()
        } })
        root.addView(Button(this).apply { text = "Selesai"; setOnClickListener { finish() } })
        setContentView(ScrollView(this).apply { addView(root) })
        refreshPreview()
    }

    private fun addSizeSlider(parent: LinearLayout, title: String, initial: Int, numbers: Boolean) {
        val valueLabel = label("$title: ${initial}sp", 14f, false); parent.addView(valueLabel)
        val seek = SeekBar(this).apply { max = 188; progress = initial - 12 }
        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                val size = p + 12; valueLabel.text = "$title: ${size}sp"
                if (numbers) Store.setNumberKeySize(this@SettingsActivity, size) else Store.setOperatorKeySize(this@SettingsActivity, size)
                refreshPreview()
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) { CatatanWidget.updateAll(this@SettingsActivity) }
        })
        parent.addView(seek)
    }

    private fun addKeyColorSection(parent: LinearLayout) {
        val spinner = Spinner(this)
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, keyOptions.map { it.first })
        spinner.adapter = adapter
        parent.addView(label("Pilih tombol yang akan diubah", 13f, false)); parent.addView(spinner)
        wheel = ColorWheelView(this).apply { layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(230)); setColorListener { c -> selectedColor = c; updateColorUi() } }
        parent.addView(wheel)
        brightnessLabel = label("Terang: 100%", 13f, false); parent.addView(brightnessLabel)
        brightnessSeek = SeekBar(this).apply { max = 100; progress = 100 }
        brightnessSeek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                brightness = p / 100f
                selectedColor = wheel.colorAtBrightness(brightness)
                wheel.setBrightness(brightness)
                brightnessLabel.text = "Terang: $p%"; updateColorUi()
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })
        parent.addView(brightnessSeek)
        val hexRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = android.view.Gravity.CENTER_VERTICAL }
        hexInput = EditText(this).apply { setSingleLine(true); hint = "#FF2196F3"; filters = arrayOf(InputFilter.LengthFilter(9)); setText(hex(selectedColor)) }
        hexRow.addView(hexInput, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        selectedColorChip = View(this).apply { background = android.graphics.drawable.GradientDrawable().apply { setColor(selectedColor); cornerRadius = dp(6).toFloat(); setStroke(dp(1), Color.DKGRAY) } }
        hexRow.addView(selectedColorChip, LinearLayout.LayoutParams(dp(42), dp(42)))
        val applyHex = Button(this).apply { text = "Terapkan HEX"; setOnClickListener {
            val c = parseHex(hexInput.text.toString())
            if (c == null) Toast.makeText(this@SettingsActivity, "HEX tidak valid. Gunakan #RRGGBB atau #AARRGGBB", Toast.LENGTH_LONG).show()
            else setSelectedColor(c, true)
        } }
        parent.addView(hexRow); parent.addView(applyHex)
        parent.addView(label("4 slot warna — ketuk untuk menerapkan, tekan lama untuk menyimpan warna aktif", 13f, false))
        val slots = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for (slot in 1..4) {
            val b = Button(this).apply { text = "Slot $slot"; setBackgroundColor(Store.colorSlot(this@SettingsActivity, slot)); setTextColor(contrast(Store.colorSlot(this@SettingsActivity, slot))) }
            b.setOnClickListener {
                setSelectedColor(Store.colorSlot(this@SettingsActivity, slot), true)
                Store.setKeyColor(this@SettingsActivity, selectedKey, selectedColor)
                changed()
                Toast.makeText(this@SettingsActivity, "Warna slot $slot diterapkan ke tombol", Toast.LENGTH_SHORT).show()
            }
            b.setOnLongClickListener {
                Store.setColorSlot(this@SettingsActivity, slot, selectedColor)
                b.setBackgroundColor(selectedColor); b.setTextColor(contrast(selectedColor))
                Toast.makeText(this@SettingsActivity, "Warna disimpan di slot $slot", Toast.LENGTH_SHORT).show(); true
            }
            slots.addView(b, LinearLayout.LayoutParams(0, dp(48), 1f).apply { setMargins(dp(2), dp(2), dp(2), dp(2)) })
        }
        parent.addView(slots)
        parent.addView(Button(this).apply { text = "Terapkan warna ke tombol terpilih"; setOnClickListener {
            Store.setKeyColor(this@SettingsActivity, selectedKey, selectedColor); changed()
            Toast.makeText(this@SettingsActivity, "Warna tombol disimpan", Toast.LENGTH_SHORT).show()
        } })
        // Pasang listener setelah seluruh kontrol color picker siap.
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: AdapterView<*>?) {}
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                selectedKey = keyOptions[position].second
                val c = Store.keyColor(this@SettingsActivity, selectedKey, fallbackFor(selectedKey))
                setSelectedColor(c, updateHex = true)
            }
        }
        selectedKey = keyOptions[0].second
        setSelectedColor(Store.keyColor(this, selectedKey, fallbackFor(selectedKey)), updateHex = true)
    }

    private fun contrast(color: Int) = if ((Color.red(color) * 299 + Color.green(color) * 587 + Color.blue(color) * 114) / 1000 > 145) Color.BLACK else Color.WHITE
    private fun setSelectedColor(color: Int, updateHex: Boolean) {
        selectedColor = color and 0xFFFFFF
        val hsv = FloatArray(3); Color.colorToHSV(selectedColor, hsv); brightness = hsv[2]
        wheel.setColor(selectedColor); wheel.setBrightness(brightness)
        brightnessLabel.text = "Terang: ${(brightness * 100).roundToInt()}%"
        if (::brightnessSeek.isInitialized) brightnessSeek.progress = (brightness * 100).roundToInt()
        if (updateHex) hexInput.setText(hex(selectedColor))
        updateColorUi()
    }
    private fun updateColorUi() {
        if (::hexInput.isInitialized) hexInput.setText(hex(selectedColor))
        if (::selectedColorChip.isInitialized) selectedColorChip.background = android.graphics.drawable.GradientDrawable().apply { setColor(selectedColor); cornerRadius = dp(6).toFloat(); setStroke(dp(1), Color.DKGRAY) }
    }

    private fun addColorSection(parent: LinearLayout, title: String, initial: Int, onPick: (Int) -> Unit) {
        parent.addView(label(title, 15f, true))
        val edit = EditText(this).apply { setText(hex(initial)); setSingleLine(true); filters = arrayOf(InputFilter.LengthFilter(9)) }
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(edit, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(Button(this).apply { text = "Terapkan"; setOnClickListener {
            val c = parseHex(edit.text.toString())
            if (c == null) Toast.makeText(this@SettingsActivity, "Kode HEX tidak valid", Toast.LENGTH_SHORT).show() else onPick(c)
        } })
        parent.addView(row)
        val swatchRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        basicPalette.forEach { c ->
            val sw = View(this).apply { setBackgroundColor(Color.rgb(Color.red(c), Color.green(c), Color.blue(c))); setOnClickListener { edit.setText(hex(c)); onPick(c) } }
            swatchRow.addView(sw, LinearLayout.LayoutParams(dp(30), dp(30)).apply { setMargins(dp(2), dp(3), dp(2), dp(3)) })
        }
        parent.addView(HorizontalScrollView(this).apply { addView(swatchRow) })
    }
    private fun changed() { refreshPreview(); CatatanWidget.updateAll(this) }
    private fun refreshPreview() {
        val alpha = (100 - Store.bgTransp(this)) * 255 / 100
        previewBox.setBackgroundColor((alpha shl 24) or Store.bgColor(this))
        previewText.setTextColor(Color.BLACK or Store.textColor(this)); previewOp.setTextColor(Color.BLACK or Store.opColor(this))
        previewText.textSize = Store.numberKeySize(this).toFloat().coerceAtMost(40f)
        previewOp.textSize = Store.operatorKeySize(this).toFloat().coerceAtMost(40f)
    }
    override fun onPause() { CatatanWidget.updateAll(this); super.onPause() }
}

/** Roda HSV: sudut memilih hue, jarak dari pusat memilih saturasi. */
private class ColorWheelView(context: android.content.Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var hue = 210f
    private var saturation = 1f
    private var value = 1f
    private var listener: ((Int) -> Unit)? = null
    private var markerX = 0f
    private var markerY = 0f
    fun setColor(color: Int) { val hsv = FloatArray(3); Color.colorToHSV(color, hsv); hue = hsv[0]; saturation = hsv[1]; value = hsv[2]; invalidate() }
    fun setBrightness(v: Float) { value = v.coerceIn(0f, 1f); invalidate() }
    fun colorAtBrightness(v: Float): Int = Color.HSVToColor(floatArrayOf(hue, saturation, v.coerceIn(0f, 1f)))
    fun setColorListener(l: (Int) -> Unit) { listener = l }
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f; val cy = height / 2f; val radius = min(width, height) / 2f - dp(14).toFloat()
        if (radius <= 0) return
        paint.shader = SweepGradient(cx, cy, intArrayOf(Color.RED, Color.YELLOW, Color.GREEN, Color.CYAN, Color.BLUE, Color.MAGENTA, Color.RED), null)
        canvas.drawCircle(cx, cy, radius, paint)
        paint.shader = RadialGradient(cx, cy, radius, Color.WHITE, Color.TRANSPARENT, Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, radius, paint)
        paint.shader = null
        if (value < 1f) { paint.color = Color.argb(((1f - value) * 210).roundToInt(), 0, 0, 0); canvas.drawCircle(cx, cy, radius, paint) }
        val angle = Math.toRadians(hue.toDouble()); val r = saturation * radius
        markerX = cx + cos(angle).toFloat() * r; markerY = cy + sin(angle).toFloat() * r
        paint.color = Color.WHITE; paint.style = Paint.Style.STROKE; paint.strokeWidth = dp(3).toFloat(); canvas.drawCircle(markerX, markerY, dp(9).toFloat(), paint)
        paint.color = Color.BLACK; paint.strokeWidth = dp(1).toFloat(); canvas.drawCircle(markerX, markerY, dp(9).toFloat(), paint); paint.style = Paint.Style.FILL
    }
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action != MotionEvent.ACTION_DOWN && event.action != MotionEvent.ACTION_MOVE) return true
        val cx = width / 2f; val cy = height / 2f; val radius = min(width, height) / 2f - dp(14).toFloat()
        val dx = event.x - cx; val dy = event.y - cy
        hue = ((Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())) + 360.0) % 360.0).toFloat()
        saturation = (hypot(dx, dy) / radius).coerceIn(0f, 1f)
        listener?.invoke(Color.HSVToColor(floatArrayOf(hue, saturation, value)))
        invalidate(); return true
    }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}
