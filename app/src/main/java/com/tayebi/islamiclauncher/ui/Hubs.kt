package com.tayebi.islamiclauncher.ui

import android.speech.tts.TextToSpeech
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.tayebi.islamiclauncher.Engine
import com.tayebi.islamiclauncher.data.Channel
import com.tayebi.islamiclauncher.data.FeedItem
import com.tayebi.islamiclauncher.data.Feeds
import com.tayebi.islamiclauncher.data.Http
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale

/** kind: feed (RSS/Atom) · web (صفحة رسمية داخل التطبيق) · ov (Openverse) · recipes / kidsrecipes (assets) · letters:ar|en|fr · game:memory|count */
data class Src(val label: String, val icon: String, val kind: String, val url: String = "")
data class HubTab(val label: String, val icon: String, val srcs: List<Src>, val note: String = "")

fun ytSearch(q: String) = "https://www.youtube.com/results?search_query=" + URLEncoder.encode(q, "UTF-8")

private fun readAsset(c: android.content.Context, name: String): JSONArray = try {
    JSONArray(c.assets.open(name).bufferedReader(Charsets.UTF_8).use { it.readText() })
} catch (t: Throwable) { JSONArray() }
private fun strList(a: JSONArray?): List<String> = if (a == null) emptyList() else List(a.length()) { a.getString(it) }

private class OvImg(val title: String, val url: String, val thumb: String, val creator: String, val license: String, val landing: String)

private val KID_FILTERS = listOf(
    "ABC" to Regex("abc|alphabet", RegexOption.IGNORE_CASE), "123" to Regex("number|count|123", RegexOption.IGNORE_CASE),
    "🎨" to Regex("color|colour", RegexOption.IGNORE_CASE), "🐶" to Regex("animal|zoo|farm|cat|dog", RegexOption.IGNORE_CASE),
    "🌙" to Regex("bedtime|lullaby|sleep|goodnight", RegexOption.IGNORE_CASE), "🎵" to Regex("nursery|rhyme|song", RegexOption.IGNORE_CASE)
)

