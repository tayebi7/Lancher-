package com.tayebi.islamiclauncher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.tayebi.islamiclauncher.*
import com.tayebi.islamiclauncher.data.IptvItem
import com.tayebi.islamiclauncher.data.IptvSub
import com.tayebi.islamiclauncher.data.Prog
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val Blue = Color(0xFF2F7BFF)
private val BlueDark = Color(0xFF14346E)
private val Ink = Color(0xFF050B1C)
private val HM = DateTimeFormatter.ofPattern("HH:mm")

@Composable
private fun ts(ar: String, fr: String, en: String): String = when (LocalLang.current) { "ar" -> ar; "fr" -> fr; else -> en }

private fun hm(ms: Long): String = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).format(HM)
private fun clock(ms: Long): String {
    val t = ms / 1000
    return if (t >= 3600) "%d:%02d:%02d".format(t / 3600, (t % 3600) / 60, t % 60) else "%02d:%02d".format(t / 60, t % 60)
}

// ═════════════════════════ الشاشة الرئيسية للوحدة ═════════════════════════
@Composable
fun IptvScreen(e: Engine) {
    val st = e.iptv
    Column(Modifier.fillMaxSize().padding(start = 40.u, end = 36.u, top = 70.u, bottom = 60.u)) {
        IptvHeader(st)
        Spacer(Modifier.height(14.u))
        if (st.needsPin) { PinGate(e) } else when (st.view) {
            IView.Home -> IptvHome(e)
            IView.Live -> LiveSection(e)
            IView.Movies -> PosterSection(e, st.movies)
            IView.Series -> PosterSection(e, st.series)
            IView.Favs -> ListSection(e, st.favs, false)
            IView.Recent -> ListSection(e, st.recent, true)
            IView.Settings -> IptvSettings(e)
            IView.Detail -> DetailView(e)
        }
    }
    if (st.addDialog || st.editSub != null) SubDialog(e)
    if (st.pinDialog.isNotEmpty()) PinDialog(e)
    if (st.busy.isNotEmpty()) Box(Modifier.fillMaxSize().background(Color(0x99000000)), contentAlignment = Alignment.Center) { T(s("loading"), 40, C.White) }
}

@Composable
private fun IptvHeader(st: IptvState) {
    val sub = st.active
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(72.u).background(Blue, RoundedCornerShape(20.u)), contentAlignment = Alignment.Center) { T("▶", 38, Color.White, FontWeight.Bold) }
        Spacer(Modifier.width(18.u))
        Column {
            T("IPTV PLAYER", 50, Color.White, FontWeight.Bold)
            if (st.view != IView.Home) T(when (st.view) {
                IView.Live -> "LIVE TV"; IView.Movies -> "MOVIES"; IView.Series -> "SERIES"; IView.Favs -> "FAVORITES"
                IView.Recent -> "RECENTLY WATCHED"; IView.Settings -> ts("الإعدادات", "Paramètres", "Settings"); else -> ""
            }, 22, Blue, FontWeight.Bold)
        }
        Spacer(Modifier.weight(1f))
        if (sub != null) Row(
            Modifier.background(BlueDark, RoundedCornerShape(30.u)).padding(horizontal = 26.u, vertical = 12.u),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.u)
        ) {
            T("👤", 26)
            T(if (sub.type == "xtream" && sub.user.isNotBlank()) sub.user else sub.name, 26, Color.White, FontWeight.Bold, maxLines = 1)
            if (sub.info.isNotBlank()) T("• " + sub.info, 20, C.Muted, maxLines = 1)
        }
    }
}

// ───────────── الرئيسية ─────────────
@Composable
private fun IptvHome(e: Engine) {
    val st = e.iptv
    val first = remember { FocusRequester() }
    LaunchedEffect(st.subs.isEmpty()) { delay(150); runCatching { first.requestFocus() } }
    if (st.subs.isEmpty()) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            T("📡", 110)
            Spacer(Modifier.height(10.u))
            T(ts("لا يوجد اشتراك بعد", "Aucun abonnement", "No subscription yet"), 44, Color.White, FontWeight.Bold)
            Spacer(Modifier.height(10.u))
            T(ts("أضف قائمة M3U أو حساب Xtream Codes الخاص بك، أو استورد ملفاً من الهاتف. التطبيق لا يتضمن أي قنوات أو اشتراكات.",
                "Ajoutez votre liste M3U ou compte Xtream Codes, ou importez un fichier. L'application ne contient aucune chaîne ni abonnement.",
                "Add your own M3U playlist or Xtream Codes account, or import a file. The app ships with no channels or subscriptions."),
                26, C.Muted, align = TextAlign.Center, maxLines = 3, modifier = Modifier.width(1100.u))
            Spacer(Modifier.height(30.u))
            Row(horizontalArrangement = Arrangement.spacedBy(24.u)) {
                Button(ts("إضافة اشتراك", "Ajouter un abonnement", "Add subscription"), Modifier.width(420.u), first) { st.addDialog = true }
                Button(ts("استيراد من الهاتف", "Importer un fichier", "Import from phone"), Modifier.width(420.u)) { pickFile(e) }
            }
        }
        return
    }
    val tiles = listOf(
        Triple("📺", "LIVE TV", st.live.size) to IView.Live,
        Triple("🎬", "MOVIES", st.movies.size) to IView.Movies,
        Triple("🎞", "SERIES", st.series.size) to IView.Series,
        Triple("⭐", "FAVORITES", st.favs.size) to IView.Favs,
        Triple("🕘", "RECENTLY WATCHED", st.recent.size) to IView.Recent
    )
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(22.u)) {
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(20.u)) {
            tiles.forEachIndexed { idx, (t, v) ->
                FocusBox(Modifier.weight(1f).fillMaxHeight(), shape = RoundedCornerShape(26.u), bg = BlueDark.copy(alpha = 0.8f), focusBg = Blue.copy(alpha = 0.9f),
                    requester = if (idx == 0) first else null, onClick = { st.openSection(v) }) {
                    Column(Modifier.fillMaxSize().padding(12.u), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        T(t.first, 84)
                        Spacer(Modifier.height(10.u))
                        T(t.second, 28, Color.White, FontWeight.Bold, align = TextAlign.Center, maxLines = 2)
                        if (v == IView.Live || v == IView.Movies || v == IView.Series || v == IView.Favs || v == IView.Recent) T("${t.third}", 24, C.GoldSoft)
                    }
                }
            }
        }
        if (st.loading) T(ts("جارٍ تحميل القوائم…", "Chargement des listes…", "Loading lists…"), 24, C.GoldSoft)
        if (st.error.isNotEmpty()) T(st.errText(st.error), 24, Color(0xFFFF8A80), maxLines = 2)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(20.u)) {
            val l = st.last
            if (l != null) Button("▶  " + l.name, Modifier.weight(1.3f)) { st.play(l, st.live.filter { it.group == l.group }) }
            Button(ts("تبديل الاشتراك", "Changer d'abonnement", "Switch subscription"), Modifier.weight(1f)) { st.pinDialog = ""; subPick = true }
            Button(ts("الإعدادات", "Paramètres", "Settings"), Modifier.weight(1f)) { st.openSection(IView.Settings) }
        }
    }
    if (subPick) ChoiceDialog(
        ts("الاشتراكات", "Abonnements", "Subscriptions"),
        st.subs.map { it.id to it.name }, st.active?.id,
        { id -> st.subs.firstOrNull { it.id == id }?.let { st.setActive(it) }; subPick = false }, { subPick = false }
    )
}

