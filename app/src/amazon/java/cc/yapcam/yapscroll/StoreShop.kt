package cc.yapcam.yapscroll

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import com.amazon.device.iap.PurchasingListener
import com.amazon.device.iap.PurchasingService
import com.amazon.device.iap.model.FulfillmentResult
import com.amazon.device.iap.model.Product
import com.amazon.device.iap.model.ProductDataResponse
import com.amazon.device.iap.model.PurchaseResponse
import com.amazon.device.iap.model.PurchaseUpdatesResponse
import com.amazon.device.iap.model.Receipt
import com.amazon.device.iap.model.UserDataResponse

/** Pro from Amazon's Appstore: a subscription with a monthly and a yearly term, or one payment for good. */
class StoreShop(context: Context) : Shop(context) {
    /** Amazon answers on threads of its own; everything here happens on the app's. */
    private val main = Handler(Looper.getMainLooper())
    private var products: Map<String, Product> = emptyMap()
    /** Whether this Amazon account ever had the subscription: its free week goes to someone who never did. */
    private var subscribedBefore = false
    /** The country of this account's Amazon, which its prices are in. */
    private var country: String? = null
    private val receipts = ArrayList<Receipt>()
    /** The person asked for what they own, and has not been answered. */
    private var asked = false

    init {
        PurchasingService.registerListener(context, object : PurchasingListener {
            override fun onUserDataResponse(answer: UserDataResponse) { main.post { country = answer.userData?.marketplace; offer() } }
            override fun onProductDataResponse(answer: ProductDataResponse) { main.post { priced(answer) } }
            override fun onPurchaseUpdatesResponse(answer: PurchaseUpdatesResponse) { main.post { counted(answer) } }
            override fun onPurchaseResponse(answer: PurchaseResponse) { main.post { bought(answer) } }
        })
        PurchasingService.enablePendingPurchases()
    }

    override fun open() {
        PurchasingService.getUserData()
        read()
        if (plans.isEmpty()) PurchasingService.getProductData(setOf(YEARLY, MONTHLY, LIFETIME))
    }

    override fun owned(ask: Boolean) { asked = asked || ask; read() }

    /** All that this account has here, from the first page on. */
    private fun read() { receipts.clear(); PurchasingService.getPurchaseUpdates(true) }

    private fun priced(answer: ProductDataResponse) {
        if (answer.requestStatus == ProductDataResponse.RequestStatus.SUCCESSFUL) products = answer.productData.orEmpty()
        offer()
        unreachable = plans.isEmpty()
    }

    private fun offer() {
        val found = listOf(YEARLY to Period.YEAR, MONTHLY to Period.MONTH, LIFETIME to Period.ONCE).mapNotNull { (sku, period) ->
            val product = products[sku] ?: return@mapNotNull null
            // An item that is not sold in this country comes without a price.
            val price = product.price?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val currency = Price.currency(country)
            Plan(period, price, if (currency == null) 0 else Price.micros(price), currency.orEmpty(), if (period == Period.ONCE || subscribedBefore) 0 else Price.days(product.freeTrialPeriod), sku)
        }
        // An answer without plans takes none away.
        if (found.isNotEmpty()) plans = found
    }

    private fun counted(answer: PurchaseUpdatesResponse) {
        if (answer.requestStatus != PurchaseUpdatesResponse.RequestStatus.SUCCESSFUL) { if (asked) news = News.FAILED; asked = false; return }
        receipts += answer.receipts.filter { it.sku in OURS || it.termSku in OURS }
        if (answer.hasMore()) { PurchasingService.getPurchaseUpdates(false); return }
        // A subscription that ran out and a payment that was returned are canceled; one that starts later is not here yet.
        val live = receipts.filter { !it.isCanceled && !it.isDeferred }
        subscribedBefore = receipts.any { it.sku != LIFETIME }
        offer()
        library.own(live.isNotEmpty())
        live.forEach(::confirm)
        if (asked) news = if (live.isEmpty()) News.NOTHING_FOUND else News.BOUGHT
        asked = false
    }

    private fun bought(answer: PurchaseResponse) {
        when (answer.requestStatus) {
            PurchaseResponse.RequestStatus.SUCCESSFUL -> {
                val receipt = answer.receipt ?: return
                if (receipt.isCanceled || receipt.isDeferred) { news = News.PENDING; return }
                library.own(true)
                news = News.BOUGHT
                confirm(receipt)
            }
            PurchaseResponse.RequestStatus.ALREADY_PURCHASED -> owned(ask = true)
            PurchaseResponse.RequestStatus.PENDING -> news = News.PENDING
            // Amazon answers the same to someone who changed their mind and to a payment that failed, and has said which on its own page.
            PurchaseResponse.RequestStatus.FAILED -> Unit
            else -> news = News.FAILED
        }
    }

    /** Amazon returns the money of a purchase the app never confirmed. */
    private fun confirm(receipt: Receipt) = PurchasingService.notifyFulfillment(receipt.receiptId, FulfillmentResult.FULFILLED)

    override fun buy(activity: Activity, plan: Plan) { PurchasingService.purchase(plan.ticket as? String ?: return) }

    private companion object {
        /** The subscription, whose receipts carry this name, and its two terms, which are what is bought. */
        const val PRO = "yapscroll_pro"
        const val YEARLY = "yapscroll_pro_yearly"
        const val MONTHLY = "yapscroll_pro_monthly"
        const val LIFETIME = "yapscroll_pro_lifetime"
        val OURS = setOf(PRO, YEARLY, MONTHLY, LIFETIME)
    }
}
