package com.tayebi.islamiclauncher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.tayebi.islamiclauncher.*
import com.tayebi.islamiclauncher.data.SdbEvent
import com.tayebi.islamiclauncher.data.SdbLeague
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
private fun tl(ar: String, fr: String, en: String): String = when (LocalLang.current) { "ar" -> ar; "fr" -> fr; else -> en }

private fun local(ms: Long): String = if (ms <= 0) "" else Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("dd/MM  HH:mm"))

@Composable
fun ArabPane(e: Engine) {
    val a = e.arab
    Column(Modifier.fillMaxSize()) {
        T(tl("المصدر: TheSportsDB — التوقيت حسب جهازك. النتائج اللحظية المباشرة متاحة في تبويب «مباشر» للبطولات التي يغطيها ESPN.",
            "Source : TheSportsDB — heure locale. Le direct est dans l'onglet « Live » pour les compétitions couvertes par ESPN.",
            "Source: TheSportsDB — your local time. Live scores are in the Live tab for ESPN-covered competitions."), 18, C.GoldSoft, maxLines = 2)
        Spacer(Modifier.height(8.u))
        when (a.view) {
            AView.Countries -> Countries(e)
            AView.Leagues -> Leagues(e)
            AView.League -> LeagueView(e)
            AView.Teams -> Teams(e)
            AView.Team -> TeamView(e)
        }
    }
}

@Composable
private fun Countries(e: Engine) {
    val a = e.arab
    val lang = LocalLang.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.u), verticalAlignment = Alignment.CenterVertically) {
        TextInput(a.query, { a.query = it }, "🔍  " + tl("ابحث عن فريق أو بطولة…", "Chercher équipe ou compétition…", "Search team or competition…"), Modifier.weight(1f), onSearch = { a.search() })
        Button(tl("بحث", "Chercher", "Search"), Modifier.width(200.u)) { a.search() }
    }
    Spacer(Modifier.height(10.u))
    if (a.favs.isNotEmpty()) {
        T("⭐ " + tl("البطولات المفضلة", "Compétitions favorites", "Favorite competitions"), 24, C.Gold, FontWeight.Bold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.u), modifier = Modifier.fillMaxWidth().padding(vertical = 6.u)) {
            items(a.favs) { l ->
                FocusBox(Modifier.height(64.u), shape = RoundedCornerShape(32.u), onClick = { a.openLeague(l) }) {
                    Row(Modifier.padding(horizontal = 20.u).height(64.u), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.u)) {
                        RemoteImage(l.badge, Modifier.size(40.u), fallback = "🏆")
                        T(l.name, 22, C.White, FontWeight.Bold, maxLines = 1)
                    }
                }
            }
        }
    }
    LazyVerticalGrid(GridCells.Fixed(4), Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.u), verticalArrangement = Arrangement.spacedBy(12.u)) {
        items(ArabScoresState.COUNTRIES) { c ->
            FocusBox(Modifier.height(110.u), onClick = { a.openCountry(c) }) {
                Row(Modifier.fillMaxSize().padding(horizontal = 18.u), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.u)) {
                    T(c.flag, 48)
                    T(when (lang) { "ar" -> c.ar; "fr" -> c.fr; else -> c.en }, 26, C.White, FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 2)
                }
            }
        }
    }
}

@Composable
private fun StatusLine(a: ArabScoresState, emptyMsg: String) {
    when {
        a.loading -> T(s("loading"), 30, C.GoldSoft)
        a.failed -> T(s("no_data"), 30, C.GoldSoft)
        else -> T(emptyMsg, 28, C.GoldSoft, align = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun LeagueCard(a: ArabScoresState, l: SdbLeague) {
    FocusBox(Modifier.fillMaxWidth().height(96.u), onClick = { a.openLeague(l) }) {
        Row(Modifier.fillMaxSize().padding(horizontal = 18.u), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.u)) {
            RemoteImage(l.badge, Modifier.size(64.u), fallback = "🏆")
            Column(Modifier.weight(1f)) {
                T(l.name, 28, C.White, FontWeight.Bold, maxLines = 1)
                val sub = listOf(l.country, l.season).filter { it.isNotBlank() }.joinToString("  •  ")
                if (sub.isNotBlank()) T(sub, 20, C.GoldSoft, maxLines = 1)
            }
            if (a.isFav(l)) T("⭐", 28)
        }
    }
}

@Composable
private fun Leagues(e: Engine) {
    val a = e.arab
    val lang = LocalLang.current
    val c = a.country
    T((c?.flag ?: "") + "  " + (c?.let { when (lang) { "ar" -> it.ar; "fr" -> it.fr; else -> it.en } } ?: ""), 36, C.Gold, FontWeight.Bold)
    Spacer(Modifier.height(8.u))
    if (a.leagues.isEmpty()) StatusLine(a, tl("لا توجد بطولات متاحة لهذه الدولة لدى مزوّد البيانات حالياً", "Aucune compétition disponible chez le fournisseur pour ce pays", "No competitions available from the data provider for this country"))
    else LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.u)) { items(a.leagues) { LeagueCard(a, it) } }
}

@Composable
private fun EventRow(ev: SdbEvent) {
    Row(Modifier.fillMaxWidth().background(Color(0x99081A3C), RoundedCornerShape(16.u)).padding(horizontal = 18.u, vertical = 10.u), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.u)) {
            RemoteImage(ev.homeBadge, Modifier.size(48.u), fallback = "⚽")
            T(ev.home, 25, C.White, FontWeight.Bold, maxLines = 1)
        }
        Column(Modifier.width(210.u), horizontalAlignment = Alignment.CenterHorizontally) {
            T(if (ev.finished) "${ev.homeScore} - ${ev.awayScore}" else "vs", 36, C.Gold, FontWeight.Bold, maxLines = 1)
            T(local(ev.startMs) + if (ev.round.isNotBlank() && ev.round != "0") "  •  R${ev.round}" else "", 16, C.GoldSoft, maxLines = 1)
        }
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.u)) {
            RemoteImage(ev.awayBadge, Modifier.size(48.u), fallback = "⚽")
            T(ev.away, 25, C.White, FontWeight.Bold, maxLines = 1)
        }
    }
}