private var subPick by mutableStateOf(false)

private fun pickFile(e: Engine) { e.pickFileLauncher?.invoke() ?: e.toast(e.t("no_file_browser")) }

// ───────────── القوائم والمجموعات ─────────────
@Composable
private fun GroupColumn(st: IptvState, items: List<IptvItem>, modifier: Modifier) {
    val groups = remember(items, st.adultUnlocked, st.pin) {
        items.groupingBy { it.group }.eachCount().entries.filter { !st.hidden(it.key) }.sortedBy { it.key.lowercase() }
    }
    LazyColumn(modifier, verticalArrangement = Arrangement.spacedBy(8.u)) {
        item {
            GroupRow("★  " + ts("الكل", "Tous", "All"), items.size, st.group == "") { st.group = "" }
        }
        if (st.pin.isNotBlank() && !st.adultUnlocked && items.any { st.isAdult(it.group) }) item {
            GroupRow("🔒  " + ts("محتوى محجوب", "Contenu verrouillé", "Locked content"), 0, false) { st.pinDialog = "unlock" }
        }
        items(groups) { g -> GroupRow(g.key, g.value, st.group == g.key) { st.group = g.key } }
    }
}

@Composable
private fun GroupRow(name: String, count: Int, sel: Boolean, onClick: () -> Unit) {
    FocusBox(Modifier.fillMaxWidth().height(66.u), shape = RoundedCornerShape(16.u),
        bg = if (sel) Blue.copy(alpha = 0.55f) else Color(0x99081A3C), focusBg = Blue, onClick = onClick) {
        Row(Modifier.fillMaxSize().padding(horizontal = 16.u), verticalAlignment = Alignment.CenterVertically) {
            T(name, 22, Color.White, FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 1)
            if (count > 0) T("$count", 20, C.GoldSoft)
        }
    }
}

private fun filtered(st: IptvState, items: List<IptvItem>): List<IptvItem> {
    val q = st.query.trim()
    return items.filter { !st.hidden(it.group) && (st.group.isEmpty() || it.group == st.group) && (q.isEmpty() || it.name.contains(q, ignoreCase = true)) }
}

@Composable
private fun SearchBar(st: IptvState, count: Int) {
    Row(Modifier.fillMaxWidth().padding(bottom = 12.u), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.u)) {
        TextInput(st.query, { st.query = it }, "🔍  " + ts("بحث فوري…", "Recherche instantanée…", "Instant search…"), Modifier.weight(1f))
        T("$count", 28, C.GoldSoft, FontWeight.Bold)
        if (st.loading) T("⟳", 34, Blue)
    }
}

@Composable
private fun EmptyNote(st: IptvState) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        T(if (st.loading) ts("جارٍ التحميل…", "Chargement…", "Loading…") else if (st.error.isNotEmpty()) st.errText(st.error)
        else ts("لا توجد عناصر", "Aucun élément", "Nothing here"), 30, C.Muted, align = TextAlign.Center)
    }
}

@Composable
private fun LiveSection(e: Engine) {
    val st = e.iptv
    val list = remember(st.live, st.group, st.query, st.adultUnlocked, st.pin) { filtered(st, st.live) }
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(20.u)) {
        GroupColumn(st, st.live, Modifier.weight(0.27f).fillMaxHeight())
        Column(Modifier.weight(0.73f).fillMaxHeight()) {
            SearchBar(st, list.size)
            if (list.isEmpty()) EmptyNote(st) else {
                val n = e.nowMs
                LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.u)) {
                    items(list) { ch -> ChannelRow(st, ch, list, n) }
                }
            }
            if (!st.loading) T(ts("اضغط مطولاً على OK لإضافة القناة للمفضلة", "Appui long sur OK pour ajouter aux favoris", "Long-press OK to favorite"), 18, C.Muted)
        }
    }
}

