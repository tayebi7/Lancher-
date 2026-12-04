package com.tayebi.islamiclauncher.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.rtsp.RtspMediaSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.tayebi.islamiclauncher.Cam
import com.tayebi.islamiclauncher.Engine
import com.tayebi.islamiclauncher.data.Http
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private fun keepScreenOnOf(v: android.view.View) { v.keepScreenOn = true }

// ───────────── القنوات التلفزيونية ─────────────
@Composable
fun VideoOverlay(e: Engine) {
    val ch = e.ytChannel ?: return
    val isYt = ch.url.contains("youtu.be") || ch.url.contains("youtube.com")
    if (!ch.url.startsWith("web:") && !ch.url.startsWith("live:") && !isYt) {
        // روابط مباشرة (MP4/HLS/DASH/WebM…) → المشغل الداخلي الموحد
        LaunchedEffect(ch.url) {
            e.ytChannel = null
            e.up.open(com.tayebi.islamiclauncher.PlayItem(ch.name, ch.url, ch.logo, if (ch.url.contains(".m3u8")) "live" else "vod"))
        }
        return
    }
    YoutubeOverlay(e, ch)
}

private fun fmtMs(ms: Long): String {
    val t = ms / 1000
    val h = t / 3600
    val m = (t % 3600) / 60
    val sec = t % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%02d:%02d".format(m, sec)
}

@Composable
fun PodcastScreen(e: Engine) {
    val p = e.podcast
    val cur = p.current
    val presets = listOf("القرآن الكريم", "محاضرات إسلامية", "قصص الأنبياء", "Islamic lectures", "Learn English", "Apprendre le français")
    ScreenFrame(if (cur != null) cur.title else s("podcast")) {
        Column(Modifier.fillMaxSize()) {
            if (cur == null) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.u), verticalAlignment = Alignment.CenterVertically) {
                    TextInput(p.query, { p.query = it }, s("search_podcast"), Modifier.weight(1f), onSearch = { p.search(p.query) })
                    Button(s("search"), Modifier.width(240.u)) { p.search(p.query) }
                }
                Spacer(Modifier.height(8.u))
                Row(horizontalArrangement = Arrangement.spacedBy(12.u), verticalAlignment = Alignment.CenterVertically) {
                    TextInput(p.rss, { p.rss = it }, s("rss_hint"), Modifier.weight(1f))
                    Button(s("add_rss"), Modifier.width(240.u)) { p.addRss() }
                }
                Spacer(Modifier.height(8.u))
                Tabs(presets, -1) { p.query = presets[it]; p.search(presets[it]) }
                Spacer(Modifier.height(10.u))
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(12.u)) {
                    Button(s("back"), Modifier.width(260.u)) { p.current = null }
                    Button(if (p.isSub(cur)) "★ " + s("subscribed") else "☆ " + s("subscribe"), Modifier.width(360.u)) { p.toggleSub(cur) }
                }
                Spacer(Modifier.height(10.u))
            }
            Box(Modifier.weight(1f)) {
                when {
                    p.loading -> T(s("loading"), 30, C.GoldSoft)
                    p.failed -> T(s("no_data"), 30, C.GoldSoft)
                    cur != null -> LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.u)) {
                        items(p.episodes) { ep ->
                            FocusBox(Modifier.fillMaxWidth().height(86.u), focusScale = 1f, onClick = { p.play(ep) }) {
                                Row(Modifier.fillMaxSize().padding(horizontal = 24.u), verticalAlignment = Alignment.CenterVertically) {
                                    T(if (p.nowUrl == ep.url) "▶ " else "", 28, C.Gold)
                                    T(ep.title, 26, if (p.nowUrl == ep.url) C.Gold else C.White, FontWeight.Medium, Modifier.weight(1f), maxLines = 2)
                                    T(listOf(ep.date, ep.duration).filter { it.isNotBlank() }.joinToString("  "), 20, C.GoldSoft, maxLines = 1)
                                }
                            }
                        }
                    }
                    else -> {
                        val shown = if (p.results.isNotEmpty()) p.results else p.subs
                        if (shown.isEmpty()) T(s("podcast_empty"), 28, C.GoldSoft)
                        else {
                            if (p.results.isEmpty()) Column { T("★ " + s("subscriptions"), 26, C.Gold); Spacer(Modifier.height(8.u)) }
                            LazyVerticalGrid(GridCells.Fixed(2), Modifier.fillMaxSize().padding(top = if (p.results.isEmpty()) 44.u else 0.u), horizontalArrangement = Arrangement.spacedBy(14.u), verticalArrangement = Arrangement.spacedBy(14.u)) {
                                items(shown, key = { it.feed }) { pod ->
                                    FocusBox(Modifier.height(120.u), onClick = { p.open(pod) }, onLongClick = { p.toggleSub(pod) }) {
                                        Row(Modifier.fillMaxSize().padding(10.u), horizontalArrangement = Arrangement.spacedBy(14.u), verticalAlignment = Alignment.CenterVertically) {
                                            RemoteImage(pod.art, Modifier.size(100.u), ContentScale.Crop, "🎙")
                                            Column(Modifier.weight(1f)) {
                                                T((if (p.isSub(pod)) "★ " else "") + pod.title, 24, C.White, FontWeight.Bold, maxLines = 2)
                                                T(pod.author, 20, C.GoldSoft, maxLines = 1)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (p.nowTitle.isNotBlank() && e.radio.current == null && e.audio.surah == 0) NowPlayingBar(e, p.nowTitle)
        }
    }
}

@Composable
fun NowPlayingBar(e: Engine, title: String) {
    val a = e.audio
    FocusBox(Modifier.fillMaxWidth().padding(top = 8.u), focusScale = 1f, bg = C.Gold.copy(alpha = 0.14f), onClick = { a.toggle() }) {
        Column(Modifier.fillMaxWidth().padding(12.u)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.u)) {
                T(title, 24, C.Gold, FontWeight.Bold, Modifier.weight(1f), maxLines = 1)
                Button("⏪ 10", Modifier.width(150.u)) { a.seekTo((a.posMs - 10_000).coerceAtLeast(0)) }
                Button(if (a.isPlaying) "⏸" else "▶", Modifier.width(120.u)) { a.toggle() }
                Button("10 ⏩", Modifier.width(150.u)) { a.seekTo(a.posMs + 10_000) }
                Button("■", Modifier.width(100.u)) { a.stop(); e.podcast.nowTitle = "" }
            }
            Spacer(Modifier.height(8.u))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.u)) {
                T(fmtMs(a.posMs), 20, C.White)
                val f = if (a.durMs > 0) (a.posMs.toFloat() / a.durMs).coerceIn(0f, 1f) else 0f
                Box(Modifier.weight(1f).height(10.u).clip(RoundedCornerShape(5.u)).background(Color(0x44FFFFFF))) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth(f).background(C.Gold))
                }
                T(fmtMs(a.durMs), 20, C.White)
            }
        }
    }
}

