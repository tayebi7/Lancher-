package com.tayebi.islamiclauncher

import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.MimeTypes
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.tayebi.islamiclauncher.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

enum class IView { Home, Live, Movies, Series, Favs, Recent, Settings, Detail }
enum class IOverlay { None, Controls, Channels, Audio, Subs, Quality }
class TrackOpt(val label: String, val selected: Boolean, val pick: () -> Unit)

/** وحدة IPTV PLAYER المستقلة: اشتراكات متعددة، مشغّل Media3/VLC، EPG، مفضلة، سجل، استئناف، قفل أبوي. */
class IptvState(private val e: Engine) {
    private val sp get() = e.s.sp
    private val dir = File(e.app.filesDir, "iptv_player").apply { mkdirs() }

    // ───── الاشتراكات ─────
    var subs by mutableStateOf(readSubs())
    var activeId by mutableStateOf(sp.getString("iptv_active", "") ?: "")
    val active: IptvSub? get() = subs.firstOrNull { it.id == activeId } ?: subs.firstOrNull()

    var live by mutableStateOf<List<IptvItem>>(emptyList())
    var movies by mutableStateOf<List<IptvItem>>(emptyList())
    var series by mutableStateOf<List<IptvItem>>(emptyList())
    var loading by mutableStateOf(false)
    var error by mutableStateOf("")
    private var loadedId = ""

    // ───── التنقل ─────
    var view by mutableStateOf(IView.Home)
    var group by mutableStateOf("")
    var query by mutableStateOf("")
    var detail by mutableStateOf<IptvItem?>(null)
    var episodes by mutableStateOf<List<IptvEp>>(emptyList())
    var season by mutableStateOf(1)
    var detailLoading by mutableStateOf(false)
    var addDialog by mutableStateOf(false)
    var editSub by mutableStateOf<IptvSub?>(null)
    var pinDialog by mutableStateOf("") // "" | "unlock" | "set" | "open"
    var sessionOk by mutableStateOf(false)
    var adultUnlocked by mutableStateOf(false)
    var busy by mutableStateOf("")

    // ───── إعدادات ─────
    var playerMode by mutableStateOf(sp.getString("iptv_player", "auto") ?: "auto")   // auto | exo | vlc
    var buffer by mutableStateOf(sp.getString("iptv_buffer", "normal") ?: "normal")   // low | normal | high
    var autoHours by mutableStateOf(sp.getInt("iptv_auto", 12))
    var pin by mutableStateOf(sp.getString("iptv_pin", "") ?: "")
    var lockModule by mutableStateOf(sp.getBoolean("iptv_lockmod", false))
    var resumeLast by mutableStateOf(sp.getBoolean("iptv_autolast", false))
    var xtFormat by mutableStateOf(sp.getString("iptv_fmt", "ts") ?: "ts")           // ts | m3u8
    var cardSize by mutableStateOf(sp.getInt("iptv_card", 1))                          // 0 small 1 normal 2 large
    var showLogos by mutableStateOf(sp.getBoolean("iptv_logos", true))

    fun setStr(k: String, v: String) { sp.edit().putString(k, v).apply() }
    fun setInt(k: String, v: Int) { sp.edit().putInt(k, v).apply() }
    fun setBool(k: String, v: Boolean) { sp.edit().putBoolean(k, v).apply() }

    // ───── مفضلة وسجل واستئناف ─────
    var favs by mutableStateOf(readItems("iptv_favs"))
    var recent by mutableStateOf(readItems("iptv_recent"))
    var last by mutableStateOf(readItems("iptv_last").firstOrNull())
    private var resumeMap = readResume()

    private fun readItems(k: String): List<IptvItem> = try {
        val a = JSONArray(sp.getString(k, "[]")); (0 until a.length()).map { IptvItem.from(a.getJSONObject(it)) }
    } catch (t: Exception) { emptyList() }
    private fun writeItems(k: String, l: List<IptvItem>) { val a = JSONArray(); l.forEach { a.put(it.toJson()) }; sp.edit().putString(k, a.toString()).apply() }
    private fun readResume(): MutableMap<String, Long> = try {
        val o = JSONObject(sp.getString("iptv_resume", "{}")); val m = HashMap<String, Long>(); o.keys().forEach { m[it] = o.optLong(it) }; m
    } catch (t: Exception) { HashMap() }
    private fun saveResume() { val o = JSONObject(); resumeMap.entries.toList().takeLast(300).forEach { o.put(it.key, it.value) }; sp.edit().putString("iptv_resume", o.toString()).apply() }

