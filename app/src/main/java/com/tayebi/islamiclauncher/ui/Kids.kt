package com.tayebi.islamiclauncher.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.tayebi.islamiclauncher.Engine
import com.tayebi.islamiclauncher.PlayItem
import com.tayebi.islamiclauncher.data.Channel
import com.tayebi.islamiclauncher.data.Http
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URLEncoder

/** عالم الطفل: قنوات · كرتون · تعليم · قصص · تلوين · طبخ — كل الفيديو والصوت في مشغل الجهاز (ExoPlayer). */
data class KidVid(val id: String, val title: String, val lang: String, val audio: Boolean = false)

val KID_CARTOONS = listOf(
    KidVid("Abo_mlo7_10", "أبو ملوح – الحلقة 10", "ar"),
    KidVid("cartoon-secret-millionaires-club-arabic-dub", "نادي المليونيرات السري (مدبلج)", "ar"),
    KidVid("aa_886", "سلسلة الكرتون تعليم الأطفال", "ar"),
    KidVid("LearnNumbersFrom1To20InArabicForKids", "تعليم الأعداد بالعربية", "ar"),
    KidVid("mo3lm-mnshwi-v", "المصحف المعلم مع ترديد الأطفال", "ar"),
    KidVid("LesOeufsDePaques", "Les œufs de Pâques", "fr"),
    KidVid("LeRomanDeRenard_1930", "Le Roman de Renard (1930)", "fr"),
    KidVid("popeye_patriotic_popeye", "Patriotic Popeye", "en"),
    KidVid("popeye_private_eye_popeye", "Private Eye Popeye", "en"),
    KidVid("popeye_shuteye_popeye", "Shuteye Popeye", "en"),
    KidVid("popeye_i_dont_scare", "Popeye: I Don't Scare", "en"),
    KidVid("the_big_bad_wolf", "The Big Bad Wolf", "en"),
    KidVid("woody_woodpecker_pantry_panic", "Woody Woodpecker: Pantry Panic", "en")
)

val KID_STORIES = listOf(
    KidVid("prophets_stories_Nabel-ElAwadde", "قصص الأنبياء – نبيل العوضي", "ar", true),
    KidVid("QASAS-WA-3ibar_201606", "قصص وعبر", "ar", true),
    KidVid("7kayatAl7oroofAshraf3amer25", "حكايات الحروف", "ar", true),
    KidVid("contes_temps_passe_librivox", "Contes du temps passé (Perrault)", "fr", true),
    KidVid("contesethistoirespreferesdesenfants_001_1003_librivox", "Il était une fois… contes pour enfants", "fr", true),
    KidVid("alice_in_wonderland_librivox", "Alice in Wonderland", "en", true),
    KidVid("peter_pan_0707_librivox", "Peter Pan", "en", true),
    KidVid("secret_garden_librivox", "The Secret Garden", "en", true),
    KidVid("grimms_english_librivox", "Grimms' Fairy Tales", "en", true),
    KidVid("andersensfairy_1307_librivox", "Andersen's Fairy Tales", "en", true)
)

@Composable
private fun kl(ar: String, fr: String, en: String): String = when (LocalLang.current) { "ar" -> ar; "fr" -> fr; else -> en }

private fun encPath(n: String) = n.split("/").joinToString("/") { URLEncoder.encode(it, "UTF-8").replace("+", "%20") }

/** يحلّ عنصر archive.org إلى ملفات قابلة للتشغيل (mp4 للفيديو، mp3 للصوت). */
private suspend fun resolveArchive(v: KidVid): List<PlayItem> = withContext(Dispatchers.IO) {
    val j = JSONObject(Http.get("https://archive.org/metadata/${v.id}", 25000))
    val arr = j.getJSONArray("files")
    val files = (0 until arr.length()).map { arr.getJSONObject(it) }
    val thumb = "https://archive.org/services/img/${v.id}"
    fun url(n: String) = "https://archive.org/download/${v.id}/" + encPath(n)
    if (!v.audio) {
        val mp4 = files.filter { it.optString("name").lowercase().endsWith(".mp4") }
        val pick = mp4.firstOrNull { it.optString("format").contains("264") || it.optString("format").contains("MPEG4") } ?: mp4.firstOrNull()
        if (pick == null) emptyList() else listOf(PlayItem(v.title, url(pick.getString("name")), thumb, "vod", source = "archive.org", lang = v.lang))
    } else {
        val mp3 = files.filter { it.optString("name").lowercase().endsWith(".mp3") }
        val vbr = mp3.filter { it.optString("format").contains("VBR") }
        (if (vbr.isNotEmpty()) vbr else mp3).sortedBy { it.optString("name") }.take(80).map {
            val n = it.getString("name")
            PlayItem(it.optString("title").ifBlank { n.substringBeforeLast(".") }, url(n), thumb, "audio", sub = v.title, source = "archive.org", lang = v.lang)
        }
    }
}

