package com.tayebi.islamiclauncher.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tayebi.islamiclauncher.Alarm
import com.tayebi.islamiclauncher.Dlg
import com.tayebi.islamiclauncher.CityTarget
import com.tayebi.islamiclauncher.Engine
import com.tayebi.islamiclauncher.Screen
import com.tayebi.islamiclauncher.data.LocalAdhkar
import com.tayebi.islamiclauncher.i18n.weatherEmoji
import com.tayebi.islamiclauncher.i18n.weatherText
import kotlinx.coroutines.delay
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

// ───────────── الشريط المتحرك للأذكار (Marquee) ─────────────
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AdhkarMarquee(e: Engine, modifier: Modifier) {
    val ctx = LocalContext.current
    val text = remember { LocalAdhkar.load(ctx).shuffled().joinToString("      ✦      ") }
    FocusBox(modifier, shape = RoundedCornerShape(26.u), bg = Color(0xCC3A2A0A), onClick = { e.go(Screen.Adhkar) }) {
        Row(Modifier.fillMaxSize().padding(horizontal = 22.u), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.u)) {
            T("📿", 40)
            // نص واحد طويل يمرّ باستمرار؛ لا يؤثر على التنقل بالريموت
            Text(
                text = text, maxLines = 1, softWrap = false,
                fontFamily = Fonts.Naskh, fontSize = 36.fs, color = C.GoldSoft, fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f).basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 800, velocity = 55.dp)
            )
        }
    }
}

/** ذكر في وسط الشاشة يظهر بتلاشٍ ثم يختفي، دون أخذ التركيز من الريموت. */
@Composable
fun DhikrPopup(e: Engine) {
    var shown by remember { mutableStateOf("") }
    val cur = e.dhikrPopup
    LaunchedEffect(cur) { if (cur != null) shown = cur }
    AnimatedVisibility(visible = cur != null, enter = fadeIn(tween(1200)), exit = fadeOut(tween(1200))) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Box(
                Modifier.widthIn(max = 1300.u).background(Color(0xE6071533), RoundedCornerShape(36.u)).border(3.u, C.Gold, RoundedCornerShape(36.u)).padding(horizontal = 56.u, vertical = 40.u)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    T("📿", 54)
                    Spacer(Modifier.height(10.u))
                    T(shown, 52, C.GoldSoft, FontWeight.Medium, align = TextAlign.Center, font = Fonts.Naskh)
                }
            }
        }
    }
}

@Composable
fun DhikrPopupLoop(e: Engine) {
    val ctx = LocalContext.current
    LaunchedEffect(Unit) {
        val list = LocalAdhkar.load(ctx).shuffled()
        if (list.isEmpty()) return@LaunchedEffect
        var i = 0
        delay(60_000)
        while (true) {
            if (e.s.dhikrPopupOn.value && e.screen == com.tayebi.islamiclauncher.Screen.Home && e.channels.playing == null && e.alarms.ringing == null) {
                e.dhikrPopup = list[i++ % list.size]
                delay(14_000)
                e.dhikrPopup = null
            }
            delay(e.s.dhikrEvery.value * 60_000L)
        }
    }
}

// ───────────── المنبه ─────────────
private fun dayName(d: DayOfWeek, lang: String) = d.getDisplayName(TextStyle.SHORT, Locale(lang))

private fun daysLabel(a: Alarm, lang: String, once: String, daily: String): String = when (a.days) {
    0 -> once
    127 -> daily
    else -> DayOfWeek.values().filter { a.runsOn(it) }.joinToString(" ") { dayName(it, lang) }
}