@Composable
fun HubScreen(e: Engine, title: String, tabs: List<HubTab>, prefKey: String, parentBack: (() -> Unit)? = null) {
    val ctx = LocalContext.current
    val sp = remember { ctx.getSharedPreferences("islamic_launcher", android.content.Context.MODE_PRIVATE) }
    var tab by remember { mutableIntStateOf(sp.getInt(prefKey, 0).coerceIn(0, tabs.size - 1)) }
    var src by remember { mutableIntStateOf(0) }
    var feedItems by remember { mutableStateOf<List<FeedItem>>(emptyList()) }
    var ov by remember { mutableStateOf<List<OvImg>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    var filter by remember { mutableIntStateOf(-1) }
    var viewer by remember { mutableIntStateOf(-1) }
    var zoom by remember { mutableStateOf(false) }
    var lettersLang by remember { mutableStateOf("ar") }
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(Unit) {
        var t: TextToSpeech? = null
        t = TextToSpeech(ctx) { st -> if (st == TextToSpeech.SUCCESS) tts = t }
        onDispose { runCatching { t?.stop(); t?.shutdown() } }
    }
    DisposableEffect(viewer) {
        e.backHook = { if (viewer >= 0) { viewer = -1; zoom = false; true } else if (parentBack != null) { parentBack(); true } else false }
        onDispose { e.backHook = null }
    }
    val cur = tabs[tab]
    val s0 = cur.srcs.getOrNull(src)
    LaunchedEffect(tab, src) {
        feedItems = emptyList(); ov = emptyList(); error = false; filter = -1
        val sc = s0 ?: return@LaunchedEffect
        if (sc.kind == "feed") {
            loading = true
            try { feedItems = withContext(Dispatchers.IO) { Feeds.fetch(sc.url) }; if (feedItems.isEmpty()) error = true } catch (t: Throwable) { error = true }
            loading = false
        } else if (sc.kind == "ov") {
            loading = true
            try {
                ov = withContext(Dispatchers.IO) {
                    val q = URLEncoder.encode(sc.url, "UTF-8")
                    val o = JSONObject(Http.get("https://api.openverse.org/v1/images/?q=$q&license_type=commercial&category=illustration&page_size=20&mature=false"))
                    val a = o.getJSONArray("results")
                    List(a.length()) { i -> a.getJSONObject(i).let { r -> OvImg(r.optString("title"), r.getString("url"), r.optString("thumbnail", r.getString("url")), r.optString("creator", "—"), (r.optString("license") + " " + r.optString("license_version")).trim().uppercase(), r.optString("foreign_landing_url")) } }
                }
                if (ov.isEmpty()) error = true
            } catch (t: Throwable) { error = true }
            loading = false
        }
    }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(start = 56.u, end = 40.u, top = 70.u, bottom = 70.u)) {
            T(title, 52, C.Gold, FontWeight.Bold)
            Spacer(Modifier.height(10.u))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.u)) {
                itemsIndexed(tabs) { i, t ->
                    FocusBox(Modifier.height(62.u), shape = RoundedCornerShape(31.u), bg = if (i == tab) Color(0xFFB8860B) else Color(0x99081A3C), onClick = { tab = i; src = 0; sp.edit().putInt(prefKey, i).apply() }) {
                        Box(Modifier.padding(horizontal = 22.u).height(62.u), contentAlignment = Alignment.Center) { T(t.icon + " " + t.label, 26, C.White, FontWeight.Bold, maxLines = 1) }
                    }
                }
            }
            if (cur.note.isNotEmpty()) { Spacer(Modifier.height(6.u)); T("⚠ " + cur.note, 20, Color(0xFFFFB4A9)) }
            Spacer(Modifier.height(12.u))
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(18.u)) {
                LazyColumn(Modifier.weight(0.34f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.u)) {
                    itemsIndexed(cur.srcs) { i, sc ->
                        FocusBox(Modifier.fillMaxWidth().height(70.u), shape = RoundedCornerShape(18.u), bg = if (i == src) Color(0xCC1B5E3B) else Color(0x99081A3C), onClick = {
                            when (sc.kind) {
                                "web" -> e.ytChannel = Channel(sc.label, "web:" + sc.url, "", "w")
                                else -> src = i
                            }
                        }) {
                            Row(Modifier.fillMaxSize().padding(horizontal = 18.u), verticalAlignment = Alignment.CenterVertically) {
                                T(sc.icon, 30); Spacer(Modifier.width(10.u))
                                T(sc.label, 24, C.White, FontWeight.Medium, Modifier.weight(1f), maxLines = 1)
                                if (sc.kind == "web") T("↗", 24, C.Gold)
                            }
                        }
                    }
                }
                Box(Modifier.weight(0.66f).fillMaxHeight().background(Color(0x66081A3C), RoundedCornerShape(22.u)).padding(14.u)) {
                    when {
                        s0 == null || s0.kind == "web" -> T(s("hub_pick"), 28, C.GoldSoft, align = TextAlign.Center, modifier = Modifier.align(Alignment.Center))
                        loading -> T(s("loading"), 30, C.GoldSoft, modifier = Modifier.align(Alignment.Center))
                        error -> T(s("hub_error"), 28, Color(0xFFFFB4A9), align = TextAlign.Center, modifier = Modifier.align(Alignment.Center))
                        s0.kind == "feed" -> {
                            val kids = prefKey == "kids_tab"
                            val shown = if (filter >= 0) feedItems.filter { KID_FILTERS[filter].second.containsMatchIn(it.title) } else feedItems
                            Column(Modifier.fillMaxSize()) {
                                if (kids) {
                                    val avail = KID_FILTERS.mapIndexedNotNull { i, f -> if (feedItems.any { f.second.containsMatchIn(it.title) }) i else null }
                                    if (avail.isNotEmpty()) LazyRow(horizontalArrangement = Arrangement.spacedBy(8.u), modifier = Modifier.padding(bottom = 8.u)) {
                                        item { FocusBox(Modifier.height(54.u), shape = RoundedCornerShape(27.u), bg = if (filter < 0) Color(0xFFB8860B) else Color(0x99081A3C), onClick = { filter = -1 }) { Box(Modifier.padding(horizontal = 20.u).height(54.u), contentAlignment = Alignment.Center) { T(s("hub_all"), 22, C.White) } } }
                                        items(avail) { i -> FocusBox(Modifier.height(54.u), shape = RoundedCornerShape(27.u), bg = if (filter == i) Color(0xFFB8860B) else Color(0x99081A3C), onClick = { filter = i }) { Box(Modifier.padding(horizontal = 20.u).height(54.u), contentAlignment = Alignment.Center) { T(KID_FILTERS[i].first, 24, C.White) } } }
                                    }
                                }
                                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.u)) {
                                    items(shown) { fi: FeedItem ->
                                        FocusBox(Modifier.fillMaxWidth().height(120.u), shape = RoundedCornerShape(16.u), focusScale = 1.01f, onClick = {
                                            e.ytChannel = if (fi.link.contains("youtu.be")) Channel(fi.title, fi.link, fi.img, "y") else Channel(fi.title, "web:" + fi.link, fi.img, "w")
                                        }) {
                                            Row(Modifier.fillMaxSize().padding(8.u), verticalAlignment = Alignment.CenterVertically) {
                                                if (fi.img.isNotEmpty()) { RemoteImage(fi.img, Modifier.width(190.u).fillMaxHeight(), ContentScale.Crop); Spacer(Modifier.width(14.u)) }
                                                Column(Modifier.weight(1f)) {
                                                    T(fi.title, 24, C.White, FontWeight.Bold, maxLines = 2)
                                                    if (fi.desc.isNotEmpty() && !fi.link.contains("youtu.be")) T(fi.desc, 19, C.GoldSoft, maxLines = 2)
                                                    if (fi.date.isNotEmpty()) T(fi.date, 17, Color(0xAAFFFFFF), maxLines = 1)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        s0.kind == "ov" -> Column(Modifier.fillMaxSize()) {
                            T(s("hub_ov_note"), 18, Color(0xAAFFFFFF))
                            LazyVerticalGrid(GridCells.Fixed(4), Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.u), verticalArrangement = Arrangement.spacedBy(10.u)) {
                                gridItemsIndexed(ov) { i, im ->
                                    FocusBox(Modifier.height(240.u), shape = RoundedCornerShape(14.u), onClick = { viewer = i; zoom = false }) {
                                        Box(Modifier.fillMaxSize().background(Color.White)) { RemoteImage(im.thumb, Modifier.fillMaxSize().padding(4.u), ContentScale.Fit) }
                                    }
                                }
                            }
                        }
                        s0.kind == "recipes" || s0.kind == "kidsrecipes" -> {
                            val arr = remember(s0.kind) { readAsset(ctx, if (s0.kind == "recipes") "recipes.json" else "kids_recipes.json") }
                            var open by remember { mutableIntStateOf(-1) }
                            LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.u)) {
                                items(arr.length()) { i ->
                                    val r = arr.getJSONObject(i)
                                    FocusBox(Modifier.fillMaxWidth(), focusScale = 1.01f, onClick = { open = if (open == i) -1 else i }) {
                                        Column(Modifier.fillMaxWidth().padding(16.u)) {
                                            T("🍽 " + r.getString("title"), 28, C.White, FontWeight.Bold, maxLines = 1)
                                            if (open == i) {
                                                val meta = if (s0.kind == "recipes") "⏱ ${r.optString("prep")} · 🔥 ${r.optString("cook")} · ${r.optString("servings")}" else "${r.optInt("minutes")} min · ${r.optString("ages")}"
                                                T(meta, 22, C.GoldSoft)
                                                strList(r.optJSONArray("ingredients")).forEach { T("• $it", 22, C.White) }
                                                strList(r.optJSONArray("steps")).forEachIndexed { n, st -> T("${n + 1}. $st", 22, C.GoldSoft) }
                                                T("fifi.cooking", 16, Color(0xAAFFFFFF))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        s0.kind.startsWith("letters:") -> {
                            val lg = s0.kind.removePrefix("letters:")
                            val letters = when (lg) {
                                "ar" -> "ا ب ت ث ج ح خ د ذ ر ز س ش ص ض ط ظ ع غ ف ق ك ل م ن ه و ي"
                                "fr" -> "A B C D E F G H I J K L M N O P Q R S T U V W X Y Z"
                                else -> "A B C D E F G H I J K L M N O P Q R S T U V W X Y Z"
                            }.split(" ")
                            LaunchedEffect(lg) { runCatching { tts?.language = Locale(lg) } }
                            LazyVerticalGrid(GridCells.Fixed(7), Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.u), verticalArrangement = Arrangement.spacedBy(8.u)) {
                                gridItems(letters) { l ->
                                    FocusBox(Modifier.height(110.u), shape = RoundedCornerShape(16.u), onClick = { runCatching { tts?.language = Locale(lg) }; tts?.speak(l, TextToSpeech.QUEUE_FLUSH, null, "l") }) {
                                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { T(if (lg == "en") "$l${l.lowercase()}" else l, 52, C.GoldSoft, FontWeight.Bold) }
                                    }
                                }
                            }
                        }
                        s0.kind == "game:memory" -> MemoryGame()
                        s0.kind == "game:count" -> CountGame(tts)
                    }
                }
            }
        }
        if (viewer >= 0 && viewer < ov.size) {
            val im = ov[viewer]
            Box(Modifier.fillMaxSize().background(Color.Black)) {
                Box(Modifier.fillMaxSize().background(Color.White).graphicsLayer(scaleX = if (zoom) 1.8f else 1f, scaleY = if (zoom) 1.8f else 1f)) { RemoteImage(im.url, Modifier.fillMaxSize(), ContentScale.Fit) }
                Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Color(0xDD000000)).padding(16.u)) {
                    T(im.title.ifBlank { "—" }, 26, C.White, FontWeight.Bold, maxLines = 1)
                    T("© ${im.creator} · ${im.license} · Openverse", 20, C.GoldSoft, maxLines = 1)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.u)) {
                        Button("◀", Modifier.width(150.u)) { viewer = (viewer + ov.size - 1) % ov.size; zoom = false }
                        Button(if (zoom) "🔍 −" else "🔍 +", Modifier.width(200.u)) { zoom = !zoom }
                        Button("▶", Modifier.width(150.u)) { viewer = (viewer + 1) % ov.size; zoom = false }
                        Button(s("open_browser"), Modifier.width(360.u)) { e.ytChannel = Channel(im.title, "web:" + im.landing.ifBlank { im.url }, "", "w") }
                        Button("✕", Modifier.width(120.u)) { viewer = -1; zoom = false }
                    }
                }
            }
        }
    }
}