    fun isFav(i: IptvItem) = favs.any { it.key == i.key }
    fun toggleFav(i: IptvItem) {
        favs = if (isFav(i)) favs.filterNot { it.key == i.key } else favs + i
        writeItems("iptv_favs", favs)
    }
    fun resumePos(i: IptvItem) = resumeMap[i.key] ?: 0L
    private fun addRecent(i: IptvItem) {
        recent = (listOf(i) + recent.filterNot { it.key == i.key }).take(40)
        writeItems("iptv_recent", recent)
        if (i.kind == "live") { last = i; writeItems("iptv_last", listOf(i)) }
    }
    fun clearRecent() { recent = emptyList(); writeItems("iptv_recent", recent) }

    // ───── قراءة/كتابة الاشتراكات ─────
    private fun readSubs(): List<IptvSub> = try {
        val a = JSONArray(e.s.sp.getString("iptv_subs", "[]")); (0 until a.length()).map { IptvSub.from(a.getJSONObject(it)) }
    } catch (t: Exception) { emptyList() }
    private fun saveSubs() { val a = JSONArray(); subs.forEach { a.put(it.toJson()) }; sp.edit().putString("iptv_subs", a.toString()).putString("iptv_active", activeId).apply() }

    private fun cacheFile(id: String) = File(dir, "$id.json")

    private fun cacheWrite(id: String, l: List<IptvItem>, m: List<IptvItem>, s: List<IptvItem>) {
        val o = JSONObject()
        fun arr(x: List<IptvItem>) = JSONArray().also { a -> x.forEach { a.put(it.toJson()) } }
        o.put("live", arr(l)).put("movies", arr(m)).put("series", arr(s))
        cacheFile(id).writeText(o.toString())
    }

    private fun cacheRead(id: String): Triple<List<IptvItem>, List<IptvItem>, List<IptvItem>>? = try {
        val o = JSONObject(cacheFile(id).readText())
        fun rd(k: String): List<IptvItem> { val a = o.optJSONArray(k) ?: return emptyList(); return (0 until a.length()).map { IptvItem.from(a.getJSONObject(it)) } }
        Triple(rd("live"), rd("movies"), rd("series"))
    } catch (t: Exception) { null }

    private fun uid() = java.lang.Long.toString(System.currentTimeMillis(), 36) + (0..999).random()

    /** يجلب المحتوى من الخادم/الملف. يرمي استثناء عند الفشل. */
    private fun fetch(sub: IptvSub): Triple<List<IptvItem>, List<IptvItem>, List<IptvItem>> {
        return when (sub.type) {
            "xtream" -> {
                val x = XtreamApi(sub.url, sub.user, sub.pass)
                x.auth()
                val l = x.live(xtFormat)
                val m = runCatching { x.vod() }.getOrDefault(emptyList())
                val s = runCatching { x.series() }.getOrDefault(emptyList())
                Triple(l, m, s)
            }
            else -> {
                val text = if (sub.type == "file") File(dir, "${sub.id}.m3u").readText() else Net.text(sub.url)
                if (!text.contains("#EXTINF")) throw java.io.IOException("not-m3u")
                val all = M3u.parse(text)
                if (all.isEmpty()) throw java.io.IOException("empty")
                Triple(all.filter { it.kind == "live" }, all.filter { it.kind == "movie" }, all.filter { it.kind == "series" })
            }
        }
    }

