package com.tayebi.islamiclauncher.ui

import android.Manifest
import android.content.pm.PackageManager
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.tayebi.islamiclauncher.Engine
import com.tayebi.islamiclauncher.Screen
import kotlinx.coroutines.delay
import org.json.JSONArray
import java.util.Locale

private fun readAsset(c: android.content.Context, name: String): JSONArray = try {
    JSONArray(c.assets.open(name).bufferedReader(Charsets.UTF_8).use { it.readText() })
} catch (t: Throwable) { JSONArray() }

private fun strList(a: org.json.JSONArray?): List<String> = if (a == null) emptyList() else List(a.length()) { a.getString(it) }

// ───────────── قسم المرأة ─────────────
@Composable
fun WomenScreen(e: Engine) {
    val ctx = LocalContext.current
    val sp = remember { ctx.getSharedPreferences("islamic_launcher", android.content.Context.MODE_PRIVATE) }
    var section by remember { mutableIntStateOf(sp.getInt("women_section", 0).coerceIn(0, 2)) }
    var tick by remember { mutableIntStateOf(0) }
    val fr = remember { FocusRequester() }
    LaunchedEffect(Unit) { delay(200); runCatching { fr.requestFocus() } }
    LaunchedEffect(section) {
        sp.edit().putInt("women_section", section).apply()
        while (true) { delay(30_000); tick++ }
    }
    val recipes = remember { readAsset(ctx, "recipes.json") }
    val tips = remember { readAsset(ctx, "health_tips.json") }
    val titles = listOf(s("women_mirror"), s("women_cooking"), s("women_health"))
    Column(
        Modifier.fillMaxSize().padding(start = 56.u, end = 40.u, top = 80.u, bottom = 70.u)
            .focusRequester(fr).focusable()
            .onPreviewKeyEvent { ev ->
                if (ev.type != KeyEventType.KeyDown) false
                else when (ev.key) {
                    Key.DirectionLeft -> { section = (section + 2) % 3; tick = 0; true }
                    Key.DirectionRight -> { section = (section + 1) % 3; tick = 0; true }
                    Key.DirectionCenter, Key.Enter -> { tick++; true }
                    else -> false
                }
            }
    ) {
        T("👩 " + s("women"), 56, C.Gold, FontWeight.Bold)
        Spacer(Modifier.height(14.u))
        Row(horizontalArrangement = Arrangement.spacedBy(14.u), verticalAlignment = Alignment.CenterVertically) {
            T("◀", 30, C.Gold)
            titles.forEachIndexed { i, t ->
                Box(Modifier.background(if (i == section) C.Gold else Color(0x99081A3C), RoundedCornerShape(24.u)).padding(horizontal = 28.u, vertical = 10.u)) {
                    T(t, 28, if (i == section) C.Navy else C.White, FontWeight.Bold, maxLines = 1)
                }
            }
            T("▶", 30, C.Gold)
        }
        Spacer(Modifier.height(18.u))
        Box(Modifier.weight(1f).fillMaxWidth().background(Color(0x66081A3C), RoundedCornerShape(26.u)).padding(26.u)) {
            when (section) {
                0 -> MirrorView()
                1 -> if (recipes.length() == 0) T(s("no_data"), 30) else {
                    val r = recipes.getJSONObject(tick % recipes.length())
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                        T(r.getString("title"), 40, C.GoldSoft, FontWeight.Bold)
                        T("⏱ ${r.optString("prep")} · 🔥 ${r.optString("cook")} · 🍽 ${r.optString("servings")}", 24, C.White)
                        Spacer(Modifier.height(10.u))
                        strList(r.optJSONArray("ingredients")).forEach { T("• $it", 26, C.White) }
                        Spacer(Modifier.height(10.u))
                        strList(r.optJSONArray("steps")).forEachIndexed { i, st -> T("${i + 1}. $st", 26, C.GoldSoft) }
                        Spacer(Modifier.height(8.u))
                        T("fifi.cooking", 18, Color(0xAAFFFFFF))
                    }
                }
                else -> if (tips.length() == 0) T(s("no_data"), 30) else {
                    val t = tips.getJSONObject(tick % tips.length())
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                        T("❓ " + t.getString("q"), 32, C.GoldSoft, FontWeight.Bold)
                        Spacer(Modifier.height(14.u))
                        T(t.getString("a"), 30, C.White)
                        Spacer(Modifier.height(14.u))
                        T(s("women_health_note"), 20, Color(0xFFFFB4A9))
                        T("Arabic-Nutrition-QA", 18, Color(0xAAFFFFFF))
                    }
                }
            }
        }
    }
}

