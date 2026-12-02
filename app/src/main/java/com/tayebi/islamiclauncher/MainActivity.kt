package com.tayebi.islamiclauncher

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.tayebi.islamiclauncher.ui.LauncherApp

class MainActivity : ComponentActivity() {
    private lateinit var engine: Engine
    private var locCb: ((Boolean) -> Unit)? = null
    private val permLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        locCb?.invoke(it)
        locCb = null
    }

    private val notifPerm = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    private val imagePicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) {
            }
            engine.onImagePicked(uri)
        }
    }

    private val filePicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) engine.iptv.importUri(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            engine = (application as App).engine
        } catch (t: Throwable) {
            CrashActivity.start(this, "Engine init failed:\n" + android.util.Log.getStackTraceString(t))
            finish()
            return
        }
        engine.pickImageLauncher = {
            try {
                imagePicker.launch(arrayOf("image/png", "image/jpeg", "image/webp"))
            } catch (e: Exception) {
                engine.toast(engine.t("no_file_browser"))
            }
        }
        engine.pickFileLauncher = {
            try {
                filePicker.launch(arrayOf("*/*"))
            } catch (e: Exception) {
                engine.toast(engine.t("no_file_browser"))
            }
        }
        WindowCompat.setDecorFitsSystemWindows(window, false)
        hideBars()
        intent.getStringExtra("screen")?.let { n -> Screen.values().firstOrNull { it.name.equals(n, true) }?.let { engine.go(it) } }
        engine.notifPermLauncher = {
            if (android.os.Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
            ) try { notifPerm.launch(Manifest.permission.POST_NOTIFICATIONS) } catch (_: Exception) { }
        }
        setContent { LauncherApp(engine, this) }
    }

    /** الأذان يُوقف بأي زر من الريموت دون إيقاف البث الجاري. */
    override fun dispatchKeyEvent(event: android.view.KeyEvent): Boolean {
        val e = engine
        if (event.action == android.view.KeyEvent.ACTION_DOWN && (e.audio.adhanPlaying || e.adhanBanner != null)) {
            e.stopAdhan()
            return true
        }
        if (::engine.isInitialized && engine.up.active && event.action == android.view.KeyEvent.ACTION_DOWN) {
            val u = engine.up
            when (event.keyCode) {
                android.view.KeyEvent.KEYCODE_MEDIA_STOP -> { u.stop(); return true }
                android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, android.view.KeyEvent.KEYCODE_MEDIA_PLAY, android.view.KeyEvent.KEYCODE_MEDIA_PAUSE -> { u.toggle(); return true }
                android.view.KeyEvent.KEYCODE_MEDIA_NEXT -> { u.next(); return true }
                android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS -> { u.prev(); return true }
                android.view.KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> { u.seekBy(30_000); return true }
                android.view.KeyEvent.KEYCODE_MEDIA_REWIND -> { u.seekBy(-30_000); return true }
            }
        }
        // أزرار الريموت للوسائط: إيقاف/تشغيل الصوت (بودكاست/راديو/قرآن) من أي شاشة
        if (::engine.isInitialized && event.action == android.view.KeyEvent.ACTION_DOWN && engine.ytChannel == null) {
            when (event.keyCode) {
                android.view.KeyEvent.KEYCODE_MEDIA_STOP -> { if (e.audio.isPlaying || e.podcast.nowTitle.isNotBlank()) { e.audio.stop(); e.podcast.nowTitle = ""; return true } }
                android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, android.view.KeyEvent.KEYCODE_MEDIA_PAUSE, android.view.KeyEvent.KEYCODE_MEDIA_PLAY ->
                    { if (e.audio.isPlaying || e.podcast.nowTitle.isNotBlank()) { e.audio.toggle(); return true } }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onDestroy() {
        if (::engine.isInitialized) engine.pickImageLauncher = null
        super.onDestroy()
    }

    override fun onResume() {
        super.onResume()
        if (::engine.isInitialized) hideBars()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Pressing HOME on the remote returns to the launcher home screen.
        if (::engine.isInitialized && intent.hasCategory(Intent.CATEGORY_HOME)) engine.go(Screen.Home)
        if (::engine.isInitialized) intent.getStringExtra("screen")?.let { n -> Screen.values().firstOrNull { it.name.equals(n, true) }?.let { engine.go(it) } }
    }

    private fun hideBars() {
        WindowInsetsControllerCompat(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    fun ensureLocationPermission(cb: (Boolean) -> Unit) {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            cb(true)
        } else {
            locCb = cb
            permLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }
}
