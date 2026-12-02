package com.tayebi.islamiclauncher.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.tayebi.islamiclauncher.Engine
import com.tayebi.islamiclauncher.data.Channel
import com.tayebi.islamiclauncher.data.Http
import com.tayebi.islamiclauncher.PlayItem
import androidx.compose.runtime.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** القنوات الجزائرية. url يبدأ بـ "live:" يعني بثاً مباشراً لقناة يوتيوب (embed/live_stream?channel=ID). */
val DZ_CHANNELS = listOf(
    Channel("الجزائرية الأولى", "https://youtu.be/Btl1DHYwLf0", "", "dz1"),
    Channel("AL24 News", "live:UC2TJu-b6OCHIxW-TvoF5NSQ", "", "al24"),
    Channel("Almagharibia TV", "live:UCwKS2U-DwjPZZvM6mSXPKgA", "", "almagharibia")
)

private fun parseDz(txt: String): List<PlayItem> {
    val out = ArrayList<PlayItem>(); var title = ""; var logo = ""
    for (l in txt.lines()) {
        val t = l.trim()
        if (t.startsWith("#EXTINF")) {
            if (t.contains(".ps@") || t.contains(".ma@")) { title = ""; continue }
            title = t.substringAfterLast(",").trim(); logo = Regex("tvg-logo=\"([^\"]*)\"").find(t)?.groupValues?.get(1) ?: ""
        } else if (t.startsWith("http") && title.isNotEmpty()) { out.add(PlayItem(title, t, logo, "live", source = "iptv-org", category = "DZ")); title = "" }
    }
    return out
}

@Composable
fun DzTvScreen(e: Engine) {
    val ctx = LocalContext.current
    var items by remember { mutableStateOf<List<PlayItem>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        items = withContext(Dispatchers.IO) {
            val bundled = try { parseDz(ctx.assets.open("dz_channels.m3u").bufferedReader().use { it.readText() }) } catch (t: Throwable) { emptyList() }
            val live = try { parseDz(Http.getText("https://iptv-org.github.io/iptv/countries/dz.m3u")) } catch (t: Throwable) { emptyList() }
            (live + bundled).distinctBy { it.url }
        }
        loading = false
    }
    ScreenFrame("📺 " + s("dz_channels")) {
        T(tl3("تُشغَّل داخل مشغل الجهاز (ExoPlayer) · المصدر: iptv-org", "Lecture dans le lecteur interne (ExoPlayer) · source : iptv-org", "Plays in the built-in player (ExoPlayer) · source: iptv-org"), 20, C.GoldSoft, maxLines = 1)
        Spacer(Modifier.height(10.u))
        if (loading && items.isEmpty()) T(s("loading"), 28, C.GoldSoft)
        LazyVerticalGrid(GridCells.Fixed(4), Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(16.u), verticalArrangement = Arrangement.spacedBy(16.u)) {
            gridItems(items.size) { i ->
                val it0 = items[i]
                FocusBox(Modifier.height(190.u), shape = RoundedCornerShape(24.u), onClick = { e.up.open(items, i) }) {
                    Column(Modifier.fillMaxSize().padding(14.u), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        if (it0.thumb.isNotBlank()) RemoteImage(it0.thumb, Modifier.size(80.u)) else T("📺", 60)
                        Spacer(Modifier.height(8.u))
                        T(it0.title, 24, C.White, FontWeight.Bold, align = TextAlign.Center, maxLines = 2)
                        T("▶ LIVE", 18, C.GoldSoft)
                    }
                }
            }
            gridItems(DZ_CHANNELS.size) { i ->
                val ch = DZ_CHANNELS[i]
                FocusBox(Modifier.height(190.u), shape = RoundedCornerShape(24.u), onClick = { e.ytChannel = ch }) {
                    Column(Modifier.fillMaxSize().padding(14.u), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        T("📺", 60)
                        Spacer(Modifier.height(8.u))
                        T(ch.name, 24, C.White, FontWeight.Bold, align = TextAlign.Center, maxLines = 2)
                        T("YouTube", 18, C.GoldSoft)
                    }
                }
            }
        }
    }
}

@Composable
private fun tl3(ar: String, fr: String, en: String): String = when (LocalLang.current) { "ar" -> ar; "fr" -> fr; else -> en }