@Composable
private fun MirrorView() {
    val ctx = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var granted by remember { mutableStateOf(ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    val hasCam = remember { ctx.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY) || ctx.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_EXTERNAL) }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(granted) { if (!granted && hasCam) runCatching { launcher.launch(Manifest.permission.CAMERA) } }
    if (!hasCam || failed) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { T(s("no_camera"), 34, C.GoldSoft, align = TextAlign.Center) }
    } else if (!granted) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { T(s("camera_permission"), 32, C.GoldSoft, align = TextAlign.Center) }
    } else {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { c ->
                PreviewView(c).apply {
                    scaleX = -1f // مرآة: قلب أفقي
                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    val f = ProcessCameraProvider.getInstance(c)
                    f.addListener({
                        try {
                            val p = f.get()
                            val pv = Preview.Builder().build().also { it.setSurfaceProvider(surfaceProvider) }
                            p.unbindAll()
                            val sel = when {
                                p.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) -> CameraSelector.DEFAULT_FRONT_CAMERA
                                p.availableCameraInfos.isNotEmpty() -> CameraSelector.Builder().addCameraFilter { it }.build()
                                else -> null
                            }
                            if (sel == null) failed = true else p.bindToLifecycle(owner, sel, pv)
                        } catch (t: Throwable) { failed = true }
                    }, ContextCompat.getMainExecutor(c))
                }
            },
            onRelease = { runCatching { ProcessCameraProvider.getInstance(ctx).get().unbindAll() } }
        )
    }
}

// ───────────── قسم الأطفال ─────────────
private val LETTERS = "ا ب ت ث ج ح خ د ذ ر ز س ش ص ض ط ظ ع غ ف ق ك ل م ن ه و ي".split(" ")

@Composable
fun KidsScreen(e: Engine) {
    val ctx = LocalContext.current
    val kids = remember { readAsset(ctx, "kids_recipes.json") }
    var open by remember { mutableIntStateOf(-1) }
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(Unit) {
        var t: TextToSpeech? = null
        t = TextToSpeech(ctx) { st -> if (st == TextToSpeech.SUCCESS) { runCatching { t?.language = Locale("ar") }; tts = t } }
        onDispose { runCatching { t?.stop(); t?.shutdown() } }
    }
    ScreenFrame("🧸 " + s("kids")) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.u)) {
            Button(s("quran"), Modifier.width(260.u)) { e.go(Screen.Quran) }
            Button(s("adhkar"), Modifier.width(260.u)) { e.go(Screen.Adhkar) }
            Button(s("names"), Modifier.width(260.u)) { e.go(Screen.Names) }
            Button(s("languages"), Modifier.width(260.u)) { e.go(Screen.Languages) }
        }
        Spacer(Modifier.height(14.u))
        T("🔤 " + s("kids_letters"), 30, C.GoldSoft, FontWeight.Bold)
        LazyVerticalGrid(GridCells.Fixed(14), Modifier.fillMaxWidth().height(170.u), horizontalArrangement = Arrangement.spacedBy(8.u), verticalArrangement = Arrangement.spacedBy(8.u)) {
            gridItems(LETTERS) { l ->
                FocusBox(Modifier.height(72.u), shape = RoundedCornerShape(16.u), onClick = { tts?.speak(l, TextToSpeech.QUEUE_FLUSH, null, "l") }) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { T(l, 40, C.GoldSoft, FontWeight.Bold) }
                }
            }
        }
        Spacer(Modifier.height(14.u))
        T("🍳 " + s("kids_cooking"), 30, C.GoldSoft, FontWeight.Bold)
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.u)) {
            items(kids.length()) { i ->
                val k = kids.getJSONObject(i)
                FocusBox(Modifier.fillMaxWidth(), focusScale = 1.01f, onClick = { open = if (open == i) -1 else i }) {
                    Column(Modifier.fillMaxWidth().padding(16.u)) {
                        T("${k.getString("title")}   ·   ${k.optInt("minutes")} ${s("minutes")}   ·   ${k.optString("ages")}", 28, C.White, FontWeight.Bold, maxLines = 1)
                        if (open == i) {
                            T(k.optString("intro"), 24, C.GoldSoft)
                            strList(k.optJSONArray("ingredients")).forEach { T("• $it", 24, C.White) }
                            strList(k.optJSONArray("steps")).forEachIndexed { n, st -> T("${n + 1}. $st", 24, C.GoldSoft) }
                            if (k.optString("tip").isNotBlank()) T("💡 " + k.optString("tip"), 22, C.White)
                        }
                    }
                }
            }
        }
    }
}