@Composable
private fun ChannelRow(st: IptvState, ch: IptvItem, list: List<IptvItem>, nowMs: Long) {
    val now = st.now(ch)
    val nxt = st.next(ch)
    val cur = st.last?.key == ch.key
    FocusBox(Modifier.fillMaxWidth().height(90.u), shape = RoundedCornerShape(18.u),
        bg = if (cur) Blue.copy(alpha = 0.3f) else Color(0x99081A3C), focusBg = BlueDark,
        onLongClick = { st.toggleFav(ch) }, onClick = { st.play(ch, list) }) {
        Row(Modifier.fillMaxSize().padding(horizontal = 16.u), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.u)) {
            if (st.showLogos) RemoteImage(ch.logo, Modifier.size(64.u), fallback = "📺")
            Column(Modifier.weight(1f)) {
                T(ch.name, 28, Color.White, FontWeight.Bold, maxLines = 1)
                if (now != null) {
                    T("${hm(now.start)}–${hm(now.end)}  ${now.title}", 20, C.GoldSoft, maxLines = 1)
                    val frac = ((nowMs - now.start).toFloat() / (now.end - now.start).coerceAtLeast(1)).coerceIn(0f, 1f)
                    Box(Modifier.fillMaxWidth().height(4.u).background(Color(0x33FFFFFF))) { Box(Modifier.fillMaxWidth(frac).fillMaxHeight().background(Blue)) }
                    if (nxt != null) T("▸ ${hm(nxt.start)}  ${nxt.title}", 17, C.Muted, maxLines = 1)
                } else T(ch.group, 19, C.Muted, maxLines = 1)
            }
            if (st.isFav(ch)) T("⭐", 30)
        }
    }
}

@Composable
private fun PosterSection(e: Engine, all: List<IptvItem>) {
    val st = e.iptv
    val list = remember(all, st.group, st.query, st.adultUnlocked, st.pin) { filtered(st, all) }
    val cols = when (st.cardSize) { 0 -> 6; 2 -> 4; else -> 5 }
    val h = when (st.cardSize) { 0 -> 300; 2 -> 440; else -> 370 }
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(20.u)) {
        GroupColumn(st, all, Modifier.weight(0.22f).fillMaxHeight())
        Column(Modifier.weight(0.78f).fillMaxHeight()) {
            SearchBar(st, list.size)
            if (list.isEmpty()) EmptyNote(st) else LazyVerticalGrid(
                GridCells.Fixed(cols), Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(14.u), verticalArrangement = Arrangement.spacedBy(14.u)
            ) {
                items(list) { m -> PosterCard(st, m, h) }
            }
        }
    }
}

@Composable
private fun PosterCard(st: IptvState, m: IptvItem, h: Int) {
    FocusBox(Modifier.fillMaxWidth().height(h.u), shape = RoundedCornerShape(18.u), onLongClick = { st.toggleFav(m) }, onClick = { st.openDetail(m) }) {
        Box(Modifier.fillMaxSize()) {
            RemoteImage(m.logo, Modifier.fillMaxSize(), ContentScale.Crop, fallback = if (m.kind == "movie") "🎬" else "🎞")
            Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Color(0xCC000000)).padding(8.u)) {
                T(m.name, 20, Color.White, FontWeight.Bold, maxLines = 2)
                val meta = listOf(m.year, if (m.rating.isNotBlank() && m.rating != "0") "★ ${m.rating}" else "").filter { it.isNotBlank() }.joinToString("  ")
                if (meta.isNotBlank()) T(meta, 17, C.GoldSoft, maxLines = 1)
            }
            if (st.isFav(m)) T("⭐", 28, modifier = Modifier.align(Alignment.TopEnd).padding(8.u))
            if (st.resumePos(m) > 10_000) Box(Modifier.align(Alignment.TopStart).padding(8.u).background(Blue, RoundedCornerShape(10.u)).padding(horizontal = 8.u, vertical = 2.u)) { T("▶", 18) }
        }
    }
}

@Composable
private fun ListSection(e: Engine, src: List<IptvItem>, recent: Boolean) {
    val st = e.iptv
    var tab by remember { mutableStateOf(0) }
    val kinds = listOf("live", "movie", "series")
    val list = src.filter { it.kind == kinds[tab] && !st.hidden(it.group) }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(14.u)) {
        Tabs(listOf("LIVE TV", "MOVIES", "SERIES"), tab) { tab = it }
        if (recent && src.isNotEmpty()) Button(ts("مسح السجل", "Effacer l'historique", "Clear history"), Modifier.width(360.u)) { st.clearRecent() }
        if (list.isEmpty()) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { T(ts("لا توجد عناصر", "Aucun élément", "Nothing here"), 30, C.Muted) }
        else LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.u)) {
            items(list) { i ->
                FocusBox(Modifier.fillMaxWidth().height(84.u), shape = RoundedCornerShape(18.u), bg = Color(0x99081A3C), focusBg = BlueDark,
                    onLongClick = { st.toggleFav(i) },
                    onClick = { if (i.kind == "live") st.play(i, list) else if (i.xid.isNotBlank() || i.kind == "series") st.openDetail(i) else st.openDetail(i) }) {
                    Row(Modifier.fillMaxSize().padding(horizontal = 16.u), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.u)) {
                        RemoteImage(i.logo, Modifier.size(60.u), fallback = if (i.kind == "live") "📺" else "🎬")
                        Column(Modifier.weight(1f)) {
                            T(i.name, 26, Color.White, FontWeight.Bold, maxLines = 1)
                            T(i.group, 18, C.Muted, maxLines = 1)
                        }
                        if (st.isFav(i)) T("⭐", 28)
                    }
                }
            }
        }
    }
}