// ───────────── ألعاب أصلية بالريموت ─────────────
@Composable
private fun MemoryGame() {
    val symbols = remember { listOf("🐘", "🦁", "🐢", "🐬", "🍎", "🍌", "🚗", "⭐") }
    var seed by remember { mutableIntStateOf(0) }
    val deck = remember(seed) { (symbols + symbols).shuffled() }
    val open = remember(seed) { mutableStateListOf<Int>() }
    val done = remember(seed) { mutableStateListOf<Int>() }
    var moves by remember(seed) { mutableIntStateOf(0) }
    LaunchedEffect(open.size) {
        if (open.size == 2) {
            delay(800)
            if (deck[open[0]] == deck[open[1]]) done.addAll(open)
            open.clear(); moves++
        }
    }
    Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            T("🃏 " + s("game_memory") + "  ·  $moves", 28, C.GoldSoft, FontWeight.Bold, Modifier.weight(1f))
            if (done.size == deck.size) T("🎉", 40)
            Button("↻", Modifier.width(140.u)) { seed++ }
        }
        Spacer(Modifier.height(8.u))
        LazyVerticalGrid(GridCells.Fixed(4), Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(10.u), verticalArrangement = Arrangement.spacedBy(10.u)) {
            gridItemsIndexed(deck) { i, sym ->
                val shown = i in open || i in done
                FocusBox(Modifier.height(140.u), shape = RoundedCornerShape(16.u), bg = if (i in done) Color(0xCC1B5E3B) else Color(0x99143F66), onClick = { if (!shown && open.size < 2) open.add(i) }) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { T(if (shown) sym else "❓", 64) }
                }
            }
        }
    }
}

