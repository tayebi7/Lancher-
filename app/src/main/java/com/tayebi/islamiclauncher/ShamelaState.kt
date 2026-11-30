package com.tayebi.islamiclauncher

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.tayebi.islamiclauncher.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

enum class LView { Home, List, Reader, Mine }
data class ShMark(val book: String, val page: Int, val text: String, val kind: String /* mark | note | quote */, val time: Long)

/** المكتبة الشاملة: فهرس آلاف الكتب، تنزيل للقراءة دون إنترنت، قارئ RTL، بحث، علامات وملاحظات. */
class ShamelaState(private val e: Engine) {
    private val repo = ShamelaRepo(e.app)
    private val sp get() = e.s.sp

    // الفهرس
    var catalog by mutableStateOf<List<ShBook>>(emptyList())
    var catLoading by mutableStateOf(false)
    var catUpdating by mutableStateOf(false)
    private var byId: Map<String, ShBook> = emptyMap()

    var view by mutableStateOf(LView.Home)
    var section by mutableStateOf("")       // "" = الكل
    var author by mutableStateOf("")
    var query by mutableStateOf("")
    var fullText by mutableStateOf(false)
    var ftResults by mutableStateOf<List<Triple<ShBook, Int, String>>>(emptyList())
    var ftBusy by mutableStateOf(false)
    var mineTab by mutableStateOf(0)         // 0 مفضلة 1 سجل 2 علامات 3 ملاحظات 4 اقتباسات 5 محمّلة

    // التنزيل
    var downloading by mutableStateOf<ShBook?>(null)
    var progress by mutableStateOf(0)
    var tick by mutableStateOf(0)            // لتحديث حالة «محمّل»

    // القارئ
    var book by mutableStateOf<ShBook?>(null)
    var content by mutableStateOf<ShContent?>(null)
    var pageIdx by mutableStateOf(0)
    var opening by mutableStateOf(false)
    var fontIdx by mutableStateOf(sp.getInt("sh_font", 1))
    var fontSize by mutableStateOf(sp.getInt("sh_size", 34))
    var night by mutableStateOf(sp.getBoolean("sh_night", true))
    var dialog by mutableStateOf("")         // toc | goto | find | info | para | note
    var selPara by mutableStateOf("")
    var findQuery by mutableStateOf("")
    var findResults by mutableStateOf<List<Triple<Int, String, Int>>>(emptyList())
    var infoBook by mutableStateOf<ShBook?>(null)

    // بياناتي
    var favs by mutableStateOf(readList("sh_favs"))
    var history by mutableStateOf(readList("sh_hist"))
    var marks by mutableStateOf(readMarks())
    private var lastPage = readLast()

    private fun readList(k: String): List<String> = try { val a = JSONArray(sp.getString(k, "[]")); (0 until a.length()).map { a.getString(it) } } catch (t: Exception) { emptyList() }
    private fun writeList(k: String, l: List<String>) { sp.edit().putString(k, JSONArray(l).toString()).apply() }
    private fun readLast(): MutableMap<String, Int> = try { val o = JSONObject(sp.getString("sh_last", "{}")); val m = HashMap<String, Int>(); o.keys().forEach { m[it] = o.optInt(it) }; m } catch (t: Exception) { HashMap() }
    private fun readMarks(): List<ShMark> = try {
        val a = JSONArray(sp.getString("sh_marks", "[]"))
        (0 until a.length()).map { val o = a.getJSONObject(it); ShMark(o.optString("b"), o.optInt("p"), o.optString("t"), o.optString("k"), o.optLong("ts")) }
    } catch (t: Exception) { emptyList() }
    private fun saveMarks() {
        val a = JSONArray(); marks.forEach { a.put(JSONObject().put("b", it.book).put("p", it.page).put("t", it.text).put("k", it.kind).put("ts", it.time)) }
        sp.edit().putString("sh_marks", a.toString()).apply()
    }

    fun load() {
        if (catalog.isNotEmpty() || catLoading) return
        catLoading = true
        e.scope.launch {
            try { catalog = repo.catalog(); byId = catalog.associateBy { it.id } } catch (t: Throwable) { e.toast(e.t("error_generic")) }
            catLoading = false
        }
    }

    fun updateCatalog() {
        if (catUpdating) return
        catUpdating = true
        e.scope.launch {
            val l = repo.updateCatalog()
            if (l != null) { catalog = l; byId = l.associateBy { it.id }; e.toast(l.size.toString() + " ✓") }
            else e.toast(e.t("error_generic"))
            catUpdating = false
        }
    }

    fun byId(id: String) = byId[id]
    fun isDownloaded(b: ShBook): Boolean { tick; return repo.isDownloaded(b) }
    fun downloadedBooks(): List<ShBook> { tick; return repo.downloaded(catalog) }
    fun diskSize(b: ShBook) = repo.sizeOnDisk(b)
    fun delete(b: ShBook) { repo.delete(b); tick++ }

    // ───── فتح كتاب ─────
    fun open(b: ShBook, page: Int? = null, thenFind: String? = null) {
        if (downloading != null || opening) return
        e.scope.launch {
            try {
                if (!repo.isDownloaded(b)) {
                    downloading = b; progress = 0
                    try { repo.download(b) { progress = it } } finally { downloading = null }
                    tick++
                }
                opening = true
                val c = repo.parse(b)
                if (c.pages.isEmpty()) { e.toast(e.t("error_generic")); opening = false; return@launch }
                content = c; book = b
                pageIdx = (page ?: lastPage[b.id] ?: 0).coerceIn(0, c.pages.size - 1)
                view = LView.Reader
                history = (listOf(b.id) + history.filterNot { it == b.id }).take(60); writeList("sh_hist", history)
                if (thenFind != null) { findQuery = thenFind; findInBook(); dialog = "find" }
            } catch (t: Exception) {
                e.toast(e.t("error_generic"))
            }
            opening = false
        }
    }

