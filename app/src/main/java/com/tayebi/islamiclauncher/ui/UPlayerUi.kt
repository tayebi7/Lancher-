package com.tayebi.islamiclauncher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.nativeKeyCode
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.tayebi.islamiclauncher.Engine
import kotlinx.coroutines.delay

private fun clk(ms: Long): String {
    val t = ms / 1000
    return if (t >= 3600) "%d:%02d:%02d".format(t / 3600, (t % 3600) / 60, t % 60) else "%02d:%02d".format(t / 60, t % 60)
}

/** واجهة المشغل الموحد: ملء الشاشة، OK تشغيل/إيقاف، ◀▶ تقديم/تأخير، ▲▼ السابق/التالي، أزرار ملوّنة للجودة/الترجمة/الصوت. */
@Composable
fun UPlayerOverlay(e: Engine) {
    val u = e.up
    if (!u.visible) return
    val item = u.cur ?: return
    val fr = remember { FocusRequester() }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(u.visible) { delay(100); runCatching { fr.requestFocus() } }
    LaunchedEffect(u.visible) { while (true) { u.tick(); now = System.currentTimeMillis(); delay(500) } }
    val audio = item.kind == "audio"
    val live = item.kind == "live"
    val controls = now < u.showUntil || !u.isPlaying || u.error != null
    Box(
        Modifier.fillMaxSize().background(Color.Black).focusRequester(fr).focusable()
            .onPreviewKeyEvent { ev ->
                if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                val code = ev.key.nativeKeyCode
                when {
                    ev.key == Key.DirectionCenter || ev.key == Key.Enter -> { if (u.error != null) u.retry() else u.toggle(); true }
                    ev.key == Key.DirectionRight -> { u.seekBy(10_000); true }
                    ev.key == Key.DirectionLeft -> { u.seekBy(-10_000); true }
                    ev.key == Key.DirectionUp -> { if (u.items.size > 1) u.prev() else u.poke(); true }
                    ev.key == Key.DirectionDown -> { if (u.items.size > 1) u.next() else u.poke(); true }
                    ev.key == Key.Menu || code == 183 -> { u.cycleQuality(); true }          // أحمر
                    code == 175 || code == 184 -> { u.cycleSubs(); true }                    // CC / أخضر
                    code == 222 || code == 185 -> { u.cycleAudio(); true }                   // أصفر / مسار الصوت
                    else -> false
                }
            }
    ) {
        if (audio) {
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF071A3E), Color(0xFF0B3A6B))))) {
                Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (item.thumb.isNotEmpty()) RemoteImage(item.thumb, Modifier.size(420.u), ContentScale.Crop) else T("🎵", 220)
                    Spacer(Modifier.height(20.u))
                    T(item.title, 44, C.White, FontWeight.Bold, align = TextAlign.Center, maxLines = 2)
                    if (item.sub.isNotEmpty()) T(item.sub, 30, C.GoldSoft, maxLines = 1)
                }
            }
            AndroidView(factory = { c -> PlayerView(c).apply { useController = false; isFocusable = false } }, update = { v -> if (v.player !== u.player) v.player = u.player }, modifier = Modifier.size(1.u))
        } else {
            AndroidView(
                factory = { c -> PlayerView(c).apply { useController = false; isFocusable = false; resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT; keepScreenOn = true } },
                update = { v -> if (v.player !== u.player) v.player = u.player }, modifier = Modifier.fillMaxSize()
            )
        }
        if (u.buffering && u.error == null) Box(Modifier.align(Alignment.Center).background(Color(0x99000000), RoundedCornerShape(20.u)).padding(24.u)) { T(s("loading"), 34, C.White) }
        u.error?.let { er ->
            Column(Modifier.align(Alignment.Center).background(Color(0xDD000000), RoundedCornerShape(24.u)).padding(36.u), horizontalAlignment = Alignment.CenterHorizontally) {
                T("⚠", 60, Color(0xFFFFB74D))
                T(
                    when (er) { "network" -> s("up_err_net"); "format" -> s("up_err_format"); else -> s("up_err_play") },
                    32, C.White, FontWeight.Bold, align = TextAlign.Center
                )
                Spacer(Modifier.height(8.u))
                T(s("up_err_hint"), 22, C.GoldSoft, align = TextAlign.Center)
            }
        }
        if (controls) {
            Column(Modifier.align(Alignment.TopCenter).fillMaxWidth().background(Brush.verticalGradient(listOf(Color(0xCC000000), Color.Transparent))).padding(horizontal = 48.u, vertical = 28.u)) {
                T(item.title, 38, C.White, FontWeight.Bold, maxLines = 1)
                val meta = listOf(item.category, item.source, item.lang).filter { it.isNotBlank() }.joinToString("  ·  ")
                if (meta.isNotEmpty()) T(meta, 22, C.GoldSoft, maxLines = 1)
                if (live) T("● LIVE", 22, Color(0xFFFF5252), FontWeight.Bold)
                if (u.info.isNotEmpty()) T(u.info, 24, C.Gold)
            }
            Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xDD000000)))).padding(horizontal = 56.u, vertical = 28.u)) {
                if (!live) {
                    val frac = if (u.dur > 0) (u.pos.toFloat() / u.dur).coerceIn(0f, 1f) else 0f
                    Box(Modifier.fillMaxWidth().height(10.u).background(Color(0x55FFFFFF), RoundedCornerShape(5.u))) {
                        Box(Modifier.fillMaxWidth(frac).height(10.u).background(C.Gold, RoundedCornerShape(5.u)))
                    }
                    Spacer(Modifier.height(8.u))
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(24.u)) {
                    T(if (u.isPlaying) "⏸" else "▶", 40, C.White)
                    if (!live) T(clk(u.pos) + " / " + clk(u.dur), 28, C.White) else T("LIVE", 28, Color(0xFFFF5252))
                    Spacer(Modifier.weight(1f))
                    if (u.items.size > 1) T("${u.index + 1}/${u.items.size}  ▲▼", 24, C.GoldSoft)
                    T("◀▶ ±10s   OK ⏯   🔴 Quality   🟢 CC   🟡 Audio", 20, Color(0xBBFFFFFF))
                }
            }
        }
    }
}