// ───────────── تفاصيل فيلم/مسلسل ─────────────
@Composable
private fun DetailView(e: Engine) {
    val st = e.iptv
    val d = st.detail ?: return
    val fr = remember { FocusRequester() }
    LaunchedEffect(d.key) { delay(200); runCatching { fr.requestFocus() } }
    val pos = st.resumePos(d)
    val showPlay = !(d.kind == "series" && st.episodes.isNotEmpty()) && !d.url.startsWith("xtream-series://")
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(14.u)) {
        Row(Modifier.fillMaxWidth().height(330.u), horizontalArrangement = Arrangement.spacedBy(26.u)) {
            RemoteImage(d.logo, Modifier.width(220.u).fillMaxHeight().background(Color(0x33000000), RoundedCornerShape(16.u)), ContentScale.Fit, "🎬")
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.u)) {
                T(d.name, 40, Color.White, FontWeight.Bold, maxLines = 2)
                val meta = listOf(d.year, d.genre, if (d.rating.isNotBlank() && d.rating != "0") "★ ${d.rating}" else "").filter { it.isNotBlank() }.joinToString("   •   ")
                if (meta.isNotBlank()) T(meta, 24, C.GoldSoft, maxLines = 2)
                if (d.plot.isNotBlank()) T(d.plot, 22, C.Muted, maxLines = 5)
                Spacer(Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(16.u)) {
                    if (showPlay) {
                        Button("▶  " + if (pos > 10_000) ts("متابعة ", "Reprendre ", "Resume ") + clock(pos) else ts("تشغيل", "Lire", "Play"), Modifier.width(420.u), fr) { st.play(d) }
                        if (pos > 10_000) Button(ts("من البداية", "Depuis le début", "From start"), Modifier.width(300.u)) { st.play(d, fromStart = true) }
                    }
                    Button(if (st.isFav(d)) "⭐  " + ts("في المفضلة", "En favoris", "Favorited") else "☆  " + ts("للمفضلة", "Ajouter aux favoris", "Add to favorites"), Modifier.width(420.u),
                        if (!showPlay) fr else null) { st.toggleFav(d) }
                }
            }
        }
        if (st.detailLoading) T(s("loading"), 26, C.GoldSoft)
        if (st.episodes.isNotEmpty()) {
            val seasons = st.episodes.map { it.season }.distinct()
            Tabs(seasons.map { ts("الموسم ", "Saison ", "Season ") + it }, seasons.indexOf(st.season).coerceAtLeast(0)) { st.season = seasons[it] }
            LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.u)) {
                items(st.episodes.filter { it.season == st.season }) { ep ->
                    val item = IptvItem("${d.name} S%02dE%02d".format(ep.season, ep.num) + if (ep.title.isNotBlank()) " – ${ep.title}" else "", ep.url,
                        ep.img.ifBlank { d.logo }, d.group, kind = "series", year = d.year, rating = d.rating, plot = ep.plot.ifBlank { d.plot })
                    val p = st.resumePos(item)
                    FocusBox(Modifier.fillMaxWidth().height(80.u), shape = RoundedCornerShape(16.u), bg = Color(0x99081A3C), focusBg = BlueDark, onClick = { st.play(item) }) {
                        Row(Modifier.fillMaxSize().padding(horizontal = 18.u), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.u)) {
                            T("${ep.num}", 30, Blue, FontWeight.Bold, modifier = Modifier.width(60.u))
                            T(ep.title.ifBlank { ts("حلقة ", "Épisode ", "Episode ") + ep.num }, 25, Color.White, modifier = Modifier.weight(1f), maxLines = 1)
                            if (p > 10_000) T("▶ " + clock(p), 22, C.GoldSoft)
                        }
                    }
                }
            }
        }
    }
}

// ───────────── القفل الأبوي ─────────────
@Composable
private fun PinGate(e: Engine) {
    val st = e.iptv
    var v by remember { mutableStateOf("") }
    val fr = remember { FocusRequester() }
    LaunchedEffect(Unit) { delay(200); runCatching { fr.requestFocus() } }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        T("🔒", 90)
        T(ts("أدخل الرمز السري", "Entrez le code PIN", "Enter PIN"), 40, Color.White, FontWeight.Bold)
        Spacer(Modifier.height(16.u))
        TextInput(v, { v = it.filter(Char::isDigit).take(8); if (v == st.pin) { st.sessionOk = true } }, "PIN", Modifier.width(420.u), fr)
    }
}

@Composable
private fun PinDialog(e: Engine) {
    val st = e.iptv
    var v by remember { mutableStateOf("") }
    val mode = st.pinDialog
    val wrong = ts("رمز خاطئ", "PIN incorrect", "Wrong PIN")
    val fr = remember { FocusRequester() }
    LaunchedEffect(Unit) { delay(200); runCatching { fr.requestFocus() } }
    DialogShell(if (mode == "set") ts("تعيين رمز سري", "Définir un PIN", "Set PIN") else ts("أدخل الرمز السري", "Entrez le PIN", "Enter PIN"), { st.pinDialog = "" }, 700) {
        TextInput(v, { v = it.filter(Char::isDigit).take(8) }, "PIN (4–8)", Modifier, fr)
        Spacer(Modifier.height(16.u))
        Button(ts("موافق", "OK", "OK"), Modifier.fillMaxWidth()) {
            if (mode == "set") {
                if (v.length >= 4) { st.changePin(v); st.pinDialog = ""; e.toast(e.t("saved")) } else e.toast("PIN ≥ 4")
            } else if (v == st.pin) { st.adultUnlocked = true; st.pinDialog = "" } else e.toast(wrong)
        }
    }
}

