package com.poulx.tools

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent

class PhysicalKeyboardService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    private fun labelFor(code: Int): String = when (code) {
        in KeyEvent.KEYCODE_A..KeyEvent.KEYCODE_Z -> ('A'.code + code - KeyEvent.KEYCODE_A).toChar().toString()
        in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9 -> ('0'.code + code - KeyEvent.KEYCODE_0).toChar().toString()
        KeyEvent.KEYCODE_SPACE -> "SPACE"
        KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> "ENTER"
        KeyEvent.KEYCODE_SHIFT_LEFT, KeyEvent.KEYCODE_SHIFT_RIGHT -> "SHIFT"
        KeyEvent.KEYCODE_CTRL_LEFT, KeyEvent.KEYCODE_CTRL_RIGHT -> "CTRL"
        KeyEvent.KEYCODE_ALT_LEFT, KeyEvent.KEYCODE_ALT_RIGHT -> "ALT"
        KeyEvent.KEYCODE_TAB -> "TAB"
        KeyEvent.KEYCODE_CAPS_LOCK -> "CAPS"
        KeyEvent.KEYCODE_DEL -> "←"
        KeyEvent.KEYCODE_ESCAPE -> "ESC"
        else -> ""
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        val key = labelFor(event.keyCode)
        if (key.isNotEmpty()) {
            sendBroadcast(Intent(FloatingOverlayService.ACTION_PHYSICAL_KEY)
                .setPackage(packageName)
                .putExtra("key", key)
                .putExtra("down", event.action == KeyEvent.ACTION_DOWN)
                .putExtra("repeat", event.repeatCount > 0))
        }
        // Return false so Android continues dispatching the physical input to the foreground game.
        return false
    }
}
