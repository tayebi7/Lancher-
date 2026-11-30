package com.tayebi.islamiclauncher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import com.tayebi.islamiclauncher.*
import com.tayebi.islamiclauncher.data.Arabic
import com.tayebi.islamiclauncher.data.ShBook
import kotlinx.coroutines.delay

private val Navy = Color(0xFF0A1B3D)
private val GoldC = Color(0xFFD4AF37)

@Composable
private fun tl(ar: String, fr: String, en: String): String = when (LocalLang.current) { "ar" -> ar; "fr" -> fr; else -> en }

private class Sec(val key: String, val icon: String, val ar: String, val fr: String, val en: String)
private val SECTIONS = listOf(
    Sec("quran", "📖", "القرآن الكريم وعلومه", "Coran et sciences coraniques", "Quran & its sciences"),
    Sec("tafsir", "📚", "كتب التفسير", "Exégèse (tafsir)", "Tafsir"),
    Sec("hadith", "📜", "كتب الحديث الشريف", "Hadith", "Hadith"),
    Sec("sharh", "🖋", "شروح الحديث", "Commentaires de hadith", "Hadith commentaries"),
    Sec("aqeeda", "🕋", "كتب العقيدة", "Croyance ('aqida)", "Creed ('aqeedah)"),
    Sec("fiqh", "⚖", "الفقه والمذاهب الأربعة", "Fiqh et quatre écoles", "Fiqh & four schools"),
    Sec("sira", "🌙", "السيرة النبوية", "Sîra", "Prophetic biography"),
    Sec("tarikh", "🏛", "التاريخ والتراجم", "Histoire et biographies", "History & biographies"),
    Sec("lugha", "✍", "اللغة والنحو والصرف", "Langue et grammaire", "Arabic language & grammar"),
    Sec("adab", "🪶", "الأدب والشعر", "Littérature et poésie", "Literature & poetry"),
    Sec("dawa", "🕌", "الدعوة الإسلامية", "Da'wa", "Islamic da'wah"),
    Sec("fatawa", "❓", "الفتاوى والبحوث", "Fatwas et recherches", "Fatwas & research"),
    Sec("other", "🗂", "متنوعة وعلماء متأخرون", "Divers et savants tardifs", "Misc. & later scholars")
)

private fun fileSize(mb: Double) = if (mb < 1) "%.0f KB".format(mb * 1024) else "%.1f MB".format(mb)

