package com.tayebi.islamiclauncher.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File

/** كتاب في الفهرس. المحتوى من مدوّنة OpenITI المفتوحة (المشتقة في معظمها من الموسوعة الشاملة وغيرها). */
data class ShBook(
    val id: String, val title: String, val author: String, val death: Int, val cat: String,
    val sub: String, val chars: Int, val path: String, val shamelaId: Int, val key: String
) {
    /** تقدير الحجم بالميغابايت (حرف عربي ≈ 2 بايت في UTF-8). */
    val mb: Double get() = chars * 1.9 / 1_000_000.0
    val century: String get() = if (death > 0) "${(death + 99) / 100}" else ""
}

data class ShPara(val text: String, val heading: Boolean)
data class ShPage(val vol: Int, val num: Int, val paras: List<ShPara>)
data class ShToc(val title: String, val page: Int, val level: Int)
class ShContent(val pages: List<ShPage>, val toc: List<ShToc>)

object Arabic {
    private val strip = Regex("[\\u064B-\\u065F\\u0670\\u0640\\u06D6-\\u06ED]")
    fun norm(s: String): String = strip.replace(s, "").replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا').replace('ٱ', 'ا')
        .replace('ى', 'ي').replace('ة', 'ه').replace('ؤ', 'و').replace('ئ', 'ي').lowercase()
}

class ShamelaRepo(private val ctx: Context) {
    private val dir = File(ctx.filesDir, "shamela").apply { mkdirs() }
    private val catFile = File(ctx.filesDir, "library_catalog.json")
    private val raw = "https://raw.githubusercontent.com/OpenITI/RELEASE/master/"
    private val cdn = "https://cdn.jsdelivr.net/gh/OpenITI/RELEASE@master/"
    val catalogUrl = "https://raw.githubusercontent.com/tayebi7/Lancher-/main/data/library_catalog.json"

    private fun parseCatalog(text: String): List<ShBook> {
        val a = JSONArray(text)
        val out = ArrayList<ShBook>(a.length())
        for (i in 0 until a.length()) {
            val o = a.getJSONObject(i)
            val t = o.optString("t"); val au = o.optString("a"); val sub = o.optString("s")
            out.add(ShBook(o.optString("i"), t, au, o.optInt("d"), o.optString("c", "other"), sub, o.optInt("z"), o.optString("p"), o.optInt("w"),
                Arabic.norm("$t $au $sub")))
        }
        return out
    }

    /** الفهرس المخزّن (إن حُدّث) وإلا النسخة المضمّنة في التطبيق. */
    suspend fun catalog(): List<ShBook> = withContext(Dispatchers.Default) {
        try {
            if (catFile.exists() && catFile.length() > 100_000) return@withContext parseCatalog(catFile.readText())
        } catch (t: Exception) { catFile.delete() }
        parseCatalog(ctx.assets.open("library_catalog.json").use { it.readBytes().toString(Charsets.UTF_8) })
    }

    /** تحديث قاعدة الكتب دون تحديث التطبيق. يعيد الفهرس الجديد أو null عند الفشل. */
    suspend fun updateCatalog(): List<ShBook>? = withContext(Dispatchers.IO) {
        try {
            val text = Net.text(catalogUrl, 120000)
            val l = parseCatalog(text)
            if (l.size < 1000) return@withContext null
            catFile.writeText(text)
            l
        } catch (t: Exception) { null }
    }

    private fun file(b: ShBook) = File(dir, b.id.replace(Regex("[^A-Za-z0-9._-]"), "_") + ".txt")
    fun isDownloaded(b: ShBook) = file(b).let { it.exists() && it.length() > 100 }
    fun downloaded(all: List<ShBook>): List<ShBook> = all.filter { isDownloaded(it) }
    fun delete(b: ShBook) { file(b).delete() }
    fun sizeOnDisk(b: ShBook): Long = file(b).length()

    suspend fun download(b: ShBook, onProgress: (Int) -> Unit) = withContext(Dispatchers.IO) {
        val dest = file(b)
        val tmp = File(dir, dest.name + ".part")
        var last: Exception? = null
        for (base in listOf(raw, cdn)) {
            try {
                var total = (b.chars * 1.9).toLong().coerceAtLeast(1)
                Net.open(base + b.path, 120000).use { input ->
                    tmp.outputStream().use { out ->
                        val buf = ByteArray(64 * 1024); var n = 0L
                        while (true) {
                            val r = input.read(buf); if (r < 0) break
                            out.write(buf, 0, r); n += r
                            onProgress(((n * 100) / total).toInt().coerceIn(0, 99))
                        }
                    }
                }
                if (tmp.length() < 100) throw java.io.IOException("empty")
                dest.delete(); tmp.renameTo(dest); onProgress(100)
                return@withContext
            } catch (e: Exception) { last = e; tmp.delete() }
        }
        throw last ?: java.io.IOException("download")
    }

