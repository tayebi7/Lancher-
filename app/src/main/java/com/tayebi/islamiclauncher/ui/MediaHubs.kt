package com.tayebi.islamiclauncher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.tayebi.islamiclauncher.Engine
import com.tayebi.islamiclauncher.PlayItem
import com.tayebi.islamiclauncher.data.Http
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

/** مصدر في كتالوج: kind = oa (صوت Openverse) · cv (فيديو Wikimedia Commons) · m3u (قنوات بث) · fav · recent · search */
private data class CSrc(val label: String, val icon: String, val kind: String, val arg: String = "")
private data class CTab(val label: String, val icon: String, val srcs: List<CSrc>)

private val BLUE_BG = Color(0xFF0E3A66)

// ───────────── جلب المحتوى الحقيقي ─────────────
private fun readAsset(c: android.content.Context, name: String): String = try { c.assets.open(name).bufferedReader(Charsets.UTF_8).use { it.readText() } } catch (t: Throwable) { "" }

private fun loadAudio(arg: String, category: String): List<PlayItem> {
    val pr = arg.split('\u0001'); val q = pr[0]
    val must = pr.getOrNull(1)?.takeIf { it.isNotBlank() }?.let { Regex(it, RegexOption.IGNORE_CASE) }
    val cat = pr.getOrNull(2)?.takeIf { it.isNotBlank() } ?: "music"
    val o = JSONObject(Http.get("https://api.openverse.org/v1/audio/?q=" + URLEncoder.encode(q, "UTF-8") + "&category=$cat&page_size=20&mature=false", 20000))
    val a = o.getJSONArray("results")
    val out = ArrayList<PlayItem>()
    for (i in 0 until a.length()) {
        val r = a.getJSONObject(i)
        val url = r.optString("url"); if (url.isBlank()) continue
        if (must != null && !must.containsMatchIn(r.optString("title") + " " + r.optJSONArray("tags").toString())) continue
        val lic = (r.optString("license") + " " + r.optString("license_version")).trim().uppercase()
        out.add(PlayItem(r.optString("title").ifBlank { q }, url, r.optString("thumbnail", ""), "audio", sub = r.optString("creator", ""), source = "Openverse · $lic", category = category))
    }
    return out
}

private fun loadVideos(arg: String, category: String): List<PlayItem> {
    val pr = arg.split('\u0001'); val q = pr[0]
    val must = pr.getOrNull(1)?.takeIf { it.isNotBlank() }?.let { Regex(it, RegexOption.IGNORE_CASE) }
    val u = "https://commons.wikimedia.org/w/api.php?action=query&generator=search&gsrsearch=" + URLEncoder.encode("$q filetype:video", "UTF-8") +
        "&gsrnamespace=6&gsrlimit=30&prop=imageinfo&iiprop=url%7Cmime%7Csize%7Cextmetadata&iiurlwidth=480&format=json"
    val pages = JSONObject(Http.get(u, 20000)).optJSONObject("query")?.optJSONObject("pages") ?: return emptyList()
    val out = ArrayList<PlayItem>()
    for (k in pages.keys()) {
        val p = pages.getJSONObject(k); val ii = p.optJSONArray("imageinfo")?.optJSONObject(0) ?: continue
        val mime = ii.optString("mime")
        if (mime != "video/webm" && mime != "video/mp4") continue   // ExoPlayer: لا يدعم ogv
        val url = ii.optString("url").substringBefore("?utm_")
        val meta = ii.optJSONObject("extmetadata")
        val lic = meta?.optJSONObject("LicenseShortName")?.optString("value") ?: ""
        val artist = (meta?.optJSONObject("Artist")?.optString("value") ?: "").replace(Regex("<[^>]+>"), "").trim()
        val title = p.optString("title").removePrefix("File:").substringBeforeLast(".")
        val desc = (meta?.optJSONObject("ImageDescription")?.optString("value") ?: "").replace(Regex("<[^>]+>"), " ")
        if (must != null && !must.containsMatchIn("$title $desc")) continue   // يستبعد النتائج غير المطابقة للموضوع
        out.add(PlayItem(title, url, ii.optString("thumburl", ""), "vod", sub = artist, source = "Wikimedia Commons · $lic", category = category))
    }
    return out
}

