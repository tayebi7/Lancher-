package com.tayebi.islamiclauncher

import android.content.Context
import android.net.Uri
import org.videolan.libvlc.LibVLC
import org.videolan.libvlc.Media
import org.videolan.libvlc.MediaPlayer
import org.videolan.libvlc.util.VLCVideoLayout

/** مشغّل VLC المدمج: يُستخدم احتياطياً عندما يعجز ExoPlayer عن قراءة القناة. */
class VlcEngine(private val ctx: Context) {
    private var lib: LibVLC? = null
    private var mp: MediaPlayer? = null
    var onError: (() -> Unit)? = null
    var onPlaying: (() -> Unit)? = null

    private fun ensure(): MediaPlayer {
        mp?.let { return it }
        val l = LibVLC(ctx, arrayListOf("--network-caching=2000", "--clock-jitter=0", "--clock-synchro=0", "--no-drop-late-frames", "--no-skip-frames"))
        lib = l
        return MediaPlayer(l).also { p ->
            p.setEventListener { ev ->
                when (ev.type) {
                    MediaPlayer.Event.EncounteredError -> onError?.invoke()
                    MediaPlayer.Event.Playing -> onPlaying?.invoke()
                }
            }
            mp = p
        }
    }

    fun attach(layout: VLCVideoLayout) {
        val p = ensure()
        if (!p.vlcVout.areViewsAttached()) p.attachViews(layout, null, false, false)
    }

    fun detach() { runCatching { mp?.detachViews() } }

    fun play(url: String, ua: String, referrer: String) {
        val p = ensure()
        val m = Media(lib, Uri.parse(url))
        m.addOption(":http-user-agent=" + ua.ifBlank { "Mozilla/5.0 (Linux; Android 11; TV)" })
        if (referrer.isNotBlank()) m.addOption(":http-referrer=$referrer")
        m.addOption(":network-caching=2000")
        p.media = m
        m.release()
        p.play()
    }

    fun stop() { runCatching { mp?.stop() } }

    val time: Long get() = runCatching { mp?.time ?: 0L }.getOrDefault(0L)
    val length: Long get() = runCatching { mp?.length ?: 0L }.getOrDefault(0L)
    val playing: Boolean get() = runCatching { mp?.isPlaying == true }.getOrDefault(false)
    fun seekTo(ms: Long) { runCatching { mp?.time = ms } }
    fun pause() { runCatching { mp?.pause() } }
    fun resume() { runCatching { mp?.play() } }
    fun setVolume(v: Int) { runCatching { mp?.volume = v } }
    /** (id, اسم) */
    fun audioTracks(): List<Pair<Int, String>> = runCatching { mp?.audioTracks?.map { it.id to it.name } }.getOrNull().orEmpty()
    fun spuTracks(): List<Pair<Int, String>> = runCatching { mp?.spuTracks?.map { it.id to it.name } }.getOrNull().orEmpty()
    fun audioTrack(): Int = runCatching { mp?.audioTrack ?: -1 }.getOrDefault(-1)
    fun spuTrack(): Int = runCatching { mp?.spuTrack ?: -1 }.getOrDefault(-1)
    fun setAudioTrack(id: Int) { runCatching { mp?.audioTrack = id } }
    fun setSpuTrack(id: Int) { runCatching { mp?.spuTrack = id } }
}
