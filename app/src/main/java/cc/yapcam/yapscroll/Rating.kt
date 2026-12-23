package cc.yapcam.yapscroll

import android.app.Activity
import com.google.android.play.core.review.ReviewManagerFactory

/** Google Play's own question for a rating, asked once: after the second take that read a whole script. */
object Rating {
    fun ask(activity: Activity) {
        val reviews = ReviewManagerFactory.create(activity)
        reviews.requestReviewFlow().addOnCompleteListener { if (it.isSuccessful && !activity.isFinishing) reviews.launchReviewFlow(activity, it.result) }
    }
}