private fun parseM3u(txt: String): List<PlayItem> {
    val out = ArrayList<PlayItem>(); var title = ""; var logo = ""
    for (l in txt.lines()) {
        val t = l.trim()
        if (t.startsWith("#EXTINF")) {
            title = t.substringAfterLast(",").trim()
            logo = Regex("tvg-logo=\"([^\"]*)\"").find(t)?.groupValues?.get(1) ?: ""
        } else if (t.startsWith("http") && title.isNotEmpty()) { out.add(PlayItem(title, t, logo, "live", source = "iptv-org", category = "LIVE")); title = "" }
    }
    return out
}

// ───────────── المفضلة وآخر ما شُغّل ─────────────
private fun toJson(i: PlayItem) = JSONObject().put("t", i.title).put("u", i.url).put("th", i.thumb).put("k", i.kind).put("s", i.sub).put("src", i.source).put("c", i.category)
private fun fromJson(o: JSONObject) = PlayItem(o.optString("t"), o.optString("u"), o.optString("th"), o.optString("k", "vod"), o.optString("s"), "", o.optString("src"), o.optString("c"))
private fun readList(sp: android.content.SharedPreferences, key: String): List<PlayItem> = try {
    val a = JSONArray(sp.getString(key, "[]")); List(a.length()) { fromJson(a.getJSONObject(it)) }
} catch (t: Throwable) { emptyList() }
private fun writeList(sp: android.content.SharedPreferences, key: String, l: List<PlayItem>) { sp.edit().putString(key, JSONArray(l.map { toJson(it) }).toString()).apply() }