// ───────────── كاميرات المنزل ─────────────
suspend fun fetchBitmap(url: String): ImageBitmap? = withContext(Dispatchers.IO) {
    try {
        val b = Http.fetchBytes(url)
        BitmapFactory.decodeByteArray(b, 0, b.size)?.asImageBitmap()
    } catch (t: Throwable) {
        null
    }
}

@Composable
fun CamImage(url: String, modifier: Modifier, everyMs: Long = 3000) {
    val bmp by produceState<ImageBitmap?>(null, url) {
        while (true) {
            fetchBitmap(url)?.let { value = it }
            delay(everyMs)
        }
    }
    val b = bmp
    if (b != null) Image(b, null, modifier, contentScale = ContentScale.Fit)
    else Box(modifier, contentAlignment = Alignment.Center) { T(s("loading"), 24, C.GoldSoft) }
}

@Composable
fun CamVideo(url: String, modifier: Modifier, sound: Boolean) {
    val ctx = LocalContext.current
    var err by remember(url) { mutableStateOf(false) }
    val player = remember(url) { ExoPlayer.Builder(ctx).build() }
    DisposableEffect(url) {
        val l = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) { err = true }
        }
        player.addListener(l)
        try {
            val item = MediaItem.fromUri(url)
            val ms = if (url.startsWith("rtsp", true)) RtspMediaSource.Factory().setForceUseRtpTcp(true).createMediaSource(item)
            else DefaultMediaSourceFactory(ctx).createMediaSource(item)
            player.setMediaSource(ms)
            player.prepare()
            player.playWhenReady = true
        } catch (t: Throwable) { err = true }
        onDispose { player.removeListener(l); player.release() }
    }
    LaunchedEffect(sound) { player.volume = if (sound) 1f else 0f }
    Box(modifier) {
        AndroidView(factory = { c ->
            PlayerView(c).apply { useController = false; isFocusable = false; this.player = player; resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT }
        }, modifier = Modifier.fillMaxSize())
        if (err) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { T(s("cam_error"), 24, C.GoldSoft) }
    }
}

