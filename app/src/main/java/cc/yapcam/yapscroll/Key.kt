package cc.yapcam.yapscroll

import android.view.KeyEvent.*

/**
 * What the buttons of a Bluetooth remote, a clicker, a foot pedal, a headset or a keyboard do on the prompter; to Android they are all keyboards.
 * Shutter remotes send Volume or Enter, as the phone's own volume buttons do. The reading keys are the ones of yapcam.cc's teleprompter.
 * @param again a held button goes on doing it.
 */
enum class Key(val again: Boolean, private vararg val codes: Int) {
    RECORD(false, KEYCODE_VOLUME_UP, KEYCODE_VOLUME_DOWN, KEYCODE_CAMERA, KEYCODE_ENTER, KEYCODE_NUMPAD_ENTER, KEYCODE_DPAD_CENTER, KEYCODE_MEDIA_RECORD),
    GO(false, KEYCODE_PAGE_DOWN, KEYCODE_DPAD_RIGHT, KEYCODE_SPACE, KEYCODE_MEDIA_PLAY_PAUSE, KEYCODE_MEDIA_PLAY, KEYCODE_MEDIA_PAUSE, KEYCODE_MEDIA_NEXT, KEYCODE_HEADSETHOOK),
    BACK(true, KEYCODE_PAGE_UP, KEYCODE_DPAD_LEFT, KEYCODE_MEDIA_PREVIOUS),
    FASTER(true, KEYCODE_DPAD_UP),
    SLOWER(true, KEYCODE_DPAD_DOWN),
    LARGER(true, KEYCODE_PLUS, KEYCODE_EQUALS, KEYCODE_NUMPAD_ADD),
    SMALLER(true, KEYCODE_MINUS, KEYCODE_NUMPAD_SUBTRACT),
    TOP(false, KEYCODE_R, KEYCODE_MOVE_HOME),
    MIRROR(false, KEYCODE_M);

    companion object {
        private val all = entries.flatMap { key -> key.codes.map { it to key } }.toMap()
        fun of(code: Int): Key? = all[code]
        /** The keys that press the button a keyboard's Tab key is at. */
        val PRESSING = setOf(KEYCODE_ENTER, KEYCODE_NUMPAD_ENTER, KEYCODE_DPAD_CENTER, KEYCODE_SPACE)
    }
}
