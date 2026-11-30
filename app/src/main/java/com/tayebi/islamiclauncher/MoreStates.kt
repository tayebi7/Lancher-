package com.tayebi.islamiclauncher

import android.content.Context
import android.media.AudioAttributes as PlatformAudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.speech.tts.TextToSpeech
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.tayebi.islamiclauncher.data.*
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

// ───────────── القنوات ─────────────
/** بثّ يوتيوب: يُعرض داخل التطبيق (WebView) مع زر لفتحه في تطبيق يوتيوب/SmartTube. */
fun isYoutube(url: String) = url.contains("youtube.com/") || url.contains("youtu.be/")
fun youtubeId(url: String): String =
    Regex("(?:v=|youtu\\.be/|/live/|/embed/)([A-Za-z0-9_-]{11})").find(url)?.groupValues?.get(1).orEmpty()

class ChannelState(private val e: Engine) {
    private val repo = ChannelRepo(e.app)
    val keys = listOf("religious", "dz", "sp_dz", "sp_ar", "sp_world", "arabic")
    var useVlc by mutableStateOf(false)
    val vlc by lazy { VlcEngine(e.app).also { v ->
        v.onError = { markDead() }
        v.onPlaying = { vlcReady = true }
    } }
    var vlcReady by mutableStateOf(false)
    private val dead = HashSet<String>() // لا تُحفظ: القناة قد تعمل لاحقاً
    var tab by mutableIntStateOf(0)
    var data by mutableStateOf<Map<String, List<Channel>>>(emptyMap())
    var loading by mutableStateOf(false)
    var failed by mutableStateOf(false)
    var playing by mutableStateOf<Channel?>(null)

    fun list(): List<Channel> = data[keys[tab]].orEmpty().filter { it.url !in dead }

    private var lastLoad = 0L
    private val okUrls = HashMap<String, Long>() // رابط سليم -> وقت الفحص
    var checking by mutableStateOf(false)
    var checkedCount by mutableIntStateOf(0)
    var checkTotal by mutableIntStateOf(0)

    fun load(force: Boolean = false) {
        // تحديث تلقائي كل 12 ساعة عند فتح القسم
        val stale = System.currentTimeMillis() - lastLoad > 12 * 3600_000L
        if (loading || (data.isNotEmpty() && !force && !stale)) return
        loading = true; failed = false
        e.scope.launch {
            val r = try { repo.load(force || stale) } catch (t: Throwable) { null }
            if (r == null) { if (data.isEmpty()) failed = true } else { data = r; lastLoad = System.currentTimeMillis() }
            loading = false
            verify()
        }
    }

    /** إعادة الفحص: نمسح قائمة المخفية ونفحص الروابط من جديد. */
    fun recheck() { dead.clear(); okUrls.clear(); verify() }

    /** فحص سريع للروابط (HEAD ثم GET جزئي) وإخفاء الميت منها قبل عرضه. يعمل على جهاز المستخدم فيحترم القيود الجغرافية. */
    fun verify() {
        val now = System.currentTimeMillis()
        val todo = data[keys[tab]].orEmpty().filter { it.url !in dead && (okUrls[it.url] ?: 0L) < now - 12 * 3600_000L }
        if (todo.isEmpty() || checking) return
        checking = true; checkedCount = 0; checkTotal = todo.size
        e.scope.launch {
            val sem = kotlinx.coroutines.sync.Semaphore(8)
            kotlinx.coroutines.coroutineScope {
                todo.map { ch ->
                    launch(kotlinx.coroutines.Dispatchers.IO) {
                        sem.acquire()
                        try {
                            if (alive(ch)) okUrls[ch.url] = System.currentTimeMillis() else dead.add(ch.url)
                        } finally { sem.release(); checkedCount++ }
                    }
                }
            }
            checking = false
            // قد يتغيّر التبويب أثناء الفحص: نفحص التبويب الحالي أيضاً
            data = data.toMap()
            verify()
        }
    }