@Composable
fun LibraryScreen(e: Engine) {
    val sh = e.sh
    val lang = LocalLang.current
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(Modifier.fillMaxSize()) {
            when (sh.view) {
                LView.Reader -> ReaderView(e)
                else -> Column(Modifier.fillMaxSize().padding(start = 40.u, end = 36.u, top = 64.u, bottom = 56.u)) {
                    LibHeader(e)
                    Spacer(Modifier.height(10.u))
                    when (sh.view) {
                        LView.Home -> LibHome(e)
                        LView.List -> BookList(e)
                        LView.Mine -> MineView(e)
                        else -> {}
                    }
                }
            }
            if (sh.downloading != null || sh.opening) Box(Modifier.fillMaxSize().background(Color(0xCC000000)), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.u)) {
                    T(sh.downloading?.title ?: tl("جارٍ التحضير…", "Préparation…", "Preparing…"), 36, Color.White, FontWeight.Bold, maxLines = 2, align = TextAlign.Center)
                    if (sh.downloading != null) {
                        T(tl("جارٍ التنزيل ", "Téléchargement ", "Downloading ") + sh.progress + "%", 30, GoldC)
                        Box(Modifier.width(600.u).height(12.u).background(Color(0x44FFFFFF), RoundedCornerShape(6.u))) {
                            Box(Modifier.fillMaxWidth(sh.progress / 100f).fillMaxHeight().background(GoldC, RoundedCornerShape(6.u)))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LibHeader(e: Engine) {
    val sh = e.sh
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column {
            T("المكتبة الشاملة", 54, GoldC, FontWeight.Bold, font = Fonts.Thuluth)
            T("Al-Maktaba Al-Shamela  •  " + sh.catalog.size + " " + tl("كتاب", "livres", "books"), 22, C.Muted)
        }
    }
}

// ───────────── الرئيسية ─────────────
@Composable
private fun LibHome(e: Engine) {
    val sh = e.sh
    val fr = remember { FocusRequester() }
    LaunchedEffect(sh.catalog.size) { delay(200); runCatching { fr.requestFocus() } }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.u)) {
        TextInput(sh.query, { sh.query = it; if (it.isNotBlank()) { sh.section = ""; sh.author = ""; sh.view = LView.List } },
            "🔍  " + tl("ابحث باسم الكتاب أو المؤلف أو الموضوع…", "Titre, auteur ou sujet…", "Search title, author or subject…"), Modifier.fillMaxWidth(), fr)
        if (sh.catalog.isEmpty()) {
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) { T(tl("جارٍ تحميل الفهرس…", "Chargement du catalogue…", "Loading catalogue…"), 32, C.Muted) }
        } else {
            val counts = remember(sh.catalog) { sh.catalog.groupingBy { it.cat }.eachCount() }
            LazyVerticalGrid(GridCells.Fixed(4), Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.u), verticalArrangement = Arrangement.spacedBy(14.u)) {
                items(SECTIONS) { sec ->
                    FocusBox(Modifier.fillMaxWidth().height(138.u), shape = RoundedCornerShape(20.u), bg = Color(0xCC0F2B5E), focusBg = Color(0xFF1B4A9A), onClick = { sh.section = sec.key; sh.author = ""; sh.query = ""; sh.view = LView.List }) {
                        Column(Modifier.fillMaxSize().padding(8.u), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            T(sec.icon, 40)
                            T(when (LocalLang.current) { "ar" -> sec.ar; "fr" -> sec.fr; else -> sec.en }, 22, Color.White, FontWeight.Bold, align = TextAlign.Center, maxLines = 2)
                            T("${counts[sec.key] ?: 0}", 20, GoldC)
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.u)) {
            Button("⭐ " + tl("مكتبتي", "Ma bibliothèque", "My library"), Modifier.weight(1f)) { sh.view = LView.Mine }
            Button("📖 " + s("quran"), Modifier.weight(1f)) { e.go(Screen.Quran) }
            Button("📜 " + s("hadith"), Modifier.weight(1f)) { e.go(Screen.Hadith) }
            Button("📿 " + s("adhkar"), Modifier.weight(1f)) { e.go(Screen.Adhkar) }
            Button("⟳ " + tl("تحديث الفهرس", "Actualiser", "Update"), Modifier.weight(1f)) { sh.updateCatalog() }
        }
    }
}

// ───────────── قائمة الكتب والبحث ─────────────
@Composable
private fun BookList(e: Engine) {
    val sh = e.sh
    val lang = LocalLang.current
    var authorDlg by remember { mutableStateOf(false) }
    var secDlg by remember { mutableStateOf(false) }
    var infoFor by remember { mutableStateOf<ShBook?>(null) }
    val q = remember(sh.query) { Arabic.norm(sh.query.trim()) }
    val base = remember(sh.catalog, sh.section, q) {
        sh.catalog.filter { (sh.section.isEmpty() || it.cat == sh.section) && (q.isEmpty() || q.split(' ').filter { w -> w.isNotEmpty() }.all { w -> it.key.contains(w) }) }
    }
    val list = remember(base, sh.author) { if (sh.author.isEmpty()) base else base.filter { it.author == sh.author } }
    val secName = SECTIONS.firstOrNull { it.key == sh.section }?.let { when (lang) { "ar" -> it.ar; "fr" -> it.fr; else -> it.en } } ?: tl("كل الأقسام", "Toutes", "All sections")
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.u)) {
        TextInput(sh.query, { sh.query = it }, "🔍  " + tl("بحث فوري…", "Recherche…", "Instant search…"), Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(12.u), verticalAlignment = Alignment.CenterVertically) {
            Button("📂 " + secName, Modifier.weight(1f)) { secDlg = true }
            Button("👤 " + (sh.author.ifBlank { tl("كل المؤلفين", "Tous les auteurs", "All authors") }), Modifier.weight(1f)) { authorDlg = true }
            Button(if (sh.fullText) "✔ " + tl("بحث في المحتوى", "Plein texte", "Full-text") else "☐ " + tl("بحث في المحتوى", "Plein texte", "Full-text"), Modifier.weight(1f)) { sh.fullText = !sh.fullText; sh.ftResults = emptyList() }
            T("${list.size}", 28, GoldC, FontWeight.Bold)
        }
        if (sh.fullText) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.u), verticalAlignment = Alignment.CenterVertically) {
                Button("🔎 " + tl("ابحث في الكتب المحمّلة", "Chercher dans les livres téléchargés", "Search downloaded books"), Modifier.width(560.u)) { sh.searchFull() }
                T(tl("يبحث داخل نصوص الكتب المحمّلة (${sh.downloadedBooks().size}) فقط", "Dans les ${sh.downloadedBooks().size} livres téléchargés uniquement", "Only in the ${sh.downloadedBooks().size} downloaded books"), 20, C.Muted, maxLines = 2, modifier = Modifier.weight(1f))
            }
            if (sh.ftBusy) T("…", 30, GoldC)
            LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.u)) {
                items(sh.ftResults) { r ->
                    FocusBox(Modifier.fillMaxWidth().heightIn(min = 90.u), shape = RoundedCornerShape(16.u), bg = Color(0xAA0F2B5E), focusBg = Color(0xFF1B4A9A), onClick = { sh.open(r.first, null, sh.query) }) {
                        Column(Modifier.fillMaxWidth().padding(14.u)) {
                            T(r.first.title + "  —  " + r.first.author, 22, GoldC, FontWeight.Bold, maxLines = 1)
                            T(r.third, 22, Color.White, maxLines = 2)
                        }
                    }
                }
            }
        } else if (list.isEmpty()) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { T(tl("لا نتائج", "Aucun résultat", "No results"), 32, C.Muted) }
        else {
            val shown = list.take(400)
            LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.u)) {
                items(shown) { b -> BookRow(e, b) { infoFor = b } }
                if (list.size > shown.size) item { T(tl("اكتب في البحث لتضييق النتائج (${list.size})", "Affinez la recherche (${list.size})", "Refine search (${list.size})"), 22, C.Muted) }
            }
        }
    }
    if (secDlg) ChoiceDialog(tl("القسم", "Section", "Section"),
        listOf("" to tl("كل الأقسام", "Toutes", "All sections")) + SECTIONS.map { it.key to when (lang) { "ar" -> it.ar; "fr" -> it.fr; else -> it.en } },
        sh.section, { sh.section = it; sh.author = ""; secDlg = false }, { secDlg = false })
    if (authorDlg) {
        val authors = remember(base) { base.groupingBy { it.author }.eachCount().filterKeys { it.isNotBlank() }.entries.sortedByDescending { it.value }.take(150) }
        ChoiceDialog(tl("المؤلف", "Auteur", "Author"), listOf("" to tl("كل المؤلفين", "Tous", "All")) + authors.map { it.key to "${it.key}  (${it.value})" },
            sh.author, { sh.author = it; authorDlg = false }, { authorDlg = false })
    }
    infoFor?.let { b -> BookInfoDialog(e, b) { infoFor = null } }
}