// ───────────── إضافة/تعديل اشتراك ─────────────
@Composable
private fun SubDialog(e: Engine) {
    val st = e.iptv
    val ed = st.editSub
    var type by remember { mutableStateOf(if (ed?.type == "xtream") 1 else 0) }
    var name by remember { mutableStateOf(ed?.name.orEmpty()) }
    var url by remember { mutableStateOf(ed?.url.orEmpty()) }
    var user by remember { mutableStateOf(ed?.user.orEmpty()) }
    var pass by remember { mutableStateOf(ed?.pass.orEmpty()) }
    var epg by remember { mutableStateOf(if (ed?.type == "xtream") "" else ed?.epg.orEmpty()) }
    var err by remember { mutableStateOf("") }
    val fillMsg = ts("أكمل الحقول", "Complétez les champs", "Fill in all fields")
    val httpMsg = ts("الرابط يجب أن يبدأ بـ http", "L'URL doit commencer par http", "URL must start with http")
    val close = { st.addDialog = false; st.editSub = null }
    DialogShell(if (ed != null) ts("تعديل الاشتراك", "Modifier l'abonnement", "Edit subscription") else ts("إضافة اشتراك", "Ajouter un abonnement", "Add subscription"), { close() }, 1000) {
        Tabs(listOf("M3U / M3U8 URL", "Xtream Codes"), type) { type = it }
        Spacer(Modifier.height(12.u))
        LazyColumn(Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(10.u)) {
            item { TextInput(name, { name = it }, ts("اسم الاشتراك", "Nom", "Name")) }
            item { TextInput(url, { url = it }, if (type == 0) "https://…/playlist.m3u8" else "http://server:port") }
            if (type == 1) {
                item { TextInput(user, { user = it }, ts("اسم المستخدم", "Utilisateur", "Username")) }
                item { TextInput(pass, { pass = it }, ts("كلمة المرور", "Mot de passe", "Password")) }
            } else item { TextInput(epg, { epg = it }, ts("رابط EPG / XMLTV (اختياري)", "URL EPG / XMLTV (optionnel)", "EPG / XMLTV URL (optional)")) }
            if (err.isNotEmpty()) item { T(err, 22, Color(0xFFFF8A80), maxLines = 3) }
        }
        Spacer(Modifier.height(12.u))
        Row(horizontalArrangement = Arrangement.spacedBy(16.u)) {
            Button(if (st.busy.isNotEmpty()) "…" else ts("اختبار وحفظ", "Tester et enregistrer", "Test & save"), Modifier.weight(1f)) {
                if (st.busy.isNotEmpty()) return@Button
                val u = url.trim()
                if (u.isBlank() || (type == 1 && (user.isBlank() || pass.isBlank()))) { err = fillMsg; return@Button }
                if (type == 0 && !u.startsWith("http", true)) { err = httpMsg; return@Button }
                err = ""
                val sub = IptvSub(ed?.id.orEmpty(), name.ifBlank { if (type == 1) "Xtream" else "M3U" }, if (type == 1) "xtream" else "m3u", u, user.trim(), pass.trim(), epg.trim())
                st.addSub(sub) { r -> if (r == null) { close(); e.toast(e.t("saved")) } else err = st.errText(r) }
            }
            Button(s("cancel"), Modifier.weight(1f)) { close() }
        }
    }
}

// ───────────── الإعدادات ─────────────
@Composable
private fun OptRow(label: String, value: String, onClick: () -> Unit) {
    FocusBox(Modifier.fillMaxWidth().height(76.u), shape = RoundedCornerShape(18.u), bg = Color(0x99081A3C), focusBg = BlueDark, onClick = onClick) {
        Row(Modifier.fillMaxSize().padding(horizontal = 24.u), verticalAlignment = Alignment.CenterVertically) {
            T(label, 26, Color.White, FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 1)
            T(value, 24, Blue, FontWeight.Bold, maxLines = 1)
        }
    }
}