    private val marker = Regex("PageV(\\d+)P(\\d+)")
    private val noise = Regex("ms\\d+|\\$[A-Z]+\\$|@[A-Z]+@")

    /** يحوّل نص mARkdown إلى صفحات وفهرس. */
    suspend fun parse(b: ShBook): ShContent = withContext(Dispatchers.Default) {
        val pages = ArrayList<ShPage>()
        val toc = ArrayList<ShToc>()
        var paras = ArrayList<ShPara>()
        var vol = 0; var num = 0
        var started = false
        var cur = StringBuilder()
        fun flushPara() { val t = cur.toString().trim(); if (t.isNotEmpty()) paras.add(ShPara(t, false)); cur = StringBuilder() }
        fun flushPage() { flushPara(); if (paras.isNotEmpty()) pages.add(ShPage(vol, num, paras)); paras = ArrayList() }
        file(b).bufferedReader(Charsets.UTF_8).useLines { seq ->
            for (line0 in seq) {
                var line = line0
                if (!started) { if (line.startsWith("#META#Header#End#")) started = true; continue }
                if (line.isBlank()) continue
                val heading = line.startsWith("### |")
                val newPara = line.startsWith("# ") || line.startsWith("#")
                // علامات الصفحات (قد تكون وحدها أو داخل السطر)
                var m = marker.find(line)
                while (m != null) {
                    val before = line.substring(0, m.range.first).removePrefix("#").trim()
                    if (before.isNotEmpty() && !heading) { if (cur.isNotEmpty()) cur.append(' '); cur.append(before) }
                    val v = m.groupValues[1].toInt(); val p = m.groupValues[2].toInt()
                    if (p > 0) { flushPage(); vol = v; num = p }
                    line = line.substring(m.range.last + 1)
                    m = marker.find(line)
                }
                var t = noise.replace(line, "").replace("%~%", "   ")
                if (heading) {
                    flushPara()
                    val level = if (t.startsWith("### ||")) 2 else 1
                    val title = t.trimStart('#', ' ', '|').trim()
                    if (title.isNotEmpty() && title.length < 200) {
                        paras.add(ShPara(title, true))
                        if (level <= 2 && toc.size < 4000) toc.add(ShToc(title, pages.size, level))
                    }
                    continue
                }
                if (t.startsWith("~~")) t = t.removePrefix("~~").trim() else { if (newPara) flushPara(); t = t.removePrefix("#").trim() }
                if (t.isEmpty()) continue
                if (cur.isNotEmpty()) cur.append(' ')
                cur.append(t)
            }
        }
        flushPage()
        // إعادة تقسيم الصفحات الطويلة جداً (كتب بلا ترقيم) إلى أجزاء مقروءة
        val out = ArrayList<ShPage>()
        val remap = IntArray(pages.size + 1)
        for ((i, pg) in pages.withIndex()) {
            remap[i] = out.size
            var size = 0
            for (p in pg.paras) size += p.text.length
            if (size <= 4500) { out.add(pg); continue }
            var chunk = ArrayList<ShPara>(); var cs = 0
            for (p in pg.paras) {
                if (cs > 2600 && !p.heading) { out.add(ShPage(pg.vol, if (pg.num > 0) pg.num else 0, chunk)); chunk = ArrayList(); cs = 0 }
                chunk.add(p); cs += p.text.length
            }
            if (chunk.isNotEmpty()) out.add(ShPage(pg.vol, pg.num, chunk))
        }
        remap[pages.size] = out.size
        val toc2 = toc.map { ShToc(it.title, remap[it.page.coerceIn(0, pages.size)].coerceAtMost((out.size - 1).coerceAtLeast(0)), it.level) }
        ShContent(out, toc2)
    }

    /** بحث نصي داخل كتب محمّلة. يعيد (كتاب، رقم الصفحة المنطقية، مقتطف). */
    suspend fun searchDownloaded(books: List<ShBook>, q: String, limit: Int = 80): List<Triple<ShBook, Int, String>> = withContext(Dispatchers.IO) {
        val nq = Arabic.norm(q.trim())
        val res = ArrayList<Triple<ShBook, Int, String>>()
        if (nq.length < 2) return@withContext res
        for (b in books) {
            if (res.size >= limit) break
            try {
                var idx = 0
                file(b).bufferedReader(Charsets.UTF_8).useLines { seq ->
                    for (l in seq) {
                        if (l.startsWith("#") || l.startsWith("~~")) {
                            val n = Arabic.norm(l)
                            val k = n.indexOf(nq)
                            if (k >= 0 && res.size < limit) {
                                val plain = l.trimStart('#', '~', ' ', '|')
                                res.add(Triple(b, idx, plain.take(160)))
                                idx++
                            }
                        }
                    }
                }
            } catch (e: Exception) { }
        }
        res
    }
}