    private fun alive(ch: Channel): Boolean {
        if (isYoutube(ch.url)) return true
        fun req(method: String): Int? = try {
            val c = java.net.URL(ch.url).openConnection() as java.net.HttpURLConnection
            c.connectTimeout = 6000; c.readTimeout = 6000; c.instanceFollowRedirects = true
            c.requestMethod = method
            c.setRequestProperty("User-Agent", ch.ua.ifBlank { "Mozilla/5.0 (Linux; Android 11; TV)" })
            if (ch.referrer.isNotBlank()) c.setRequestProperty("Referer", ch.referrer)
            if (method == "GET") c.setRequestProperty("Range", "bytes=0-1023")
            val code = c.responseCode
            c.disconnect(); code
        } catch (t: Throwable) { null }
        val h = req("HEAD")
        if (h != null && h in 200..399) return true
        val g = req("GET") ?: return false
        return g in 200..399
    }

    val player: ExoPlayer by lazy {
        ExoPlayer.Builder(e.app)
            .setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build(), true)
            .build().also { p ->
                p.addListener(object : Player.Listener {
                    override fun onPlayerError(error: PlaybackException) {
                        val c = playing ?: return
                        if (useVlc) return
                        // ExoPlayer عجز عن القراءة: نجرّب مشغّل VLC المدمج قبل الاستسلام
                        runCatching { player.stop() }
                        useVlc = true; vlcReady = false
                        runCatching { vlc.play(c.url, c.ua, c.referrer) }.onFailure { markDead() }
                    }
                })
            }
    }

    /** القناة لا تعمل في المشغّلين: نخفيها في هذه الجلسة فقط ونُعلم المستخدم. */
    private fun markDead() {
        playing?.let { dead.add(it.url) }
        stop()
        e.toast(e.t("channel_unavailable"))
    }

    fun play(c: Channel) {
        e.audio.player.pause()
        playing = c; useVlc = false; vlcReady = false
        if (isYoutube(c.url)) { runCatching { player.stop() }; return }
        try {
            val f = DefaultHttpDataSource.Factory()
                .setAllowCrossProtocolRedirects(true)
                .setConnectTimeoutMs(15000).setReadTimeoutMs(20000)
                .setUserAgent(c.ua.ifBlank { "Mozilla/5.0 (Linux; Android 11; TV) IslamicTVLauncher" })
            if (c.referrer.isNotBlank()) f.setDefaultRequestProperties(mapOf("Referer" to c.referrer))
            player.setMediaSource(DefaultMediaSourceFactory(f).createMediaSource(MediaItem.fromUri(c.url)))
            player.prepare()
            player.playWhenReady = true
        } catch (t: Throwable) {
            stop(); e.toast(e.t("channel_unavailable"))
        }
    }

    fun stop() {
        playing = null
        runCatching { player.stop() }
        if (useVlc) runCatching { vlc.stop() }
        useVlc = false
    }
}

// ───────────── البودكاست ─────────────
class PodcastState(private val e: Engine) {
    var query by mutableStateOf("")
    var rss by mutableStateOf("")
    var results by mutableStateOf<List<Podcast>>(emptyList())
    var loading by mutableStateOf(false)
    var failed by mutableStateOf(false)
    var subs by mutableStateOf(readSubs())
    var current by mutableStateOf<Podcast?>(null)
    var episodes by mutableStateOf<List<Episode>>(emptyList())
    var nowTitle by mutableStateOf("")
    var nowUrl by mutableStateOf("")

    private fun readSubs(): List<Podcast> = try {
        val a = JSONArray(e.s.sp.getString("pod_subs", "[]"))
        (0 until a.length()).map { val o = a.getJSONObject(it); Podcast(o.optString("t"), o.optString("a"), o.optString("f"), o.optString("i")) }
    } catch (x: Exception) { emptyList() }

    private fun saveSubs() {
        val a = JSONArray()
        subs.forEach { a.put(JSONObject().put("t", it.title).put("a", it.author).put("f", it.feed).put("i", it.art)) }
        e.s.sp.edit().putString("pod_subs", a.toString()).apply()
    }

    fun isSub(p: Podcast) = subs.any { it.feed == p.feed }
    fun toggleSub(p: Podcast) { subs = if (isSub(p)) subs.filterNot { it.feed == p.feed } else subs + p; saveSubs() }

    fun search(q: String) {
        if (q.isBlank()) return
        loading = true; failed = false; current = null
        e.scope.launch {
            try { results = PodcastRepo.search(q.trim(), e.s.lang.value) } catch (t: Throwable) { failed = true; results = emptyList() }
            loading = false
        }
    }

