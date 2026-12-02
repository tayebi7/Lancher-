package com.tayebi.islamiclauncher.ui

import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import com.tayebi.islamiclauncher.SMARTTUBE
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.imageResource
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.tayebi.islamiclauncher.CityTarget
import com.tayebi.islamiclauncher.Dlg
import com.tayebi.islamiclauncher.Engine
import com.tayebi.islamiclauncher.Screen
import com.tayebi.islamiclauncher.data.AppInfo
import com.tayebi.islamiclauncher.i18n.gregorianLine
import com.tayebi.islamiclauncher.i18n.hijriLine
import com.tayebi.islamiclauncher.i18n.weatherEmoji
import com.tayebi.islamiclauncher.i18n.weatherText
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

val PRAYER_KEYS = listOf("fajr", "sunrise", "dhuhr", "asr", "maghrib", "isha")
val PRAYER_EMOJI = listOf("🌄", "🌅", "☀️", "🌤️", "🌇", "🌙")
private val HM = DateTimeFormatter.ofPattern("HH:mm", Locale.US)

fun fmtCountdown(sec: Long): String {
    val s = sec.coerceAtLeast(0)
    return String.format(Locale.US, "%02d:%02d:%02d", s / 3600, (s % 3600) / 60, s % 60)
}

private class SideItem(val sc: Screen?, val icon: String, val key: String, val action: (() -> Unit)? = null)