private fun parseKidsM3u(txt: String, forceLang: String? = null): List<Triple<String, String, String>> {
    val out = ArrayList<Triple<String, String, String>>(); var name = ""; var logo = ""; var lang = forceLang ?: ""
    for (l in txt.lines()) {
        val t = l.trim()
        if (t.startsWith("#EXTINF")) {
            name = t.substringAfterLast(",").trim()
            logo = Regex("tvg-logo=\"([^\"]*)\"").find(t)?.groupValues?.get(1) ?: ""
            lang = forceLang ?: (Regex("group-title=\"([^\"]*)\"").find(t)?.groupValues?.get(1) ?: "")
        } else if (t.startsWith("http") && name.isNotEmpty()) {
            if (!name.contains("Geo-blocked") && !name.contains("Not 24/7")) out.add(Triple(name, t, "$lang|$logo"))
            name = ""
        }
    }
    return out
}

private suspend fun loadKidsChannels(ctx: android.content.Context): List<PlayItem> = withContext(Dispatchers.IO) {
    val res = LinkedHashMap<String, PlayItem>()
    fun add(n: String, u: String, meta: String) {
        val (lang, logo) = meta.split("|").let { it[0] to it.getOrElse(1) { "" } }
        if (lang.isNotBlank() && u !in res) res[u] = PlayItem(n, u, logo, "live", source = "iptv-org", lang = lang, category = "kids")
    }
    try {   // أحدث قوائم iptv-org: فئة الأطفال/الرسوم ∩ اللغة
        val base = "https://iptv-org.github.io/iptv/"
        val cats = parseKidsM3u(Http.getText(base + "categories/kids.m3u")) + parseKidsM3u(Http.getText(base + "categories/animation.m3u"))
        for ((code, tag) in listOf("ara" to "ar", "fra" to "fr", "eng" to "en")) {
            val urls = parseKidsM3u(Http.getText(base + "languages/$code.m3u")).map { it.second }.toSet()
            cats.filter { it.second in urls && !it.second.contains("token=") && !it.second.contains("workers.dev") }.take(70).forEach { add(it.first, it.second, tag + "|" + it.third.substringAfter("|")) }
        }
    } catch (_: Throwable) {}
    try { parseKidsM3u(ctx.assets.open("kids_channels.m3u").bufferedReader().use { it.readText() }).forEach { add(it.first, it.second, it.third) } } catch (_: Throwable) {}
    res.values.toList()
}

@Composable
private fun LangRow(sel: String, onSel: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.u)) {
        listOf("ar" to "العربية", "fr" to "Français", "en" to "English").forEach { (k, label) ->
            FocusBox(Modifier.width(220.u).height(66.u), shape = RoundedCornerShape(33.u), bg = if (sel == k) C.Gold.copy(alpha = 0.35f) else C.Panel, focusScale = 1.03f, onClick = { onSel(k) }) { _ ->
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { T(label, 28, C.White, if (sel == k) FontWeight.Bold else FontWeight.Normal) }
            }
        }
    }
}

@Composable
fun KidsScreen(e: Engine) {
    var page by remember { mutableStateOf("home") }
    DisposableEffect(page) {
        if (page != "home" && page != "learn" && page != "cooking" && page != "printables") e.backHook = { page = "home"; true } else if (page == "home") e.backHook = null
        onDispose { }
    }
    val back = { page = "home" }
    when (page) {
        "channels" -> KidsChannels(e)
        "cartoons" -> KidsArchive(e, "🎬 " + kl("كرتون", "Dessins animés", "Cartoons"), KID_CARTOONS)
        "stories" -> KidsArchive(e, "📖 " + kl("قصص", "Histoires", "Stories"), KID_STORIES)
        "coloring" -> KidsColoring(e) { page = "printables" }
        "learn" -> KidsHub(e, listOf(4, 5, 1, 0), "kids_learn", back)
        "cooking" -> KidsHub(e, listOf(6), "kids_cook", back)
        "printables" -> KidsHub(e, listOf(2), "kids_print") { page = "coloring" }
        else -> KidsHome(e) { page = it }
    }
}