    fun load(force: Boolean = false) {
        val sub = active ?: return
        if (!force && loadedId == sub.id && (live.isNotEmpty() || movies.isNotEmpty() || series.isNotEmpty())) return
        e.scope.launch {
            loading = true; error = ""
            val cached = withContext(Dispatchers.IO) { if (!force) cacheRead(sub.id) else null }
            if (cached != null) { live = cached.first; movies = cached.second; series = cached.third; loadedId = sub.id }
            val stale = force || cached == null || (autoHours > 0 && System.currentTimeMillis() - sub.updated > autoHours * 3_600_000L)
            if (stale) {
                try {
                    val r = withContext(Dispatchers.IO) { fetch(sub).also { cacheWrite(sub.id, it.first, it.second, it.third) } }
                    live = r.first; movies = r.second; series = r.third; loadedId = sub.id
                    subs = subs.map { if (it.id == sub.id) it.copy(updated = System.currentTimeMillis()) else it }; saveSubs()
                } catch (t: Exception) {
                    if (cached == null) { live = emptyList(); movies = emptyList(); series = emptyList() }
                    error = friendly(t)
                }
            }
            loading = false
            loadEpg(sub)
        }
    }

    private fun friendly(t: Throwable) = when {
        t.message == "auth" -> "AUTH"
        t.message == "not-m3u" || t.message == "empty" -> "FORMAT"
        t.message?.startsWith("HTTP") == true -> t.message!!
        else -> "NET"
    }

    // ───── إضافة وتعديل وحذف ─────
    /** يختبر الاشتراك أولاً: لا يُحفظ اشتراك لا يعمل. */
    fun addSub(sub0: IptvSub, onDone: (String?) -> Unit) {
        e.scope.launch {
            busy = "…"
            try {
                val sub = if (sub0.id.isBlank()) sub0.copy(id = uid()) else sub0
                val r = withContext(Dispatchers.IO) {
                    var info = ""
                    if (sub.type == "xtream") info = XtreamApi(sub.url, sub.user, sub.pass).auth()
                    val f = fetch(sub)
                    if (sub.type == "xtream" && f.first.isEmpty() && f.second.isEmpty() && f.third.isEmpty()) throw java.io.IOException("empty")
                    cacheWrite(sub.id, f.first, f.second, f.third)
                    Pair(f, info)
                }
                var s2 = sub.copy(updated = System.currentTimeMillis(), info = r.second)
                if (s2.type == "m3u" && s2.epg.isBlank()) {
                    s2 = s2.copy(epg = runCatching { withContext(Dispatchers.IO) { M3u.header(Net.text(s2.url).take(2000)).orEmpty() } }.getOrDefault(""))
                }
                subs = subs.filterNot { it.id == s2.id } + s2
                activeId = s2.id; saveSubs()
                live = r.first.first; movies = r.first.second; series = r.first.third; loadedId = s2.id
                epg = null; epgFor = ""
                loadEpg(s2)
                busy = ""; onDone(null)
            } catch (t: Exception) { busy = ""; onDone(friendly(t)) }
        }
    }

    fun deleteSub(sub: IptvSub) {
        subs = subs.filterNot { it.id == sub.id }
        if (activeId == sub.id) { activeId = subs.firstOrNull()?.id ?: ""; live = emptyList(); movies = emptyList(); series = emptyList(); loadedId = ""; epg = null }
        saveSubs(); runCatching { cacheFile(sub.id).delete(); File(dir, "${sub.id}.m3u").delete() }
        if (activeId.isNotBlank()) load()
    }

    fun setActive(sub: IptvSub) {
        activeId = sub.id; saveSubs(); live = emptyList(); movies = emptyList(); series = emptyList(); loadedId = ""; epg = null; epgFor = ""
        group = ""; query = ""
        load()
    }

