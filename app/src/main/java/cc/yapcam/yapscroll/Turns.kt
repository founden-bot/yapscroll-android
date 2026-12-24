package cc.yapcam.yapscroll

import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Handler
import android.os.Looper
import android.view.Display

/**
 * Calls [look] when the phone is turned, at once and a moment later: a phone can tell of a turn while it still gives the
 * side from before it, and then say no more. Without the later looks the script stayed away from the lens, or beside the screen.
 */
internal class Turns(context: Context, private val display: () -> Display?, private val look: () -> Unit) {
    private val displays = context.getSystemService(DisplayManager::class.java)
    private val main = Handler(Looper.getMainLooper())
    private val later = Runnable { look() }
    private val listener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(id: Int) = Unit
        override fun onDisplayRemoved(id: Int) = Unit
        override fun onDisplayChanged(id: Int) { if (id == display()?.displayId) turned() }
    }

    fun start() = displays.registerDisplayListener(listener, main)
    fun stop() { displays.unregisterDisplayListener(listener); main.removeCallbacks(later) }

    /** Also for whoever hears of the turn another way, as a window or a page does of its new size. */
    fun turned() { main.removeCallbacks(later); look(); for (wait in longArrayOf(150, 500, 1500)) main.postDelayed(later, wait) }
}
