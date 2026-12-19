package com.deepkosh.goldpulse.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class GoldCalculatorTest {

    private val today = MarketQuote(spotUsdPerOunce = 3110.35, usdInr = 90.0)

    private val market = MarketSettings(
        updated = LocalDate.of(2026, 12, 18),
        importDutyPercent = 15.0,
        defaultPremiumPercent = 1.8,
        cities = listOf(MarketSettings.City("delhi", "Delhi", 1.92)),
    )

    private fun rates(yesterday: MarketQuote? = null, cityId: String? = null) =
        GoldRates(LiveQuote(today, "test", 0L), yesterday, market, cityId)

    @Test
    fun `24K per gram is spot per gram times USD-INR plus import duty and premium`() {
        // 3110.35 / 31.1035 = 100 USD per gram -> 9000 INR -> +15% duty -> +1.8% premium
        val expected = 9000.0 * 1.15 * 1.018
        assertEquals(expected, GoldCalculator.pricePerGram24k(today, 15.0, 1.8), 1e-6)
    }

    @Test
    fun `a listed city uses its own premium`() {
        assertEquals(9000.0 * 1.15 * 1.0192, rates(cityId = "delhi").rate(Karat.K24).perGram, 1e-6)
        assertEquals("Delhi", rates(cityId = "delhi").city?.name)
    }

    @Test
    fun `All India and unknown cities use the default premium`() {
        val expected = 9000.0 * 1.15 * 1.018
        assertEquals(expected, rates(cityId = null).rate(Karat.K24).perGram, 1e-6)
        assertEquals(expected, rates(cityId = "removed-city").rate(Karat.K24).perGram, 1e-6)
        assertNull(rates(cityId = "removed-city").city)
    }

    @Test
    fun `22K and 18K apply their purity to 24K`() {
        val rates = rates()
        val k24 = rates.rate(Karat.K24).perGram
        assertEquals(k24 * 0.916, rates.rate(Karat.K22).perGram, 1e-6)
        assertEquals(k24 * 0.75, rates.rate(Karat.K18).perGram, 1e-6)
        assertEquals(k24 * 10, rates.rate(Karat.K24).perTenGrams, 1e-6)
    }

    @Test
    fun `change vs yesterday is reported per gram, per 10 g and in percent`() {
        val yesterday = today.copy(spotUsdPerOunce = 3110.35 / 1.02)
        val rate = rates(yesterday).rate(Karat.K22)
        val previous = rate.previousPerGram!!
        assertEquals(rate.perGram - previous, rate.changePerGram!!, 1e-6)
        assertEquals((rate.perGram - previous) * 10, rate.changePerTenGrams!!, 1e-6)
        assertEquals(2.0, rate.changePercent!!, 1e-9)
    }

    @Test
    fun `no yesterday means no change`() {
        val rate = rates().rate(Karat.K24)
        assertNull(rate.changePerGram)
        assertNull(rate.changePercent)
    }

    @Test
    fun `implausible feed values are rejected`() {
        assertNull(MarketQuote(spotUsdPerOunce = 0.0, usdInr = 90.0).takeIfPlausible())
        assertNull(MarketQuote(spotUsdPerOunce = 3000.0, usdInr = 1.0).takeIfPlausible())
        assertNull(MarketQuote(spotUsdPerOunce = Double.POSITIVE_INFINITY, usdInr = 90.0).takeIfPlausible())
        assertEquals(today, today.takeIfPlausible())
    }
}
