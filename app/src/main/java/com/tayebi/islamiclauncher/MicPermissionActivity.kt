package com.tayebi.islamiclauncher

import android.app.Activity
import android.os.Bundle

/** نشاط شفاف يطلب إذن الميكروفون للوحة المفاتيح ثم يُغلق. */
class MicPermissionActivity : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        requestPermissions(arrayOf(android.Manifest.permission.RECORD_AUDIO), 7)
    }
    override fun onRequestPermissionsResult(rc: Int, p: Array<out String>, g: IntArray) { finish() }
}