@Composable
private fun CatalogScreen(e: Engine, title: String, tabs: List<CTab>, key: String, searchEnabled: Boolean) {
    val sp = remember { e.s.sp }
    var tab by remember { mutableIntStateOf(sp.getInt("cat_tab_$key", 0).coerceIn(0, tabs.size - 1)) }
    var src by remember { mutableIntStateOf(0) }
    var items by remember { mutableStateOf<List<PlayItem>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var favs by remember { mutableStateOf(readList(sp, "fav_$key")) }
    var query by remember { mutableStateOf("") }
    var tick by remember { mutableIntStateOf(0) }
    val ctx = LocalContext.current
    val cur = tabs[tab]
    val sc = cur.srcs.getOrNull(src)
    LaunchedEffect(tab, src, tick) {
        items = emptyList(); failed = false
        val s0 = sc ?: return@LaunchedEffect
        when (s0.kind) {
            "fav" -> items = favs
            "recent" -> items = readList(sp, "recent_$key")
            "search" -> if (query.isNotBlank()) { loading = true; try { items = withContext(Dispatchers.IO) { loadAudio(query, "🔎") } } catch (t: Throwable) { failed = true }; loading = false }
            else -> {
                loading = true
                try {
                    items = withContext(Dispatchers.IO) {
                        when (s0.kind) {
                            "oa" -> loadAudio(s0.arg, s0.label)
                            "cv" -> loadVideos(s0.arg, s0.label)
                            else -> { // m3u: القائمة الحية ثم النسخة المضمّنة
                                val live = try { parseM3u(Http.getText("https://iptv-org.github.io/iptv/categories/relax.m3u")) } catch (t: Throwable) { emptyList() }
                                live.ifEmpty { parseM3u(readAsset(ctx, "relax_channels.m3u")) }
                            }
                        }
                    }
                    if (items.isEmpty()) failed = true
                } catch (t: Throwable) { failed = true }
                loading = false
            }
        }
    }
    fun play(i: Int) {
        val it = items[i]
        e.up.open(items, i)
        val rec = (listOf(it) + readList(sp, "recent_$key").filter { r -> r.url != it.url }).take(30)
        writeList(sp, "recent_$key", rec)
    }
    fun toggleFav(it: PlayItem) {
        favs = if (favs.any { f -> f.url == it.url }) favs.filter { f -> f.url != it.url } else favs + it
        writeList(sp, "fav_$key", favs)
        if (sc?.kind == "fav") tick++
    }
    Column(Modifier.fillMaxSize().padding(start = 56.u, end = 40.u, top = 70.u, bottom = 70.u)) {
        T(title, 52, C.Gold, FontWeight.Bold)
        Spacer(Modifier.height(10.u))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.u)) {
            itemsIndexed(tabs) { i, t ->
                FocusBox(Modifier.height(62.u), shape = RoundedCornerShape(31.u), bg = if (i == tab) Color(0xFF1565C0) else Color(0x99081A3C), onClick = { tab = i; src = 0; sp.edit().putInt("cat_tab_$key", i).apply() }) {
                    Box(Modifier.padding(horizontal = 22.u).height(62.u), contentAlignment = Alignment.Center) { T(t.icon + " " + t.label, 26, C.White, FontWeight.Bold, maxLines = 1) }
                }
            }
        }
        Spacer(Modifier.height(12.u))
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(18.u)) {
            LazyColumn(Modifier.weight(0.30f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.u)) {
                itemsIndexed(cur.srcs) { i, c ->
                    FocusBox(Modifier.fillMaxWidth().height(66.u), shape = RoundedCornerShape(18.u), bg = if (i == src) Color(0xCC1565C0) else Color(0x99081A3C), onClick = { src = i; tick++ }) {
                        Row(Modifier.fillMaxSize().padding(horizontal = 16.u), verticalAlignment = Alignment.CenterVertically) {
                            T(c.icon, 28); Spacer(Modifier.width(8.u)); T(c.label, 22, C.White, FontWeight.Medium, Modifier.weight(1f), maxLines = 1)
                        }
                    }
                }
            }
            Column(Modifier.weight(0.70f).fillMaxHeight().background(Color(0x66081A3C), RoundedCornerShape(22.u)).padding(12.u)) {
                if (sc?.kind == "search") { TextInput(query, { query = it }, s("search"), onSearch = { tick++ }); Spacer(Modifier.height(8.u)) }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    when {
                        loading -> T(s("loading"), 30, C.GoldSoft, modifier = Modifier.align(Alignment.Center))
                        failed || (items.isEmpty() && sc?.kind != "search") -> T(if (sc?.kind == "fav" || sc?.kind == "recent") s("hub_empty_list") else s("hub_error"), 26, Color(0xFFB3D4FF), modifier = Modifier.align(Alignment.Center), align = TextAlign.Center)
                        else -> LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.u)) {
                            itemsIndexed(items) { i, pi ->
                                FocusBox(Modifier.fillMaxWidth().height(112.u), shape = RoundedCornerShape(16.u), focusScale = 1.01f, onClick = { play(i) }, onLongClick = { toggleFav(pi) }) {
                                    Row(Modifier.fillMaxSize().padding(8.u), verticalAlignment = Alignment.CenterVertically) {
                                        Box(Modifier.width(150.u).fillMaxHeight().background(BLUE_BG, RoundedCornerShape(10.u)), contentAlignment = Alignment.Center) {
                                            if (pi.thumb.isNotEmpty()) RemoteImage(pi.thumb, Modifier.fillMaxSize(), ContentScale.Crop) else T(if (pi.kind == "live") "📡" else if (pi.kind == "audio") "🎵" else "🎬", 44)
                                        }
                                        Spacer(Modifier.width(14.u))
                                        Column(Modifier.weight(1f)) {
                                            T(pi.title, 24, C.White, FontWeight.Bold, maxLines = 2)
                                            if (pi.sub.isNotBlank()) T(pi.sub, 19, Color(0xFFB3D4FF), maxLines = 1)
                                            T(pi.source, 16, Color(0xAAFFFFFF), maxLines = 1)
                                        }
                                        T(if (favs.any { f -> f.url == pi.url }) "★" else "", 34, C.Gold)
                                    }
                                }
                            }
                        }
                    }
                }
                T(s("hub_longpress_fav"), 16, Color(0x99FFFFFF))
            }
        }
        // شريط ما يُشغَّل الآن (الصوت يستمر في الخلفية)
        val u = e.up
        if (u.active && !u.visible) {
            Spacer(Modifier.height(8.u))
            Row(Modifier.fillMaxWidth().background(Color(0xFF0B3A6B), RoundedCornerShape(20.u)).padding(horizontal = 18.u, vertical = 6.u), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.u)) {
                T("🎵 " + (u.cur?.title ?: ""), 24, C.White, FontWeight.Bold, Modifier.weight(1f), maxLines = 1)
                Button("⏮", Modifier.width(100.u)) { u.prev() }
                Button(if (u.isPlaying) "⏸" else "▶", Modifier.width(100.u)) { u.toggle() }
                Button("⏭", Modifier.width(100.u)) { u.next() }
                Button("■", Modifier.width(100.u)) { u.stop() }
                Button("⛶", Modifier.width(100.u)) { u.visible = true }
            }
        }
    }
}

