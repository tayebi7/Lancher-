package com.tayebi.islamiclauncher.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.tayebi.islamiclauncher.Engine
import com.tayebi.islamiclauncher.R
import com.tayebi.islamiclauncher.Screen
import com.tayebi.islamiclauncher.data.LanguageData
import com.tayebi.islamiclauncher.data.TafsirRepo

// ───────────── المكتبة الإسلامية ─────────────
@Composable
fun LibraryScreen(e: Engine) {
    val tiles = listOf(
        Triple(Screen.Quran, "📖", s("quran")),
        Triple(Screen.Tafsir, "📚", s("tafsir")),
        Triple(Screen.Hadith, "📜", s("hadith")),
        Triple(Screen.Adhkar, "📿", s("adhkar")),
        Triple(Screen.Names, "✨", s("names"))
    )
    ScreenFrame(s("library")) {
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(30.u)) {
            Image(
                painterResource(R.drawable.library_cover), null,
                Modifier.weight(0.34f).fillMaxHeight().clip(RoundedCornerShape(26.u)), contentScale = ContentScale.Fit
            )
            Column(Modifier.weight(0.66f), verticalArrangement = Arrangement.spacedBy(16.u)) {
                T(s("library_sub"), 24, C.GoldSoft, maxLines = 2)
                LazyVerticalGrid(GridCells.Fixed(2), Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(16.u), verticalArrangement = Arrangement.spacedBy(16.u)) {
                    items(tiles) { (sc, ic, name) ->
                        FocusBox(Modifier.height(190.u), onClick = { e.go(sc) }) {
                            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                T(ic, 70)
                                T(name, 38, C.White, FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ───────────── التفسير ─────────────
@Composable
fun TafsirScreen(e: Engine) {
    val t = e.tafsir
    val lang = LocalLang.current
    ScreenFrame(s("tafsir")) {
        Tabs(TafsirRepo.EDITIONS.map { if (lang == "ar") it.second else it.third }, t.edition) { t.pickEdition(it) }
        Spacer(Modifier.height(10.u))
        if (t.surah == 0) {
            if (e.q.chapters.isEmpty()) T(if (e.q.chaptersFailed) s("no_data") else s("loading"), 30, C.GoldSoft)
            LazyVerticalGrid(GridCells.Fixed(4), Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.u), verticalArrangement = Arrangement.spacedBy(12.u)) {
                items(e.q.chapters) { c ->
                    FocusBox(Modifier.height(80.u), onClick = { t.open(c.id) }) {
                        Row(Modifier.fillMaxSize().padding(horizontal = 16.u), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.u)) {
                            T("${c.id}", 22, C.GoldSoft)
                            T(if (lang == "ar") c.nameAr else c.nameEn, 26, C.White, FontWeight.Bold, Modifier.weight(1f), maxLines = 1)
                        }
                    }
                }
            }
        } else {
            val ch = e.q.chapters.firstOrNull { it.id == t.surah }
            T((if (lang == "ar") ch?.nameAr else ch?.nameEn).orEmpty(), 34, C.Gold, FontWeight.Bold)
            Spacer(Modifier.height(8.u))
            when {
                t.loading -> T(s("loading"), 30, C.GoldSoft)
                t.failed -> T(s("no_data"), 30, C.GoldSoft)
                else -> LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.u)) {
                    items(t.items) { ti ->
                        FocusBox(Modifier.fillMaxWidth(), focusScale = 1f, onClick = {}) {
                            Column(Modifier.fillMaxWidth().padding(22.u)) {
                                T(s("ayah") + " ${ti.ayah}", 22, C.Gold, FontWeight.Bold)
                                T(ti.text, 30, C.White, font = Fonts.Naskh)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ───────────── تعلم اللغات ─────────────
@Composable
fun LanguagesScreen(e: Engine) {
    val ls = e.lessons
    val lang = LocalLang.current
    val L = LanguageData.langs.getOrNull(ls.lang)
    val cat = LanguageData.cats.getOrNull(ls.cat)
    ScreenFrame(if (L == null) s("languages") else "${L.native} — ${s("languages")}") {
        when {
            L == null -> {
                T(s("languages_sub"), 24, C.GoldSoft)
                Spacer(Modifier.height(14.u))
                LazyVerticalGrid(GridCells.Fixed(2), Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(16.u), verticalArrangement = Arrangement.spacedBy(16.u)) {
                    items(LanguageData.langs) { l ->
                        FocusBox(Modifier.height(200.u), onClick = { ls.lang = l.idx }) {
                            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                T(l.native, 54, C.Gold, FontWeight.Bold)
                                T(l.ar, 28, C.White)
                            }
                        }
                    }
                }
            }
            cat == null -> LazyVerticalGrid(GridCells.Fixed(3), Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(16.u), verticalArrangement = Arrangement.spacedBy(16.u)) {
                items(LanguageData.cats.size) { i ->
                    val c = LanguageData.cats[i]
                    FocusBox(Modifier.height(170.u), onClick = { ls.cat = i }) {
                        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            T(c.icon, 56)
                            T(if (lang == "ar") c.ar else if (lang == "fr") c.fr else c.en, 28, C.White, FontWeight.Bold, align = TextAlign.Center, maxLines = 1)
                            T("${c.phrases.size} " + s("phrases"), 20, C.GoldSoft)
                        }
                    }
                }
            }
            ls.quiz -> QuizView(e, L.idx, cat.phrases)
            else -> {
                Row(horizontalArrangement = Arrangement.spacedBy(12.u)) {
                    Button("📝 " + s("quiz"), Modifier.width(360.u)) { ls.startQuiz() }
                    T(s("tap_to_hear"), 22, C.GoldSoft, modifier = Modifier.padding(top = 22.u), maxLines = 1)
                }
                Spacer(Modifier.height(10.u))
                LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.u)) {
                    items(cat.phrases) { p ->
                        FocusBox(Modifier.fillMaxWidth().height(92.u), focusScale = 1f, onClick = { ls.speak(p.tr[L.idx], L.tts) }) {
                            Row(Modifier.fillMaxSize().padding(horizontal = 28.u), verticalAlignment = Alignment.CenterVertically) {
                                T(p.ar, 30, C.White, FontWeight.Medium, Modifier.weight(1f), maxLines = 2)
                                T(p.tr[L.idx], 32, C.Gold, FontWeight.Bold, Modifier.weight(1.2f), maxLines = 2, align = TextAlign.Start, font = Fonts.Naskh)
                                T("🔊", 36)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuizView(e: Engine, li: Int, phrases: List<com.tayebi.islamiclauncher.data.Phrase>) {
    val ls = e.lessons
    val order = remember(ls.cat, ls.lang, ls.quiz) { phrases.indices.shuffled().take(8) }
    if (ls.qIndex >= order.size) {
        T(s("score") + ": ${ls.score} / ${order.size}", 56, C.Gold, FontWeight.Bold)
        Spacer(Modifier.height(20.u))
        Row(horizontalArrangement = Arrangement.spacedBy(12.u)) {
            Button(s("again"), Modifier.width(360.u)) { ls.startQuiz() }
            Button(s("back"), Modifier.width(360.u)) { ls.quiz = false }
        }
        return
    }
    val q = phrases[order[ls.qIndex]]
    val options = remember(ls.qIndex, order) {
        (phrases.indices.filter { it != order[ls.qIndex] }.shuffled().take(3) + order[ls.qIndex]).shuffled()
    }
    T("${ls.qIndex + 1} / ${order.size}", 22, C.GoldSoft)
    T(q.ar, 54, C.White, FontWeight.Bold)
    Spacer(Modifier.height(16.u))
    for (o in options) {
        val correct = o == order[ls.qIndex]
        val bg = when {
            ls.picked < 0 -> C.Panel
            correct -> Color(0x99138A4F)
            o == ls.picked -> Color(0x99B3261E)
            else -> C.Panel
        }
        FocusBox(Modifier.fillMaxWidth().height(86.u).padding(vertical = 4.u), bg = bg, onClick = {
            if (ls.picked < 0) { ls.picked = o; if (correct) ls.score++ }
        }) {
            Box(Modifier.fillMaxSize().padding(horizontal = 24.u), contentAlignment = Alignment.CenterStart) { T(phrases[o].tr[li], 32, C.White, FontWeight.Medium, maxLines = 1) }
        }
    }
    Spacer(Modifier.height(12.u))
    if (ls.picked >= 0) Button(s("next"), Modifier.width(360.u)) { ls.qIndex++; ls.picked = -1 }
}