@Composable
fun CamContent(c: Cam, modifier: Modifier, sound: Boolean = false) {
    when {
        c.url.isNotBlank() && c.isVideo -> CamVideo(c.url, modifier, sound)
        c.imageUrl.isNotBlank() -> CamImage(c.imageUrl, modifier)
    }
}

@Composable
fun CamerasScreen(e: Engine) {
    val cs = e.cameras
    var menu by remember { mutableIntStateOf(-1) }
    val n = cs.countState
    ScreenFrame(s("cameras")) {
        if (cs.full >= 0) {
            val c = cs.cams[cs.full]
            Box(Modifier.fillMaxSize().clip(RoundedCornerShape(20.u)).background(Color.Black)) {
                CamContent(c, Modifier.fillMaxSize(), sound = true)
                T(c.name.ifBlank { s("cameras") }, 28, C.White, FontWeight.Bold, Modifier.align(Alignment.TopStart).padding(16.u))
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(12.u)) {
                Button((if (n == 4) "● " else "") + s("cam_4"), Modifier.width(300.u)) { cs.count = 4 }
                Button((if (n == 8) "● " else "") + s("cam_8"), Modifier.width(300.u)) { cs.count = 8 }
                T(s("cam_hint"), 20, C.GoldSoft, modifier = Modifier.padding(top = 20.u), maxLines = 2)
            }
            Spacer(Modifier.height(12.u))
            val cols = if (n == 8) 4 else 2
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.u)) {
                for (r in 0 until n / cols) {
                    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.u)) {
                        for (k in 0 until cols) {
                            val i = r * cols + k
                            val c = cs.cams[i]
                            FocusBox(Modifier.weight(1f).fillMaxHeight(), onClick = { if (c.empty) cs.editing = i else menu = i }) {
                                if (c.empty) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) { T("📷", 54); T(s("add_camera") + " ${i + 1}", 22, C.GoldSoft) }
                                } else Box(Modifier.fillMaxSize().background(Color.Black)) {
                                    CamContent(c, Modifier.fillMaxSize())
                                    T(c.name.ifBlank { "${i + 1}" }, 20, C.White, FontWeight.Bold, Modifier.align(Alignment.BottomStart).background(Color(0x99000000)).padding(horizontal = 10.u, vertical = 2.u), maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (menu >= 0) {
        val i = menu
        DialogShell(cs.cams[i].name.ifBlank { s("cameras") + " ${i + 1}" }, { menu = -1 }, 700) {
            Button(s("cam_zoom"), Modifier.fillMaxWidth()) { cs.full = i; menu = -1 }
            Spacer(Modifier.height(10.u))
            Button(s("cam_edit"), Modifier.fillMaxWidth()) { cs.editing = i; menu = -1 }
            Spacer(Modifier.height(10.u))
            Button(s("cam_clear"), Modifier.fillMaxWidth()) { cs.save(i, Cam("", "", "")); menu = -1 }
        }
    }
    if (cs.editing >= 0) {
        val i = cs.editing
        var name by remember(i) { mutableStateOf(cs.cams[i].name) }
        var url by remember(i) { mutableStateOf(cs.cams[i].url) }
        var snap by remember(i) { mutableStateOf(cs.cams[i].snap) }
        DialogShell(s("cam_edit") + " ${i + 1}", { cs.editing = -1 }, 1100) {
            TextInput(name, { name = it }, s("cam_name"))
            Spacer(Modifier.height(10.u))
            TextInput(url, { url = it }, s("cam_url"))
            Spacer(Modifier.height(10.u))
            TextInput(snap, { snap = it }, s("cam_snap"))
            Spacer(Modifier.height(8.u))
            T(s("cam_help"), 20, C.GoldSoft, maxLines = 4)
            Spacer(Modifier.height(12.u))
            Row(horizontalArrangement = Arrangement.spacedBy(12.u)) {
                Button(s("save"), Modifier.weight(1f)) { cs.save(i, Cam(name.trim(), url.trim(), snap.trim())); cs.editing = -1 }
                Button(s("close"), Modifier.weight(1f)) { cs.editing = -1 }
            }
        }
    }
}

/** مربع صغير في الرئيسية: صورة حية تتحدث كل 10 ثوانٍ. */
@Composable
fun SnapshotTile(e: Engine, modifier: Modifier) {
    val cam = e.cameras.homeSnap() ?: return
    FocusBox(modifier, shape = RoundedCornerShape(20.u), onClick = { e.go(com.tayebi.islamiclauncher.Screen.Cameras) }) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            CamImage(cam.imageUrl, Modifier.fillMaxSize(), 10_000)
            T("📷 " + cam.name, 16, C.White, FontWeight.Bold, Modifier.align(Alignment.BottomStart).background(Color(0x99000000)).padding(horizontal = 8.u), maxLines = 1)
        }
    }
}


@Composable
private fun YoutubeOverlay(e: Engine, ch: com.tayebi.islamiclauncher.data.Channel) {
    val ctx = LocalContext.current
    if (ch.url.startsWith("web:")) { WebOverlay(e, ch.name, ch.url.removePrefix("web:")); return }
    val isLive = ch.url.startsWith("live:")
    val id = if (isLive) ch.url.removePrefix("live:") else com.tayebi.islamiclauncher.youtubeId(ch.url)
    val src = if (isLive) "https://www.youtube.com/embed/live_stream?channel=$id&autoplay=1&playsinline=1&rel=0" else "https://www.youtube.com/embed/$id?autoplay=1&playsinline=1&rel=0&modestbranding=1"
    val fr = remember { FocusRequester() }
    LaunchedEffect(id) { delay(400); runCatching { fr.requestFocus() } }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(factory = { c ->
            android.webkit.WebView(c).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                webChromeClient = android.webkit.WebChromeClient()
                setBackgroundColor(android.graphics.Color.BLACK)
                keepScreenOn = true
                val html = "<html><body style='margin:0;background:#000'><iframe width='100%' height='100%' style='border:0;position:absolute;top:0;left:0' " +
                    "src='$src' allow='autoplay; fullscreen; encrypted-media' allowfullscreen></iframe></body></html>"
                loadDataWithBaseURL("https://www.youtube.com", html, "text/html", "utf-8", null)
            }
        }, onRelease = { it.destroy() }, modifier = Modifier.fillMaxSize())
        Row(
            Modifier.align(Alignment.TopCenter).padding(top = 24.u).background(Color(0xCC000000), RoundedCornerShape(30.u)).padding(horizontal = 24.u, vertical = 8.u),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.u)
        ) {
            RemoteImage(ch.logo, Modifier.size(52.u), fallback = "📺")
            T(ch.name, 30, C.White, FontWeight.Bold, maxLines = 1)
        }
    }
}

