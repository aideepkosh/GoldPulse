package com.deepkosh.goldpulse.data

import android.content.Context
import androidx.core.content.edit

/** Keeps the newest valid market.json: the copy bundled in the app, or the last one downloaded. */
class MarketSettingsStore(private val context: Context) {

    private val prefs = context.getSharedPreferences("market_settings", Context.MODE_PRIVATE)

    private val bundled: MarketSettings by lazy {
        context.assets.open(BUNDLED_ASSET).bufferedReader().use { MarketSettings.parse(it.readText()) }
            ?: error("Bundled $BUNDLED_ASSET is invalid")
    }

    /** The settings to calculate with. A download wins over the bundled copy unless it is older. */
    fun current(): MarketSettings {
        val downloaded = prefs.getString(KEY_DOWNLOADED, null)?.let(MarketSettings::parse)
        return if (downloaded != null && downloaded.updated >= bundled.updated) downloaded else bundled
    }

    /** Saves a downloaded market.json, unless it is invalid. */
    fun saveDownloaded(json: String) {
        if (MarketSettings.parse(json) != null) {
            prefs.edit { putString(KEY_DOWNLOADED, json) }
        }
    }

    private companion object {
        const val BUNDLED_ASSET = "market.json"
        const val KEY_DOWNLOADED = "downloaded_json"
    }
}