// ───────────── MUSIC WORLD ─────────────
@Composable
fun MusicScreen(e: Engine) {
    val ctx = LocalContext.current
    val lang = LocalLang.current
    val root = remember { try { JSONObject(readAsset(ctx, "music_sources.json")) } catch (t: Throwable) { JSONObject() } }
    val ta = root.optJSONArray("tabs") ?: JSONArray()
    val tabs = ArrayList<CTab>()
    for (i in 0 until ta.length()) {
        val t = ta.getJSONObject(i); val cats = t.getJSONArray("cats")
        tabs.add(CTab(t.optString(lang, t.optString("en")), t.optString("icon"), List(cats.length()) { j -> val c = cats.getJSONArray(j); CSrc(c.getString(0), c.getString(1), "oa", c.getString(2)) }))
    }
    tabs.add(CTab("★", "", listOf(CSrc(s("hub_fav"), "★", "fav"), CSrc(s("hub_recent"), "🕘", "recent"), CSrc(s("search"), "🔎", "search"))))
    CatalogScreen(e, "🎼 MUSIC WORLD", tabs, "music", true)
}

// ───────────── RELAX TV ─────────────
@Composable
fun RelaxScreen(e: Engine) {
    val ctx = LocalContext.current
    val root = remember { try { JSONObject(readAsset(ctx, "relax_sources.json")) } catch (t: Throwable) { JSONObject() } }
    fun list(k: String, kind: String): List<CSrc> { val a = root.optJSONArray(k) ?: return emptyList(); return List(a.length()) { i -> val p = a.getJSONArray(i); val l = p.getString(0); CSrc(l.substringAfter(' '), l.substringBefore(' '), kind, (1 until p.length()).joinToString("\u0001") { j -> p.getString(j) }) } }
    val tabs = listOf(
        CTab(tl3b("قنوات مباشرة", "Chaînes live", "Live channels"), "📡", listOf(CSrc("RELAX LIVE", "📡", "m3u"))),
        CTab(tl3b("مكتبة الفيديو", "Vidéothèque", "Video library"), "🌿", list("video", "cv")),
        CTab(tl3b("موسيقى واسترخاء", "Musique zen", "Relax music"), "🎹", list("audio", "oa")),
        CTab("★", "", listOf(CSrc(s("hub_fav"), "★", "fav"), CSrc(s("hub_recent"), "🕘", "recent")))
    )
    CatalogScreen(e, "🌊 RELAX TV", tabs, "relax", false)
}

@Composable
private fun tl3b(ar: String, fr: String, en: String): String = when (LocalLang.current) { "ar" -> ar; "fr" -> fr; else -> en }

// ───────────── المتصفح المدمج ─────────────
@Composable
fun BrowserScreen(e: Engine) {
    var url by remember { mutableStateOf("") }
    fun go(u: String) {
        val t = u.trim(); if (t.isEmpty()) return
        val full = when {
            t.startsWith("http://") || t.startsWith("https://") -> t
            t.contains(".") && !t.contains(" ") -> "https://$t"
            else -> "https://duckduckgo.com/?q=" + URLEncoder.encode(t, "UTF-8")
        }
        e.ytChannel = com.tayebi.islamiclauncher.data.Channel(t, "web:$full", "", "w")
    }
    val quick = listOf("Wikipedia" to "https://ar.wikipedia.org/", "DuckDuckGo" to "https://duckduckgo.com/", "Archive.org" to "https://archive.org/", "Openverse" to "https://openverse.org/",
        "الشروق" to "https://www.echoroukonline.com/", "الخبر" to "https://www.elkhabar.com/", "APS" to "https://www.aps.dz/", "WHO" to "https://www.who.int/ar")
    ScreenFrame("🌐 " + s("browser")) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.u), verticalAlignment = Alignment.CenterVertically) {
            TextInput(url, { url = it }, s("browser_hint"), Modifier.weight(1f), onSearch = { go(url) })
            Button(s("browser_go"), Modifier.width(240.u)) { go(url) }
        }
        Spacer(Modifier.height(16.u))
        androidx.compose.foundation.lazy.grid.LazyVerticalGrid(androidx.compose.foundation.lazy.grid.GridCells.Fixed(4), Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(14.u), verticalArrangement = Arrangement.spacedBy(14.u)) {
            gridItems(quick) { pr -> val n = pr.first; val u = pr.second
               
                FocusBox(Modifier.height(120.u), shape = RoundedCornerShape(20.u), onClick = { go(u) }) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { T("🌐 $n", 28, C.White, FontWeight.Bold, align = TextAlign.Center) }
                }
            }
        }
    }
}
