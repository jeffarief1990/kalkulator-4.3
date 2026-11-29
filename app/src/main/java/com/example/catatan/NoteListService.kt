package com.example.catatan

import android.content.Context
import android.content.Intent
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService

/** Penyedia baris untuk daftar catatan di widget (ListView). */
class NoteListService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory =
        NoteFactory(applicationContext)
}

private const val OPS_CHARS = "+−×÷"

/** Apakah di posisi i ada kelompok operator " + " (spasi, operator, spasi). */
private fun opAt(line: String, i: Int): Boolean =
    i + 3 <= line.length && line[i] == ' ' && line[i + 2] == ' ' && OPS_CHARS.indexOf(line[i + 1]) >= 0

private class NoteFactory(private val ctx: Context) : RemoteViewsService.RemoteViewsFactory {
    private var lines: List<String> = listOf("")
    private var results: List<String> = listOf("")
    private var starts: IntArray = intArrayOf(0)
    private var cursorLine = 0
    private var cursorCol = 0

    // pengaturan dibaca sekali per pemuatan data, bukan per baris
    private var textColor = 0
    private var opColor = 0
    private var dimColor = 0
    private var size = 14
    private var showNum = true

    override fun onCreate() {}

    override fun onDataSetChanged() {
        val text = Store.getText(ctx)
        val cursor = Store.getCursor(ctx)
        val ls = text.split("\n")
        val st = IntArray(ls.size)
        val res = ArrayList<String>(ls.size)

        var cl = ls.lastIndex
        var cc = ls[cl].length
        var off = 0
        var found = false
        for (i in ls.indices) {
            st[i] = off
            if (!found && cursor <= off + ls[i].length) {
                cl = i
                cc = cursor - off
                found = true
            }
            off += ls[i].length + 1
            res.add(LineCache.display(ls[i]))
        }
        lines = ls
        results = res
        starts = st
        cursorLine = cl
        cursorCol = cc

        val opaque = 0xFF000000.toInt()
        val rgbText = Store.textColor(ctx)
        textColor = opaque or rgbText
        opColor = opaque or Store.opColor(ctx)
        dimColor = (0x99 shl 24) or rgbText
        size = Store.fontSize(ctx)
        showNum = Store.showNumbers(ctx)
    }

    override fun onDestroy() {}

    override fun getCount(): Int = lines.size

    override fun getViewAt(position: Int): RemoteViews {
        val row = RemoteViews(ctx.packageName, R.layout.note_row)
        if (position < 0 || position >= lines.size) return row

        val line = lines[position]

        // Semua isi diatur ulang setiap kali, supaya tidak ada sisa dari baris lain.
        row.setTextViewText(R.id.r_num, (position + 1).toString())
        row.setTextViewTextSize(R.id.r_num, TypedValue.COMPLEX_UNIT_SP, size * 0.8f)
        row.setTextColor(R.id.r_num, dimColor)
        row.setViewVisibility(R.id.r_num, if (showNum) View.VISIBLE else View.GONE)

        row.setTextViewText(R.id.r_res, results[position])
        row.setTextViewTextSize(R.id.r_res, TypedValue.COMPLEX_UNIT_SP, size.toFloat())
        row.setTextColor(R.id.r_res, textColor)

        // ekspresi: satu teks, operator diberi warna sendiri
        val sb = SpannableStringBuilder(line)
        var i = 0
        while (i < line.length) {
            if (opAt(line, i)) {
                sb.setSpan(
                    ForegroundColorSpan(opColor), i, i + 3,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
                i += 3
            } else {
                i++
            }
        }
        if (position == cursorLine) {
            sb.insert(cursorCol.coerceIn(0, sb.length), "|")
        }
        if (sb.isEmpty()) sb.append(" ")

        row.setTextViewText(R.id.r_expr, sb)
        row.setTextViewTextSize(R.id.r_expr, TypedValue.COMPLEX_UNIT_SP, size.toFloat())
        row.setTextColor(R.id.r_expr, textColor)

        // sentuh di mana saja pada baris = kursor ke ujung baris itu
        row.setOnClickFillInIntent(R.id.row_root, gotoIntent(starts[position] + line.length))

        return row
    }

    private fun gotoIntent(pos: Int): Intent =
        Intent().putExtra(CatatanWidget.EXTRA_KEY, "GOTO:" + pos)

    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount(): Int = 1
    override fun getItemId(position: Int): Long = position.toLong()
    override fun hasStableIds(): Boolean = false
}