@Composable
private fun CountGame(tts: TextToSpeech?) {
    val syms = remember { listOf("🍎", "⭐", "🐟", "🚗", "🎈", "🐥") }
    var round by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var msg by remember { mutableStateOf("") }
    val n = remember(round) { (1..9).random() }
    val sym = remember(round) { syms.random() }
    val opts = remember(round) { (listOf(n) + (1..9).filter { it != n }.shuffled().take(3)).shuffled() }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        T("🔢 " + s("game_count") + "  ·  ⭐ $score", 28, C.GoldSoft, FontWeight.Bold)
        Spacer(Modifier.height(14.u))
        T(List(n) { sym }.joinToString(" "), 64, align = TextAlign.Center)
        Spacer(Modifier.height(20.u))
        Row(horizontalArrangement = Arrangement.spacedBy(16.u)) {
            opts.forEach { o ->
                FocusBox(Modifier.size(130.u), shape = RoundedCornerShape(24.u), onClick = {
                    if (o == n) { score++; msg = "✅"; round++ } else msg = "❌"
                }) { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { T(o.toString(), 64, C.GoldSoft, FontWeight.Bold) } }
            }
        }
        Spacer(Modifier.height(12.u))
        T(msg, 48)
    }
}

// ───────────── مجلتي (MAGAZINE HUB) ─────────────
@Composable
fun WomenScreen(e: Engine) {
    val ar = LocalLang.current == "ar"
    fun ys(label: String, icon: String, q: String) = Src(label, icon, "web", ytSearch(q))
    val tabs = listOf(
        HubTab(tl3("الجرائد", "Journaux", "Newspapers"), "📰", listOf(
            Src("الشروق", "📰", "feed", "https://www.echoroukonline.com/feed"),
            Src("الخبر", "📰", "feed", "https://www.elkhabar.com/feed"),
            Src("النهار", "📰", "feed", "https://www.ennaharonline.com/feed"),
            Src("البلاد", "📰", "feed", "https://www.elbilad.net/feed"),
            Src("TSA Algérie", "🇫🇷", "feed", "https://www.tsa-algerie.com/feed"),
            Src("APS", "🌐", "web", "https://www.aps.dz/"),
            Src("El Moudjahid", "🌐", "web", "https://www.elmoudjahid.dz/"),
            Src("Le Soir d'Algérie", "🌐", "web", "https://www.lesoirdalgerie.com/")
        )),
        HubTab(tl3("الصحة", "Santé", "Health"), "🩺", listOf(
            Src("WHO — News", "🌍", "feed", "https://www.who.int/rss-feeds/news-english.xml"),
            Src("WHO العربية", "🌐", "web", "https://www.who.int/ar"),
            Src("NHS", "🌐", "web", "https://www.nhs.uk/"),
            Src("Mayo Clinic", "🌐", "web", "https://www.mayoclinic.org/"),
            Src("وزارة الصحة الجزائرية", "🇩🇿", "web", "https://www.sante.gov.dz/")
        ), note = tl3("محتوى تثقيفي فقط — ليس تشخيصاً ولا وصفة علاج. المصدر الأصلي ظاهر دائماً؛ استشر طبيبك.", "Contenu éducatif uniquement — pas de diagnostic. Consultez un médecin.", "Educational only — not a diagnosis or treatment. See a doctor.")),
        HubTab(tl3("المطبخ", "Cuisine", "Cooking"), "🍲", listOf(
            Src("Djazairi Kitchen", "🌐", "web", "https://www.djazairikitchen.com/"),
            ys("Oum Walid — وصفات", "▶", "Oum Walid recettes"),
            ys("كسكس", "🥘", "كسكسي جزائري"), ys("رشتة", "🍜", "رشتة جزائرية"), ys("شوربة", "🍲", "شوربة جزائرية"),
            ys("شخشوخة", "🍛", "شخشوخة جزائرية"), ys("حلويات جزائرية", "🍪", "حلويات جزائرية"), ys("كيك وحلويات", "🍰", "كيك حلويات"),
            ys("وصفات سريعة", "⏱", "وصفات سريعة"), ys("وصفات صحية", "🥗", "وصفات صحية"), ys("وصفات رمضان", "🌙", "وصفات رمضان جزائرية"),
            Src("مطبخ عالمي (fifi.cooking)", "🌍", "recipes")
        )),
        HubTab(tl3("المرأة", "Femme", "Women"), "👩", listOf(
            Src("Dzirielle Magazine", "🌐", "web", "https://www.dzirielle.com/"),
            Src("Dzirielle — YouTube", "▶", "web", "https://www.youtube.com/@Dzirielle"),
            ys("الجمال", "💄", "Dzirielle beauty"), ys("الموضة", "👗", "Dzirielle mode"), ys("العناية بالبشرة", "🧴", "Dzirielle soin peau"),
            ys("العناية بالشعر", "💇", "Dzirielle cheveux"), ys("صحة المرأة", "🩺", "Dzirielle santé femme"), ys("الأمومة", "🤱", "Dzirielle maternité"),
            ys("تقاليد جزائرية", "🇩🇿", "traditions algériennes mariage"), ys("تنظيم المنزل", "🏠", "Dzirielle organisation maison")
        )),
        HubTab(tl3("الأسرة", "Famille", "Family"), "🏡", listOf(
            ys("التربية", "👨‍👩‍👧", "تربية الأطفال"), ys("تعليم الأطفال", "📚", "تعليم الأطفال"), ys("العلاقات الأسرية", "💞", "العلاقات الأسرية"),
            ys("ديكور المنزل", "🛋", "ديكور المنزل"), ys("نصائح التنظيف", "🧽", "نصائح التنظيف المنزلي"), ys("التنظيم", "🗂", "تنظيم المنزل")
        ))
    )
    HubScreen(e, "📰 " + s("magazine"), tabs, "mag_tab")
}