@Composable
private fun IptvSettings(e: Engine) {
    val st = e.iptv
    val applyMsg = ts("يُطبَّق بعد تحديث القائمة", "Appliqué après actualisation", "Applies after refresh")
    val on = ts("مفعّل", "Activé", "On"); val off = ts("متوقف", "Désactivé", "Off")
    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.u)) {
        item { T(ts("الاشتراكات", "Abonnements", "Subscriptions"), 30, Blue, FontWeight.Bold) }
        items(st.subs) { sub ->
            FocusBox(Modifier.fillMaxWidth().height(100.u), shape = RoundedCornerShape(18.u),
                bg = if (sub.id == st.active?.id) Blue.copy(alpha = 0.3f) else Color(0x99081A3C), focusBg = BlueDark,
                onClick = { st.setActive(sub); st.openSection(IView.Home) }) {
                Row(Modifier.fillMaxSize().padding(horizontal = 22.u), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.u)) {
                    Column(Modifier.weight(1f)) {
                        T((if (sub.id == st.active?.id) "● " else "") + sub.name, 28, Color.White, FontWeight.Bold, maxLines = 1)
                        T(sub.type.uppercase() + "  •  " + (if (sub.updated > 0) ts("آخر تحديث ", "Màj ", "Updated ") + java.text.SimpleDateFormat("MM-dd HH:mm", java.util.Locale.US).format(java.util.Date(sub.updated)) else "—"), 19, C.Muted, maxLines = 1)
                    }
                    SmallBtn("⟳") { st.setActive(sub); st.load(force = true) }
                    if (sub.type != "file") SmallBtn("✎") { st.editSub = sub }
                    SmallBtn("🗑") { st.deleteSub(sub) }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(16.u)) {
                Button("＋ " + ts("إضافة", "Ajouter", "Add"), Modifier.weight(1f)) { st.addDialog = true }
                Button(ts("استيراد ملف من الهاتف", "Importer un fichier", "Import file"), Modifier.weight(1f)) { pickFile(e) }
            }
        }
        item { Spacer(Modifier.height(6.u)); T(ts("التحديث", "Mise à jour", "Refresh"), 30, Blue, FontWeight.Bold) }
        item { OptRow(ts("تحديث القوائم الآن", "Actualiser maintenant", "Refresh now"), "⟳") { st.load(force = true); st.epg = null; st.active?.let { st.loadEpg(it) } } }
        item {
            OptRow(ts("تحديث تلقائي", "Actualisation auto", "Auto refresh"), if (st.autoHours == 0) off else "${st.autoHours} h") {
                st.autoHours = when (st.autoHours) { 0 -> 6; 6 -> 12; 12 -> 24; else -> 0 }; st.setInt("iptv_auto", st.autoHours)
            }
        }
        item { Spacer(Modifier.height(6.u)); T(ts("المشغّل", "Lecteur", "Player"), 30, Blue, FontWeight.Bold) }
        item {
            OptRow(ts("المشغّل", "Lecteur", "Player"), when (st.playerMode) { "exo" -> "Media3 (Exo)"; "vlc" -> "VLC"; else -> ts("تلقائي (Exo ثم VLC)", "Auto (Exo puis VLC)", "Auto (Exo → VLC)") }) {
                st.playerMode = when (st.playerMode) { "auto" -> "exo"; "exo" -> "vlc"; else -> "auto" }; st.setStr("iptv_player", st.playerMode)
            }
        }
        item {
            OptRow(ts("ذاكرة التخزين المؤقت", "Mémoire tampon", "Buffer / cache"), when (st.buffer) { "low" -> ts("منخفضة", "Faible", "Low"); "high" -> ts("عالية", "Élevée", "High"); else -> ts("عادية", "Normale", "Normal") }) {
                st.buffer = when (st.buffer) { "low" -> "normal"; "normal" -> "high"; else -> "low" }; st.setStr("iptv_buffer", st.buffer)
            }
        }
        item {
            OptRow(ts("صيغة بث Xtream", "Format Xtream", "Xtream live format"), if (st.xtFormat == "ts") "MPEG-TS" else "HLS (m3u8)") {
                st.xtFormat = if (st.xtFormat == "ts") "m3u8" else "ts"; st.setStr("iptv_fmt", st.xtFormat); e.toast(applyMsg)
            }
        }
        item { OptRow(ts("تشغيل آخر قناة عند الفتح", "Reprendre la dernière chaîne", "Resume last channel on open"), if (st.resumeLast) on else off) { st.resumeLast = !st.resumeLast; st.setBool("iptv_autolast", st.resumeLast) } }
        item { Spacer(Modifier.height(6.u)); T(ts("الواجهة", "Interface", "Interface"), 30, Blue, FontWeight.Bold) }
        item {
            OptRow(ts("حجم البطاقات", "Taille des cartes", "Card size"), listOf(ts("صغير", "Petit", "Small"), ts("عادي", "Normal", "Normal"), ts("كبير", "Grand", "Large"))[st.cardSize]) {
                st.cardSize = (st.cardSize + 1) % 3; st.setInt("iptv_card", st.cardSize)
            }
        }
        item { OptRow(ts("عرض الشعارات", "Afficher les logos", "Show logos"), if (st.showLogos) on else off) { st.showLogos = !st.showLogos; st.setBool("iptv_logos", st.showLogos) } }
        item { Spacer(Modifier.height(6.u)); T(ts("الرقابة الأبوية", "Contrôle parental", "Parental control"), 30, Blue, FontWeight.Bold) }
        item { OptRow(ts("الرمز السري", "Code PIN", "PIN"), if (st.pin.isBlank()) off else "••••") { st.pinDialog = "set" } }
        if (st.pin.isNotBlank()) {
            item { OptRow(ts("قفل الوحدة بالرمز", "Verrouiller le module", "Lock module with PIN"), if (st.lockModule) on else off) { st.lockModule = !st.lockModule; st.setBool("iptv_lockmod", st.lockModule) } }
            item { OptRow(ts("إلغاء الرمز", "Supprimer le PIN", "Remove PIN"), "✕") { st.changePin(""); st.adultUnlocked = false } }
            item { OptRow(ts("فتح الفئات المحجوبة", "Déverrouiller les catégories", "Unlock hidden groups"), if (st.adultUnlocked) on else "🔒") { if (st.adultUnlocked) st.adultUnlocked = false else st.pinDialog = "unlock" } }
        }
        item { Spacer(Modifier.height(6.u)); T(ts("نسخ احتياطي", "Sauvegarde", "Backup"), 30, Blue, FontWeight.Bold) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(16.u)) {
                Button(ts("حفظ نسخة", "Sauvegarder", "Back up"), Modifier.weight(1f)) { st.backup() }
                Button(ts("استعادة", "Restaurer", "Restore"), Modifier.weight(1f)) { st.restoreFromFile() }
            }
        }
        item { T(st.backupFile().absolutePath, 17, C.Muted, maxLines = 2) }
    }
}

@Composable
private fun SmallBtn(label: String, onClick: () -> Unit) {
    FocusBox(Modifier.size(64.u), shape = RoundedCornerShape(16.u), bg = Color(0x66000000), focusBg = Blue, onClick = onClick) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { T(label, 28) }
    }
}

// ═════════════════════════ المشغّل بملء الشاشة ═════════════════════════
private fun activityOf(c: android.content.Context): android.app.Activity? {
    var x = c
    while (x is android.content.ContextWrapper) { if (x is android.app.Activity) return x; x = x.baseContext }
    return null
}