/** متصفح مدمج بشكل Chrome: رجوع/تقدّم/تحديث/شريط عنوان/الرئيسية/إغلاق. */
@Composable
fun WebOverlay(e: Engine, title: String, url: String) {
    val fr = remember { FocusRequester() }
    var wv by remember { mutableStateOf<android.webkit.WebView?>(null) }
    var addr by remember { mutableStateOf(url) }
    var canBack by remember { mutableStateOf(false) }
    var canFwd by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(0) }
    var px by remember { mutableFloatStateOf(400f) }
    var py by remember { mutableFloatStateOf(300f) }
    var box by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
    var pf by remember { mutableStateOf(false) }
    val pfr = remember { FocusRequester() }
    DisposableEffect(Unit) {
        val prev = e.backHook
        e.backHook = { val w = wv; if (w != null && w.canGoBack()) { w.goBack(); true } else false }
        onDispose { e.backHook = prev }
    }
    fun go(u: String) {
        val t = u.trim(); if (t.isEmpty()) return
        val full = when {
            t.startsWith("http://") || t.startsWith("https://") -> t
            t.contains(".") && !t.contains(" ") -> "https://$t"
            else -> "https://duckduckgo.com/?q=" + java.net.URLEncoder.encode(t, "UTF-8")
        }
        wv?.loadUrl(full)
    }
    LaunchedEffect(url) { delay(500); runCatching { pfr.requestFocus() } }
    Column(Modifier.fillMaxSize().background(Color(0xFF101418))) {
        Row(Modifier.fillMaxWidth().background(Color(0xFF1E252B)).padding(horizontal = 16.u, vertical = 8.u), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.u)) {
            Button("◀", Modifier.width(90.u), fr) { wv?.let { if (it.canGoBack()) it.goBack() } }
            Button("▶", Modifier.width(90.u)) { wv?.let { if (it.canGoForward()) it.goForward() } }
            Button("⟳", Modifier.width(90.u)) { wv?.reload() }
            Button("⌂", Modifier.width(90.u)) { wv?.loadUrl(url) }
            TextInput(addr, { addr = it }, title, Modifier.weight(1f), onSearch = { go(addr) })
            Button("→", Modifier.width(90.u)) { go(addr) }
            Button("✕", Modifier.width(90.u)) { e.ytChannel = null }
        }
        if (progress in 1..99) Box(Modifier.fillMaxWidth(progress / 100f).height(4.u).background(C.Gold))
        Box(Modifier.fillMaxWidth().weight(1f).background(Color.White)) {
            AndroidView(factory = { c ->
                android.webkit.WebView(c).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.loadWithOverviewMode = true
                    settings.useWideViewPort = true
                    settings.userAgentString = "Mozilla/5.0 (Linux; Android 11; TV) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120 Safari/537.36"
                    webChromeClient = object : android.webkit.WebChromeClient() {
                        override fun onProgressChanged(v: android.webkit.WebView, p: Int) { progress = p }
                    }
                    webViewClient = object : android.webkit.WebViewClient() {
                        override fun doUpdateVisitedHistory(v: android.webkit.WebView, u: String?, isReload: Boolean) {
                            if (u != null) addr = u
                            canBack = v.canGoBack(); canFwd = v.canGoForward()
                        }
                    }
                    isFocusable = false; isFocusableInTouchMode = false   // التحكم كله عبر المؤشر أدناه
                    loadUrl(url)
                    wv = this
                }
            }, onRelease = { it.destroy() }, modifier = Modifier.fillMaxSize())
            // مؤشر ماوس افتراضي: الأسهم تحرّك المؤشر، وعند حافة الشاشة تُمرَّر الصفحة، وOK = نقر
            Box(
                Modifier.fillMaxSize().onSizeChanged { box = it }.focusRequester(pfr).onFocusChanged { pf = it.isFocused }.focusable()
                    .onPreviewKeyEvent { ev ->
                        val w = wv ?: return@onPreviewKeyEvent false
                        val scrollStep = (box.height * 0.4f).toInt().coerceAtLeast(200)
                        val k = ev.key
                        if (k == Key.DirectionCenter || k == Key.Enter) {
                            if (ev.type == KeyEventType.KeyDown && ev.nativeKeyEvent.repeatCount == 0) {
                                val t = android.os.SystemClock.uptimeMillis()
                                w.dispatchTouchEvent(android.view.MotionEvent.obtain(t, t, android.view.MotionEvent.ACTION_DOWN, px, py, 0))
                                w.dispatchTouchEvent(android.view.MotionEvent.obtain(t, t + 80, android.view.MotionEvent.ACTION_UP, px, py, 0))
                            }
                            return@onPreviewKeyEvent true
                        }
                        if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent k in listOf(Key.DirectionLeft, Key.DirectionRight, Key.DirectionUp, Key.DirectionDown, Key.PageUp, Key.PageDown)
                        val step = 30f + minOf(ev.nativeKeyEvent.repeatCount, 12) * 8f
                        when (k) {
                            Key.DirectionLeft -> { px = (px - step).coerceAtLeast(0f); true }
                            Key.DirectionRight -> { px = (px + step).coerceAtMost(box.width.toFloat()); true }
                            Key.DirectionUp -> {
                                if (py - step > 0f) { py -= step; true }
                                else if (w.canScrollVertically(-1)) { w.scrollBy(0, -scrollStep); true }
                                else { py = 0f; false }   // أعلى الصفحة: ينتقل التركيز إلى شريط الأدوات
                            }
                            Key.DirectionDown -> {
                                if (py + step < box.height) { py += step; true }
                                else { if (w.canScrollVertically(1)) w.scrollBy(0, scrollStep); py = box.height.toFloat(); true }
                            }
                            Key.PageDown, Key.ChannelDown -> { w.scrollBy(0, scrollStep * 2); true }
                            Key.PageUp, Key.ChannelUp -> { w.scrollBy(0, -scrollStep * 2); true }
                            else -> false
                        }
                    }
            ) {
                if (pf) androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                    drawCircle(Color(0xAAD4AF37), 22f, androidx.compose.ui.geometry.Offset(px, py))
                    drawCircle(Color(0xFF101418), 22f, androidx.compose.ui.geometry.Offset(px, py), style = androidx.compose.ui.graphics.drawscope.Stroke(4f))
                    drawCircle(Color.White, 5f, androidx.compose.ui.geometry.Offset(px, py))
                }
            }
        }
    }
}
