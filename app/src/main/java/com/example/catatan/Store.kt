package com.example.catatan

import android.content.Context
import android.content.SharedPreferences

/** Catatan tetap di catatan_prefs; seluruh pengaturan tampilan berada di CalcPrefs. */
object Store {
    private const val NOTE_FILE = "catatan_prefs"
    private const val PREF_FILE = "CalcPrefs"
    private fun notes(c: Context): SharedPreferences = c.applicationContext.getSharedPreferences(NOTE_FILE, Context.MODE_PRIVATE)
    private fun prefs(c: Context): SharedPreferences {
        val p = c.applicationContext.getSharedPreferences(PREF_FILE, Context.MODE_PRIVATE)
        migrateLegacySettings(c, p)
        return p
    }

    @Synchronized private fun migrateLegacySettings(c: Context, target: SharedPreferences) {
        if (target.getBoolean("_migrated_from_catatan_prefs", false)) return
        val old = notes(c)
        val keys = listOf("bg", "bgTransp", "textColor", "opColor", "leftBgColor", "rightBgColor", "showNumbers", "fontSize", "padLevel", "padVisible")
        val e = target.edit()
        for (key in keys) if (!target.contains(key) && old.contains(key)) {
            when (val value = old.all[key]) {
                is Int -> e.putInt(key, value)
                is Boolean -> e.putBoolean(key, value)
                is String -> e.putString(key, value)
                is Float -> e.putFloat(key, value)
                is Long -> e.putLong(key, value)
            }
        }
        e.putBoolean("_migrated_from_catatan_prefs", true).apply()
    }

    // ---------- Catatan ----------
    fun getText(c: Context): String = notes(c).getString("text", "") ?: ""
    fun getCursor(c: Context): Int { val t = getText(c); return notes(c).getInt("cursor", t.length).coerceIn(0, t.length) }
    fun setNote(c: Context, text: String, cursor: Int) { notes(c).edit().putString("text", text).putInt("cursor", cursor.coerceIn(0, text.length)).apply() }

    // ---------- Pengaturan ----------
    fun bgColor(c: Context) = prefs(c).getInt("bg", 0x000000) and 0xFFFFFF
    fun setBgColor(c: Context, v: Int) { prefs(c).edit().putInt("bg", v and 0xFFFFFF).apply() }
    fun bgTransp(c: Context) = prefs(c).getInt("bgTransp", 70).coerceIn(0, 100)
    fun setBgTransp(c: Context, v: Int) { prefs(c).edit().putInt("bgTransp", v.coerceIn(0, 100)).apply() }
    fun textColor(c: Context) = prefs(c).getInt("textColor", 0x9E9E9E) and 0xFFFFFF
    fun setTextColor(c: Context, v: Int) { prefs(c).edit().putInt("textColor", v and 0xFFFFFF).apply() }
    fun opColor(c: Context) = prefs(c).getInt("opColor", 0x7F93A0) and 0xFFFFFF
    fun setOpColor(c: Context, v: Int) { prefs(c).edit().putInt("opColor", v and 0xFFFFFF).apply() }
    fun leftBgColor(c: Context) = prefs(c).getInt("leftBgColor", 0xFFFFFF) and 0xFFFFFF
    fun setLeftBgColor(c: Context, v: Int) { prefs(c).edit().putInt("leftBgColor", v and 0xFFFFFF).apply() }
    fun rightBgColor(c: Context) = prefs(c).getInt("rightBgColor", 0xD6DBDF) and 0xFFFFFF
    fun setRightBgColor(c: Context, v: Int) { prefs(c).edit().putInt("rightBgColor", v and 0xFFFFFF).apply() }
    fun showNumbers(c: Context) = prefs(c).getBoolean("showNumbers", true)
    fun setShowNumbers(c: Context, v: Boolean) { prefs(c).edit().putBoolean("showNumbers", v).apply() }
    fun fontSize(c: Context) = prefs(c).getInt("fontSize", 14).coerceIn(8, 30)
    fun setFontSize(c: Context, v: Int) { prefs(c).edit().putInt("fontSize", v.coerceIn(8, 30)).apply() }
    fun numberKeySize(c: Context) = prefs(c).getInt("numberKeySize", 17).coerceIn(12, 200)
    fun setNumberKeySize(c: Context, v: Int) { prefs(c).edit().putInt("numberKeySize", v.coerceIn(12, 200)).apply() }
    fun operatorKeySize(c: Context) = prefs(c).getInt("operatorKeySize", 16).coerceIn(12, 200)
    fun setOperatorKeySize(c: Context, v: Int) { prefs(c).edit().putInt("operatorKeySize", v.coerceIn(12, 200)).apply() }
    fun keyColor(c: Context, key: String, fallback: Int): Int = prefs(c).getInt("keyColor_$key", fallback) and 0xFFFFFF
    fun setKeyColor(c: Context, key: String, color: Int) { prefs(c).edit().putInt("keyColor_$key", color and 0xFFFFFF).apply() }
    fun colorSlot(c: Context, slot: Int): Int = prefs(c).getInt("colorSlot_$slot", intArrayOf(0x2196F3, 0xF44336, 0x4CAF50, 0xFFC107)[(slot - 1).coerceIn(0, 3)]) and 0xFFFFFF
    fun setColorSlot(c: Context, slot: Int, color: Int) { if (slot in 1..4) prefs(c).edit().putInt("colorSlot_$slot", color and 0xFFFFFF).apply() }
    fun padLevel(c: Context) = prefs(c).getInt("padLevel", 2).coerceIn(1, 5)
    fun setPadLevel(c: Context, v: Int) { prefs(c).edit().putInt("padLevel", v.coerceIn(1, 5)).apply() }
    fun padVisible(c: Context) = prefs(c).getBoolean("padVisible", true)
    fun setPadVisible(c: Context, v: Boolean) { prefs(c).edit().putBoolean("padVisible", v).apply() }

    fun resetSettings(c: Context) {
        prefs(c).edit().clear().putBoolean("_migrated_from_catatan_prefs", true).apply()
    }
}