@Composable
fun IptvPlayerOverlay(e: Engine) {
    val st = e.iptv
    val item = st.playing ?: return
    val ctx = LocalContext.current
    val root = remember { FocusRequester() }
    val playReq = remember { FocusRequester() }
    var touch by remember { mutableStateOf(0) }
    var bright by remember { mutableStateOf(-1f) }
    val live = item.kind == "live"
    val offLbl = ts("إيقاف", "Désactivé", "Off")
    val autoLbl = ts("تلقائي", "Auto", "Auto")

    LaunchedEffect(item.key) { while (true) { st.poll(); delay(1000) } }
    LaunchedEffect(st.overlay, st.status) {
        if (st.overlay == IOverlay.None && st.status != "failed") { delay(80); runCatching { root.requestFocus() } }
        if (st.overlay == IOverlay.Controls) { delay(100); runCatching { playReq.requestFocus() } }
    }
    LaunchedEffect(st.overlay, touch) { if (st.overlay == IOverlay.Controls) { delay(10_000); if (st.overlay == IOverlay.Controls) st.overlay = IOverlay.None } }
    DisposableEffect(Unit) {
        onDispose { activityOf(ctx)?.window?.let { w -> val a = w.attributes; a.screenBrightness = -1f; w.attributes = a } }
    }
    fun setBright(v: Float) {
        bright = v.coerceIn(0.05f, 1f)
        activityOf(ctx)?.window?.let { w -> val a = w.attributes; a.screenBrightness = bright; w.attributes = a }
    }

    Box(
        Modifier.fillMaxSize().background(Color.Black)
            .onPreviewKeyEvent { ev ->
                touch++
                if (st.overlay != IOverlay.None) return@onPreviewKeyEvent false
                val down = ev.type == KeyEventType.KeyDown
                when (ev.key) {
                    Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> { if (down) st.overlay = IOverlay.Controls; true }
                    Key.DirectionUp, Key.ChannelUp, Key.MediaNext -> { if (down) { if (live) st.zap(1) else st.overlay = IOverlay.Controls }; true }
                    Key.DirectionDown, Key.ChannelDown, Key.MediaPrevious -> { if (down) { if (live) st.zap(-1) else st.overlay = IOverlay.Controls }; true }
                    Key.DirectionLeft, Key.MediaRewind -> { if (down) { if (live) st.overlay = IOverlay.Channels else st.seekBy(-10_000) }; true }
                    Key.DirectionRight, Key.MediaFastForward -> { if (down) { if (live) st.overlay = IOverlay.Controls else st.seekBy(10_000) }; true }
                    Key.MediaPlayPause, Key.MediaPlay, Key.MediaPause -> { if (down) st.togglePause(); true }
                    Key.Menu -> { if (down) st.overlay = IOverlay.Controls; true }
                    else -> false
                }
            }
            .focusRequesterCompat(root).focusable()
    ) {
        if (st.useVlc) {
            DisposableEffect(item.key) { onDispose { st.vlc.detach() } }
            AndroidView(factory = { c -> org.videolan.libvlc.util.VLCVideoLayout(c).also { l -> l.keepScreenOn = true; st.vlc.attach(l) } }, modifier = Modifier.fillMaxSize())
        } else AndroidView(
            factory = { c -> PlayerView(c).apply { useController = false; isFocusable = false; resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT; keepScreenOn = true } },
            update = { v -> if (v.player !== st.exo) v.player = st.exo }, modifier = Modifier.fillMaxSize()
        )

        // حالة التحميل / إعادة الاتصال / الفشل
        val loading = st.status == "loading" || (st.useVlc && !st.vlcReady && st.status.isEmpty())
        if (st.status.startsWith("retry")) Box(Modifier.align(Alignment.Center).background(Color(0xCC000000), RoundedCornerShape(24.u)).padding(30.u)) {
            T(ts("انقطع البث — إعادة الاتصال ", "Flux interrompu — reconnexion ", "Stream lost — reconnecting ") + st.status.substringAfter(':') + "/4", 32, Color.White)
        } else if (st.status == "failed") Column(Modifier.align(Alignment.Center).background(Color(0xDD000000), RoundedCornerShape(24.u)).padding(36.u), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.u)) {
            T("⚠", 60, Color(0xFFFFB74D))
            T(ts("تعذّر تشغيل هذا البث", "Lecture impossible", "Could not play this stream"), 34, Color.White, FontWeight.Bold)
            val rf = remember { FocusRequester() }
            LaunchedEffect(Unit) { delay(150); runCatching { rf.requestFocus() } }
            Row(horizontalArrangement = Arrangement.spacedBy(16.u)) {
                Button(ts("إعادة المحاولة", "Réessayer", "Retry"), Modifier.width(320.u), rf) { st.retryNow() }
                Button(ts("رجوع", "Retour", "Back"), Modifier.width(240.u)) { st.stopPlayback() }
            }
        } else if (loading) Box(Modifier.align(Alignment.Center)) { T(s("loading"), 40, Blue, FontWeight.Bold) }

        // شريط معلومات القناة عند التبديل
        if (st.overlay == IOverlay.None && e.nowMs - st.bannerAt < 5000) InfoBanner(e, item, Modifier.align(Alignment.BottomCenter))

        when (st.overlay) {
            IOverlay.Controls -> ControlsBar(e, item, live, playReq, bright, { v -> setBright(v) }, Modifier.align(Alignment.BottomCenter))
            IOverlay.Channels -> SidePanel(ts("القنوات", "Chaînes", "Channels"), Modifier.align(Alignment.CenterStart)) {
                val q = st.queue
                val start = q.indexOfFirst { it.key == item.key }.coerceAtLeast(0)
                val lz = androidx.compose.foundation.lazy.rememberLazyListState(maxOf(0, start - 2))
                LazyColumn(Modifier.fillMaxSize(), state = lz, verticalArrangement = Arrangement.spacedBy(8.u)) {
                    items(q.size) { idx ->
                        val c = q[idx]
                        if (!st.hidden(c.group)) {
                            val rq = remember { FocusRequester() }
                            if (idx == start) LaunchedEffect(Unit) { delay(150); runCatching { rq.requestFocus() } }
                            FocusBox(Modifier.fillMaxWidth().height(76.u), shape = RoundedCornerShape(14.u), bg = if (idx == start) Blue.copy(alpha = 0.4f) else Color(0x99081A3C), focusBg = Blue,
                                requester = if (idx == start) rq else null, onClick = { st.play(c, q) }) {
                                Row(Modifier.fillMaxSize().padding(horizontal = 12.u), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.u)) {
                                    RemoteImage(c.logo, Modifier.size(52.u), fallback = "📺")
                                    Column(Modifier.weight(1f)) {
                                        T(c.name, 22, Color.White, FontWeight.Bold, maxLines = 1)
                                        st.now(c)?.let { T(it.title, 16, C.GoldSoft, maxLines = 1) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            IOverlay.Audio -> TrackPanel(ts("الصوت", "Audio", "Audio"), { st.audioOpts() }, Modifier.align(Alignment.CenterEnd))
            IOverlay.Subs -> TrackPanel(ts("الترجمة", "Sous-titres", "Subtitles"), { st.subOpts(offLbl) }, Modifier.align(Alignment.CenterEnd))
            IOverlay.Quality -> TrackPanel(ts("الجودة", "Qualité", "Quality"), { st.qualityOpts(autoLbl) }, Modifier.align(Alignment.CenterEnd),
                if (st.useVlc) ts("الجودة تلقائية في مشغّل VLC", "Qualité automatique avec VLC", "Quality is automatic in VLC") else null)
            else -> {}
        }
    }
}

@Composable
private fun InfoBanner(e: Engine, i: IptvItem, modifier: Modifier) {
    val st = e.iptv
    val now = st.now(i); val nxt = st.next(i)
    Row(modifier.fillMaxWidth().padding(40.u).background(Color(0xDD050B1C), RoundedCornerShape(26.u)).padding(22.u), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(22.u)) {
        RemoteImage(i.logo, Modifier.size(84.u), fallback = "📺")
        Column(Modifier.weight(1f)) {
            T(i.name, 38, Color.White, FontWeight.Bold, maxLines = 1)
            if (now != null) T("${hm(now.start)}–${hm(now.end)}  ${now.title}", 24, C.GoldSoft, maxLines = 1)
            if (nxt != null) T(ts("التالي ", "Ensuite ", "Next ") + "${hm(nxt.start)}  ${nxt.title}", 20, C.Muted, maxLines = 1)
        }
        T("OK ⏵ " + ts("القائمة", "Menu", "Menu") + "   ▲▼ " + ts("تبديل", "Zapping", "Zap"), 18, Blue)
    }
}

@Composable
private fun PBtn(label: String, req: FocusRequester? = null, active: Boolean = false, onClick: () -> Unit) {
    FocusBox(Modifier.height(70.u).widthIn(min = 76.u), shape = RoundedCornerShape(18.u), bg = if (active) Blue.copy(alpha = 0.6f) else Color(0x99081A3C), focusBg = Blue, requester = req, onClick = onClick) {
        Box(Modifier.padding(horizontal = 16.u).height(70.u), contentAlignment = Alignment.Center) { T(label, 26, Color.White, FontWeight.Bold, maxLines = 1) }
    }
}

@Composable
private fun ControlsBar(e: Engine, i: IptvItem, live: Boolean, playReq: FocusRequester, bright: Float, setBright: (Float) -> Unit, modifier: Modifier) {
    val st = e.iptv
    Column(modifier.fillMaxWidth().background(Color(0xE6050B1C)).padding(horizontal = 40.u, vertical = 24.u), verticalArrangement = Arrangement.spacedBy(12.u)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.u)) {
            RemoteImage(i.logo, Modifier.size(56.u), fallback = if (live) "📺" else "🎬")
            Column(Modifier.weight(1f)) {
                T(i.name, 30, Color.White, FontWeight.Bold, maxLines = 1)
                st.now(i)?.let { T(it.title, 20, C.GoldSoft, maxLines = 1) }
            }
            T(if (st.useVlc) "VLC" else "Media3", 18, C.Muted)
        }
        if (!live && st.durMs > 0) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.u)) {
            T(clock(st.posMs), 22, Color.White)
            Box(Modifier.weight(1f).height(8.u).background(Color(0x44FFFFFF), RoundedCornerShape(4.u))) {
                Box(Modifier.fillMaxWidth((st.posMs.toFloat() / st.durMs).coerceIn(0f, 1f)).fillMaxHeight().background(Blue, RoundedCornerShape(4.u)))
            }
            T(clock(st.durMs), 22, Color.White)
        }
        androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(10.u)) {
            if (live) item { PBtn("⏮") { st.zap(-1) } } else item { PBtn("⏪ 10") { st.seekBy(-10_000) } }
            item { PBtn(if (st.isPaused) "▶" else "⏸", playReq) { st.togglePause() } }
            if (live) item { PBtn("⏭") { st.zap(1) } } else item { PBtn("10 ⏩") { st.seekBy(10_000) } }
            item { PBtn("🔉") { st.changeVolume(st.volume - 0.1f) } }
            item { T("${(st.volume * 100).toInt()}%", 22, Color.White, modifier = Modifier.padding(top = 18.u)) }
            item { PBtn("🔊") { st.changeVolume(st.volume + 0.1f) } }
            item { PBtn("☀−") { setBright((if (bright < 0) 0.7f else bright) - 0.1f) } }
            item { PBtn("☀+") { setBright((if (bright < 0) 0.7f else bright) + 0.1f) } }
            item { PBtn("🎧") { st.overlay = IOverlay.Audio } }
            item { PBtn("💬") { st.overlay = IOverlay.Subs } }
            item { PBtn("⚙") { st.overlay = IOverlay.Quality } }
            if (live) item { PBtn("📋") { st.overlay = IOverlay.Channels } }
            item { PBtn(if (st.isFav(i)) "⭐" else "☆", null, st.isFav(i)) { st.toggleFav(i) } }
            item { PBtn("✕") { st.stopPlayback() } }
        }
    }
}

@Composable
private fun SidePanel(title: String, modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.width(560.u).fillMaxHeight().background(Color(0xEE050B1C)).padding(24.u)) {
        T(title, 34, Blue, FontWeight.Bold)
        Spacer(Modifier.height(14.u))
        Column(Modifier.weight(1f)) { content() }
    }
}

