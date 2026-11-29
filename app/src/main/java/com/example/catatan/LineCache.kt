package com.example.catatan

/** Cache hasil hitung per baris, supaya baris yang tidak berubah tidak dihitung ulang. */
object LineCache {
    private val map = HashMap<String, Double?>()

    @Synchronized
    fun value(line: String): Double? {
        if (map.containsKey(line)) return map[line]
        if (map.size > 500) map.clear()
        val v = Calc.eval(line)
        map[line] = v
        return v
    }

    /** Teks hasil yang ditampilkan di samping baris. */
    fun display(line: String): String {
        val nl = Calc.normalize(line)
        if (nl.isEmpty()) return ""
        val v = value(line)
        return when {
            v != null -> Calc.format(v)
            Calc.lastIsOperator(nl) -> ""
            else -> "Error"
        }
    }

    /** Total semua baris yang valid. */
    fun total(text: String): Double {
        var sum = 0.0
        for (l in text.split("\n")) {
            if (Calc.normalize(l).isEmpty()) continue
            val v = value(l)
            if (v != null) sum += v
        }
        return sum
    }

    /** Nomor baris (mulai 0) tempat kursor berada. */
    fun cursorLine(text: String, cursor: Int): Int {
        val lines = text.split("\n")
        var off = 0
        for (i in lines.indices) {
            if (cursor <= off + lines[i].length) return i
            off += lines[i].length + 1
        }
        return lines.lastIndex
    }
}