@Composable
fun Sidebar(e: Engine) {
    val items = listOf(
        SideItem(Screen.Home, "🏠", "home"),
        SideItem(Screen.Apps, "▦", "apps"),
        SideItem(Screen.Weather, "⛅", "weather"),
        SideItem(Screen.Radio, "📻", "radio"),
        SideItem(Screen.Currency, "💱", "currency"),
        SideItem(Screen.Iptv, "📡", "iptv"),
        SideItem(Screen.DzTv, "img:dz_tv", "dz_channels"),
        SideItem(Screen.Women, "📰", "magazine"),
        SideItem(Screen.Relax, "🌊", "relax"),
        SideItem(Screen.Music, "🎼", "music"),
        SideItem(Screen.Browser, "🌐", "browser"),
        SideItem(Screen.Podcast, "🎙", "podcast"),
        SideItem(Screen.Cameras, "📷", "cameras"),
        SideItem(Screen.Alarm, "⏰", "alarm"),
        SideItem(Screen.News, "📰", "news"),
        SideItem(Screen.Scores, "⚽", "scores365"),
        SideItem(Screen.Favorites, "⭐", "favorites"),
        SideItem(Screen.Settings, "⚙️", "settings"),
        SideItem(Screen.About, "ℹ️", "about")
    )
    val ls = androidx.compose.foundation.lazy.rememberLazyListState()
    val sc = androidx.compose.runtime.rememberCoroutineScope()
    val reqs = remember { List(items.size) { FocusRequester() } }
    var cur by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(-1) }
    // التمرير بالريموت: LazyColumn لا يُنشئ العناصر المخفية، لذلك نمرّر يدوياً ثم ننقل التركيز
    fun move(delta: Int): Boolean {
        val t = cur + delta
        if (cur < 0 || t < 0 || t >= items.size) return false
        sc.launch {
            val vis = ls.layoutInfo.visibleItemsInfo
            val first = vis.firstOrNull()?.index ?: 0
            val last = vis.lastOrNull()?.index ?: 0
            if (t > last - 0 || t < first + 0 || (delta > 0 && t >= last) || (delta < 0 && t <= first)) {
                ls.animateScrollToItem((if (delta > 0) t - (last - first - 1) else t - 1).coerceAtLeast(0))
            }
            delay(60)
            runCatching { reqs[t].requestFocus() }
        }
        return true
    }
    Column(Modifier.width(250.u).fillMaxHeight().padding(top = 52.u, bottom = 46.u)) {
        Box(Modifier.fillMaxWidth().height(40.u), contentAlignment = Alignment.Center) { if (ls.canScrollBackward) T("▲", 24, C.Gold) }
        androidx.compose.foundation.lazy.LazyColumn(
            Modifier.weight(1f).fillMaxWidth().onPreviewKeyEvent { ev ->
                if (ev.type != KeyEventType.KeyDown) false
                else when (ev.key) {
                    Key.DirectionDown -> move(1)
                    Key.DirectionUp -> move(-1)
                    else -> false
                }
            },
            state = ls,
            contentPadding = PaddingValues(top = 6.u, bottom = 6.u, start = 14.u, end = 14.u),
            verticalArrangement = Arrangement.spacedBy(8.u)
        ) {
            items(items.size) { idx ->
                val item = items[idx]
                val sel = item.sc != null && e.screen == item.sc
                FocusBox(
                    Modifier.fillMaxWidth().height(100.u).onFocusChanged { if (it.isFocused || it.hasFocus) cur = idx },
                    shape = RoundedCornerShape(22.u),
                    bg = if (sel) C.Gold.copy(alpha = 0.92f) else Color(0x99081A3C),
                    focusBg = if (sel) C.GoldSoft else C.PanelFocus,
                    focusScale = 1.04f,
                    requester = reqs[idx],
                    onClick = { if (item.action != null) item.action.invoke() else e.go(item.sc!!) }
                ) {
                    Column(Modifier.fillMaxSize().padding(2.u), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        if (item.icon.startsWith("img:")) {
                            val rid = androidx.compose.ui.platform.LocalContext.current.let { c -> c.resources.getIdentifier(item.icon.removePrefix("img:"), "drawable", c.packageName) }
                            if (rid != 0) Image(androidx.compose.ui.res.painterResource(rid), null, Modifier.size(46.u), contentScale = androidx.compose.ui.layout.ContentScale.Fit)
                            else T("📺", 40, if (sel) C.Navy else C.GoldSoft)
                        } else T(item.icon, 40, if (sel) C.Navy else C.GoldSoft)
                        T(s(item.key), 22, if (sel) C.Navy else C.White, FontWeight.Bold, align = TextAlign.Center, maxLines = 1)
                    }
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(40.u), contentAlignment = Alignment.Center) { if (ls.canScrollForward) T("▼", 24, C.Gold) }
    }
}

@Composable
fun Clock(e: Engine) {
    val z = ZoneId.systemDefault()
    val t = Instant.ofEpochMilli(e.nowMs).atZone(z)
    T(t.format(HM), 104, C.White, FontWeight.Bold, font = Fonts.Quran)
}

@Composable
fun TopBar(e: Engine) {
    val lang = LocalLang.current
    val today = Instant.ofEpochMilli(e.nowMs).atZone(ZoneId.systemDefault()).toLocalDate()
    Box(Modifier.fillMaxWidth().height(120.u)) {
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            Column(horizontalAlignment = Alignment.Start) {
                T("📅  " + gregorianLine(today, lang), 28, C.White, FontWeight.Medium, maxLines = 1)
                Spacer(Modifier.height(4.u))
                T("🌙  " + hijriLine(today, e.s.hijriAdj.value, lang), 28, C.GoldSoft, FontWeight.Medium, maxLines = 1)
            }
            Spacer(Modifier.weight(1f))
            FocusBox(
                Modifier.height(64.u).width(280.u),
                shape = RoundedCornerShape(32.u),
                onClick = { e.dlg = Dlg.City(CityTarget.Prayer) }
            ) {
                Row(Modifier.fillMaxSize().padding(horizontal = 22.u), verticalAlignment = Alignment.CenterVertically) {
                    T("📍", 28)
                    Spacer(Modifier.width(10.u))
                    T(e.prayerPlace().short(), 26, C.White, FontWeight.Medium, Modifier.weight(1f), maxLines = 1)
                    T("▾", 26, C.Gold)
                }
            }
            Spacer(Modifier.width(14.u))
            Box(Modifier.size(64.u), contentAlignment = Alignment.Center) {
                T(if (e.online) "📶" else "🚫", 38, if (e.online) C.White else Color(0xFFFF8A80))
            }
        }
        Row(Modifier.align(Alignment.Center), verticalAlignment = Alignment.CenterVertically) {
            Clock(e)
            Spacer(Modifier.width(14.u))
            FocusBox(Modifier.size(56.u), shape = RoundedCornerShape(28.u), onClick = { e.go(Screen.Alarm) }) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { T("⏰", 30, if (e.alarms.list.any { it.enabled }) C.Gold else C.White) }
            }
        }
    }
}