// ───────────── عالم الطفل (KIDS HUB) ─────────────
@Composable
fun KidsHub(e: Engine, pick: List<Int>, prefKey: String, parentBack: () -> Unit) {
    val tabs = listOf(
        HubTab(tl3("الأغاني", "Chansons", "Songs"), "🎵", listOf(
            Src("Super Simple Songs", "▶", "feed", "https://www.youtube.com/feeds/videos.xml?user=SuperSimpleSongs"),
            Src("Little Baby Bum", "▶", "feed", "https://www.youtube.com/feeds/videos.xml?user=LittleBabyBum"),
            Src("YouTube Kids", "🌐", "web", "https://www.youtube.com/@YouTubeKids"),
            Src("Baby Learning World", "🌐", "web", "https://babylearningworld.com/")
        )),
        HubTab(tl3("فيديو تعليمي", "Vidéos", "Learn"), "🎬", listOf(
            Src("SciShow Kids", "🔬", "feed", "https://www.youtube.com/feeds/videos.xml?user=SciShowKids"),
            Src("PBS KIDS", "🌐", "web", "https://pbskids.org/"),
            Src("National Geographic Kids", "🌐", "web", "https://kids.nationalgeographic.com/")
        )),
        HubTab(tl3("التلوين", "Coloriage", "Coloring"), "🎨", listOf(
            Src("🐾 حيوانات", "🐾", "ov", "coloring page animals"), Src("🔤 حروف", "🔤", "ov", "coloring page alphabet"),
            Src("🔢 أرقام", "🔢", "ov", "coloring page numbers"), Src("🚗 مركبات", "🚗", "ov", "coloring page vehicles"),
            Src("🦖 ديناصورات", "🦖", "ov", "coloring page dinosaur"), Src("🌲 غابة", "🌲", "ov", "coloring page forest animals"),
            Src("🐠 محيط", "🐠", "ov", "coloring page ocean fish"), Src("🍎 فواكه وخضر", "🍎", "ov", "coloring page fruits vegetables"),
            Src("🌿 طبيعة", "🌿", "ov", "coloring page nature flowers"),
            Src("Printable Coloring Pages", "🌐", "web", "https://printablecoloringpages.ai/"),
            Src("Coloring Pages", "🌐", "web", "https://www.coloringpages.com/"),
            Src("Wikimedia Commons", "🌐", "web", "https://commons.wikimedia.org/w/index.php?search=coloring+page&ns6=1")
        )),
        HubTab(tl3("القصص", "Histoires", "Stories"), "📖", listOf(
            Src("African Storybook", "📖", "web", "https://www.africanstorybook.org/"),
            Src("StoryWeaver", "📖", "web", "https://storyweaver.org.in/"),
            Src("ICDL", "📖", "web", "http://en.childrenslibrary.org/")
        )),
        HubTab(tl3("الحروف", "Alphabet", "Alphabet"), "🔤", listOf(
            Src("أ ب ت", "🔤", "letters:ar"), Src("A B C", "🔤", "letters:en"), Src("A B C (FR)", "🔤", "letters:fr"),
            Src("Starfall", "🌐", "web", "https://www.starfall.com/"),
            Src("Alefbata", "🌐", "web", "https://www.alefbata.com/"),
            Src("Lumni", "🌐", "web", "https://www.lumni.fr/")
        )),
        HubTab(tl3("ألعاب", "Jeux", "Games"), "🎮", listOf(
            Src(tl3("بطاقات الذاكرة", "Mémoire", "Memory cards"), "🃏", "game:memory"),
            Src(tl3("عدّ وتعلّم", "Compter", "Counting"), "🔢", "game:count")
        )),
        HubTab(tl3("طبخ الأطفال", "Cuisine", "Cooking"), "🍳", listOf(Src("fifi.cooking Kids", "🍳", "kidsrecipes")))
    )
    HubScreen(e, "🧸 " + s("kids"), pick.map { tabs[it] }, prefKey, parentBack)
}

@Composable
private fun tl3(ar: String, fr: String, en: String): String = when (LocalLang.current) { "ar" -> ar; "fr" -> fr; else -> en }
