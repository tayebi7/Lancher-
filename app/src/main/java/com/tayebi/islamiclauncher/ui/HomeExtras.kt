package com.tayebi.islamiclauncher.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.tayebi.islamiclauncher.Engine
import com.tayebi.islamiclauncher.Screen
import com.tayebi.islamiclauncher.data.Http
import com.tayebi.islamiclauncher.i18n.weatherEmoji
import com.tayebi.islamiclauncher.i18n.weatherText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray

// ───────────── إطار الطقس الطويل ─────────────
@Composable
fun WeatherBar(e: Engine, modifier: Modifier) {
    val lang = LocalLang.current
    val w = e.weather
    FocusBox(modifier, shape = RoundedCornerShape(28.u), bg = Color(0xF00A2350), focusBg = Color(0xFF123B7A), focusScale = 1.02f, onClick = { e.go(Screen.Weather) }) {
        if (w == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                T(if (e.weatherFailed) s("weather_none") else s("loading"), 28, C.GoldSoft, align = TextAlign.Center)
            }
        } else {
            Row(Modifier.fillMaxSize().padding(horizontal = 24.u, vertical = 8.u), verticalAlignment = Alignment.CenterVertically) {
                T(weatherEmoji(w.code, w.isDay), 72)
                Spacer(Modifier.width(14.u))
                Column(Modifier.weight(1f)) {
                    T(e.weatherPlace().name + " ▾", 26, C.White, FontWeight.Medium, maxLines = 1)
                    T(weatherText(w.code, lang), 24, C.GoldSoft, maxLines = 1)
                    Spacer(Modifier.height(4.u))
                    Row(horizontalArrangement = Arrangement.spacedBy(18.u)) {
                        T("↑${Math.round(w.hi)}° ↓${Math.round(w.lo)}°", 22, maxLines = 1)
                        T("💧${w.humidity}%", 22, maxLines = 1)
                        T("💨${Math.round(w.wind)}", 22, maxLines = 1)
                    }
                    if (e.weatherFailed || !e.online) StaleLine(w.updated)
                }
                T("${Math.round(w.temp)}°", 78, C.White, FontWeight.Bold)
            }
        }
    }
}

// ───────────── العبارات التحفيزية ─────────────
object Motivation {
    val FALLBACK = listOf(
        "كل عسير إذا استعنت بالله فهو يسير", "واثق الخطوة يمشي ملكاً", "كل صباح هو فرصة جديدة لتكون شخصاً أفضل",
        "لا تحزن إذا لم يقدر أحد تعبك، فأنت تعمل لأجل نفسك", "النجاح يبدأ بخطوة صغيرة كل يوم", "لا تستسلم، فأنت أقرب مما تظن",
        "الانضباط جسر بين الأهداف والإنجاز", "من جدّ وجد، ومن زرع حصد", "العلم نور والجهل ظلام", "استعن بالله ولا تعجز"
    )

    fun local(c: android.content.Context): List<String> = try {
        val arr = JSONArray(c.assets.open("quotes.json").bufferedReader(Charsets.UTF_8).use { it.readText() })
        List(arr.length()) { arr.getString(it) }.filter { it.isNotBlank() }.ifEmpty { FALLBACK }
    } catch (t: Throwable) { FALLBACK }

    private fun prefs(c: android.content.Context) = c.getSharedPreferences("islamic_launcher", android.content.Context.MODE_PRIVATE)

    fun cached(c: android.content.Context): List<String> = try {
        val arr = JSONArray(prefs(c).getString("zen_quotes", "[]"))
        List(arr.length()) { arr.getString(it) }
    } catch (t: Throwable) { emptyList() }

    /** ZenQuotes: مرة كل 30 دقيقة كحد أقصى، مهلة 10 ثوانٍ، حتى 20 عبارة محفوظة، ويفشل بصمت. */
    suspend fun fetchIfDue(c: android.content.Context) {
        val sp = prefs(c)
        val now = System.currentTimeMillis()
        if (now - sp.getLong("zen_last", 0L) < 30 * 60_000L) return
        sp.edit().putLong("zen_last", now).apply()
        try {
            val txt = withContext(Dispatchers.IO) { Http.get("https://zenquotes.io/api/random", 10_000) }
            val o = JSONArray(txt).getJSONObject(0)
            val q = o.getString("q").trim()
            if (q.isEmpty() || q.startsWith("Too many requests")) return
            val a = o.optString("a", "").trim()
            val line = if (a.isNotEmpty() && a != "zenquotes.io") "$q — $a" else q
            val list = (listOf(line) + cached(c)).distinct().take(20)
            sp.edit().putString("zen_quotes", JSONArray(list).toString()).apply()
        } catch (t: Throwable) { /* صامت: نبقى على القائمة المحلية */ }
    }

    fun savedIdx(c: android.content.Context) = prefs(c).getInt("quote_idx", -1)
    fun saveIdx(c: android.content.Context, i: Int) = prefs(c).edit().putInt("quote_idx", i).apply()
}