@Composable
private fun LeagueView(e: Engine) {
    val a = e.arab
    val l = a.league ?: return
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.u)) {
        RemoteImage(l.badge, Modifier.size(70.u), fallback = "🏆")
        Column(Modifier.weight(1f)) {
            T(l.name, 34, C.Gold, FontWeight.Bold, maxLines = 1)
            T(listOf(l.country, if (a.tableSeason.isNotBlank()) a.tableSeason else l.season).filter { it.isNotBlank() }.joinToString("  •  "), 20, C.GoldSoft, maxLines = 1)
        }
        Button(if (a.isFav(l)) "⭐ " + tl("إزالة من المفضلة", "Retirer", "Remove favorite") else "☆ " + tl("إضافة للمفضلة", "Ajouter aux favoris", "Add favorite"), Modifier.width(420.u)) { a.toggleFav(l) }
    }
    Spacer(Modifier.height(10.u))
    Tabs(listOf(tl("المباريات القادمة", "À venir", "Upcoming"), tl("النتائج", "Résultats", "Results"), tl("الترتيب", "Classement", "Table")), a.tab) { a.tab = it }
    Spacer(Modifier.height(10.u))
    when (a.tab) {
        0 -> if (a.upcoming.isEmpty()) StatusLine(a, tl("لا توجد مباريات قادمة منشورة", "Aucun match à venir", "No upcoming matches published"))
            else LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.u)) { items(a.upcoming) { EventRow(it) } }
        1 -> if (a.results.isEmpty()) StatusLine(a, tl("لا توجد نتائج", "Aucun résultat", "No results"))
            else LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.u)) { items(a.results) { EventRow(it) } }
        else -> if (a.table.isEmpty()) StatusLine(a, tl("لا يتوفر جدول الترتيب لهذه البطولة", "Classement indisponible", "No table available for this competition"))
            else LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.u)) {
                item {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 18.u)) {
                        T("#", 20, C.GoldSoft, modifier = Modifier.width(60.u)); T(tl("الفريق", "Équipe", "Team"), 20, C.GoldSoft, modifier = Modifier.weight(1f))
                        listOf("P", "W", "D", "L", "GD", "Pts").forEach { T(it, 20, C.GoldSoft, align = TextAlign.Center, modifier = Modifier.width(80.u)) }
                    }
                }
                items(a.table) { r ->
                    Row(Modifier.fillMaxWidth().background(Color(0x99081A3C), RoundedCornerShape(12.u)).padding(horizontal = 18.u, vertical = 8.u), verticalAlignment = Alignment.CenterVertically) {
                        T("${r.rank}", 24, C.Gold, FontWeight.Bold, modifier = Modifier.width(60.u))
                        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.u)) {
                            RemoteImage(r.badge, Modifier.size(38.u), fallback = "⚽")
                            T(r.team, 23, C.White, FontWeight.Bold, maxLines = 1)
                        }
                        listOf(r.played, r.win, r.draw, r.loss, r.gd).forEach { T("$it", 22, C.White, align = TextAlign.Center, modifier = Modifier.width(80.u)) }
                        T("${r.pts}", 26, C.Gold, FontWeight.Bold, align = TextAlign.Center, modifier = Modifier.width(80.u))
                    }
                }
            }
    }
}

@Composable
private fun Teams(e: Engine) {
    val a = e.arab
    T("🔍 " + a.query, 30, C.Gold, FontWeight.Bold)
    Spacer(Modifier.height(8.u))
    if (a.teams.isEmpty() && a.searchLeagues.isEmpty()) StatusLine(a, tl("لا توجد نتائج", "Aucun résultat", "No results"))
    else LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.u)) {
        items(a.searchLeagues) { LeagueCard(a, it) }
        items(a.teams) { t ->
            FocusBox(Modifier.fillMaxWidth().height(90.u), onClick = { a.openTeam(t) }) {
                Row(Modifier.fillMaxSize().padding(horizontal = 18.u), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.u)) {
                    RemoteImage(t.badge, Modifier.size(60.u), fallback = "⚽")
                    Column(Modifier.weight(1f)) {
                        T(t.name, 27, C.White, FontWeight.Bold, maxLines = 1)
                        T(listOf(t.league, t.country).filter { it.isNotBlank() }.joinToString("  •  "), 19, C.GoldSoft, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun TeamView(e: Engine) {
    val a = e.arab
    val t = a.team ?: return
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.u)) {
        RemoteImage(t.badge, Modifier.size(70.u), fallback = "⚽")
        T(t.name, 34, C.Gold, FontWeight.Bold, maxLines = 1)
    }
    Spacer(Modifier.height(10.u))
    Tabs(listOf(tl("القادمة", "À venir", "Upcoming"), tl("آخر النتائج", "Derniers résultats", "Recent results")), a.tab.coerceAtMost(1)) { a.tab = it }
    Spacer(Modifier.height(10.u))
    val list = if (a.tab == 0) a.upcoming else a.results
    if (list.isEmpty()) StatusLine(a, tl("لا توجد مباريات", "Aucun match", "No matches"))
    else LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.u)) { items(list) { EventRow(it) } }
}