@Composable
fun PrayerPanel(e: Engine, modifier: Modifier = Modifier) {
    val lang = LocalLang.current
    val next = e.nextPrayer()
    val t = e.today
    val frame = androidx.compose.ui.graphics.ImageBitmap.imageResource(com.tayebi.islamiclauncher.R.drawable.frame_prayer)
    Box(modifier.padding(top = 40.u)) {
    FocusBox(
        Modifier.fillMaxSize(),
        shape = RoundedCornerShape(26.u),
        bg = Color(0xE5063226),
        focusBg = Color(0xF00A3D31),
        focusScale = 1.0f,
        onClick = { e.go(Screen.Prayer) }
    ) {
        Column(Modifier.fillMaxSize().padding(start = 40.u, end = 40.u, top = 20.u, bottom = 22.u)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                T("🕌", 30)
                Spacer(Modifier.width(10.u))
                T(s("prayer"), 32, C.Gold, FontWeight.Bold)
            }
            Spacer(Modifier.height(14.u))
            for (i in 0..5) {
                val hi = next?.first == i
                Row(
                    Modifier.weight(1f).fillMaxWidth().padding(vertical = 1.u)
                        .background(if (hi) C.Emerald else Color(0x55000000), RoundedCornerShape(12.u))
                        .padding(horizontal = 18.u),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    T(s(PRAYER_KEYS[i]), 26, C.White, if (hi) FontWeight.Bold else FontWeight.Medium, Modifier.weight(1f), maxLines = 1)
                    T(t?.t?.get(i)?.format(HM) ?: "--:--", 26, C.White, FontWeight.Bold, maxLines = 1)
                    Spacer(Modifier.width(12.u))
                    T(PRAYER_EMOJI[i], 24)
                }
            }
            Spacer(Modifier.height(8.u))
            Box(Modifier.fillMaxWidth().height(2.u).background(C.Gold.copy(alpha = 0.4f)))
            Spacer(Modifier.height(6.u))
            if (next != null) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        T(com.tayebi.islamiclauncher.i18n.trf("remaining_to", lang, s(PRAYER_KEYS[next.first])), 22, C.GoldSoft)
                        T(fmtCountdown((next.second - e.nowMs) / 1000), 38, C.Gold, FontWeight.Bold)
                    }
                    T("⏱️", 40)
                }
            } else {
                T(if (e.prayerFailed) s("no_data") else s("loading"), 26, C.GoldSoft)
            }
            if (!e.online && t != null) StaleLine(e.prayerUpdatedMs())
        }
    }
    androidx.compose.foundation.Canvas(Modifier.matchParentSize()) {
        val w = size.width; val h = size.height
        drawImage(
            frame, androidx.compose.ui.unit.IntOffset.Zero, androidx.compose.ui.unit.IntSize(frame.width, frame.height),
            androidx.compose.ui.unit.IntOffset((-w * 12 / 673).toInt(), (-h * 80 / 640).toInt()),
            androidx.compose.ui.unit.IntSize((w * 705 / 673).toInt(), (h * 720 / 640).toInt())
        )
    }
    }
}

@Composable
fun StaleLine(ms: Long) {
    val txt = if (ms <= 0) s("never") else Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("dd/MM HH:mm", Locale.US))
    T(sf("stale", txt), 20, Color(0xFFFFB4A9))
}

@Composable
fun WeatherChip(e: Engine) {
    val lang = LocalLang.current
    val w = e.weather
    FocusBox(Modifier.height(64.u).width(340.u), shape = RoundedCornerShape(32.u), onClick = { e.dlg = Dlg.City(CityTarget.Weather) }) {
        Row(Modifier.fillMaxSize().padding(horizontal = 18.u), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.u)) {
            if (w == null) {
                T(if (e.weatherFailed) s("weather_none") else s("loading"), 22, C.GoldSoft, maxLines = 1)
            } else {
                T(weatherEmoji(w.code, w.isDay), 34)
                T("${Math.round(w.temp)}°C", 32, C.White, FontWeight.Bold, maxLines = 1)
                T(weatherText(w.code, lang), 20, C.White, modifier = Modifier.weight(1f), maxLines = 1)
            }
        }
    }
}

