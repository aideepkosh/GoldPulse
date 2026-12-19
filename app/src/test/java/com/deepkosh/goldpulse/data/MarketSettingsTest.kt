package com.deepkosh.goldpulse.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File
import java.time.LocalDate

class MarketSettingsTest {

    private fun json(
        schema: String = "1",
        updated: String = "\"2026-12-18\"",
        duty: String = "15.0",
        defaultPremium: String = "1.8",
        cities: String = """
            { "id": "pune", "name": "Pune", "premiumPercent": 1.8 },
            { "id": "delhi", "name": "Delhi", "premiumPercent": 1.92 }
        """,
    ) = """
        {
          "schema": $schema,
          "updated": $updated,
          "importDutyPercent": $duty,
          "defaultPremiumPercent": $defaultPremium,
          "cities": [ $cities ]
        }
    """

    @Test
    fun `a valid file is parsed and cities are sorted by name`() {
        val settings = MarketSettings.parse(json())!!
        assertEquals(LocalDate.of(2026, 12, 18), settings.updated)
        assertEquals(15.0, settings.importDutyPercent, 0.0)
        assertEquals(1.8, settings.defaultPremiumPercent, 0.0)
        assertEquals(listOf("Delhi", "Pune"), settings.cities.map { it.name })
        assertEquals(1.92, settings.city("delhi")!!.premiumPercent, 0.0)
        assertNull(settings.city("mumbai"))
        assertNull(settings.city(null))
    }

    @Test
    fun `the bundled and published market json is valid`() {
        // Unit tests run from the app module directory.
        val settings = MarketSettings.parse(File("../market-data/market.json").readText())
        assertNotNull(settings)
        assertEquals(15.0, settings!!.importDutyPercent, 0.0)
    }

    @Test
    fun `broken or out-of-range files are rejected`() {
        assertNull(MarketSettings.parse("not json"))
        assertNull(MarketSettings.parse(json(schema = "2")))
        assertNull(MarketSettings.parse(json(updated = "\"18/12/2026\"")))
        assertNull(MarketSettings.parse(json(duty = "60")))
        assertNull(MarketSettings.parse(json(duty = "\"NaN\"")))
        assertNull(MarketSettings.parse(json(defaultPremium = "20")))
        assertNull(MarketSettings.parse(json(cities = """{ "id": "x", "name": "X", "premiumPercent": -9 }""")))
        assertNull(MarketSettings.parse(json(cities = """{ "id": "New Delhi", "name": "New Delhi", "premiumPercent": 1 }""")))
        assertNull(MarketSettings.parse(json(cities = """{ "id": "x", "name": "  ", "premiumPercent": 1 }""")))
        assertNull(MarketSettings.parse(json(cities = """{ "id": "x", "premiumPercent": 1 }""")))
        assertNull(
            MarketSettings.parse(
                json(
                    cities = """
                        { "id": "x", "name": "X", "premiumPercent": 1 },
                        { "id": "x", "name": "X again", "premiumPercent": 1 }
                    """,
                ),
            ),
        )
    }
}
