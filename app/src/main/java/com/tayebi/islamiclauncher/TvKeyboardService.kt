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

/** لوحة مفاتيح خاصة (عربي / Français / English) تعمل بالريموت داخل كل التطبيقات. تُفعَّل من إعدادات لوحة المفاتيح في النظام. */
class TvKeyboardService : InputMethodService() {
    private var view: KbView? = null

    override fun onCreateInputView(): View = KbView(this).also { view = it }
    override fun onEvaluateInputViewShown(): Boolean = true
    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        view?.let { it.reset() }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        val v = view
        if (v != null && isInputViewShown) {
            when (keyCode) {
                KeyEvent.KEYCODE_DPAD_LEFT -> { v.move(-1, 0); return true }
                KeyEvent.KEYCODE_DPAD_RIGHT -> { v.move(1, 0); return true }
                KeyEvent.KEYCODE_DPAD_UP -> { v.move(0, -1); return true }
                KeyEvent.KEYCODE_DPAD_DOWN -> { v.move(0, 1); return true }
                KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> { v.press(); return true }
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
        private val layouts = mapOf(
            "ar" to listOf("1234567890", "ضصثقفغعهخحجد", "شسيبلاتنمكط", "ئءؤرىةوزظذ", "أإآ،؟.-/@"),
            "fr" to listOf("1234567890", "azertyuiop", "qsdfghjklm", "wxcvbnéèàç", "êôùîâ,?.-@"),
            "en" to listOf("1234567890", "qwertyuiop", "asdfghjkl", "zxcvbnm-'", ".,?!@/_:;"),
            "sym" to listOf("1234567890", "!@#$%^&*()", "-_=+[]{}\\|", "~`<>;:'\"€£", "،؟٪×÷/.,?")
        )
        private var lang = "ar"
        private var r = 1
        private var c = 0
        private val bg = Paint().apply { color = Color.parseColor("#F00A1A3C") }
        private val key = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#33527A") }
        private val sel = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#D4AF37") }
        private val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD }
        private val rows get() = layouts.getValue(lang)
        private val ctrl = listOf("LANG", "SPACE", "DEL", "ENTER")

        fun reset() { r = 1; c = 0; invalidate() }
        private fun count(row: Int) = if (row == rows.size) ctrl.size else rows[row].length

        fun move(dx: Int, dy: Int) {
            if (dy != 0) { r = (r + dy).coerceIn(0, rows.size); c = c.coerceAtMost(count(r) - 1) }
            if (dx != 0) c = (c + dx).coerceIn(0, count(r) - 1)
            invalidate()
        }

        fun press() {
            if (r == rows.size) when (ctrl[c]) {
                "LANG" -> lang = when (lang) { "ar" -> "fr"; "fr" -> "en"; "en" -> "sym"; else -> "ar" }
                "SPACE" -> svc.commit(" ")
                "DEL" -> svc.sendDel()
                else -> svc.enter()
            } else svc.commit(rows[r][c].toString())
            r = r.coerceAtMost(rows.size); c = c.coerceAtMost(count(r) - 1); invalidate()
        }

        override fun onMeasure(w: Int, h: Int) {
            val d = resources.displayMetrics
            setMeasuredDimension(MeasureSpec.getSize(w), (d.heightPixels * 0.30f).toInt())
        }

        private fun cell(row: Int, col: Int): RectF {
            val n = count(row); val rowsN = rows.size + 1
            val gap = height * 0.012f
            val rh = (height - gap * (rowsN + 1)) / rowsN
            val maxN = 12
            val kw = (width * 0.55f) / maxN
            val total = if (row == rows.size) width * 0.55f else kw * n
            val x0 = (width - total) / 2f
            val cw = if (row == rows.size) total / n else kw
            val top = gap + row * (rh + gap)
            return RectF(x0 + col * cw + gap / 2, top, x0 + (col + 1) * cw - gap / 2, top + rh)
        }

        override fun onDraw(cv: Canvas) {
            cv.drawPaint(bg)
            for (row in 0..rows.size) for (col in 0 until count(row)) {
                val rc = cell(row, col)
                val on = row == r && col == c
                cv.drawRoundRect(rc, 14f, 14f, if (on) sel else key)
                tp.color = if (on) Color.parseColor("#0A1A3C") else Color.WHITE
                tp.textSize = rc.height() * 0.5f
                val label = if (row == rows.size) when (ctrl[col]) { "LANG" -> if (lang == "sym") "#+=" else lang.uppercase(); "SPACE" -> "␣"; "DEL" -> "⌫"; else -> "⏎" } else rows[row][col].toString()
                cv.drawText(label, rc.centerX(), rc.centerY() + tp.textSize * 0.35f, tp)
            }
        }

        override fun onTouchEvent(e: MotionEvent): Boolean {
            if (e.action != MotionEvent.ACTION_UP) return true
            for (row in 0..rows.size) for (col in 0 until count(row)) if (cell(row, col).contains(e.x, e.y)) { r = row; c = col; press(); return true }
            return true
        }
    }
}
