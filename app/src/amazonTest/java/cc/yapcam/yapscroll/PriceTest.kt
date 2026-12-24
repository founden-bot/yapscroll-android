package cc.yapcam.yapscroll

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PriceTest {
    @Test fun readsAPriceInEveryCountrysWriting() {
        for ((said, micros) in listOf("$29.99" to 29_990_000L, "29,99 €" to 29_990_000L, "£24.99" to 24_990_000L, "¥4,500" to 4_500_000_000L, "￥ 4,500" to 4_500_000_000L, "R$ 1.149,90" to 1_149_900_000L, "CA$39.99" to 39_990_000L, "1 299,00 €" to 1_299_000_000L, "$8" to 8_000_000L, "" to 0L))
            assertEquals(said, micros, Price.micros(said))
    }
    @Test fun knowsTheMoneyOfACountry() {
        assertEquals("USD", Price.currency("US")); assertEquals("GBP", Price.currency("GB")); assertEquals("GBP", Price.currency("UK")); assertEquals("JPY", Price.currency("JP"))
        assertNull(Price.currency(null)); assertNull(Price.currency("nowhere"))
    }
    @Test fun readsHowLongATrialIs() {
        for ((said, days) in listOf("7 Days" to 7, "Weekly" to 7, "1 Week" to 7, "14 days" to 14, "BiWeekly" to 14, "Monthly" to 30, "1 Month" to 30, null to 0, "" to 0)) assertEquals("$said", days, Price.days(said))
    }
}
