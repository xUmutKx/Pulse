package com.umutk.pulse.extras.keyboard

import android.os.SystemClock
import android.view.InputDevice
import android.view.KeyCharacterMap
import android.view.KeyEvent

/**
 * Run by the shell user (Shizuku or root) through app_process: reads "d <code>" / "u <code>" lines and injects a real key down or key up, so a key of
 * the floating keyboard stays pressed for as long as the finger holds it (W held walks in a game, not one step). Only the shell may inject keys.
 */
object KeyServer {
    @JvmStatic fun main(args: Array<String>) {
        val im = runCatching { Class.forName("android.hardware.input.InputManagerGlobal").getMethod("getInstance").invoke(null) }.getOrNull()
            ?: runCatching { Class.forName("android.hardware.input.InputManager").getMethod("getInstance").invoke(null) }.getOrNull() ?: return
        val inject = im.javaClass.getMethod("injectInputEvent", android.view.InputEvent::class.java, Int::class.javaPrimitiveType)
        val downAt = HashMap<Int, Long>()
        val r = System.`in`.bufferedReader()
        while (true) {
            val line = r.readLine() ?: break
            val p = line.trim().split(' ')
            val code = p.getOrNull(1)?.toIntOrNull() ?: continue
            val meta = p.getOrNull(2)?.toIntOrNull() ?: 0
            val now = SystemClock.uptimeMillis()
            val action = when (p[0]) { "d" -> { downAt[code] = now; KeyEvent.ACTION_DOWN }; "u" -> KeyEvent.ACTION_UP; else -> continue }
            val t0 = (if (action == KeyEvent.ACTION_UP) downAt.remove(code) else downAt[code]) ?: now
            val ev = KeyEvent(t0, now, action, code, 0, meta, KeyCharacterMap.VIRTUAL_KEYBOARD, 0, 0, InputDevice.SOURCE_KEYBOARD)
            runCatching { inject.invoke(im, ev, 0) }
        }
    }
}
