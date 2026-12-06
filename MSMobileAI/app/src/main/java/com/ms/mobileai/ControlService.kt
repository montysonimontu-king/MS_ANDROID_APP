package com.ms.mobileai
import android.accessibilityservice.*
import android.graphics.Path
import android.os.Bundle
import android.view.accessibility.*
import android.view.accessibility.AccessibilityNodeInfo as N

class ControlService : AccessibilityService() {
    override fun onServiceConnected() { inst = this }
    override fun onAccessibilityEvent(e: AccessibilityEvent?) {}
    override fun onInterrupt() {}
    override fun onDestroy() { inst = null; super.onDestroy() }
    companion object { var inst: ControlService? = null }

    fun screen(): String {
        val sb = StringBuilder()
        fun w(n: N?) { if (n == null) return; (n.text ?: n.contentDescription)?.let { sb.append(it).append(" | ") }; for (i in 0 until n.childCount) w(n.getChild(i)) }
        w(rootInActiveWindow); return sb.take(3000).toString()
    }
    fun tap(t: String): Boolean {
        val ns = rootInActiveWindow?.findAccessibilityNodeInfosByText(t) ?: return false
        for (n in ns) { var x: N? = n; while (x != null && !x.isClickable) x = x.parent; if (x?.performAction(N.ACTION_CLICK) == true) return true }
        return false
    }
    fun type(t: String): Boolean {
        val f = rootInActiveWindow?.findFocus(N.FOCUS_INPUT) ?: return false
        val b = Bundle(); b.putCharSequence(N.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, t)
        return f.performAction(N.ACTION_SET_TEXT, b)
    }
    fun press(k: String) { performGlobalAction(when (k) {
        "back" -> GLOBAL_ACTION_BACK; "home" -> GLOBAL_ACTION_HOME; "recents" -> GLOBAL_ACTION_RECENTS
        "notifications" -> GLOBAL_ACTION_NOTIFICATIONS; "lock" -> GLOBAL_ACTION_LOCK_SCREEN; else -> GLOBAL_ACTION_QUICK_SETTINGS }) }
    fun swipe(d: String) {
        val m = resources.displayMetrics; val w = m.widthPixels.toFloat(); val h = m.heightPixels.toFloat(); val p = Path()
        when (d) { "up" -> { p.moveTo(w / 2, h * .7f); p.lineTo(w / 2, h * .3f) }; "down" -> { p.moveTo(w / 2, h * .3f); p.lineTo(w / 2, h * .7f) }
            "left" -> { p.moveTo(w * .8f, h / 2); p.lineTo(w * .2f, h / 2) }; else -> { p.moveTo(w * .2f, h / 2); p.lineTo(w * .8f, h / 2) } }
        dispatchGesture(GestureDescription.Builder().addStroke(GestureDescription.StrokeDescription(p, 0, 300)).build(), null, null)
    }
}