@Composable
fun AlarmScreen(e: Engine) {
    val al = e.alarms
    val lang = LocalLang.current
    val ed = al.editing
    ScreenFrame(s("alarm")) {
        if (ed == null) {
            Button("➕ " + s("add_alarm"), Modifier.width(420.u)) { al.startNew() }
            Spacer(Modifier.height(14.u))
            if (al.list.isEmpty()) T(s("no_alarms"), 28, C.GoldSoft)
            LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.u)) {
                items(al.list, key = { it.id }) { a ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.u), modifier = Modifier.fillMaxWidth()) {
                        FocusBox(Modifier.weight(1f).height(100.u), focusScale = 1f, onClick = { al.editing = a; al.isNew = false }) {
                            Row(Modifier.fillMaxSize().padding(horizontal = 28.u), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(24.u)) {
                                T("%02d:%02d".format(a.hour, a.minute), 54, if (a.enabled) C.Gold else C.Muted, FontWeight.Bold)
                                Column(Modifier.weight(1f)) {
                                    T(a.label.ifBlank { s("alarm") }, 26, C.White, maxLines = 1)
                                    T(daysLabel(a, lang, s("once"), s("daily")), 22, C.GoldSoft, maxLines = 1)
                                }
                            }
                        }
                        Button(if (a.enabled) s("on") else s("off"), Modifier.width(150.u).height(100.u)) { al.toggle(a) }
                        Button("🗑", Modifier.width(120.u).height(100.u)) { al.delete(a) }
                    }
                }
            }
        } else AlarmEditor(e, ed)
    }
}

@Composable
private fun AlarmEditor(e: Engine, a0: Alarm) {
    val al = e.alarms
    val lang = LocalLang.current
    var h by remember(a0.id) { mutableIntStateOf(a0.hour) }
    var m by remember(a0.id) { mutableIntStateOf(a0.minute) }
    var days by remember(a0.id) { mutableIntStateOf(a0.days) }
    var label by remember(a0.id) { mutableStateOf(a0.label) }
    val mode = when (days) { 0 -> 0; 127 -> 1; else -> 2 }
    Column(verticalArrangement = Arrangement.spacedBy(12.u)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            T("%02d:%02d".format(h, m), 120, C.Gold, FontWeight.Bold)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.u)) {
            Button("+1 " + s("hour"), Modifier.weight(1f)) { h = (h + 1) % 24 }
            Button("−1 " + s("hour"), Modifier.weight(1f)) { h = (h + 23) % 24 }
            Button("+5 " + s("minute"), Modifier.weight(1f)) { m = (m + 5) % 60 }
            Button("+1 " + s("minute"), Modifier.weight(1f)) { m = (m + 1) % 60 }
            Button("−1 " + s("minute"), Modifier.weight(1f)) { m = (m + 59) % 60 }
        }
        Tabs(listOf(s("once"), s("daily"), s("custom_days")), mode) { days = when (it) { 0 -> 0; 1 -> 127; else -> if (mode == 2) days else 31 } }
        if (mode == 2) Row(horizontalArrangement = Arrangement.spacedBy(8.u)) {
            for (d in DayOfWeek.values()) {
                val on = (days shr (d.value - 1)) and 1 == 1
                FocusBox(Modifier.weight(1f).height(72.u), bg = if (on) C.Gold.copy(alpha = 0.35f) else C.Panel, onClick = {
                    val nd = days xor (1 shl (d.value - 1)); days = if (nd == 0) days else nd
                }) { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { T((if (on) "✓ " else "") + dayName(d, lang), 22, C.White, maxLines = 1) } }
            }
        }
        TextInput(label, { label = it }, s("alarm_label"))
        Row(horizontalArrangement = Arrangement.spacedBy(12.u)) {
            Button(s("save"), Modifier.weight(1f)) { al.upsert(a0.copy(hour = h, minute = m, days = days, label = label.trim(), enabled = true)); al.editing = null }
            Button(s("close"), Modifier.weight(1f)) { al.editing = null }
        }
    }
}