@Composable
fun WeatherCard(e: Engine, modifier: Modifier = Modifier, compact: Boolean = false) {
    val lang = LocalLang.current
    val w = e.weather
    FocusBox(
        modifier,
        shape = RoundedCornerShape(30.u),
        bg = if (compact) Color.Transparent else Color(0xF00A2350),
        focusBg = if (compact) Color(0x33FFFFFF) else Color(0xFF123B7A),
        focusScale = 1.02f,
        onClick = { e.go(Screen.Weather) }
    ) {
      if (compact) {
        Row(Modifier.fillMaxSize().padding(horizontal = 18.u), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.u)) {
            if (w == null) T(if (e.weatherFailed) s("weather_none") else s("loading"), 24, C.GoldSoft, maxLines = 1)
            else {
                T(weatherEmoji(w.code, w.isDay), 56)
                Column {
                    T("${Math.round(w.temp)}°C", 44, C.White, FontWeight.Bold, maxLines = 1)
                    T(e.weatherPlace().name + " · " + weatherText(w.code, lang), 20, C.White, maxLines = 1)
                    T("💧 ${w.humidity}%  💨 ${Math.round(w.wind)}", 18, C.GoldSoft, maxLines = 1)
                }
            }
        }
      } else
        Column(Modifier.fillMaxSize().padding(24.u)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                T(e.weatherPlace().name + "  ▾", 30, C.White, FontWeight.Medium, maxLines = 1)
            }
            if (w == null) {
                Spacer(Modifier.weight(1f))
                T(if (e.weatherFailed) s("weather_none") else s("loading"), 30, C.GoldSoft, align = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.weight(1f))
            } else {
                Row(Modifier.weight(1f).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    T(weatherEmoji(w.code, w.isDay), 120)
                    Spacer(Modifier.weight(1f))
                    Column(horizontalAlignment = Alignment.End) {
                        T("${Math.round(w.temp)}°C", 96, C.White, FontWeight.Bold)
                        T(weatherText(w.code, lang), 34, C.White)
                    }
                }
                Box(Modifier.fillMaxWidth().height(2.u).background(C.Gold.copy(alpha = 0.35f)))
                Spacer(Modifier.height(10.u))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    T("🌡️ ${Math.round(w.hi)}°↑ ${Math.round(w.lo)}°↓", 26)
                    T("💧 ${w.humidity}%", 26)
                    T("💨 ${Math.round(w.wind)} ${s("wind")}", 26)
                }
                if (e.weatherFailed || !e.online) {
                    Spacer(Modifier.height(4.u))
                    StaleLine(w.updated)
                }
            }
        }
    }
}

@Composable
fun AppTile(app: AppInfo, modifier: Modifier, requester: FocusRequester? = null, onLong: (() -> Unit)? = null, onClick: () -> Unit) {
    FocusBox(modifier, shape = RoundedCornerShape(22.u), requester = requester, onLongClick = onLong, onClick = onClick) {
        Column(Modifier.fillMaxSize().padding(8.u), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            val ic = app.icon
            val bn = app.banner
            if (bn != null) {
                Image(bn, app.label, Modifier.weight(1f).fillMaxWidth(), contentScale = androidx.compose.ui.layout.ContentScale.Fit)
            } else {
                if (ic != null) Image(ic, app.label, Modifier.weight(1f).fillMaxWidth()) else T("📦", 60)
                Spacer(Modifier.height(4.u))
                T(app.label, 22, C.White, FontWeight.Medium, align = TextAlign.Center, maxLines = 1)
            }
        }
    }
}

