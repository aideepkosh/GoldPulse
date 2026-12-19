package com.deepkosh.goldpulse.notifications

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.text.SpannableString
import android.text.Spanned
import android.text.style.RelativeSizeSpan
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.ColorRes
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.deepkosh.goldpulse.MainActivity
import com.deepkosh.goldpulse.R
import com.deepkosh.goldpulse.data.GoldRates
import com.deepkosh.goldpulse.data.Karat
import com.deepkosh.goldpulse.data.KaratRate
import com.deepkosh.goldpulse.ui.RateFormat
import kotlin.math.abs

object RateNotifier {

    private const val CHANNEL_ID = "daily_gold_rate"
    private const val NOTIFICATION_ID = 1

    fun createChannel(context: Context) {
        val channel = NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_DEFAULT)
            .setName(context.getString(R.string.notification_channel_name))
            .setDescription(context.getString(R.string.notification_channel_description))
            .build()
        NotificationManagerCompat.from(context).createNotificationChannel(channel)
    }

    /** POST_NOTIFICATIONS is a runtime permission on Android 13+ and granted at install below that. */
    fun hasPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    /** True if the app may post notifications: permission granted and not blocked in system settings. */
    fun canNotify(context: Context): Boolean =
        hasPermission(context) && NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun showDailyRate(context: Context, rates: GoldRates) {
        if (!canNotify(context)) return

        val k24 = rates.rate(Karat.K24)
        val k22 = rates.rate(Karat.K22)

        // Title and text are the plain-text fallback; the custom views below are what users see.
        val date = RateFormat.shortDate(rates.live.fetchedAtMillis)
        val title = rates.city?.let { context.getString(R.string.notification_title_city, it.name, date) }
            ?: context.getString(R.string.notification_title, date)
        val text = context.getString(
            R.string.notification_text,
            RateFormat.rupees(k24.perGram),
            RateFormat.rupees(k22.perGram),
        )

        val collapsed = RemoteViews(context.packageName, R.layout.notification_rate_collapsed).apply {
            setTextViewText(R.id.price_24k, perGram(context, k24.perGram))
            setTextViewText(R.id.price_22k, perGram(context, k22.perGram))
            setChange(context, R.id.change, k24, withAmount = false)
        }
        val expanded = RemoteViews(context.packageName, R.layout.notification_rate_expanded).apply {
            setTextViewText(R.id.price_24k, perGram(context, k24.perGram))
            setTextViewText(R.id.price_22k, perGram(context, k22.perGram))
            setChange(context, R.id.change_24k, k24, withAmount = true)
            setChange(context, R.id.change_22k, k22, withAmount = true)
        }

        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_gold)
            .setColor(ContextCompat.getColor(context, R.color.notification_accent))
            .setContentTitle(title)
            .setContentText(text)
            // Shown in the header next to the app name.
            .setSubText(rates.city?.name ?: context.getString(R.string.location_all_india))
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(collapsed)
            .setCustomBigContentView(expanded)
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Permission revoked between the check and the call; nothing to do.
        }
    }

    /** "₹12,699/g", with "/g" smaller than the amount. */
    private fun perGram(context: Context, amount: Double): CharSequence {
        val price = RateFormat.rupees(amount)
        val text = context.getString(R.string.notification_per_gram, price)
        val unitStart = text.indexOf(price) + price.length
        return SpannableString(text).apply {
            setSpan(RelativeSizeSpan(0.7f), unitStart, text.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
    }

    /** Change vs yesterday in green or red; hidden when yesterday's rate is unknown. */
    private fun RemoteViews.setChange(context: Context, viewId: Int, rate: KaratRate, withAmount: Boolean) {
        val change = rate.changePerGram
        val percent = rate.changePercent
        if (change == null || percent == null) {
            setViewVisibility(viewId, View.GONE)
            return
        }
        val trend = RateFormat.trend(change)
        val percentText = RateFormat.percent(abs(percent) / 100)
        val text = if (withAmount) {
            context.getString(RateFormat.changeTemplate(trend), RateFormat.rupees(abs(change)), percentText)
        } else {
            context.getString(RateFormat.shortChangeTemplate(trend), percentText)
        }
        setTextViewText(viewId, text)
        when (trend) {
            RateFormat.Trend.UP -> setTrendColor(context, viewId, R.color.price_up_light, R.color.price_up_dark)
            RateFormat.Trend.DOWN -> setTrendColor(context, viewId, R.color.price_down_light, R.color.price_down_dark)
            RateFormat.Trend.FLAT -> Unit // Keep the system's text colour.
        }
    }

    /** Android 12+ picks the colour for the notification shade's light or dark mode itself. */
    private fun RemoteViews.setTrendColor(context: Context, viewId: Int, @ColorRes light: Int, @ColorRes dark: Int) {
        val lightColor = ContextCompat.getColor(context, light)
        val darkColor = ContextCompat.getColor(context, dark)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            setColorInt(viewId, "setTextColor", lightColor, darkColor)
        } else {
            val nightMode = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
            setTextColor(viewId, if (nightMode == Configuration.UI_MODE_NIGHT_YES) darkColor else lightColor)
        }
    }
}
