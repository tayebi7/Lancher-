package com.tayebi.islamiclauncher

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.exoplayer.ExoPlayer

/** عنصر تشغيل موحد: اسم، تصنيف، صورة، رابط، نوع (vod/live/audio)، لغة، مصدر. */
data class PlayItem(
    val title: String, val url: String, val thumb: String = "", val kind: String = "vod",
    val sub: String = "", val lang: String = "", val source: String = "", val category: String = ""
)

/** المشغل الداخلي الموحد (Media3 ExoPlayer) لكل أقسام اللانشر: MP4/MKV/WebM/HLS/DASH + الصوت. */
class UPlayer(private val e: Engine) {
    var items by mutableStateOf<List<PlayItem>>(emptyList())
    var index by mutableIntStateOf(0)
    var visible by mutableStateOf(false)
    var active by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    var isPlaying by mutableStateOf(false)
    var buffering by mutableStateOf(false)
    var pos by mutableLongStateOf(0L)
    var dur by mutableLongStateOf(0L)
    var showUntil by mutableLongStateOf(0L)
    var info by mutableStateOf("")
    private var quality = 0
    private var exo: ExoPlayer? = null
    private var lastSave = 0L
    private val sp get() = e.s.sp
    val player: ExoPlayer? get() = exo
    val cur: PlayItem? get() = items.getOrNull(index)

    private fun ensure(): ExoPlayer {
        exo?.let { return it }
        val p = ExoPlayer.Builder(e.app).build()
        p.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) { isPlaying = playing }
            override fun onPlaybackStateChanged(state: Int) {
                buffering = state == Player.STATE_BUFFERING
                if (state == Player.STATE_ENDED && cur?.kind != "live") { if (index < items.size - 1) next() else { isPlaying = false; clearPos() } }
            }
            override fun onPlayerError(err: PlaybackException) {
                error = when (err.errorCode) {
                    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED, PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT -> "network"
                    PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED, PlaybackException.ERROR_CODE_DECODING_FAILED -> "format"
                    else -> "play"
                }
            }
        })
        exo = p
        return p
    }

    fun open(list: List<PlayItem>, start: Int = 0) {
        if (list.isEmpty()) return
        items = list; visible = true; active = true
        load(start.coerceIn(0, list.size - 1))
    }
    fun open(item: PlayItem) = open(listOf(item), 0)

    private fun key(it: PlayItem) = "upos_" + it.url.hashCode()
    private fun clearPos() { cur?.let { sp.edit().remove(key(it)).apply() } }

    fun load(i: Int) {
        val it = items.getOrNull(i) ?: return
        savePos()
        index = i; error = null; pos = 0; dur = 0; info = ""
        val p = ensure()
        p.setMediaItem(MediaItem.fromUri(Uri.parse(it.url)))
        val resume = if (it.kind != "live") sp.getLong(key(it), 0L) else 0L
        if (resume > 5000) p.seekTo(resume)
        p.prepare(); p.playWhenReady = true
        poke()
    }

    fun retry() { load(index) }
    fun poke() { showUntil = System.currentTimeMillis() + 4500 }
    fun toggle() { exo?.let { it.playWhenReady = !it.playWhenReady }; poke() }
    fun seekBy(ms: Long) { val p = exo ?: return; if (cur?.kind == "live") return; val t = (p.currentPosition + ms).coerceAtLeast(0); p.seekTo(if (p.duration > 0) t.coerceAtMost(p.duration - 500) else t); poke() }
    fun next() { if (index < items.size - 1) load(index + 1) else poke() }
    fun prev() { if (index > 0) load(index - 1) else poke() }

    fun tick() {
        val p = exo ?: return
        pos = p.currentPosition; dur = if (p.duration > 0) p.duration else 0
        val now = System.currentTimeMillis()
        if (now - lastSave > 5000) { lastSave = now; savePos() }
    }
    private fun savePos() {
        val p = exo ?: return; val c = cur ?: return
        if (c.kind == "live" || p.duration <= 60_000) return
        if (p.currentPosition > 5000 && p.currentPosition < p.duration - 15_000) sp.edit().putLong(key(c), p.currentPosition).apply()
    }

    /** الجودة: تلقائي ← 1080 ← 720 ← 480 */
    fun cycleQuality() {
        val p = exo ?: return
        quality = (quality + 1) % 4
        val h = intArrayOf(Int.MAX_VALUE, 1080, 720, 480)[quality]
        p.trackSelectionParameters = p.trackSelectionParameters.buildUpon().setMaxVideoSize(Int.MAX_VALUE, h).build()
        info = "Quality: " + if (quality == 0) "Auto" else "${h}p"; poke()
    }
    fun cycleSubs() {
        val p = exo ?: return
        val off = p.trackSelectionParameters.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT)
        val hasText = p.currentTracks.groups.any { it.type == C.TRACK_TYPE_TEXT }
        if (!hasText) { info = "No subtitles"; poke(); return }
        p.trackSelectionParameters = p.trackSelectionParameters.buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !off).build()
        info = if (off) "Subtitles: ON" else "Subtitles: OFF"; poke()
    }
    fun cycleAudio() {
        val p = exo ?: return
        val groups = p.currentTracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO && it.isSupported }
        if (groups.size < 2) { info = "Single audio track"; poke(); return }
        val curIdx = groups.indexOfFirst { it.isSelected }.coerceAtLeast(0)
        val g = groups[(curIdx + 1) % groups.size]
        p.trackSelectionParameters = p.trackSelectionParameters.buildUpon().setOverrideForType(TrackSelectionOverride(g.mediaTrackGroup, 0)).build()
        info = "Audio: " + (g.getTrackFormat(0).language ?: "#${(curIdx + 1) % groups.size + 1}"); poke()
    }

    /** رجوع: الصوت يستمر في الخلفية؛ الفيديو يُغلق. */
    fun back() {
        if (cur?.kind == "audio" && !(error != null)) visible = false else stop()
    }
    fun stop() {
        savePos()
        exo?.let { it.stop(); it.release() }; exo = null
        visible = false; active = false; isPlaying = false; error = null; items = emptyList()
    }
}
