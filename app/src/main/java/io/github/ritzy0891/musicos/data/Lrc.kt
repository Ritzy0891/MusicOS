package io.github.ritzy0891.musicos.data

import android.content.Context
import android.net.Uri

data class LrcLine(val timeMs: Long, val text: String)

/** Lector de letras .lrc sincronizadas: [mm:ss.xx] texto (ignora tiempos por palabra <..>). */
object Lrc {
    private val stamp = Regex("""\[(\d{1,3}):(\d{1,2})(?:[.:](\d{1,3}))?]""")
    private val wordStamp = Regex("""<\d{1,3}:\d{1,2}(?:[.:]\d{1,3})?>""")

    fun load(context: Context, uri: Uri): List<LrcLine> = runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            parse(input.readBytes().toString(Charsets.UTF_8))
        }
    }.getOrNull().orEmpty()

    fun parse(text: String): List<LrcLine> {
        val out = ArrayList<LrcLine>()
        for (raw in text.lineSequence()) {
            val stamps = stamp.findAll(raw).toList()
            if (stamps.isEmpty()) continue
            val lyric = raw.substring(stamps.last().range.last + 1)
                .replace(wordStamp, "").trim()
            for (m in stamps) {
                val min = m.groupValues[1].toLong()
                val sec = m.groupValues[2].toLong()
                val frac = m.groupValues[3]
                val ms = when (frac.length) {
                    0 -> 0L
                    1 -> frac.toLong() * 100
                    2 -> frac.toLong() * 10
                    else -> frac.take(3).toLong()
                }
                out += LrcLine(min * 60_000 + sec * 1000 + ms, lyric)
            }
        }
        out.sortBy { it.timeMs }
        // Quita líneas vacías al principio (suelen ser créditos o silencios).
        return out.dropWhile { it.text.isEmpty() }
    }

    /** Índice de la línea que suena en [posMs], o -1 antes de la primera. */
    fun indexAt(lines: List<LrcLine>, posMs: Long): Int {
        var lo = 0
        var hi = lines.size - 1
        var ans = -1
        while (lo <= hi) {
            val mid = (lo + hi) / 2
            if (lines[mid].timeMs <= posMs) { ans = mid; lo = mid + 1 } else hi = mid - 1
        }
        return ans
    }
}