@Composable
private fun KidsHome(e: Engine, go: (String) -> Unit) {
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { delay(300); runCatching { first.requestFocus() } }
    val tiles = listOf(
        Triple("channels", "📺", kl("قنوات الأطفال", "Chaînes enfants", "Kids channels")),
        Triple("cartoons", "🎬", kl("كرتون", "Dessins animés", "Cartoons")),
        Triple("learn", "📚", kl("تعليم", "Apprendre", "Learning")),
        Triple("stories", "📖", kl("قصص", "Histoires", "Stories")),
        Triple("coloring", "🎨", kl("تلوين", "Coloriage", "Coloring")),
        Triple("cooking", "🍳", kl("طبخ الأطفال", "Cuisine", "Cooking"))
    )
    ScreenFrame("🧸 " + s("kids")) {
        for (r in 0..1) Row(Modifier.fillMaxWidth().weight(1f).padding(vertical = 8.u), horizontalArrangement = Arrangement.spacedBy(20.u)) {
            for (c in 0..2) {
                val t = tiles[r * 3 + c]
                FocusBox(Modifier.weight(1f).fillMaxHeight(), shape = RoundedCornerShape(30.u), requester = if (r == 0 && c == 0) first else null, onClick = { go(t.first) }) { _ ->
                    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        T(t.second, 100)
                        Spacer(Modifier.height(8.u))
                        T(t.third, 40, C.White, FontWeight.Bold, align = TextAlign.Center)
                    }
                }
            }
        }
    }
}

@Composable
private fun KidsChannels(e: Engine) {
    val ctx = LocalContext.current
    val ui = LocalLang.current
    var lang by remember { mutableStateOf(if (ui == "fr") "fr" else if (ui == "en") "en" else "ar") }
    var all by remember { mutableStateOf<List<PlayItem>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) { all = loadKidsChannels(ctx); loading = false }
    val items = all.filter { it.lang == lang }
    ScreenFrame("📺 " + kl("قنوات الأطفال", "Chaînes enfants", "Kids channels")) {
        LangRow(lang) { lang = it }
        Spacer(Modifier.height(12.u))
        if (loading && all.isEmpty()) T(s("loading"), 28, C.GoldSoft)
        LazyVerticalGrid(GridCells.Fixed(4), Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(16.u), verticalArrangement = Arrangement.spacedBy(16.u)) {
            gridItemsIndexed(items) { i, it0 ->
                FocusBox(Modifier.height(180.u), shape = RoundedCornerShape(24.u), onClick = { e.up.open(items, i) }) { _ ->
                    Column(Modifier.fillMaxSize().padding(12.u), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        if (it0.thumb.isNotBlank()) RemoteImage(it0.thumb, Modifier.size(70.u), ContentScale.Fit, "📺") else T("📺", 56)
                        Spacer(Modifier.height(6.u))
                        T(it0.title.replace(Regex("\\s*\\(\\d+[pi]\\)"), ""), 22, C.White, FontWeight.Bold, align = TextAlign.Center, maxLines = 2)
                        T("▶ LIVE", 18, C.GoldSoft)
                    }
                }
            }
        }
    }
}

@Composable
private fun KidsArchive(e: Engine, title: String, list: List<KidVid>) {
    val ui = LocalLang.current
    var lang by remember { mutableStateOf(if (ui == "fr") "fr" else if (ui == "en") "en" else "ar") }
    var busy by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val items = list.filter { it.lang == lang }
    val unavailable = kl("هذا المحتوى غير متاح الآن", "Contenu indisponible", "This item is unavailable right now")
    ScreenFrame(title) {
        LangRow(lang) { lang = it }
        Spacer(Modifier.height(12.u))
        if (busy.isNotEmpty()) T(s("loading") + " " + busy, 24, C.GoldSoft)
        LazyVerticalGrid(GridCells.Fixed(3), Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(16.u), verticalArrangement = Arrangement.spacedBy(16.u)) {
            gridItemsIndexed(items) { _, v ->
                FocusBox(Modifier.height(230.u), shape = RoundedCornerShape(24.u), onClick = {
                    scope.launch {
                        busy = v.title
                        val r = try { resolveArchive(v) } catch (_: Throwable) { emptyList() }
                        busy = ""
                        if (r.isEmpty()) e.toast(unavailable) else e.up.open(r, 0)
                    }
                }) { _ ->
                    Row(Modifier.fillMaxSize().padding(14.u), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.u)) {
                        RemoteImage("https://archive.org/services/img/${v.id}", Modifier.size(150.u), ContentScale.Crop, if (v.audio) "🎧" else "🎬")
                        Column(Modifier.weight(1f)) {
                            T(v.title, 26, C.White, FontWeight.Bold, maxLines = 3)
                            T(if (v.audio) "🎧 " + kl("استماع", "Écoute", "Listen") else "▶ " + kl("مشاهدة", "Regarder", "Watch"), 20, C.GoldSoft)
                        }
                    }
                }
            }
        }
        if (title.contains("📖")) Row(horizontalArrangement = Arrangement.spacedBy(12.u), modifier = Modifier.padding(top = 10.u)) {
            Button("African Storybook", Modifier.width(380.u)) { e.ytChannel = Channel("African Storybook", "web:https://www.africanstorybook.org/", "", "w") }
            Button("StoryWeaver", Modifier.width(300.u)) { e.ytChannel = Channel("StoryWeaver", "web:https://storyweaver.org.in/", "", "w") }
        }
    }
}