@Composable
fun AppsRow(e: Engine, firstFocus: FocusRequester) {
    val favs = e.homeApps()
    // Keep the tile order left-to-right regardless of the UI language direction.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(Modifier.fillMaxWidth().height(130.u), horizontalArrangement = Arrangement.spacedBy(16.u)) {
            favs.forEachIndexed { i, a ->
                val st = a.pkg in SMARTTUBE
                AppTile(
                    a, Modifier.weight(1f).fillMaxHeight(),
                    requester = if (i == 0) firstFocus else null,
                    onLong = if (st) null else ({ e.dlg = Dlg.AppMenu(a, true) }),
                    onClick = { if (st) e.openSmartTube() else e.launch(a) }
                )
            }
            repeat(7 - favs.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
fun FeatureCard(title: String, sub: String, icon: String, brush: Brush, modifier: Modifier, extra: (@Composable () -> Unit)? = null, font: androidx.compose.ui.text.font.FontFamily? = null, titleSize: Int = 28, onClick: () -> Unit) {
    FocusBox(modifier, shape = RoundedCornerShape(26.u), onClick = onClick) {
        Box(Modifier.fillMaxSize().background(brush))
        Row(Modifier.fillMaxSize().padding(horizontal = 16.u, vertical = 6.u), verticalAlignment = Alignment.CenterVertically) {
            T(icon, 52)
            Spacer(Modifier.width(12.u))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                T(title, titleSize, C.White, FontWeight.Bold, maxLines = 1, font = font)
                if (extra != null) extra() else if (sub.isNotEmpty()) { Spacer(Modifier.height(6.u)); T(sub, 20, C.GoldSoft, maxLines = 1) }
            }
        }
    }
}

@Composable
fun BottomCards(e: Engine) {
    val quranBrush = Brush.horizontalGradient(listOf(Color(0xE60A3D31), Color(0xE6071A3E)))
    val hadithBrush = Brush.horizontalGradient(listOf(Color(0xE6341A5E), Color(0xE6071A3E)))
    val langBrush = Brush.horizontalGradient(listOf(Color(0xE6143F66), Color(0xE6071A3E)))
    Row(Modifier.fillMaxWidth().height(100.u), horizontalArrangement = Arrangement.spacedBy(16.u)) {
        FeatureCard(s("quran"), "", "📖", quranBrush, Modifier.weight(1f).fillMaxHeight()) { e.go(Screen.Quran) }
        FeatureCard(s("hadith"), "", "📜", hadithBrush, Modifier.weight(1f).fillMaxHeight()) { e.go(Screen.Hadith) }
        FeatureCard(s("languages"), "", "🌍", langBrush, Modifier.weight(1f).fillMaxHeight()) { e.go(Screen.Languages) }
        FeatureCard(s("library_shamela"), "", "📚", Brush.horizontalGradient(listOf(Color(0xE60B4F3A), Color(0xE6071A3E))), Modifier.weight(1.2f).fillMaxHeight(), font = Fonts.Thuluth, titleSize = 36) { e.go(Screen.Library) }
        FeatureCard(s("kids"), "", "🧸", Brush.horizontalGradient(listOf(Color(0xE6C2410C), Color(0xE67A1FA0))), Modifier.weight(1f).fillMaxHeight()) { e.go(Screen.Kids) }
    }
}

@Composable
fun LibraryCard(e: Engine, modifier: Modifier) {
    FocusBox(modifier, shape = RoundedCornerShape(26.u), bg = Color(0xFF0A2554), onClick = { e.go(Screen.Library) }) {
        androidx.compose.foundation.Image(
            androidx.compose.ui.res.painterResource(com.tayebi.islamiclauncher.R.drawable.library_cover), s("library"),
            Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Fit
        )
    }
}

@Composable
fun HomeScreen(e: Engine) {
    val first = remember { FocusRequester() }
    LaunchedEffect(e.screen) {
        delay(150)
        runCatching { first.requestFocus() }
    }
    Column(Modifier.fillMaxSize().padding(start = 34.u, end = 34.u, top = 56.u, bottom = 66.u)) {
        TopBar(e)
        Row(Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.u), horizontalArrangement = Arrangement.spacedBy(20.u)) {
            Column(Modifier.weight(0.30f).fillMaxHeight()) {
                WeatherCard(e, Modifier.fillMaxWidth().height(130.u), compact = true)
            }
            Column(Modifier.weight(0.40f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(12.u), horizontalAlignment = Alignment.CenterHorizontally) {
                QuoteLine(e, Modifier.fillMaxWidth().height(230.u), big = true)
                Spacer(Modifier.weight(1f))
                LiveMatchesWidget(e, Modifier.fillMaxWidth().height(110.u))
                SnapshotTile(e, Modifier.size(width = 280.u, height = 100.u))
            }
            PrayerPanel(e, Modifier.weight(0.30f).fillMaxHeight())
        }
        AppsRow(e, first)
        Spacer(Modifier.height(10.u))
        BottomCards(e)
        Spacer(Modifier.height(10.u))
        AdhkarMarquee(e, Modifier.fillMaxWidth().height(62.u))
    }
}

const val DEV_NAME = "Tayebi Abdelghani"
const val DEV_EMAIL = "tayebi02@gmail.com"
