package cc.yapcam.yapscroll

import android.app.Activity

/** Amazon has no question for a rating that opens inside an app, so none is asked. "Rate" in the settings opens the app's page there. */
object Rating {
    fun ask(@Suppress("unused") activity: Activity) = Unit
}