@Composable
private fun BookRow(e: Engine, b: ShBook, onInfo: () -> Unit) {
    val sh = e.sh
    val done = sh.isDownloaded(b)
    FocusBox(Modifier.fillMaxWidth().height(86.u), shape = RoundedCornerShape(16.u), bg = Color(0xAA0F2B5E), focusBg = Color(0xFF1B4A9A),
        onLongClick = onInfo, onClick = { sh.open(b) }) {
        Row(Modifier.fillMaxSize().padding(horizontal = 18.u), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.u)) {
            T(if (done) "✅" else "☁", 30)
            Column(Modifier.weight(1f)) {
                T(b.title, 27, Color.White, FontWeight.Bold, maxLines = 1)
                T(b.author + (if (b.death > 0) "  (ت ${b.death}هـ)" else ""), 19, C.Muted, maxLines = 1)
            }
            T(fileSize(b.mb), 20, GoldC)
            if (sh.isFav(b)) T("⭐", 28)
        }
    }
}

@Composable
private fun BookInfoDialog(e: Engine, b: ShBook, onClose: () -> Unit) {
    val sh = e.sh
    val done = sh.isDownloaded(b)
    DialogShell(b.title, onClose, 900) {
        T(tl("المؤلف: ", "Auteur : ", "Author: ") + b.author, 26, Color.White, maxLines = 2)
        if (b.death > 0) T(tl("الوفاة: ", "Décès : ", "Died: ") + b.death + " هـ", 24, C.Muted)
        T(tl("القسم: ", "Section : ", "Section: ") + (SECTIONS.firstOrNull { it.key == b.cat }?.ar ?: b.cat), 24, C.Muted)
        T(tl("الحجم: ", "Taille : ", "Size: ") + fileSize(b.mb) + " — " + (if (done) tl("محمّل للقراءة دون إنترنت", "Téléchargé (hors ligne)", "Downloaded (offline)") else tl("غير محمّل", "Non téléchargé", "Not downloaded")), 24, C.Muted, maxLines = 2)
        T(tl("المصدر: مدوّنة OpenITI المفتوحة", "Source : corpus ouvert OpenITI", "Source: OpenITI open corpus"), 20, C.Muted)
        Spacer(Modifier.height(14.u))
        Row(horizontalArrangement = Arrangement.spacedBy(12.u)) {
            Button("📖 " + tl("قراءة", "Lire", "Read"), Modifier.weight(1f)) { onClose(); sh.open(b) }
            Button(if (sh.isFav(b)) "⭐" else "☆", Modifier.width(120.u)) { sh.toggleFav(b) }
            if (done) Button("🗑", Modifier.width(120.u)) { sh.delete(b); onClose() }
        }
    }
}