    fun addRss() {
        val u = rss.trim()
        if (!u.startsWith("http")) { e.toast(e.t("rss_invalid")); return }
        loading = true
        e.scope.launch {
            try {
                val (p, eps) = PodcastRepo.episodes(u)
                if (eps.isEmpty()) e.toast(e.t("rss_invalid")) else {
                    val pod = Podcast(p?.title.orEmpty().ifBlank { u }, "", u, p?.art.orEmpty())
                    if (!isSub(pod)) toggleSub(pod)
                    open(pod); rss = ""
                }
            } catch (t: Throwable) { e.toast(e.t("rss_invalid")) }
            loading = false
        }
    }

    fun open(p: Podcast) {
        current = p; episodes = emptyList(); loading = true; failed = false
        e.scope.launch {
            try { episodes = PodcastRepo.episodes(p.feed).second } catch (t: Throwable) { failed = true }
            loading = false
        }
    }

    fun play(ep: Episode) {
        e.radio.current = null
        nowTitle = ep.title; nowUrl = ep.url
        e.audio.playStream(Uri.parse(ep.url))
    }

    fun back(): Boolean = if (current != null) { current = null; true } else false
}

// ───────────── الكاميرات ─────────────
data class Cam(val name: String, val url: String, val snap: String) {
    val isVideo get() = url.startsWith("rtsp", true) || url.startsWith("rtmp", true) || url.contains(".m3u8", true) || url.contains(".mp4", true)
    val imageUrl get() = snap.ifBlank { if (url.isNotBlank() && !isVideo) url else "" }
    val empty get() = url.isBlank() && snap.isBlank()
}

class CameraState(private val e: Engine) {
    var cams by mutableStateOf(read())
    var editing by mutableIntStateOf(-1)
    var full by mutableIntStateOf(-1)
    var count: Int
        get() = e.s.sp.getInt("cam_count", 4)
        set(v) { e.s.sp.edit().putInt("cam_count", v).apply(); countState = v }
    var countState by mutableIntStateOf(e.s.sp.getInt("cam_count", 4))

    private fun read(): List<Cam> {
        val out = MutableList(8) { Cam("", "", "") }
        try {
            val a = JSONArray(e.s.sp.getString("cams", "[]"))
            for (i in 0 until minOf(8, a.length())) { val o = a.getJSONObject(i); out[i] = Cam(o.optString("n"), o.optString("u"), o.optString("s")) }
        } catch (x: Exception) { }
        return out
    }

    fun save(i: Int, c: Cam) {
        cams = cams.toMutableList().also { it[i] = c }
        val a = JSONArray()
        cams.forEach { a.put(JSONObject().put("n", it.name).put("u", it.url).put("s", it.snap)) }
        e.s.sp.edit().putString("cams", a.toString()).apply()
    }

    /** أول كاميرا لها صورة ثابتة (Snapshot) تظهر في الواجهة الرئيسية. */
    fun homeSnap(): Cam? = cams.firstOrNull { it.imageUrl.isNotBlank() }
}

// ───────────── المنبه ─────────────
data class Alarm(val id: Long, val hour: Int, val minute: Int, val days: Int, val label: String, val enabled: Boolean) {
    /** days: بت لكل يوم (الاثنين = 1 … الأحد = 64)؛ 0 = مرة واحدة، 127 = يومياً */
    fun runsOn(d: DayOfWeek) = days == 0 || (days shr (d.value - 1)) and 1 == 1
}

class AlarmState(private val e: Engine) {
    var list by mutableStateOf(read())
    var ringing by mutableStateOf<Alarm?>(null)
    var editing by mutableStateOf<Alarm?>(null)
    var isNew by mutableStateOf(false)
    private var snoozeAt = 0L
    private var snoozeAlarm: Alarm? = null
    private var ringStart = 0L
    private var lastKey = ""
    private var mp: MediaPlayer? = null

    private fun read(): List<Alarm> = try {
        val a = JSONArray(e.s.sp.getString("alarms", "[]"))
        (0 until a.length()).map { val o = a.getJSONObject(it); Alarm(o.getLong("id"), o.getInt("h"), o.getInt("m"), o.getInt("d"), o.optString("l"), o.optBoolean("e", true)) }
    } catch (x: Exception) { emptyList() }

    private fun persist() {
        val a = JSONArray()
        list.forEach { a.put(JSONObject().put("id", it.id).put("h", it.hour).put("m", it.minute).put("d", it.days).put("l", it.label).put("e", it.enabled)) }
        e.s.sp.edit().putString("alarms", a.toString()).apply()
    }