private val PALETTE = listOf(0xFFE53935, 0xFFFB8C00, 0xFFFDD835, 0xFF43A047, 0xFF9CCC65, 0xFF1E88E5, 0xFF81D4FA, 0xFF8E24AA, 0xFFF48FB1, 0xFF6D4C41, 0xFF212121, 0xFFFFFFFF).map { Color(it) }

@Composable
private fun KidsColoring(e: Engine, openPrintables: () -> Unit) {
    var tpl by remember { mutableIntStateOf(0) }
    var sel by remember { mutableIntStateOf(0) }
    val painted = remember { mutableStateMapOf<Pair<Int, Char>, Color>() }
    val grid = COLORING_TEMPLATES[tpl].third
    val h = grid.size; val w = grid[0].length
    var cx by remember(tpl) { mutableIntStateOf(w / 2) }
    var cy by remember(tpl) { mutableIntStateOf(h / 2) }
    var focused by remember { mutableStateOf(false) }
    val gfr = remember { FocusRequester() }
    LaunchedEffect(Unit) { delay(300); runCatching { gfr.requestFocus() } }
    ScreenFrame("🎨 " + kl("تلوين", "Coloriage", "Coloring")) {
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(20.u)) {
            Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                Canvas(
                    Modifier.fillMaxWidth().aspectRatio(w.toFloat() / h).background(Color.White, RoundedCornerShape(12.u))
                        .focusRequester(gfr).onFocusChanged { focused = it.isFocused }.focusable()
                        .onPreviewKeyEvent { ev ->
                            if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent ev.key in listOf(Key.DirectionCenter, Key.Enter)
                            when (ev.key) {
                                Key.DirectionLeft -> if (cx > 0) { cx--; true } else false
                                Key.DirectionRight -> if (cx < w - 1) { cx++; true } else false
                                Key.DirectionUp -> if (cy > 0) { cy--; true } else false
                                Key.DirectionDown -> if (cy < h - 1) { cy++; true } else false
                                Key.DirectionCenter, Key.Enter -> { val ch = grid[cy][cx]; if (ch != '#') painted[tpl to ch] = PALETTE[sel]; true }
                                else -> false
                            }
                        }
                ) {
                    val cell = size.width / w
                    for (y in 0 until h) for (x in 0 until w) {
                        val ch = grid[y][x]
                        val col = if (ch == '#') Color(0xFF37474F) else painted[tpl to ch] ?: (if (ch == 'k') Color(0xFFF1F5F9) else Color(0xFFFFFFFF))
                        drawRect(col, Offset(x * cell, y * cell), Size(cell + 0.6f, cell + 0.6f))
                    }
                    if (focused) drawRect(Color(0xFFD4AF37), Offset(cx * cell, cy * cell), Size(cell, cell), style = Stroke(width = 4f))
                }
            }
            Column(Modifier.width(420.u), verticalArrangement = Arrangement.spacedBy(10.u)) {
                T(kl("اللون", "Couleur", "Color"), 26, C.GoldSoft, FontWeight.Bold)
                for (r in 0 until 3) Row(horizontalArrangement = Arrangement.spacedBy(10.u)) {
                    for (c in 0 until 4) {
                        val i = r * 4 + c
                        FocusBox(Modifier.size(90.u), shape = RoundedCornerShape(16.u), bg = PALETTE[i], focusBg = PALETTE[i], onClick = { sel = i }) { _ ->
                            if (sel == i) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { T("✓", 40, if (i == 11 || i == 2 || i == 6) Color.Black else Color.White, FontWeight.Bold) }
                        }
                    }
                }
                T(kl("الرسمة", "Dessin", "Picture"), 26, C.GoldSoft, FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(10.u)) {
                    COLORING_TEMPLATES.forEachIndexed { i, t ->
                        FocusBox(Modifier.size(90.u), shape = RoundedCornerShape(16.u), bg = if (tpl == i) C.Gold.copy(alpha = 0.4f) else C.Panel, onClick = { tpl = i }) { _ ->
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { T(t.first, 44) }
                        }
                    }
                }
                Button(kl("مسح التلوين", "Effacer", "Clear"), Modifier.fillMaxWidth()) { painted.keys.filter { it.first == tpl }.forEach { painted.remove(it) } }
                Button(kl("صفحات للطباعة", "À imprimer", "Printable pages"), Modifier.fillMaxWidth()) { openPrintables() }
                T(kl("أسهم الريموت للتحرك · OK لتلوين المنطقة", "Flèches pour bouger · OK pour colorier", "Arrows move · OK colors the area"), 20, C.Muted)
            }
        }
    }
}