// ───────────── مكتبتي ─────────────
@Composable
private fun MineView(e: Engine) {
    val sh = e.sh
    val tabs = listOf("⭐ " + tl("المفضلة", "Favoris", "Favorites"), "🕘 " + tl("السجل", "Historique", "History"), "🔖 " + tl("علامات", "Signets", "Bookmarks"),
        "📝 " + tl("ملاحظات", "Notes", "Notes"), "❝ " + tl("اقتباسات", "Citations", "Quotes"), "⬇ " + tl("محمّلة", "Téléchargés", "Downloaded"))
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.u)) {
        Tabs(tabs, sh.mineTab) { sh.mineTab = it }
        when (sh.mineTab) {
            0, 1, 5 -> {
                val ids = when (sh.mineTab) { 0 -> sh.favs.mapNotNull { sh.byId(it) }; 1 -> sh.history.mapNotNull { sh.byId(it) }; else -> sh.downloadedBooks() }
                if (ids.isEmpty()) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { T(tl("لا شيء هنا بعد", "Rien ici", "Nothing here yet"), 30, C.Muted) }
                else LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.u)) { items(ids) { b -> BookRow(e, b) { sh.toggleFav(b) } } }
                if (sh.mineTab == 5) T(tl("الحجم على القرص: ", "Espace utilisé : ", "Disk: ") + fileSize(ids.sumOf { sh.diskSize(it) } / 1_000_000.0), 20, C.Muted)
            }
            else -> {
                val kind = when (sh.mineTab) { 2 -> "mark"; 3 -> "note"; else -> "quote" }
                val l = sh.marks.filter { it.kind == kind }.reversed()
                if (l.isEmpty()) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { T(tl("لا شيء هنا بعد", "Rien ici", "Nothing here yet"), 30, C.Muted) }
                else LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.u)) {
                    items(l) { m ->
                        val b = sh.byId(m.book)
                        FocusBox(Modifier.fillMaxWidth().heightIn(min = 90.u), shape = RoundedCornerShape(16.u), bg = Color(0xAA0F2B5E), focusBg = Color(0xFF1B4A9A),
                            onLongClick = { sh.removeMark(m) }, onClick = { if (b != null) sh.open(b, m.page) }) {
                            Column(Modifier.fillMaxWidth().padding(14.u)) {
                                T((b?.title ?: m.book) + " — " + tl("صفحة ", "page ", "page ") + (m.page + 1), 20, GoldC, FontWeight.Bold, maxLines = 1)
                                if (m.text.isNotBlank()) T(m.text, 22, Color.White, maxLines = 3)
                            }
                        }
                    }
                }
                T(tl("اضغط مطولاً لحذف العنصر", "Appui long pour supprimer", "Long-press to delete"), 18, C.Muted)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.u)) {
            Button(tl("نسخة احتياطية", "Sauvegarde", "Backup"), Modifier.weight(1f)) { sh.backup() }
            Button(tl("استعادة", "Restaurer", "Restore"), Modifier.weight(1f)) { sh.restore() }
        }
    }
}