    fun upsert(a: Alarm) { list = (list.filterNot { it.id == a.id } + a).sortedWith(compareBy({ it.hour }, { it.minute })); persist() }
    fun delete(a: Alarm) { list = list.filterNot { it.id == a.id }; persist() }
    fun toggle(a: Alarm) = upsert(a.copy(enabled = !a.enabled))
    fun startNew() { editing = Alarm(System.currentTimeMillis(), 7, 0, 127, "", true); isNew = true }

    /** يُستدعى كل ثانية من حلقة المحرّك. */
    fun tick(nowMs: Long) {
        val r = ringing
        if (r != null) {
            if (nowMs - ringStart > 5 * 60_000) stop() // يتوقف تلقائياً بعد 5 دقائق
            return
        }
        if (snoozeAt > 0 && nowMs >= snoozeAt) { val a = snoozeAlarm; snoozeAt = 0; snoozeAlarm = null; if (a != null) ring(a, nowMs); return }
        val z = ZoneId.systemDefault()
        val t = Instant.ofEpochMilli(nowMs).atZone(z)
        for (a in list) {
            if (!a.enabled || a.hour != t.hour || a.minute != t.minute || !a.runsOn(t.dayOfWeek)) continue
            val key = "${a.id}-${t.toLocalDate()}-${a.hour}:${a.minute}"
            if (key == lastKey) continue
            lastKey = key
            if (a.days == 0) upsert(a.copy(enabled = false)) // المرة الواحدة تتعطل بعد الرنين
            ring(a, nowMs)
            return
        }
    }

    private fun ring(a: Alarm, nowMs: Long) {
        ringing = a; ringStart = nowMs
        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM) ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            mp?.release()
            mp = MediaPlayer().apply {
                setAudioAttributes(PlatformAudioAttributes.Builder().setUsage(PlatformAudioAttributes.USAGE_ALARM).setContentType(PlatformAudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                setDataSource(e.app, uri)
                isLooping = true
                prepare(); start()
            }
        } catch (x: Exception) { }
    }

    fun stop() {
        runCatching { mp?.stop(); mp?.release() }
        mp = null; ringing = null
    }

    fun snooze(min: Int = 5) {
        val a = ringing ?: return
        stop()
        snoozeAlarm = a; snoozeAt = System.currentTimeMillis() + min * 60_000L
    }
}

// ───────────── التفسير ─────────────
class TafsirState(private val e: Engine) {
    private val repo = TafsirRepo(e.app)
    var edition by mutableIntStateOf(0)
    var surah by mutableIntStateOf(0)
    var items by mutableStateOf<List<TafsirItem>>(emptyList())
    var loading by mutableStateOf(false)
    var failed by mutableStateOf(false)

    fun open(n: Int) {
        surah = n; items = emptyList(); loading = true; failed = false
        val slug = TafsirRepo.EDITIONS[edition].first
        e.scope.launch {
            try { items = repo.surah(slug, n) } catch (t: Throwable) { failed = true }
            loading = false
        }
    }

    fun pickEdition(i: Int) { edition = i; if (surah > 0) open(surah) }
}

// ───────────── تعلم اللغات ─────────────
class LanguageState(private val e: Engine) {
    var lang by mutableIntStateOf(-1)      // -1 = اختيار اللغة
    var cat by mutableIntStateOf(-1)       // -1 = قائمة الدروس
    var quiz by mutableStateOf(false)
    var qIndex by mutableIntStateOf(0)
    var score by mutableIntStateOf(0)
    var picked by mutableIntStateOf(-1)
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    fun speak(text: String, tag: String) {
        val engine = tts ?: TextToSpeech(e.app) { st ->
            ttsReady = st == TextToSpeech.SUCCESS
        }.also { tts = it }
        if (!ttsReady) { e.toast(e.t("tts_missing")); return }
        val r = engine.setLanguage(Locale.forLanguageTag(tag))
        if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) { e.toast(e.t("tts_missing")); return }
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "lesson")
    }

    fun startQuiz() { quiz = true; qIndex = 0; score = 0; picked = -1 }

    fun back(): Boolean = when {
        quiz -> { quiz = false; true }
        cat >= 0 -> { cat = -1; true }
        lang >= 0 -> { lang = -1; true }
        else -> false
    }
}