    fun goPage(i: Int) {
        val c = content ?: return
        pageIdx = i.coerceIn(0, c.pages.size - 1)
        book?.let { lastPage[it.id] = pageIdx; sp.edit().putString("sh_last", JSONObject(lastPage as Map<*, *>).toString()).apply() }
    }

    fun pageLabel(i: Int): String {
        val p = content?.pages?.getOrNull(i) ?: return ""
        return if (p.num > 0) (if (p.vol > 0) "ج${p.vol} " else "") + "ص${p.num}" else "${i + 1}"
    }

    fun closeBook() { goPage(pageIdx); view = LView.List; content = null; book = null; dialog = "" }

    // ───── بحث داخل الكتاب ─────
    fun findInBook() {
        val c = content ?: return
        val q = Arabic.norm(findQuery.trim())
        if (q.length < 2) { findResults = emptyList(); return }
        e.scope.launch {
            findResults = withContext(Dispatchers.Default) {
                val out = ArrayList<Triple<Int, String, Int>>()
                for ((i, pg) in c.pages.withIndex()) {
                    for (p in pg.paras) {
                        val n = Arabic.norm(p.text)
                        val k = n.indexOf(q)
                        if (k >= 0) { out.add(Triple(i, p.text.substring((k - 30).coerceAtLeast(0), (k + 90).coerceAtMost(p.text.length)), k)); break }
                    }
                    if (out.size >= 200) break
                }
                out
            }
        }
    }

    // ───── بحث نصي في الكتب المحمّلة ─────
    fun searchFull() {
        val q = query.trim()
        if (q.length < 2) return
        ftBusy = true
        e.scope.launch { ftResults = repo.searchDownloaded(downloadedBooks(), q); ftBusy = false }
    }

    // ───── المفضلة والعلامات والملاحظات ─────
    fun isFav(b: ShBook) = b.id in favs
    fun toggleFav(b: ShBook) { favs = if (isFav(b)) favs - b.id else favs + b.id; writeList("sh_favs", favs) }

    fun addMark(kind: String, text: String) {
        val b = book ?: return
        marks = marks + ShMark(b.id, pageIdx, text, kind, System.currentTimeMillis()); saveMarks()
        e.toast(e.t("saved"))
    }
    fun removeMark(m: ShMark) { marks = marks.filterNot { it === m }; saveMarks() }

    fun copy(text: String) {
        (e.app.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("shamela", text))
        e.toast(e.t("saved"))
    }

    fun share(text: String) {
        val b = book
        val body = text + (if (b != null) "\n\n— ${b.title}" + (if (b.author.isNotBlank()) " / ${b.author}" else "") else "")
        try {
            e.app.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, body), null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (t: Exception) { e.toast(e.t("error_generic")) }
    }

    fun setFont(i: Int) { fontIdx = i; sp.edit().putInt("sh_font", i).apply() }
    fun setSize(s: Int) { fontSize = s.coerceIn(20, 64); sp.edit().putInt("sh_size", fontSize).apply() }
    fun toggleNight() { night = !night; sp.edit().putBoolean("sh_night", night).apply() }

    /** نسخة احتياطية اختيارية للمفضلة والعلامات (مزامنة يدوية بين الأجهزة بنقل الملف). */
    fun backupFile(): File = File(e.app.getExternalFilesDir(null) ?: e.app.filesDir, "shamela_backup.json")
    fun backup() {
        try {
            val o = JSONObject().put("shamela_backup", 1).put("favs", JSONArray(favs)).put("hist", JSONArray(history))
                .put("last", JSONObject(lastPage as Map<*, *>))
                .put("marks", JSONArray().also { a -> marks.forEach { a.put(JSONObject().put("b", it.book).put("p", it.page).put("t", it.text).put("k", it.kind).put("ts", it.time)) } })
            backupFile().writeText(o.toString()); e.toast(backupFile().absolutePath)
        } catch (t: Exception) { e.toast(e.t("error_generic")) }
    }
    fun restore() {
        try {
            val o = JSONObject(backupFile().readText())
            favs = (0 until o.getJSONArray("favs").length()).map { o.getJSONArray("favs").getString(it) }; writeList("sh_favs", favs)
            history = (0 until o.getJSONArray("hist").length()).map { o.getJSONArray("hist").getString(it) }; writeList("sh_hist", history)
            val l = o.getJSONObject("last"); lastPage = HashMap<String, Int>().also { m -> l.keys().forEach { k -> m[k] = l.optInt(k) } }
            sp.edit().putString("sh_last", l.toString()).apply()
            val a = o.getJSONArray("marks")
            marks = (0 until a.length()).map { val m = a.getJSONObject(it); ShMark(m.optString("b"), m.optInt("p"), m.optString("t"), m.optString("k"), m.optLong("ts")) }; saveMarks()
            e.toast(e.t("saved"))
        } catch (t: Exception) { e.toast(e.t("error_generic")) }
    }

    /** true إذا استهلك الرجوع. */
    fun back(): Boolean {
        if (dialog.isNotEmpty()) { dialog = ""; return true }
        if (downloading != null) return true
        return when (view) {
            LView.Reader -> { closeBook(); true }
            LView.List, LView.Mine -> { view = LView.Home; true }
            LView.Home -> false
        }
    }
}