// ───────────── القارئ ─────────────
@Composable
private fun ReaderView(e: Engine) {
    val sh = e.sh
    val b = sh.book ?: return
    val c = sh.content ?: return
    val page = c.pages.getOrNull(sh.pageIdx) ?: return
    val bg = if (sh.night) Color(0xFF0A1226) else Color(0xFFF7F0DC)
    val fg = if (sh.night) Color(0xFFF2EBD3) else Color(0xFF1B1B1B)
    val font = Fonts.all[sh.fontIdx.coerceIn(0, Fonts.all.size - 1)]
    val ls = rememberLazyListState()
    LaunchedEffect(sh.pageIdx, b.id) { ls.scrollToItem(0) }
    val markedHere = sh.marks.any { it.book == b.id && it.page == sh.pageIdx && it.kind == "mark" }
    Column(Modifier.fillMaxSize().background(bg).padding(top = 52.u, bottom = 40.u)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 40.u), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.u)) {
            Column(Modifier.weight(1f)) {
                T(b.title, 30, if (sh.night) GoldC else Color(0xFF6B4A00), FontWeight.Bold, maxLines = 1)
                T(b.author + "   •   " + sh.pageLabel(sh.pageIdx) + "   (${sh.pageIdx + 1}/${c.pages.size})", 20, if (sh.night) C.Muted else Color(0xFF555555), maxLines = 1)
            }
            RBtn("☰") { sh.dialog = "toc" }
            RBtn("🔍") { sh.dialog = "find" }
            RBtn(if (markedHere) "🔖" else "🏷") { if (markedHere) sh.marks.firstOrNull { it.book == b.id && it.page == sh.pageIdx && it.kind == "mark" }?.let { sh.removeMark(it) } else sh.addMark("mark", "") }
            RBtn("📝") { sh.dialog = "note" }
            RBtn("Aa") { sh.dialog = "font" }
            RBtn("ℹ") { sh.dialog = "info" }
            RBtn("✕") { sh.closeBook() }
        }
        Spacer(Modifier.height(8.u))
        LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 60.u), state = ls, verticalArrangement = Arrangement.spacedBy(10.u)) {
            items(page.paras) { p ->
                FocusBox(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.u), bg = Color.Transparent, focusBg = if (sh.night) Color(0x331B4A9A) else Color(0x33C79A50), focusScale = 1f,
                    onClick = { sh.selPara = p.text; sh.dialog = "para" }) {
                    ParaText(p.text, p.heading, fg, sh.fontSize, font)
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 40.u, vertical = 6.u), horizontalArrangement = Arrangement.spacedBy(12.u), verticalAlignment = Alignment.CenterVertically) {
            Button("▶ " + tl("السابق", "Précédent", "Previous"), Modifier.weight(1f)) { sh.goPage(sh.pageIdx - 1) }
            Button("# " + tl("انتقال", "Aller à", "Go to"), Modifier.weight(0.7f)) { sh.dialog = "goto" }
            Button(tl("التالي", "Suivant", "Next") + " ◀", Modifier.weight(1f)) { sh.goPage(sh.pageIdx + 1) }
        }
    }
    when (sh.dialog) {
        "toc" -> DialogShell(tl("فهرس الكتاب", "Table des matières", "Contents"), { sh.dialog = "" }, 1000) {
            if (c.toc.isEmpty()) T(tl("لا يوجد فهرس لهذا الكتاب", "Pas de table des matières", "No contents available"), 24, C.Muted)
            LazyColumn(Modifier.heightIn(max = 700.u), verticalArrangement = Arrangement.spacedBy(6.u)) {
                items(c.toc) { t ->
                    FocusBox(Modifier.fillMaxWidth().heightIn(min = 60.u), shape = RoundedCornerShape(12.u), onClick = { sh.goPage(t.page); sh.dialog = "" }) {
                        Row(Modifier.fillMaxWidth().padding(start = (14 + (t.level - 1) * 28).u, end = 14.u, top = 8.u, bottom = 8.u)) {
                            T(t.title, 22, Color.White, modifier = Modifier.weight(1f), maxLines = 2)
                            T(sh.pageLabel(t.page), 18, GoldC)
                        }
                    }
                }
            }
        }
        "goto" -> {
            var v by remember { mutableStateOf("") }
            DialogShell(tl("الانتقال إلى صفحة", "Aller à la page", "Go to page"), { sh.dialog = "" }, 700) {
                TextInput(v, { v = it.filter(Char::isDigit).take(6) }, tl("رقم الصفحة", "Numéro de page", "Page number"))
                Spacer(Modifier.height(12.u))
                Button(tl("انتقال", "OK", "Go"), Modifier.fillMaxWidth()) {
                    val n = v.toIntOrNull()
                    if (n != null) { val i = c.pages.indexOfFirst { it.num == n }; sh.goPage(if (i >= 0) i else n - 1); sh.dialog = "" }
                }
            }
        }
        "find" -> DialogShell(tl("بحث في الكتاب", "Chercher dans le livre", "Search in book"), { sh.dialog = "" }, 1000) {
            TextInput(sh.findQuery, { sh.findQuery = it; sh.findInBook() }, "🔍")
            Spacer(Modifier.height(8.u))
            T("${sh.findResults.size}", 20, GoldC)
            LazyColumn(Modifier.heightIn(max = 620.u), verticalArrangement = Arrangement.spacedBy(6.u)) {
                items(sh.findResults) { r ->
                    FocusBox(Modifier.fillMaxWidth().heightIn(min = 64.u), shape = RoundedCornerShape(12.u), onClick = { sh.goPage(r.first); sh.dialog = "" }) {
                        Column(Modifier.fillMaxWidth().padding(12.u)) {
                            T(sh.pageLabel(r.first), 18, GoldC)
                            T(r.second, 21, Color.White, maxLines = 2)
                        }
                    }
                }
            }
        }
        "info" -> BookInfoDialog(e, b) { sh.dialog = "" }
        "note" -> {
            var v by remember { mutableStateOf("") }
            DialogShell(tl("ملاحظة على هذه الصفحة", "Note sur cette page", "Note on this page"), { sh.dialog = "" }, 900) {
                TextInput(v, { v = it }, tl("اكتب ملاحظتك…", "Votre note…", "Write your note…"))
                Spacer(Modifier.height(12.u))
                Button(s("save"), Modifier.fillMaxWidth()) { if (v.isNotBlank()) { sh.addMark("note", v.trim()); sh.dialog = "" } }
            }
        }
        "para" -> DialogShell(tl("النص المحدد", "Passage", "Passage"), { sh.dialog = "" }, 900) {
            T(sh.selPara.take(300), 22, C.Muted, maxLines = 5)
            Spacer(Modifier.height(12.u))
            Row(horizontalArrangement = Arrangement.spacedBy(10.u)) {
                Button("📋 " + tl("نسخ", "Copier", "Copy"), Modifier.weight(1f)) { sh.copy(sh.selPara); sh.dialog = "" }
                Button("↗ " + tl("مشاركة", "Partager", "Share"), Modifier.weight(1f)) { sh.share(sh.selPara); sh.dialog = "" }
                Button("❝ " + tl("حفظ اقتباس", "Citation", "Save quote"), Modifier.weight(1f)) { sh.addMark("quote", sh.selPara.take(600)); sh.dialog = "" }
            }
        }
        "font" -> DialogShell(tl("إعدادات القراءة", "Lecture", "Reading"), { sh.dialog = "" }, 900) {
            val names = listOf("النسخ", "أميري", "الثلث", "المغربي")
            Tabs(names, sh.fontIdx) { sh.setFont(it) }
            Spacer(Modifier.height(12.u))
            Row(horizontalArrangement = Arrangement.spacedBy(12.u), verticalAlignment = Alignment.CenterVertically) {
                Button("A−", Modifier.width(160.u)) { sh.setSize(sh.fontSize - 4) }
                T("${sh.fontSize}", 34, Color.White, FontWeight.Bold)
                Button("A+", Modifier.width(160.u)) { sh.setSize(sh.fontSize + 4) }
                Button(if (sh.night) "🌙 " + tl("ليلي", "Nuit", "Night") else "☀ " + tl("نهاري", "Jour", "Day"), Modifier.weight(1f)) { sh.toggleNight() }
            }
        }
    }
}

@Composable
private fun ParaText(t: String, heading: Boolean, fg: Color, size: Int, font: androidx.compose.ui.text.font.FontFamily) {
    T(t, if (heading) size + 4 else size, if (heading) Color(0xFFD4AF37) else fg, if (heading) FontWeight.Bold else FontWeight.Normal, font = font,
        modifier = Modifier.fillMaxWidth().padding(10.u))
}

@Composable
private fun RBtn(label: String, onClick: () -> Unit) {
    FocusBox(Modifier.size(64.u), shape = RoundedCornerShape(16.u), bg = Color(0x66102A5A), focusBg = Color(0xFF1B4A9A), onClick = onClick) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { T(label, 26, Color.White, FontWeight.Bold) }
    }
}
