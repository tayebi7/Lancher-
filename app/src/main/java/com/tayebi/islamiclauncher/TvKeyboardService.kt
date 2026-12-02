package com.tayebi.islamiclauncher

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.inputmethodservice.InputMethodService
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.widget.Toast

/** لوحة مفاتيح خاصة (عربي / Français / English) تعمل بالريموت داخل كل التطبيقات. تُفعَّل من إعدادات لوحة المفاتيح في النظام. */
class TvKeyboardService : InputMethodService() {
    private var view: KbView? = null

    override fun onCreateInputView(): View = KbView(this).also { view = it }
    override fun onEvaluateInputViewShown(): Boolean = true
    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        view?.let { it.reset() }
    }

    private var rec: SpeechRecognizer? = null
    var listening = false

    /** إملاء صوتي: SpeechRecognizer. الإذن يُطلب عبر نشاط شفاف عند أول استعمال. */
    fun toggleVoice(lang: String) {
        if (listening) { rec?.stopListening(); listening = false; view?.invalidate(); return }
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            startActivity(Intent(this, MicPermissionActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) { Toast.makeText(this, "Speech recognition unavailable", Toast.LENGTH_LONG).show(); return }
        rec?.destroy()
        rec = SpeechRecognizer.createSpeechRecognizer(this).also { r ->
            r.setRecognitionListener(object : RecognitionListener {
                override fun onResults(b: Bundle?) { listening = false; view?.invalidate(); b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let { commit("$it ") } }
                override fun onError(error: Int) { listening = false; view?.invalidate(); Toast.makeText(this@TvKeyboardService, if (error == SpeechRecognizer.ERROR_NETWORK || error == SpeechRecognizer.ERROR_NETWORK_TIMEOUT) "Internet required" else "Voice error $error", Toast.LENGTH_SHORT).show() }
                override fun onReadyForSpeech(p: Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(v: Float) {}
                override fun onBufferReceived(b: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onPartialResults(b: Bundle?) {}
                override fun onEvent(t: Int, b: Bundle?) {}
            })
            val tag = when (lang) { "ar" -> "ar-DZ"; "fr" -> "fr-FR"; else -> "en-US" }
            r.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM).putExtra(RecognizerIntent.EXTRA_LANGUAGE, tag).putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false))
        }
        listening = true; view?.invalidate()
    }

    fun edit(id: Int) { currentInputConnection?.performContextMenuAction(id) }

    override fun onDestroy() { rec?.destroy(); super.onDestroy() }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        val v = view
        if (v != null && isInputViewShown && (keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER)) { v.centerUp(); return true }
        return super.onKeyUp(keyCode, event)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        val v = view
        if (v != null && isInputViewShown) {
            when (keyCode) {
                KeyEvent.KEYCODE_DPAD_LEFT -> { v.move(-1, 0); return true }
                KeyEvent.KEYCODE_DPAD_RIGHT -> { v.move(1, 0); return true }
                KeyEvent.KEYCODE_DPAD_UP -> { v.move(0, -1); return true }
                KeyEvent.KEYCODE_DPAD_DOWN -> { v.move(0, 1); return true }
                KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> { v.centerDown(event?.repeatCount ?: 0); return true }
                KeyEvent.KEYCODE_DEL -> { sendDel(); return true }
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    fun sendDel() { currentInputConnection?.deleteSurroundingText(1, 0) }
    fun commit(s: String) { currentInputConnection?.commitText(s, 1) }
    fun enter() {
        val ic = currentInputConnection ?: return
        val action = (currentInputEditorInfo?.imeOptions ?: 0) and EditorInfo.IME_MASK_ACTION
        if (action != EditorInfo.IME_ACTION_NONE && action != EditorInfo.IME_ACTION_UNSPECIFIED) ic.performEditorAction(action)
        else { ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER)); ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER)) }
    }

    class KbView(private val svc: TvKeyboardService) : View(svc) {
        private fun cp(x: String): List<String> { val o = ArrayList<String>(); var i = 0; while (i < x.length) { val n = Character.charCount(x.codePointAt(i)); o.add(x.substring(i, i + n)); i += n }; return o }
        private val layouts: Map<String, List<List<String>>> = mapOf(
            "ar" to listOf("1234567890", "ضصثقفغعهخحجد", "شسيبلاتنمكط", "ئءؤرىةوزظذ", "أإآ،؟.-/@").map { cp(it) },
            "fr" to listOf("1234567890", "azertyuiop", "qsdfghjklm", "wxcvbnéèàç", "êôùîâ,?.-@").map { cp(it) },
            "en" to listOf("1234567890", "qwertyuiop", "asdfghjkl", "zxcvbnm-'", ".,?!@/_:;").map { cp(it) },
            "sym" to listOf("1234567890", "!@#\$%^&*()", "-_=+[]{}\\|", "~`<>;:'\"€£", "،؟٪×÷/.,?").map { cp(it) },
            "emo" to listOf("😀😃😄😁😂😊😍😘🥰😎", "🤔😢😭😡😱🙏👍👎👏💪", "❤💔⭐🔥✨🎉🌙☀🌹🕌", "📖🤲☪📿🌴🌊⚽🏆📺🎵", "✅❌⚠❓❗➕➖➡⬅🔊").map { cp(it) }
        )
        private val ctrlRows = listOf(listOf("SHIFT", "SYM", "EMO", "MIC", "ALL", "COPY", "CUT", "PASTE"), listOf("LANG", "SPACE", "DEL", "ENTER"))
        private val alts = mapOf("e" to "éèêë", "a" to "àâä", "u" to "ùûü", "i" to "îï", "o" to "ôö", "c" to "ç", "ا" to "أإآ", "ه" to "ة", "ي" to "ى", "و" to "ؤ", "." to ",?!", "-" to "_–—")
        private var lang = "ar"
        private var layer = "ar"
        private var shift = false
        private var r = 1
        private var c = 0
        private var longDone = false
        private val bg = Paint().apply { color = Color.parseColor("#F00A1A3C") }
        private val key = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#33527A") }
        private val sel = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#D4AF37") }
        private val rec = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#C62828") }
        private val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD }
        private val rows get() = layouts.getValue(layer)
        private val nr get() = rows.size + ctrlRows.size
        private fun count(row: Int) = if (row >= rows.size) ctrlRows[row - rows.size].size else rows[row].size
        private fun label(row: Int, col: Int): String {
            if (row < rows.size) { val k = rows[row][col]; return if (shift && layer != "sym" && layer != "emo") k.uppercase() else k }
            return when (ctrlRows[row - rows.size][col]) {
                "SHIFT" -> if (shift) "⇧●" else "⇧"; "SYM" -> if (layer == "sym") "ABC" else "#+="; "EMO" -> "😀"; "MIC" -> if (svc.listening) "⏹" else "🎤"
                "ALL" -> "ALL"; "COPY" -> "COPY"; "CUT" -> "CUT"; "PASTE" -> "PASTE"
                "LANG" -> lang.uppercase(); "SPACE" -> "␣"; "DEL" -> "⌫"; else -> "⏎"
            }
        }

        fun reset() { r = 1; c = 0; invalidate() }

        fun move(dx: Int, dy: Int) {
            if (dy != 0) { r = (r + dy).coerceIn(0, nr - 1); c = c.coerceAtMost(count(r) - 1) }
            if (dx != 0) c = (c + dx).coerceIn(0, count(r) - 1)
            invalidate()
        }

        fun centerDown(rep: Int) {
            if (rep == 0) { longDone = false; return }
            if (rep == 1 && r < rows.size) {   // ضغطة مطوّلة: أحرف بديلة (é à ç ... / أ إ آ ...)
                val a = alts[rows[r][c].lowercase()]
                if (a != null) { svc.commit(if (shift) a.substring(0, 1).uppercase() else a.substring(0, 1)); longDone = true }
            }
        }
        fun centerUp() { if (!longDone) press(); longDone = false }

        fun press() {
            if (r < rows.size) {
                svc.commit(label(r, c)); if (shift) { shift = false }
            } else when (ctrlRows[r - rows.size][c]) {
                "SHIFT" -> shift = !shift
                "SYM" -> layer = if (layer == "sym") lang else "sym"
                "EMO" -> layer = if (layer == "emo") lang else "emo"
                "MIC" -> svc.toggleVoice(lang)
                "ALL" -> svc.edit(android.R.id.selectAll)
                "COPY" -> svc.edit(android.R.id.copy)
                "CUT" -> svc.edit(android.R.id.cut)
                "PASTE" -> svc.edit(android.R.id.paste)
                "LANG" -> { lang = when (lang) { "ar" -> "fr"; "fr" -> "en"; else -> "ar" }; layer = lang }
                "SPACE" -> svc.commit(" ")
                "DEL" -> svc.sendDel()
                else -> svc.enter()
            }
            r = r.coerceAtMost(nr - 1); c = c.coerceAtMost(count(r) - 1); invalidate()
        }

        override fun onMeasure(w: Int, h: Int) {
            val d = resources.displayMetrics
            setMeasuredDimension(MeasureSpec.getSize(w), (d.heightPixels * 0.36f).toInt())
        }

        private fun cell(row: Int, col: Int): RectF {
            val n = count(row)
            val gap = height * 0.012f
            val rh = (height - gap * (nr + 1)) / nr
            val maxN = 12
            val kw = (width * 0.60f) / maxN
            val isCtl = row >= rows.size
            val total = if (isCtl) width * 0.60f else kw * n
            val x0 = (width - total) / 2f
            val cw = if (isCtl) total / n else kw
            val top = gap + row * (rh + gap)
            return RectF(x0 + col * cw + gap / 2, top, x0 + (col + 1) * cw - gap / 2, top + rh)
        }

        override fun onDraw(cv: Canvas) {
            cv.drawPaint(bg)
            for (row in 0 until nr) for (col in 0 until count(row)) {
                val rc = cell(row, col)
                val on = row == r && col == c
                val l = label(row, col)
                cv.drawRoundRect(rc, 14f, 14f, if (on) sel else if (l == "⏹") rec else key)
                tp.color = if (on) Color.parseColor("#0A1A3C") else Color.WHITE
                tp.textSize = rc.height() * (if (l.length > 2 && row >= rows.size) 0.34f else 0.5f)
                cv.drawText(l, rc.centerX(), rc.centerY() + tp.textSize * 0.35f, tp)
            }
        }

        override fun onTouchEvent(e: MotionEvent): Boolean {
            if (e.action != MotionEvent.ACTION_UP) return true
            for (row in 0 until nr) for (col in 0 until count(row)) if (cell(row, col).contains(e.x, e.y)) { r = row; c = col; press(); return true }
            return true
        }
    }
}
