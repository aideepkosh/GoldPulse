package com.deepkosh.goldpulse.data

import org.json.JSONException
import org.json.JSONObject
import java.time.LocalDate
import java.time.format.DateTimeParseException

/**
 * India's import duty on gold and the typical local market premium per city, from
 * market-data/market.json. The file is bundled in the app and also published on GitHub Pages,
 * so these numbers can change without an app update.
 */
data class MarketSettings(
    val updated: LocalDate,
    val importDutyPercent: Double,
    /** Premium used when no listed city is chosen. */
    val defaultPremiumPercent: Double,
    /** Sorted by name. */
    val cities: List<City>,
) {
    data class City(val id: String, val name: String, val premiumPercent: Double)

    fun city(id: String?): City? = id?.let { wanted -> cities.firstOrNull { it.id == wanted } }

    companion object {
        private const val SCHEMA = 1
        private const val MAX_CITIES = 200
        private const val MAX_NAME_LENGTH = 40
        private val DUTY_RANGE = 0.0..50.0
        private val PREMIUM_RANGE = -5.0..10.0
        private val CITY_ID = Regex("[a-z0-9-]{1,40}")

        /**
         * Returns null unless [json] is a complete market.json with every value in a realistic range,
         * so a broken or tampered download never replaces good settings.
         */
        fun parse(json: String): MarketSettings? = try {
            val root = JSONObject(json)
            require(root.getInt("schema") == SCHEMA)

            val citiesJson = root.getJSONArray("cities")
            require(citiesJson.length() <= MAX_CITIES)
            val cities = (0 until citiesJson.length()).map { i ->
                val city = citiesJson.getJSONObject(i)
                City(
                    id = city.getString("id").also { require(CITY_ID.matches(it)) },
                    name = city.getString("name").trim().also { require(it.length in 1..MAX_NAME_LENGTH) },
                    premiumPercent = city.getDouble("premiumPercent").also { require(it in PREMIUM_RANGE) },
                )
            }
            require(cities.distinctBy { it.id }.size == cities.size)

            MarketSettings(
                updated = LocalDate.parse(root.getString("updated")),
                importDutyPercent = root.getDouble("importDutyPercent").also { require(it in DUTY_RANGE) },
                defaultPremiumPercent = root.getDouble("defaultPremiumPercent").also { require(it in PREMIUM_RANGE) },
                cities = cities.sortedBy { it.name },
            )
        } catch (_: JSONException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        } catch (_: DateTimeParseException) {
            null
        }
    }
}