/** نافذة المنبه بملء الشاشة: "حان وقت المنبه" مع إيقاف وغفوة. */
@Composable
fun AlarmRingOverlay(e: Engine) {
    val a = e.alarms.ringing ?: return
    val fr = remember { FocusRequester() }
    LaunchedEffect(a.id) { delay(150); runCatching { fr.requestFocus() } }
    Box(Modifier.fillMaxSize().background(Color(0xF2050C1E)), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(24.u)) {
            T("⏰", 140)
            T(s("alarm_ring"), 80, C.Gold, FontWeight.Bold)
            T("%02d:%02d".format(a.hour, a.minute) + if (a.label.isNotBlank()) "  •  " + a.label else "", 56, C.White)
            Row(horizontalArrangement = Arrangement.spacedBy(24.u)) {
                Button(s("stop"), Modifier.width(420.u), fr) { e.alarms.stop() }
                Button(s("snooze"), Modifier.width(420.u)) { e.alarms.snooze(5) }
            }
        }
    }
}

// ───────────── الطقس ─────────────
@Composable
fun WeatherScreen(e: Engine) {
    val lang = LocalLang.current
    val w = e.weather
    ScreenFrame(s("weather") + " — " + e.weatherPlace().short()) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.u)) {
            Button(s("weather_city"), Modifier.width(420.u)) { e.dlg = Dlg.City(CityTarget.Weather) }
            Button("⟳ " + s("refresh_now"), Modifier.width(380.u)) { e.refreshWeather() }
        }
        Spacer(Modifier.height(16.u))
        if (w == null) { T(if (e.weatherFailed) s("weather_none") else s("loading"), 32, C.GoldSoft); return@ScreenFrame }
        Row(Modifier.fillMaxWidth().height(300.u), horizontalArrangement = Arrangement.spacedBy(24.u)) {
            Box(Modifier.weight(1f).fillMaxHeight().background(Color(0xAA0A2554), RoundedCornerShape(30.u)).border(2.u, C.Gold.copy(alpha = 0.5f), RoundedCornerShape(30.u))) {
                Row(Modifier.fillMaxSize().padding(30.u), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(30.u)) {
                    T(weatherEmoji(w.code, w.isDay), 150)
                    Column {
                        T("${Math.round(w.temp)}°C", 100, C.White, FontWeight.Bold)
                        T(weatherText(w.code, lang), 36, C.GoldSoft)
                        T("↑ ${Math.round(w.hi)}°   ↓ ${Math.round(w.lo)}°", 30, C.White)
                    }
                }
            }
            Column(Modifier.weight(0.6f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(14.u)) {
                Box(Modifier.weight(1f).fillMaxWidth().background(Color(0xAA0A2554), RoundedCornerShape(24.u)), contentAlignment = Alignment.Center) { T("💧 ${s("humidity")}: ${w.humidity}%", 30, C.White) }
                Box(Modifier.weight(1f).fillMaxWidth().background(Color(0xAA0A2554), RoundedCornerShape(24.u)), contentAlignment = Alignment.Center) { T("💨 ${s("wind")}: ${Math.round(w.wind)} km/h", 30, C.White) }
            }
        }
        Spacer(Modifier.height(18.u))
        if (w.days.size > 1) Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(12.u)) {
            for (d in w.days.take(7)) {
                val day = runCatching { LocalDate.parse(d.date).dayOfWeek.getDisplayName(TextStyle.FULL, Locale(lang)) }.getOrDefault(d.date)
                Column(Modifier.weight(1f).fillMaxHeight().background(Color(0x990A2554), RoundedCornerShape(22.u)).padding(8.u), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    T(day, 22, C.GoldSoft, align = TextAlign.Center, maxLines = 1)
                    T(weatherEmoji(d.code, true), 56)
                    T("${Math.round(d.hi)}°", 30, C.White, FontWeight.Bold)
                    T("${Math.round(d.lo)}°", 24, C.Muted)
                }
            }
        }
        T(s("source") + ": Open-Meteo • " + s("updated") + " " + java.text.SimpleDateFormat("HH:mm", Locale.US).format(java.util.Date(w.updated)), 20, C.GoldSoft)
    }
}
