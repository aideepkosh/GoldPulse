package com.deepkosh.goldpulse.config

/**
 * Fixed numbers behind GoldPulse's rate calculation.
 *
 * 24K INR per gram = spot (USD per troy ounce) / GRAMS_PER_TROY_OUNCE x USD/INR
 *                    x (1 + import duty / 100) x (1 + city premium / 100)
 * Other karats      = 24K x purity
 *
 * Import duty and city premiums change over time, so they live in market-data/market.json
 * (bundled in the app and published at [MARKET_DATA_URL]) instead of here.
 */
object GoldConfig {

    /** Grams in one troy ounce. Spot gold (XAU) is quoted in USD per troy ounce. */
    const val GRAMS_PER_TROY_OUNCE = 31.1035

    /** Purity of each karat, as a fraction of 24K. */
    const val PURITY_24K = 1.0
    const val PURITY_22K = 0.916
    const val PURITY_18K = 0.75

    /** Published copy of market-data/market.json, checked on every refresh. */
    const val MARKET_DATA_URL = "https://aideepkosh.github.io/GoldPulse/market-data/market.json"

    /** Daily notification time, in the device's local time. */
    const val NOTIFICATION_HOUR = 9
    const val NOTIFICATION_MINUTE = 0

    /** Time zone that defines "today" and "yesterday" for rate comparisons. */
    const val RATE_TIME_ZONE = "Asia/Kolkata"

    /** Auto-refresh when the app comes to the foreground and the saved rate is older than this. */
    const val STALE_AFTER_MINUTES = 30L
}
