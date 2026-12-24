package cc.yapcam.yapscroll

import java.util.Currency
import java.util.Locale

/** What Amazon says about a price only in words: "$29.99", "29,99 €", "¥4,500", and a trial of "7 days" or "Weekly". */
object Price {
    /** The amount, in millionths. 0 when there is none to read. */
    fun micros(price: String): Long {
        val number = Regex("\\d[\\d.,\\s\\u00a0\\u202f'’]*").find(price)?.value?.trimEnd('.', ',', ' ', '\u00a0', '\u202f') ?: return 0
        val cents = Regex("[.,](\\d{1,2})$").find(number)?.groupValues?.get(1)
        val whole = (if (cents == null) number else number.dropLast(cents.length + 1)).filter(Char::isDigit)
        return (whole.toLongOrNull() ?: 0) * 1_000_000 + (cents?.padEnd(2, '0')?.toLong() ?: 0) * 10_000
    }

    /** The money of an Amazon country, by its two letters. */
    fun currency(country: String?): String? = country?.takeIf { it.length == 2 }?.let { runCatching { Currency.getInstance(Locale.Builder().setRegion(if (it == "UK") "GB" else it).build()).currencyCode }.getOrNull() }

    fun days(period: String?): Int {
        val said = period?.lowercase().orEmpty()
        val count = Regex("\\d+").find(said)?.value?.toInt() ?: 1
        val length = when { "day" in said -> 1; "week" in said -> 7; "month" in said -> 30; "year" in said || "annual" in said -> 365; else -> return 0 }
        return count * length * if (said.startsWith("bi")) 2 else 1
    }
}