/** تتغير كل 30 ثانية بتلاشٍ 300ms؛ تتوقف تلقائياً عند مغادرة الرئيسية (خروج المركب من الشاشة). */
@Composable
fun QuoteLine(e: Engine, modifier: Modifier, big: Boolean = false) {
    val ctx = LocalContext.current
    val local = remember { Motivation.local(ctx) }
    var pool by remember { mutableStateOf(local) }
    var idx by remember { mutableStateOf(((Motivation.savedIdx(ctx) + 1).coerceAtLeast(0)) % local.size) }
    val alpha = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        Motivation.fetchIfDue(ctx)
        pool = local + Motivation.cached(ctx)
    }
    LaunchedEffect(Unit) {
        Motivation.saveIdx(ctx, idx)
        while (true) {
            delay(30_000)
            alpha.animateTo(0f, tween(300))
            idx = (idx + 1) % pool.size.coerceAtLeast(1)
            Motivation.saveIdx(ctx, idx)
            alpha.animateTo(1f, tween(300))
        }
    }
    val text = pool.getOrNull(idx % pool.size.coerceAtLeast(1)) ?: Motivation.FALLBACK[0]
    Box(modifier.background(Color(0x990A2350), RoundedCornerShape(22.u)).border(1.u, C.Gold.copy(alpha = 0.4f), RoundedCornerShape(22.u)).padding(horizontal = 22.u), contentAlignment = Alignment.Center) {
        T(if (big) "✨\n$text" else "✨  $text", if (big) 40 else 26, C.GoldSoft, FontWeight.Medium, Modifier.alpha(alpha.value), align = TextAlign.Center, maxLines = if (big) 5 else 2, font = Fonts.Quran)
    }
}

// ───────────── ودجت المباريات المباشرة (SPORTS HUB) ─────────────
@Composable
fun LiveMatchesWidget(e: Engine, modifier: Modifier) {
    val sc = e.scores
    LaunchedEffect(e.online) {
        while (true) {
            if (e.online) sc.refreshToday()
            delay(60_000)
        }
    }
    val live = sc.matches.filter { it.state == "in" }
    val shown = when {
        live.isNotEmpty() -> live
        else -> sc.matches.filter { it.state == "pre" }.sortedBy { it.startMs }
    }.take(3)
    FocusBox(modifier, shape = RoundedCornerShape(22.u), bg = Color(0xE60A2350), onClick = { e.go(Screen.Scores) }) {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.u, vertical = 8.u), verticalArrangement = Arrangement.Center) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                T("⚽ SPORTS HUB", 20, C.Gold, FontWeight.Bold, Modifier.weight(1f), maxLines = 1)
                if (live.isNotEmpty()) T("● LIVE", 18, Color(0xFFFF5252), FontWeight.Bold)
                else if (sc.updatedMs > 0 && !e.online) T("offline", 16, Color(0xFFFFB4A9))
            }
            if (shown.isEmpty()) {
                T(s("no_matches_now"), 20, C.White, maxLines = 1)
            } else shown.forEach { m ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.u)) {
                    T(m.home, 19, C.White, modifier = Modifier.weight(1f), maxLines = 1, align = TextAlign.End)
                    val mid = if (m.state == "pre") java.time.Instant.ofEpochMilli(m.startMs).atZone(java.time.ZoneId.systemDefault()).format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))
                              else "${m.homeScore ?: 0} - ${m.awayScore ?: 0}"
                    T(mid, 20, C.Gold, FontWeight.Bold, maxLines = 1)
                    T(m.away, 19, C.White, modifier = Modifier.weight(1f), maxLines = 1)
                    if (m.state == "in") T(m.status, 16, Color(0xFFFF5252), maxLines = 1)
                }
            }
        }
    }
}

// ───────────── بطاقة الطقس الطولية (مكان المكتبة سابقاً) ─────────────
@Composable
fun WeatherCard(e: Engine, modifier: Modifier) {
    val lang = LocalLang.current
    val w = e.weather
    FocusBox(modifier, shape = RoundedCornerShape(26.u), bg = Color(0xF00A2350), focusBg = Color(0xFF123B7A), focusScale = 1.02f, onClick = { e.go(Screen.Weather) }) {
        if (w == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { T(if (e.weatherFailed) s("weather_none") else s("loading"), 28, C.GoldSoft, align = TextAlign.Center) }
        } else {
            Column(Modifier.fillMaxSize().padding(16.u), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                T(e.weatherPlace().name + " ▾", 30, C.White, FontWeight.Bold, maxLines = 1)
                Spacer(Modifier.height(6.u))
                T(weatherEmoji(w.code, w.isDay), 110)
                T("${Math.round(w.temp)}°", 110, C.White, FontWeight.Bold)
                T(weatherText(w.code, lang), 30, C.GoldSoft, maxLines = 1)
                Spacer(Modifier.height(10.u))
                T("↑${Math.round(w.hi)}°  ↓${Math.round(w.lo)}°", 28, C.White)
                T("💧 ${w.humidity}%   💨 ${Math.round(w.wind)}", 26, C.White)
                if (e.weatherFailed || !e.online) StaleLine(w.updated)
            }
        }
    }
}