@Composable
private fun TrackPanel(title: String, provider: () -> List<TrackOpt>, modifier: Modifier, note: String? = null) {
    var tick by remember { mutableStateOf(0) }
    val opts = remember(tick) { provider() }
    SidePanel(title, modifier) {
        if (note != null) T(note, 20, C.Muted, maxLines = 2)
        if (opts.isEmpty()) T(ts("غير متاح لهذا البث", "Indisponible pour ce flux", "Not available for this stream"), 24, C.Muted, maxLines = 2)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.u)) {
            items(opts.size) { idx ->
                val o = opts[idx]
                val rq = remember { FocusRequester() }
                if (idx == maxOf(0, opts.indexOfFirst { it.selected })) LaunchedEffect(Unit) { delay(150); runCatching { rq.requestFocus() } }
                FocusBox(Modifier.fillMaxWidth().height(70.u), shape = RoundedCornerShape(14.u), bg = if (o.selected) Blue.copy(alpha = 0.45f) else Color(0x99081A3C), focusBg = Blue,
                    requester = rq, onClick = { o.pick(); tick++ }) {
                    Row(Modifier.fillMaxSize().padding(horizontal = 16.u), verticalAlignment = Alignment.CenterVertically) {
                        T(o.label, 24, Color.White, FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 1)
                        if (o.selected) T("✓", 28, Color.White)
                    }
                }
            }
        }
    }
}
