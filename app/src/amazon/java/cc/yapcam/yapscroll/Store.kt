package cc.yapcam.yapscroll

import android.app.Activity

/** Where this edition of the app comes from: Amazon's Appstore, on Fire tablets. */
object Store {
    const val PAGE = "https://www.amazon.com/gp/mas/dl/android?p=" + BuildConfig.APPLICATION_ID
    const val IN_APP = "amzn://apps/android?p=" + BuildConfig.APPLICATION_ID
    const val SUBSCRIPTIONS = "https://www.amazon.com/yourmembershipsandsubscriptions"

    /** Amazon does not say which page an install came from. */
    fun scriptOfInstall(@Suppress("unused") activity: Activity, @Suppress("unused") found: (String) -> Unit) = Unit
}
