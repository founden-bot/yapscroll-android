package cc.yapcam.yapscroll

import android.app.Activity
import com.android.installreferrer.api.InstallReferrerClient
import com.android.installreferrer.api.InstallReferrerStateListener

/** Where this edition of the app comes from: Google Play. */
object Store {
    const val PAGE = "https://play.google.com/store/apps/details?id=" + BuildConfig.APPLICATION_ID
    const val IN_APP = "market://details?id=" + BuildConfig.APPLICATION_ID
    const val SUBSCRIPTIONS = "https://play.google.com/store/account/subscriptions?package=" + BuildConfig.APPLICATION_ID

    /** Whoever came to Google Play from their script on yapcam.cc finds it here at the first start: Google Play passes its id on. */
    fun scriptOfInstall(activity: Activity, found: (String) -> Unit) {
        val play = InstallReferrerClient.newBuilder(activity).build()
        runCatching {
            play.startConnection(object : InstallReferrerStateListener {
                override fun onInstallReferrerSetupFinished(code: Int) {
                    val id = if (code == InstallReferrerClient.InstallReferrerResponse.OK) runCatching { ScriptLink.idIn(play.installReferrer.installReferrer) }.getOrNull() else null
                    runCatching { play.endConnection() }
                    if (id != null) found(id)
                }
                override fun onInstallReferrerServiceDisconnected() {}
            })
        }
    }
}
