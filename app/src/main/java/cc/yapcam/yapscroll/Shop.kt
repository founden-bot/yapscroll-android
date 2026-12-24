package cc.yapcam.yapscroll

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.android.billingclient.api.BillingClient.ProductType
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams

/** YapScroll Pro, bought through Google Play: a subscription with a monthly and a yearly plan, or one payment for good. */
class Shop private constructor(context: Context) {
    enum class News { BOUGHT, PENDING, FAILED, NOTHING_FOUND }
    enum class Period { YEAR, MONTH, ONCE }
    /** @param trialDays the free days Google Play offers this person on it, 0 when none. */
    class Plan(val period: Period, val price: String, val micros: Long, val currency: String, val trialDays: Int, val product: ProductDetails?, val offer: String?)

    private val library = Library.of(context)
    /** In the order they are shown; empty while Google Play has not answered. */
    var plans by mutableStateOf<List<Plan>>(emptyList())
    var unreachable by mutableStateOf(false)
        private set
    var news by mutableStateOf<News?>(null)
    private var found = HashMap<String, ProductDetails>()
    private var answered = 0
    /** Google Play answers on threads of its own; everything here happens on the app's. */
    private val main = Handler(Looper.getMainLooper())

    private val client = BillingClient.newBuilder(context)
        .setListener { result, purchases -> main.post {
            when (result.responseCode) {
                BillingResponseCode.OK -> purchases.orEmpty().forEach { take(it, said = true) }
                BillingResponseCode.ITEM_ALREADY_OWNED -> owned(ask = true)
                BillingResponseCode.USER_CANCELED -> Unit
                else -> news = News.FAILED
            }
        } }
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build()

    /** Reads the prices and what this Google account owns. Safe to call each time the app opens. */
    fun open() {
        if (client.isReady) { ask(); return }
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) { main.post { if (result.responseCode == BillingResponseCode.OK) ask() else unreachable = true } }
            override fun onBillingServiceDisconnected() = Unit
        })
    }

    private fun ask() {
        owned(ask = false)
        if (plans.isNotEmpty()) return
        answered = 0
        query(ProductType.SUBS, PRO)
        query(ProductType.INAPP, LIFETIME)
    }

    private fun query(type: String, id: String) {
        val one = QueryProductDetailsParams.Product.newBuilder().setProductId(id).setProductType(type).build()
        client.queryProductDetailsAsync(QueryProductDetailsParams.newBuilder().setProductList(listOf(one)).build()) { _, answer -> main.post {
            answer.productDetailsList.forEach { found[it.productId] = it }
            answered++
            // An answer without plans takes none away.
            plansOf(found[PRO], found[LIFETIME]).let { if (it.isNotEmpty()) plans = it }
            unreachable = answered >= 2 && plans.isEmpty()
        } }
    }

    private fun plansOf(sub: ProductDetails?, once: ProductDetails?): List<Plan> {
        val out = ArrayList<Plan>()
        for ((base, period) in listOf("yearly" to Period.YEAR, "monthly" to Period.MONTH)) {
            // Google Play lists only the offers this person can have: the free week goes to someone who never subscribed.
            val offers = sub?.subscriptionOfferDetails.orEmpty().filter { it.basePlanId == base }
            val offer = offers.maxByOrNull { o -> o.pricingPhases.pricingPhaseList.filter { it.priceAmountMicros == 0L }.sumOf { days(it.billingPeriod) } } ?: continue
            val phases = offer.pricingPhases.pricingPhaseList
            val full = phases.last()
            out += Plan(period, full.formattedPrice, full.priceAmountMicros, full.priceCurrencyCode, phases.filter { it.priceAmountMicros == 0L }.sumOf { days(it.billingPeriod) }, sub, offer.offerToken)
        }
        once?.oneTimePurchaseOfferDetailsList?.firstOrNull()?.let { out += Plan(Period.ONCE, it.formattedPrice, it.priceAmountMicros, it.priceCurrencyCode, 0, once, it.offerToken) }
        return out
    }

    private fun days(period: String): Int = Regex("(\\d+)([DWMY])").findAll(period).sumOf { it.groupValues[1].toInt() * when (it.groupValues[2]) { "D" -> 1; "W" -> 7; "M" -> 30; else -> 365 } }

    /** @param ask the person asked for it ("Restore purchases"), so an empty answer is said. */
    fun owned(ask: Boolean) {
        val all = ArrayList<Purchase>()
        var answers = 0
        var good = true
        for (type in listOf(ProductType.SUBS, ProductType.INAPP)) client.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(type).build()) { result, purchases -> main.post {
            all += purchases
            good = good && result.responseCode == BillingResponseCode.OK
            if (++answers < 2) return@post
            if (!good) { if (ask) news = News.FAILED; return@post }
            val mine = all.filter { p -> p.products.any { it == PRO || it == LIFETIME } }
            if (mine.none { it.purchaseState == Purchase.PurchaseState.PURCHASED }) {
                library.own(false)
                if (ask) news = if (mine.isEmpty()) News.NOTHING_FOUND else News.PENDING
            } else mine.forEach { take(it, said = ask) }
        } }
    }

    private fun take(p: Purchase, said: Boolean) {
        if (p.products.none { it == PRO || it == LIFETIME }) return
        if (p.purchaseState != Purchase.PurchaseState.PURCHASED) { if (said) news = News.PENDING; return }
        library.own(true)
        if (said) news = News.BOUGHT
        // Google returns the money of a purchase nobody confirmed within three days.
        if (!p.isAcknowledged) client.acknowledgePurchase(AcknowledgePurchaseParams.newBuilder().setPurchaseToken(p.purchaseToken).build()) { }
    }

    fun buy(activity: Activity, plan: Plan) {
        val product = plan.product ?: return
        val line = BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(product).apply { plan.offer?.let { setOfferToken(it) } }.build()
        val result = client.launchBillingFlow(activity, BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(line)).build())
        if (result.responseCode != BillingResponseCode.OK && result.responseCode != BillingResponseCode.USER_CANCELED && result.responseCode != BillingResponseCode.ITEM_ALREADY_OWNED) news = News.FAILED
    }

    companion object {
        const val PRO = "yapscroll_pro"
        const val LIFETIME = "yapscroll_pro_lifetime"
        @Volatile private var one: Shop? = null
        fun of(context: Context): Shop = one ?: synchronized(this) { one ?: Shop(context.applicationContext).also { one = it } }
    }
}