    fun importUri(uri: Uri) {
        e.scope.launch {
            busy = "…"
            try {
                val (text, name) = withContext(Dispatchers.IO) {
                    val t = e.app.contentResolver.openInputStream(uri)!!.use { it.readBytes().toString(Charsets.UTF_8) }
                    var n = "M3U"
                    e.app.contentResolver.query(uri, null, null, null, null)?.use { c -> if (c.moveToFirst()) { val i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME); if (i >= 0) n = c.getString(i).substringBeforeLast('.') } }
                    t to n
                }
                if (text.trimStart().startsWith("{")) { busy = ""; restore(text); return@launch }
                val id = uid()
                withContext(Dispatchers.IO) { File(dir, "$id.m3u").writeText(text) }
                busy = ""
                addSub(IptvSub(id, name, "file", "file://$id"), { err -> if (err != null) { e.toast(errText(err)); File(dir, "$id.m3u").delete() } else e.toast(e.t("saved")) })
            } catch (t: Exception) { busy = ""; e.toast(errText("NET")) }
        }
    }

    fun errText(code: String) = when (code) {
        "AUTH" -> when (e.s.lang.value) { "ar" -> "بيانات الدخول غير صحيحة أو الاشتراك منتهٍ"; "fr" -> "Identifiants invalides ou abonnement expiré"; else -> "Invalid credentials or expired subscription" }
        "FORMAT" -> when (e.s.lang.value) { "ar" -> "الملف أو الرابط ليس قائمة M3U صالحة"; "fr" -> "Ce n'est pas une liste M3U valide"; else -> "Not a valid M3U playlist" }
        else -> when (e.s.lang.value) { "ar" -> "تعذّر الاتصال: $code"; "fr" -> "Connexion impossible: $code"; else -> "Connection failed: $code" }
    }

    // ───── EPG ─────
    var epg by mutableStateOf<Epg?>(null)
    private var epgFor = ""
    private var epgAt = 0L

    fun loadEpg(sub: IptvSub) {
        val url = when {
            sub.type == "xtream" -> XtreamApi(sub.url, sub.user, sub.pass).epgUrl()
            sub.epg.isNotBlank() -> sub.epg
            else -> return
        }
        if (epgFor == sub.id && System.currentTimeMillis() - epgAt < 6 * 3_600_000L) return
        e.scope.launch {
            try {
                val g = withContext(Dispatchers.IO) { Net.open(url, 120000).use { Xmltv.parse(it, System.currentTimeMillis()) } }
                epg = g; epgFor = sub.id; epgAt = System.currentTimeMillis()
            } catch (t: Throwable) { /* EPG اختياري: لا نُزعج المستخدم */ }
        }
    }

    fun now(i: IptvItem): Prog? { val n = e.nowMs; return epg?.forItem(i)?.firstOrNull { it.start <= n && it.end > n } }
    fun next(i: IptvItem): Prog? { val n = e.nowMs; return epg?.forItem(i)?.firstOrNull { it.start > n } }

    init {
        // تحديث تلقائي دوري ما دام التطبيق يعمل
        e.scope.launch {
            while (true) {
                delay(30 * 60_000L)
                val a = active ?: continue
                if (autoHours > 0 && System.currentTimeMillis() - a.updated > autoHours * 3_600_000L && playing == null) load(force = true)
            }
        }
    }

    // ───── قفل أبوي ─────
    private val adultWords = listOf("xxx", "adult", "porn", "18+", "+18", "sex", "للكبار", "erotic")
    fun isAdult(g: String) = adultWords.any { g.lowercase().contains(it) }
    fun hidden(g: String) = pin.isNotBlank() && !adultUnlocked && isAdult(g)
    fun changePin(p: String) { pin = p; setStr("iptv_pin", p); if (p.isBlank()) { lockModule = false; setBool("iptv_lockmod", false) } }
    val needsPin: Boolean get() = lockModule && pin.isNotBlank() && !sessionOk

    // ───── التنقل ─────
    fun onOpen() {
        if (subs.isNotEmpty()) load()
        if (resumeLast && playing == null && !needsPin) last?.let { play(it, live.filter { x -> x.group == it.group }) }
    }

    fun openSection(v: IView) { view = v; group = ""; query = ""; if (subs.isNotEmpty()) load() }

    fun openDetail(i: IptvItem) {
        detail = i; view = IView.Detail; episodes = emptyList(); season = 1
        val sub = active ?: return
        if (sub.type != "xtream") return
        if (i.kind == "series" && i.xid.isNotBlank()) {
            detailLoading = true
            e.scope.launch {
                try {
                    val r = withContext(Dispatchers.IO) { XtreamApi(sub.url, sub.user, sub.pass).seriesInfo(i) }
                    detail = r.first; episodes = r.second; season = r.second.firstOrNull()?.season ?: 1
                } catch (t: Exception) { e.toast(errText("NET")) }
                detailLoading = false
            }
        } else if (i.kind == "movie" && i.xid.isNotBlank() && i.plot.isBlank()) {
            e.scope.launch { detail = withContext(Dispatchers.IO) { XtreamApi(sub.url, sub.user, sub.pass).vodInfo(i) } }
        }
    }

    /** true إذا استهلك الرجوع. */
    fun onBack(): Boolean {
        if (playing != null) {
            if (overlay != IOverlay.None) { overlay = IOverlay.None; return true }
            stopPlayback(); return true
        }
        if (addDialog || editSub != null || pinDialog.isNotEmpty()) { addDialog = false; editSub = null; pinDialog = ""; return true }
        if (view == IView.Detail) { view = if (detail?.kind == "series") IView.Series else IView.Movies; detail = null; return true }
        if (view != IView.Home) { view = IView.Home; query = ""; group = ""; return true }
        return false
    }

    // ───── المشغّل ─────
    var playing by mutableStateOf<IptvItem?>(null)
    var queue by mutableStateOf<List<IptvItem>>(emptyList())
    var overlay by mutableStateOf(IOverlay.None)
    var status by mutableStateOf("")          // "" | loading | retry:n | failed
    var useVlc by mutableStateOf(false)
    var vlcReady by mutableStateOf(false)
    var posMs by mutableStateOf(0L)
    var durMs by mutableStateOf(0L)
    var isPaused by mutableStateOf(false)
    var volume by mutableStateOf(1f)
    var bannerAt by mutableStateOf(0L)
    private var retries = 0
    private var retryJob: Job? = null
    private var builtBuffer = ""

    val vlc by lazy { VlcEngine(e.app).also { v ->
        v.onPlaying = { vlcReady = true; status = ""; retries = 0 }
        v.onError = { onFail() }
    } }

    private var _exo: ExoPlayer? = null
    val exo: ExoPlayer get() {
        if (_exo == null || builtBuffer != buffer) {
            runCatching { _exo?.release() }
            val (minB, maxB) = when (buffer) { "low" -> 8000 to 20000; "high" -> 40000 to 120000; else -> 20000 to 50000 }
            val lc = DefaultLoadControl.Builder().setBufferDurationsMs(minB, maxB, 2500, 5000).build()
            _exo = ExoPlayer.Builder(e.app).setLoadControl(lc).build().also { p ->
                p.addListener(object : Player.Listener {
                    override fun onPlayerError(error: PlaybackException) { if (!useVlc) onFail() }
                    override fun onPlaybackStateChanged(state: Int) {
                        if (useVlc) return
                        when (state) {
                            Player.STATE_READY -> { status = ""; retries = 0 }
                            Player.STATE_BUFFERING -> if (status.isEmpty()) status = "loading"
                            Player.STATE_ENDED -> if (playing?.kind == "live") onFail()
                        }
                    }
                })
            }
            builtBuffer = buffer
        }
        return _exo!!
    }

    fun play(i: IptvItem, list: List<IptvItem> = emptyList(), fromStart: Boolean = false) {
        if (i.url.startsWith("xtream-series://")) { openDetail(i); return }
        e.audio.player.pause()
        e.channels.stop()
        retryJob?.cancel(); retries = 0
        playing = i
        queue = if (i.kind == "live") list.ifEmpty { live } else emptyList()
        overlay = IOverlay.None; status = "loading"; posMs = 0; durMs = 0; isPaused = false
        bannerAt = System.currentTimeMillis()
        addRecent(i)
        startSource(i, if (fromStart || i.kind == "live") 0L else resumePos(i))
    }

    private fun startSource(i: IptvItem, startAt: Long) {
        val vlcFirst = playerMode == "vlc"
        useVlc = vlcFirst; vlcReady = false
        if (vlcFirst) { runCatching { exo.stop() }; startVlc(i, startAt) } else startExo(i, startAt)
    }

    private fun startExo(i: IptvItem, startAt: Long) {
        try {
            val f = DefaultHttpDataSource.Factory().setAllowCrossProtocolRedirects(true)
                .setConnectTimeoutMs(15000).setReadTimeoutMs(25000).setUserAgent(Net.UA)
            val mi = MediaItem.Builder().setUri(i.url).apply { if (i.url.substringBefore('?').lowercase().endsWith(".m3u8")) setMimeType(MimeTypes.APPLICATION_M3U8) }.build()
            val p = exo
            p.setMediaSource(DefaultMediaSourceFactory(f).createMediaSource(mi), if (startAt > 10_000) startAt else 0L)
            p.volume = volume
            p.prepare(); p.playWhenReady = true
        } catch (t: Throwable) { onFail() }
    }

    private fun startVlc(i: IptvItem, startAt: Long) {
        runCatching {
            vlc.play(i.url, Net.UA, "")
            if (startAt > 10_000) e.scope.launch { delay(1500); vlc.seekTo(startAt) }
        }.onFailure { status = "failed" }
    }

    private fun onFail() {
        val i = playing ?: return
        e.scope.launch {
            if (i.kind == "live" && retries < 4) {
                retries++
                status = "retry:$retries"
                retryJob?.cancel()
                retryJob = e.scope.launch {
                    delay(1500L * retries)
                    if (playing?.key == i.key) {
                        // بعد محاولتين نجرّب المشغّل الآخر (وضع تلقائي)
                        if (playerMode == "auto" && retries >= 2 && !useVlc) { runCatching { exo.stop() }; useVlc = true; vlcReady = false; startVlc(i, 0L) }
                        else if (useVlc) startVlc(i, 0L) else startExo(i, 0L)
                    }
                }
            } else if (playerMode == "auto" && !useVlc) {
                runCatching { exo.stop() }; useVlc = true; vlcReady = false; status = "loading"; startVlc(i, posMs)
            } else status = "failed"
        }
    }

    fun retryNow() { val i = playing ?: return; retries = 0; status = "loading"; startSource(i, 0L) }

    fun stopPlayback() {
        retryJob?.cancel()
        saveProgress()
        playing = null; overlay = IOverlay.None; status = ""
        runCatching { _exo?.stop() }
        if (useVlc) { runCatching { vlc.stop() }; vlc.detach() }
        useVlc = false
    }

    private var lastSave = 0L
    fun poll() {
        if (playing == null) return
        if (useVlc) { posMs = vlc.time; durMs = vlc.length.coerceAtLeast(0); isPaused = !vlc.playing && vlcReady }
        else { val p = _exo ?: return; posMs = p.currentPosition; durMs = if (p.duration > 0) p.duration else 0L; isPaused = !p.playWhenReady }
        if (System.currentTimeMillis() - lastSave > 8000) { lastSave = System.currentTimeMillis(); saveProgress() }
    }

    private fun saveProgress() {
        val i = playing ?: return
        if (i.kind == "live") return
        if (durMs > 0 && posMs > durMs - 30_000) resumeMap.remove(i.key) else if (posMs > 10_000) resumeMap[i.key] = posMs
        saveResume()
    }

    fun togglePause() {
        if (useVlc) { if (vlc.playing) vlc.pause() else vlc.resume() }
        else { val p = exo; p.playWhenReady = !p.playWhenReady }
        poll()
    }

    fun seekBy(ms: Long) {
        if (playing?.kind == "live") return
        val t = (posMs + ms).coerceIn(0, if (durMs > 0) durMs else Long.MAX_VALUE)
        if (useVlc) vlc.seekTo(t) else exo.seekTo(t)
        posMs = t
    }

    fun zap(delta: Int) {
        val i = playing ?: return
        if (i.kind != "live" || queue.isEmpty()) return
        val idx = queue.indexOfFirst { it.key == i.key }
        val n = queue[(((if (idx < 0) 0 else idx) + delta) % queue.size + queue.size) % queue.size]
        if (hidden(n.group)) return
        play(n, queue)
    }

    fun changeVolume(v: Float) {
        volume = v.coerceIn(0f, 1f)
        if (useVlc) vlc.setVolume((volume * 100).toInt()) else _exo?.volume = volume
    }

    // ───── المسارات: صوت / ترجمة / جودة ─────
    private fun fmtLabel(f: androidx.media3.common.Format, fallback: String): String {
        val parts = listOfNotNull(f.label, f.language?.takeIf { it != "und" }?.let { java.util.Locale(it).displayLanguage })
        val base = parts.distinct().joinToString(" · ").ifBlank { fallback }
        return if (f.channelCount > 0 && f.sampleMimeType?.startsWith("audio") == true) "$base (${f.channelCount}ch)" else base
    }

    fun audioOpts(): List<TrackOpt> {
        if (useVlc) {
            val cur = vlc.audioTrack()
            return vlc.audioTracks().filter { it.first >= 0 }.map { (id, n) -> TrackOpt(n, id == cur) { vlc.setAudioTrack(id) } }
        }
        val p = exo; val out = ArrayList<TrackOpt>()
        p.currentTracks.groups.forEach { g ->
            if (g.type == androidx.media3.common.C.TRACK_TYPE_AUDIO) for (k in 0 until g.length) if (g.isTrackSupported(k)) {
                val f = g.getTrackFormat(k)
                out += TrackOpt(fmtLabel(f, "Audio ${out.size + 1}"), g.isTrackSelected(k)) {
                    p.trackSelectionParameters = p.trackSelectionParameters.buildUpon().setOverrideForType(TrackSelectionOverride(g.mediaTrackGroup, k)).build()
                }
            }
        }
        return out
    }

    fun subOpts(offLabel: String): List<TrackOpt> {
        if (useVlc) {
            val cur = vlc.spuTrack()
            return vlc.spuTracks().map { (id, n) -> TrackOpt(if (id < 0) offLabel else n, id == cur) { vlc.setSpuTrack(id) } }
        }
        val p = exo; val out = ArrayList<TrackOpt>()
        val disabled = p.trackSelectionParameters.disabledTrackTypes.contains(androidx.media3.common.C.TRACK_TYPE_TEXT)
        var any = false
        p.currentTracks.groups.forEach { g ->
            if (g.type == androidx.media3.common.C.TRACK_TYPE_TEXT) for (k in 0 until g.length) if (g.isTrackSupported(k)) {
                any = true
                out += TrackOpt(fmtLabel(g.getTrackFormat(k), "Sub ${out.size + 1}"), !disabled && g.isTrackSelected(k)) {
                    p.trackSelectionParameters = p.trackSelectionParameters.buildUpon().setTrackTypeDisabled(androidx.media3.common.C.TRACK_TYPE_TEXT, false)
                        .setOverrideForType(TrackSelectionOverride(g.mediaTrackGroup, k)).build()
                }
            }
        }
        if (any) out.add(0, TrackOpt(offLabel, disabled) {
            p.trackSelectionParameters = p.trackSelectionParameters.buildUpon().setTrackTypeDisabled(androidx.media3.common.C.TRACK_TYPE_TEXT, true).build()
        })
        return out
    }

    fun qualityOpts(autoLabel: String): List<TrackOpt> {
        if (useVlc) return emptyList()
        val p = exo; val out = ArrayList<TrackOpt>()
        var anySel = false
        p.currentTracks.groups.forEach { g ->
            if (g.type == androidx.media3.common.C.TRACK_TYPE_VIDEO) for (k in 0 until g.length) if (g.isTrackSupported(k)) {
                val f = g.getTrackFormat(k)
                val lbl = if (f.height > 0) "${f.height}p" + (if (f.bitrate > 0) "  ${f.bitrate / 1000} kbps" else "") else "Video ${out.size + 1}"
                val forced = p.trackSelectionParameters.overrides.isNotEmpty() && p.trackSelectionParameters.overrides.keys.any { it == g.mediaTrackGroup }
                if (forced && g.isTrackSelected(k)) anySel = true
                out += TrackOpt(lbl, forced && g.isTrackSelected(k)) {
                    p.trackSelectionParameters = p.trackSelectionParameters.buildUpon().setOverrideForType(TrackSelectionOverride(g.mediaTrackGroup, k)).build()
                }
            }
        }
        if (out.size > 1 || out.isNotEmpty()) out.add(0, TrackOpt(autoLabel, !anySel) {
            p.trackSelectionParameters = p.trackSelectionParameters.buildUpon().clearOverridesOfType(androidx.media3.common.C.TRACK_TYPE_VIDEO).build()
        })
        return out
    }

    // ───── نسخ احتياطي ─────
    fun backupFile(): File = File(e.app.getExternalFilesDir(null) ?: e.app.filesDir, "iptv_backup.json")

    fun backup() {
        try {
            val o = JSONObject()
            o.put("iptv_backup", 1)
            o.put("subs", JSONArray().also { a -> subs.forEach { a.put(it.toJson()) } })
            o.put("favs", JSONArray().also { a -> favs.forEach { a.put(it.toJson()) } })
            o.put("recent", JSONArray().also { a -> recent.forEach { a.put(it.toJson()) } })
            o.put("resume", JSONObject(resumeMap as Map<*, *>))
            o.put("settings", JSONObject().put("player", playerMode).put("buffer", buffer).put("auto", autoHours).put("pin", pin)
                .put("lock", lockModule).put("autolast", resumeLast).put("fmt", xtFormat).put("card", cardSize).put("logos", showLogos))
            val f = backupFile(); f.parentFile?.mkdirs(); f.writeText(o.toString())
            e.toast((when (e.s.lang.value) { "ar" -> "تم الحفظ في: "; "fr" -> "Enregistré dans : "; else -> "Saved to: " }) + f.absolutePath)
        } catch (t: Exception) { e.toast(errText("IO")) }
    }

    fun restoreFromFile() {
        val f = backupFile()
        if (!f.exists()) { e.toast(when (e.s.lang.value) { "ar" -> "لا توجد نسخة احتياطية"; "fr" -> "Aucune sauvegarde"; else -> "No backup found" }); return }
        restore(f.readText())
    }

    fun restore(text: String) {
        try {
            val o = JSONObject(text)
            if (!o.has("iptv_backup")) throw java.io.IOException("format")
            fun list(k: String): List<JSONObject> { val a = o.optJSONArray(k) ?: return emptyList(); return (0 until a.length()).map { a.getJSONObject(it) } }
            subs = list("subs").map { IptvSub.from(it) }
            favs = list("favs").map { IptvItem.from(it) }; writeItems("iptv_favs", favs)
            recent = list("recent").map { IptvItem.from(it) }; writeItems("iptv_recent", recent)
            resumeMap = HashMap<String, Long>().also { m -> o.optJSONObject("resume")?.let { r -> r.keys().forEach { k -> m[k] = r.optLong(k) } } }; saveResume()
            o.optJSONObject("settings")?.let { st ->
                playerMode = st.optString("player", "auto"); setStr("iptv_player", playerMode)
                buffer = st.optString("buffer", "normal"); setStr("iptv_buffer", buffer)
                autoHours = st.optInt("auto", 12); setInt("iptv_auto", autoHours)
                changePin(st.optString("pin")); lockModule = st.optBoolean("lock"); setBool("iptv_lockmod", lockModule)
                resumeLast = st.optBoolean("autolast"); setBool("iptv_autolast", resumeLast)
                xtFormat = st.optString("fmt", "ts"); setStr("iptv_fmt", xtFormat)
                cardSize = st.optInt("card", 1); setInt("iptv_card", cardSize)
                showLogos = st.optBoolean("logos", true); setBool("iptv_logos", showLogos)
            }
            activeId = subs.firstOrNull()?.id ?: ""; saveSubs()
            live = emptyList(); movies = emptyList(); series = emptyList(); loadedId = ""
            e.toast(e.t("saved"))
            // المحتوى المخزّن مؤقتاً غير مضمّن في النسخة: يُحمَّل من الخوادم
            if (subs.isNotEmpty()) load(force = true)
        } catch (t: Exception) { e.toast(errText("FORMAT")) }
    }
}
